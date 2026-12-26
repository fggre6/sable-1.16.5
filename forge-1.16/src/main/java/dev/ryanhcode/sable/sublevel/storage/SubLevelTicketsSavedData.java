package dev.ryanhcode.sable.sublevel.storage;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicket;
import dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType;
import dev.ryanhcode.sable.api.sublevel.ticket.SubLevelTicketInfo;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.storage.holding.GlobalSavedSubLevelPointer;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArraySet;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.WorldSavedData;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;

/**
 * Stores the force loading tickets for sub-levels
 *
 * 1.16.5 adaptation: WorldSavedData uses different API.
 * - save() takes only CompoundNBT (no HolderLookup.Provider)
 * - load() is done via override
 * - ResourceLocation.parse -> new ResourceLocation()
 */
public class SubLevelTicketsSavedData extends WorldSavedData {
    public static final String FILE_ID = "sable_sub_level_force_load_tickets";
    private final ServerWorld level;

    public SubLevelTicketsSavedData(final ServerWorld level) {
        super(FILE_ID);
        this.level = level;
    }

    public SubLevelTicketsSavedData(final String name, final ServerWorld level) {
        super(name);
        this.level = level;
    }

    public static SubLevelTicketsSavedData getOrLoad(final ServerWorld level) {
        return level.getDataStorage().computeIfAbsent(
                () -> new SubLevelTicketsSavedData(level),
                FILE_ID);
    }

    @Override
    public void load(final CompoundNBT tag) {
        final ServerSubLevelContainer container = (ServerSubLevelContainer) SubLevelContainer.getContainer(this.level);
        if (container == null) return;

        final Object2ObjectMap<UUID, SubLevelTicketInfo> newTickets = new Object2ObjectOpenHashMap<>();
        final ListNBT ticketInfos = tag.getList("tickets", Tag.TAG_COMPOUND);

        for (int i = 0; i < ticketInfos.size(); i++) {
            final CompoundNBT infoTag = ticketInfos.getCompound(i);
            final UUID subLevelId = infoTag.getUUID("uuid");

            final ListNBT entriesTag = infoTag.getList("entries", Tag.TAG_COMPOUND);
            final ObjectSet<SubLevelLoadingTicket<?>> tickets = new ObjectArraySet<>();

            for (int j = 0; j < entriesTag.size(); j++) {
                final CompoundNBT entryTag = entriesTag.getCompound(j);
                final SubLevelLoadingTicket<?> ticket = deserializeTicket(subLevelId, entryTag);

                if (ticket != null) {
                    tickets.add(ticket);
                }
            }
            GlobalSavedSubLevelPointer pointer = null;

            if (infoTag.contains("pointer")) {
                try {
                    pointer = GlobalSavedSubLevelPointer.CODEC.decode(NbtOps.INSTANCE, infoTag.get("pointer")).getOrThrow().getFirst();
                } catch (final Exception e) {
                    Sable.LOGGER.error("Failed to deserialize pointer for sub-level ticket {}", subLevelId, e);
                }
            }

            if (!tickets.isEmpty()) {
                newTickets.put(subLevelId, new SubLevelTicketInfo(pointer, tickets));
            }
        }

        container.loadTickets(newTickets);
    }

    private static <T> SubLevelLoadingTicket<T> deserializeTicket(final UUID subLevelId, final CompoundNBT tag) {
        // 1.16.5: ResourceLocation.parse doesn't exist, use constructor
        final ResourceLocation typeName = new ResourceLocation(tag.getString("type"));
        @SuppressWarnings("unchecked") final SubLevelLoadingTicketType<T> type = (SubLevelLoadingTicketType<T>) SubLevelLoadingTicketType.byName(typeName);

        if (type == null) {
            Sable.LOGGER.error("Unknown sub-level loading ticket type: {}", typeName);
            return null;
        }

        final Tag keyTag = tag.get("key");
        final T key = type.codec().parse(NbtOps.INSTANCE, keyTag)
                .resultOrPartial(error -> Sable.LOGGER.warn("Failed to deserialize ticket key for type {}: {}", typeName, error))
                .orElse(null);

        if (key == null) {
            return null;
        }

        return new SubLevelLoadingTicket<>(type, subLevelId, key);
    }

    private static <T> CompoundNBT serializeTicket(final SubLevelLoadingTicket<T> ticket) {
        final SubLevelLoadingTicketType<T> type = ticket.getType();
        final com.mojang.serialization.Codec<T> codec = type.codec();

        return codec.encodeStart(NbtOps.INSTANCE, ticket.getKey())
                .resultOrPartial(error -> Sable.LOGGER.warn("Failed to serialize ticket key for type {}: {}", type.name(), error))
                .map(keyTag -> {
                    final CompoundNBT tag = new CompoundNBT();
                    tag.putString("type", type.name().toString());
                    tag.put("key", keyTag);
                    return tag;
                })
                .orElse(null);
    }

    @Override
    public @NotNull CompoundNBT save(final CompoundNBT compoundTag) {
        final ServerSubLevelContainer container = (ServerSubLevelContainer) SubLevelContainer.getContainer(this.level);
        if (container == null) {
            return compoundTag;
        }

        final ListNBT ticketInfos = new ListNBT();

        final Map<UUID, SubLevelTicketInfo> allTickets = container.getAllTickets();

        for (final Map.Entry<UUID, SubLevelTicketInfo> entry : allTickets.entrySet()) {
            final UUID uuid = entry.getKey();
            final SubLevelTicketInfo info = entry.getValue();

            final GlobalSavedSubLevelPointer pointer;

            final SubLevel subLevel = container.getSubLevel(uuid);

            if (subLevel instanceof ServerSubLevel) {
                final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;
                pointer = serverSubLevel.getLastSerializationPointer();
            } else {
                pointer = info.getPointer();
            }

            final CompoundNBT infoTag = new CompoundNBT();
            infoTag.putUUID("uuid", uuid);
            final ListNBT entriesTag = new ListNBT();

            for (final SubLevelLoadingTicket<?> ticket : info.tickets()) {
                final CompoundNBT entryTag = serializeTicket(ticket);

                if (entryTag != null) {
                    entriesTag.add(entryTag);
                }
            }

            if (!entriesTag.isEmpty()) {
                if (pointer != null) {
                    try {
                        infoTag.put("pointer", GlobalSavedSubLevelPointer.CODEC.encodeStart(NbtOps.INSTANCE, pointer).getOrThrow());
                    } catch (final Exception e) {
                        Sable.LOGGER.error("Failed to serialize pointer for sub-level ticket {}", uuid, e);
                    }
                } else {
                    Sable.LOGGER.error("Pointer is null for Sub-level loading ticket. This shouldn't happen- we won't be able to load the sub-level in on the next world load.");
                }

                infoTag.put("entries", entriesTag);
                ticketInfos.add(infoTag);
            }
        }

        compoundTag.put("tickets", ticketInfos);
        return compoundTag;
    }
}
