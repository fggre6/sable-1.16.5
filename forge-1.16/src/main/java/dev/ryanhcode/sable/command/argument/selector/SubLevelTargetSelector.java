package dev.ryanhcode.sable.command.argument.selector;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.command.SableCommandHelper;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.command.argument.SubLevelSelectorModifierType;
import dev.ryanhcode.sable.command.argument.SubLevelSelectorType;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.command.CommandSource;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import java.util.*;

public class SubLevelTargetSelector extends SubLevelTarget {

    private final SubLevelSelectorType type;
    private final List<Pair<SubLevelSelectorModifierType, SubLevelSelectorModifierType.Modifier>> modifiers;

    public SubLevelTargetSelector(final SubLevelSelectorType type, final List<Pair<SubLevelSelectorModifierType, SubLevelSelectorModifierType.Modifier>> modifiers) {
        this.type = type;
        this.modifiers = modifiers;
    }

    public SubLevelSelectorType getSelectorType() {
        return this.type;
    }

    @Override
    public Collection<ServerSubLevel> getSubLevels(final CommandSource source) throws CommandSyntaxException {
        final ServerWorld level = source.getLevel();
        final ServerSubLevelContainer container = SableCommandHelper.requireSubLevelContainer(source);

        final Iterable<? extends SubLevel> containerBodies = container.getAllSubLevels();
        final Collection<ServerSubLevel> bodies = new ObjectArrayList<>();

        for (final SubLevel subLevel : containerBodies) {
            bodies.add((ServerSubLevel) subLevel);
        }

        if (bodies.isEmpty()) {
            return Collections.emptySet();
        }

        final SableCompanion helper = Sable.HELPER;
        final Collection<ServerSubLevel> collectedSubLevels;
        switch (this.type) {
            case ALL:
                collectedSubLevels = new HashSet<>(bodies);
                break;
            case NEAREST: {
                double closest = Double.MAX_VALUE;
                ServerSubLevel closestSubLevel = null;

                for (final ServerSubLevel body : bodies) {
                    final org.joml.Vector3d sourcePosition = helper.projectOutOfSubLevel(source.getLevel(), source.getPosition());
                    final double distance = body.logicalPose().position().distance(sourcePosition.x, sourcePosition.y, sourcePosition.z);

                    if (distance < closest) {
                        closest = distance;
                        closestSubLevel = body;
                    }
                }

                collectedSubLevels = Collections.singleton(closestSubLevel);
                break;
            }
            case RANDOM: {
                final List<ServerSubLevel> list = new ArrayList<>(bodies);
                collectedSubLevels = Collections.singleton(list.get(level.random.nextInt(list.size())));
                break;
            }
            case INSIDE: {
                final ServerSubLevel subLevel = (ServerSubLevel) helper.getContaining(level, source.getPosition());
                if (subLevel != null) {
                    collectedSubLevels = Collections.singleton(subLevel);
                } else {
                    collectedSubLevels = Collections.emptySet();
                }
                break;
            }
            case TRACKING: {
                if (source.getEntity() == null) {
                    collectedSubLevels = Collections.emptySet();
                    break;
                }

                final ServerSubLevel subLevel = (ServerSubLevel) Sable.HELPER.getTrackingSubLevel(source.getEntity());

                if (subLevel != null) {
                    collectedSubLevels = Collections.singleton(subLevel);
                } else {
                    collectedSubLevels = Collections.emptySet();
                }
                break;
            }
            case VIEWED: {
                if (source.getEntity() != null) {
                    final RayTraceResult res = source.getEntity().pick(100.0, 1.0f, true);

                    if (res instanceof BlockRayTraceResult) {
                        final BlockRayTraceResult blockHitResult = (BlockRayTraceResult) res;
                        final ServerSubLevel containing = (ServerSubLevel) helper.getContaining(level, blockHitResult.getBlockPos());
                        if (containing != null) {
                            collectedSubLevels = Collections.singleton(containing);
                        } else {
                            collectedSubLevels = Collections.emptySet();
                        }
                    } else {
                        collectedSubLevels = Collections.emptySet();
                    }
                } else {
                    collectedSubLevels = Collections.emptySet();
                }
                break;
            }
            case LATEST: {
                final List<? extends SubLevel> subLevels = container.getAllSubLevels();
                if (subLevels.isEmpty()) {
                    collectedSubLevels = Collections.emptySet();
                } else {
                    collectedSubLevels = Collections.singleton((ServerSubLevel) subLevels.get(subLevels.size() - 1));
                }
                break;
            }
            default:
                collectedSubLevels = Collections.emptySet();
                break;
        }

        List<ServerSubLevel> modifiedSubLevels = new ObjectArrayList<>(collectedSubLevels);

        final org.joml.Vector3d position = new org.joml.Vector3d(source.getPosition().x, source.getPosition().y, source.getPosition().z);
        this.modifiers.sort(
                Comparator.comparingInt(a -> a.getFirst().getFilterPriority().ordinal())
        );
        for (final Pair<SubLevelSelectorModifierType, SubLevelSelectorModifierType.Modifier> modifier : this.modifiers) {
            modifiedSubLevels = modifier.getSecond().apply(modifiedSubLevels, position);
        }

        return modifiedSubLevels;
    }
}