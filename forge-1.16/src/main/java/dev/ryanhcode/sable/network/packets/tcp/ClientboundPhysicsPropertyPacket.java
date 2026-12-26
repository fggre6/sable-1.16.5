package dev.ryanhcode.sable.network.packets.tcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.network.CustomPacketPayload;
import dev.ryanhcode.sable.network.StreamCodec;
import dev.ryanhcode.sable.network.tcp.SableTCPPacket;
import dev.ryanhcode.sable.physics.config.block_properties.BlockStateConditionSet;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertiesDefinition;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertiesDefinitionLoader;
import foundry.veil.api.network.handler.PacketContext;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;

import java.util.Map;

public class ClientboundPhysicsPropertyPacket implements SableTCPPacket  {
    private final PhysicsBlockPropertiesDefinition definition;

    public ClientboundPhysicsPropertyPacket(PhysicsBlockPropertiesDefinition definition) {
        this.definition = definition;
    }

    public PhysicsBlockPropertiesDefinition definition() { return this.definition; }

    public static final CustomPacketPayload.Type<ClientboundPhysicsPropertyPacket> TYPE = new CustomPacketPayload.Type<>(Sable.sablePath("physics_property"));

    /**
     * 1.16.5: PhysicsBlockPropertiesDefinition has no STREAM_CODEC and net.minecraft.network.StreamCodec
     * does not exist. Serializes the definition as a JSON string over PacketBuffer and rebuilds it via
     * {@link PhysicsBlockPropertiesDefinition#fromJson(JsonElement)} using the local StreamCodec shim.
     */
    public static final StreamCodec<PacketBuffer, ClientboundPhysicsPropertyPacket> CODEC = StreamCodec.of(
            (buf, value) -> value.write(buf),
            ClientboundPhysicsPropertyPacket::read
    );

    private void write(final PacketBuffer buf) {
        final PhysicsBlockPropertiesDefinition def = this.definition;
        final JsonObject json = new JsonObject();
        json.addProperty("selector", (def.tag() ? "#" : "") + def.selector());
        json.addProperty("priority", def.priority());
        json.add("properties", toJsonObject(def.properties()));
        final JsonObject overrides = new JsonObject();
        def.overrides().ifPresent(map -> {
            for (final Map.Entry<BlockStateConditionSet, Map<ResourceLocation, Object>> entry : map.entrySet()) {
                overrides.add(entry.getKey().toString(), toJsonObject(entry.getValue()));
            }
        });
        json.add("overrides", overrides);
        buf.writeUtf(json.toString());
    }

    private static ClientboundPhysicsPropertyPacket read(final PacketBuffer buf) {
        return new ClientboundPhysicsPropertyPacket(
                PhysicsBlockPropertiesDefinition.fromJson(new JsonParser().parse(buf.readUtf())));
    }

    private static JsonObject toJsonObject(final Map<ResourceLocation, Object> properties) {
        final JsonObject object = new JsonObject();
        for (final Map.Entry<ResourceLocation, Object> entry : properties.entrySet()) {
            object.add(entry.getKey().toString(), toJson(entry.getValue()));
        }
        return object;
    }

    private static JsonElement toJson(final Object value) {
        if (value instanceof Number) {
            return new JsonPrimitive((Number) value);
        }
        if (value instanceof Boolean) {
            return new JsonPrimitive((Boolean) value);
        }
        if (value instanceof String) {
            return new JsonPrimitive((String) value);
        }
        if (value instanceof ResourceLocation) {
            return new JsonPrimitive(value.toString());
        }
        if (value instanceof org.joml.Vector3dc) {
            final org.joml.Vector3dc vec = (org.joml.Vector3dc) value;
            return vectorToJson(vec.x(), vec.y(), vec.z());
        }
        if (value instanceof net.minecraft.util.math.vector.Vector3d) {
            final net.minecraft.util.math.vector.Vector3d vec = (net.minecraft.util.math.vector.Vector3d) value;
            return vectorToJson(vec.x, vec.y, vec.z);
        }
        if (value instanceof JsonElement) {
            return (JsonElement) value;
        }
        return JsonNull.INSTANCE;
    }

    private static JsonArray vectorToJson(final double x, final double y, final double z) {
        final JsonArray array = new JsonArray();
        array.add(x);
        array.add(y);
        array.add(z);
        return array;
    }

    @Override
    public void encode(final PacketBuffer buf) {
        this.write(buf);
    }

    @Override
    public void handle(final PacketContext context) {
        Minecraft.getInstance().execute(() -> {
            PhysicsBlockPropertiesDefinitionLoader.applyToBlocks(this.definition);
        });
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
