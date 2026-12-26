package dev.ryanhcode.sable.mixin.respawn_point.sleeping;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerMixin extends Entity {

    public ServerPlayerMixin(final EntityType<?> entityType, final World level) {
        super(entityType, level);
    }

    /**
     * @author RyanH
     * @reason Sleeping on sub-levels
     */
    @Overwrite(aliases = {"func_241158_g_"})
    private boolean isReachableBedBlock(final BlockPos blockPos) {
        final Vector3d bedPos = Vector3d.atBottomCenterOf(blockPos);
        org.joml.Vector3d pos = JOMLConversion.toJOML(this.position());

        final SubLevelAccess subLevel = Sable.HELPER.getContaining(this.level, blockPos);

        if (subLevel != null) {
            pos = subLevel.logicalPose().transformPositionInverse(pos);
        }

        return Math.abs(pos.x - bedPos.x()) <= 3.0 && Math.abs(pos.y - bedPos.y()) <= 2.0 && Math.abs(pos.z - bedPos.z()) <= 3.0;
    }

}