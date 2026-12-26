package dev.ryanhcode.sable.mixin.climbing_sub_levels;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.platform.SablePlatform;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 1.16.5 移植说明:
// 原版使用 @Redirect + @Share 配合第二个 @WrapOperation(getInBlockState) 来传递 BlockState。
// 但 1.16.5 中:
// 1. @Redirect 不支持 MixinExtras 的 @Share
// 2. LivingEntity 没有 getInBlockState() 方法（1.17+ 才加入）
//
// 由于 onClimbable() 在 1.16.5 中通过 level.getBlockState(blockPosition()) 获取状态，
// 只需用 @WrapOperation 包装 blockPosition() 调用即可，getBlockState 会自动使用重定向后的位置。
// @WrapOperation 支持 @Share，但此处不需要共享状态，直接返回重定向后的位置即可。
/**
 * Allows living entities to climb ladders on sub-levels
 * <p>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity {

    public LivingEntityMixin(final EntityType<?> entityType, final World level) {
        super(entityType, level);
    }

    @WrapOperation(method = "onClimbable", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;blockPosition()Lnet/minecraft/util/math/BlockPos;"))
    private BlockPos sable$redirectPos(final LivingEntity instance, final Operation<BlockPos> original) {
        final World level = this.level;
        final LivingEntity self = (LivingEntity) (Object) this;

        final BlockPos defaultPos = ((EntityMovementExtension) this).sable$getInBlockStatePos();
        final BlockState defaultState = level.getBlockState(this.blockPosition());

        if (defaultState.is(BlockTags.CLIMBABLE) && SablePlatform.INSTANCE.isBlockstateLadder(defaultState, level, defaultPos, self)) {
            return defaultPos;
        }

        final Vector3d position = new Vector3d();
        final BlockPos.Mutable pos = new BlockPos.Mutable();
        for (final SubLevel subLevel : Sable.HELPER.getAllIntersecting(level, new BoundingBox3d(this.getBoundingBox()))) {
            subLevel.logicalPose().transformPositionInverse(JOMLConversion.toJOML(this.position(), position));
            pos.set(position.x, position.y, position.z);
            final BlockState state = level.getBlockState(pos);

            if (state.is(BlockTags.CLIMBABLE) && SablePlatform.INSTANCE.isBlockstateLadder(state, level, pos, self)) {
                return pos.immutable();
            }
        }

        return defaultPos;
    }
}
