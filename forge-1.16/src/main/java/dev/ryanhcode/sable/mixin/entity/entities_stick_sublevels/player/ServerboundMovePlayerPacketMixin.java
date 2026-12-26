package dev.ryanhcode.sable.mixin.entity.entities_stick_sublevels.player;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels.player.ServerboundMovePlayerPacketExtension;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.network.play.client.CPlayerPacket;
import net.minecraft.entity.player.ServerPlayerEntity;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(CPlayerPacket.class)
public class ServerboundMovePlayerPacketMixin implements ServerboundMovePlayerPacketExtension {

    @Mutable
    @Shadow(aliases = {"field_149479_a"})
    @Final
    protected double x;

    @Mutable
    @Shadow(aliases = {"field_149477_b"})
    @Final
    protected double y;

    @Mutable
    @Shadow(aliases = {"field_149478_c"})
    @Final
    protected double z;

    @Shadow(aliases = {"field_149480_h"})
    @Final
    protected boolean hasPos;

    @Override
    public void sable$handle(final ServerPlayerEntity player) {
    if (!this.hasPos) return;

    final SubLevel subLevel = (SubLevel) Sable.HELPER.getContaining(player.level, this.x, this.z);

    if (subLevel == null) {
        final SubLevelContainer container = SubLevelContainer.getContainer(player.level);

        if (container != null && container.inBounds(new org.joml.Vector3d(this.x, this.y, this.z))) {
                this.x = player.getX();
                this.y = player.getY();
                this.z = player.getZ();
                ((EntityMovementExtension) player).sable$setTrackingSubLevel(null);
                return;
            }
        }

        ((EntityMovementExtension) player).sable$setTrackingSubLevel(subLevel);
        if (subLevel != null) {
            final Vector3d newPos = subLevel.logicalPose().transformPosition(new Vector3d(this.x, this.y, this.z));

            this.x = newPos.x;
            this.y = newPos.y;
            this.z = newPos.z;
        }
    }
}