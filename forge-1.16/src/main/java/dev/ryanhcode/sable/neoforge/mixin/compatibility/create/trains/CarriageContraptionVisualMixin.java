package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.trains;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.contraptions.render.ContraptionVisual;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.transform.PoseTransformStack;
import dev.engine_room.flywheel.lib.transform.Translate;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.neoforge.compatibility.flywheel.FlywheelCompatNeoForge;
import net.minecraft.util.math.vector.Vector3i;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.vector.Vector3d;import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(CarriageContraptionVisual.class)
public abstract class CarriageContraptionVisualMixin extends ContraptionVisual<CarriageContraptionEntity> {

    public CarriageContraptionVisualMixin(final VisualizationContext ctx, final CarriageContraptionEntity entity, final float partialTick) {
        super(ctx, entity, partialTick);
    }

    @Redirect(method = "animate", at = @At(value = "INVOKE", target = "Ldev/engine_room/flywheel/lib/transform/PoseTransformStack;translate(Lorg/joml/Vector3fc;)Ldev/engine_room/flywheel/lib/transform/Translate;"))
    private Translate sable$translate(final PoseTransformStack instance, final Vector3fc vector3fc, @Local final Vector3f visualPosition, @Local(argsOnly = true) final float partialTick) {
        final Vector3d pos = this.entity.position();
        final SubLevelContainer container = SubLevelContainer.getContainer(this.entity.level());

        if (container == null) {
            instance.translate(vector3fc);
            return instance;
        }

        final ChunkPos chunkPos = this.entity.chunkPosition();
        final boolean inBounds = container.inBounds(chunkPos);

        if (!inBounds) {
            instance.translate(vector3fc);
            return instance;
        }

        final int plotX = (chunkPos.x >> container.getLogPlotSize()) - container.getOrigin().x;
        final int plotZ = (chunkPos.z >> container.getLogPlotSize()) - container.getOrigin().y;

        final FlywheelCompatNeoForge.SubLevelFlwRenderState state = FlywheelCompatNeoForge.getInfo(ChunkPos.asLong(plotX, plotZ));

        if (state == null) {
            instance.translate(vector3fc);
            return instance;
        }

        final double entityX = MathHelper.lerp(partialTick, this.entity.xOld, pos.x);
        final double entityY = MathHelper.lerp(partialTick, this.entity.yOld, pos.y);
        final double entityZ = MathHelper.lerp(partialTick, this.entity.zOld, pos.z);

        final Vector3i origin = this.renderOrigin();
        final Vector3d renderPos = state.renderPose.transformPosition(new Vector3d(entityX, entityY, entityZ)).subtract(origin.getX(), origin.getY(), origin.getZ());

        instance.translate(renderPos.x, renderPos.y, renderPos.z);
        instance.rotate(new Quaternionf(state.renderPose.orientation()));
        return instance;
    }
}