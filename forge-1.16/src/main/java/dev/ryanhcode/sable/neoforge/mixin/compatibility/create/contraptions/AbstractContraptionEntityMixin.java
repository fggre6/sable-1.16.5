package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.contraptions;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.BlockSubLevelLiftProvider;
import dev.ryanhcode.sable.api.physics.mass.MassTracker;
import dev.ryanhcode.sable.api.sublevel.KinematicContraption;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyHelper;
import dev.ryanhcode.sable.physics.floating_block.FloatingBlockCluster;
import dev.ryanhcode.sable.physics.floating_block.FloatingClusterContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import net.minecraft.world.gen.structure.templatesystem.StructureTemplate;
import net.minecraft.util.math.vector.Vector3d;import org.joml.Matrix3d;
import org.joml.Quaterniond;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

@Mixin(AbstractContraptionEntity.class)
public abstract class AbstractContraptionEntityMixin extends Entity implements KinematicContraption {

    @Unique
    private final org.joml.Vector3d sable$cachedGlobalPosition = new org.joml.Vector3d();
    @Unique
    private final Object2ObjectMap<BlockPos, BlockSubLevelLiftProvider.LiftProviderContext> sable$liftProviderContexts = new Object2ObjectOpenHashMap<>();
    @Unique
    private final FloatingClusterContainer sable$floatingClusterContainer = new FloatingClusterContainer();
    @Shadow
    protected Contraption contraption;
    @Unique
    private BoundingBox3i sable$localBounds;
    @Unique
    private MassTracker sable$massTracker;
    @Unique
    private boolean sable$initialized = false;

    public AbstractContraptionEntityMixin(final EntityType<?> arg, final World arg2) {
        super(arg, arg2);
    }

    @Shadow
    public abstract org.joml.Vector3d applyRotation(org.joml.Vector3d localPos, float partialTicks);

    @Shadow
    public abstract org.joml.Vector3d getPrevAnchorVec();

    @Shadow
    public abstract org.joml.Vector3d getAnchorVec();

    @Redirect(method = "moveCollidedEntitiesOnDisassembly", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/contraptions/AbstractContraptionEntity;toLocalVector(Lnet/minecraft/world/phys/org.joml.Vector3d;F)Lnet/minecraft/world/phys/org.joml.Vector3d;"))
    private org.joml.Vector3d sable$applyTransform(final AbstractContraptionEntity instance, final org.joml.Vector3d localVec, final float partialTicks) {
        final SubLevel subLevel = Sable.HELPER.getContaining(instance);

        return instance.toLocalVector(subLevel != null ? subLevel.logicalPose().transformPositionInverse(localVec) : localVec, partialTicks);
    }

    @WrapOperation(method = "moveCollidedEntitiesOnDisassembly", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setPos(DDD)V"),
            @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;teleportTo(DDD)V")
    })
    private void sable$applyTransform(final Entity instance, final double x, final double y, final double z, final Operation<Void> original) {
        final org.joml.Vector3d pos = Sable.HELPER.projectOutOfSubLevel(instance.level(), new org.joml.Vector3d(x, y, z));

        original.call(instance, pos.x, pos.y, pos.z);
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Ljava/util/Map;entrySet()Ljava/util/Set;"), remap = false)
    private void sable$contraptionInitialize(final CallbackInfo ci) {
        if (!this.sable$initialized && this.level() instanceof ServerWorld) {
            final ServerWorld serverLevel = (ServerWorld) this.level();
            this.sable$buildProperties();

            if (this.sable$massTracker == null || this.sable$massTracker.getCenterOfMass() == null) {
                // The contraption is effectively empty, quit early
                this.sable$initialized = true;
                return;
            }

            this.sable$addToPlot();
            this.sable$addToPipeline(serverLevel);
            this.sable$initialized = true;
        }
    }

    @Override
    public Map<BlockPos, BlockSubLevelLiftProvider.LiftProviderContext> sable$liftProviders() {
        return this.sable$liftProviderContexts;
    }

    /**
     * @author RyanH
     * @reason Players shouldn't be saved to the same chunks as contraptions in sub-levels
     */
    @Overwrite
    @Override
    public CompoundNBT saveWithoutId(final CompoundNBT nbt) {
        final org.joml.Vector3d vec = this.position();
        final List<Entity> passengers = this.getPassengers();

        for (final Entity entity : passengers) {
            // Only part added by sable \/
            if (entity instanceof Player) continue;

            // setPos has world accessing side-effects when removed == null
            entity.removalReason = RemovalReason.UNLOADED_TO_CHUNK;

            // Gather passengers into same chunk when saving
            final org.joml.Vector3d prevVec = entity.position();
            entity.setPosRaw(vec.x, prevVec.y, vec.z);

            // Super requires all passengers to not be removed in order to write them to the
            // tag
            entity.removalReason = null;
        }

        final CompoundNBT tag = super.saveWithoutId(nbt);
        return tag;
    }

    @Unique
    private void sable$buildProperties() {
        for (final Map.Entry<BlockPos, StructureTemplate.StructureBlockInfo> entry : this.contraption.getBlocks().entrySet()) {
            final BlockPos blockPos = entry.getKey();
            final StructureTemplate.StructureBlockInfo info = entry.getValue();
            final BlockState state = info.state();

            if (state.isAir()) continue;

            if (this.sable$localBounds == null) {
                this.sable$localBounds = new BoundingBox3i(blockPos.getX(), blockPos.getY(), blockPos.getZ(), blockPos.getX(), blockPos.getY(), blockPos.getZ());
            }

            this.sable$localBounds.expandTo(blockPos.getX(), blockPos.getY(), blockPos.getZ());

            if (state.getBlock() instanceof BlockSubLevelLiftProvider) {
                final BlockSubLevelLiftProvider prov = (BlockSubLevelLiftProvider) state.getBlock();
                final BlockSubLevelLiftProvider.LiftProviderContext context = new BlockSubLevelLiftProvider.LiftProviderContext(blockPos, state, org.joml.Vector3d.atLowerCornerOf(prov.sable$getNormal(state).getNormal()));
                this.sable$liftProviderContexts.put(blockPos, context);
            }
            if (PhysicsBlockPropertyHelper.getFloatingMaterial(state) != null)
                this.sable$floatingClusterContainer.addFloatingBlock(state, new org.joml.Vector3d(blockPos.getX(), blockPos.getY(), blockPos.getZ()));
        }

        if (this.sable$localBounds == null) {
            this.sable$massTracker = null;
            return;
        }

        this.sable$massTracker = MassTracker.build(this.sable$blockGetter(), this.sable$localBounds);
        final org.joml.Vector3d temp = this.sable$massTracker.getCenterOfMass().negate(new org.joml.Vector3d()).add(0.5, 0.5, 0.5);
        for (final FloatingBlockCluster cluster : this.sable$floatingClusterContainer.clusters) {
            cluster.getBlockData().translateOrigin(temp);
        }
    }

    @Unique
    private void sable$addToPlot() {
        final SubLevel subLevel = Sable.HELPER.getContaining(this);

        if (subLevel != null) {
            final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;

            serverSubLevel.getPlot().addContraption(this);
        }
    }

    @Unique
    private void sable$removeFromPlot() {
        final SubLevel subLevel = Sable.HELPER.getContaining(this);

        if (subLevel != null) {
            final ServerSubLevel serverSubLevel = (ServerSubLevel) subLevel;

            serverSubLevel.getPlot().removeContraption(this);
        }
    }

    @Override
    public void setRemoved(final RemovalReason removalReason) {
        if (this.level() instanceof ServerWorld) {
            final ServerWorld serverLevel = (ServerWorld) this.level();
            this.sable$removeFromPlot();
            this.sable$removeFromPipeline(serverLevel);
        }

        super.setRemoved(removalReason);
    }

    @Unique
    private void sable$addToPipeline(final ServerWorld serverLevel) {
        final SubLevelPhysicsSystem physics = SubLevelPhysicsSystem.require(serverLevel);
        physics.getPipeline().add(this);
    }

    @Unique
    private void sable$removeFromPipeline(final ServerWorld serverLevel) {
        final SubLevelPhysicsSystem physics = SubLevelPhysicsSystem.require(serverLevel);
        physics.getPipeline().remove(this);
    }

    @Override
    public void sable$getLocalBounds(final BoundingBox3i bounds) {
        bounds.set(this.sable$localBounds);
    }

    @Override
    public IBlockReader sable$blockGetter() {
        return this.contraption.getContraptionWorld();
    }

    @Override
    public MassTracker sable$getMassTracker() {
        return this.sable$massTracker;
    }

    @Override
    public Vector3dc sable$getPosition(final double partialTick) {
        org.joml.Vector3d localVec = JOMLConversion.toMojang(this.sable$massTracker.getCenterOfMass());

        final org.joml.Vector3d anchor = this.getPrevAnchorVec().lerp(this.getAnchorVec(), partialTick);
        final org.joml.Vector3d rotationOffset = VecHelper.getCenterOf(BlockPos.ZERO);
        localVec = localVec.subtract(rotationOffset);
        localVec = this.applyRotation(localVec, (float) partialTick);
        localVec = localVec.add(rotationOffset).add(anchor);

        return JOMLConversion.toJOML(localVec, this.sable$cachedGlobalPosition);
    }

    @Override
    public Quaterniond sable$getOrientation(final double partialTick) {
        final Matrix3d matrix = new Matrix3d();
        final org.joml.Vector3d tempColumn = new org.joml.Vector3d();

        for (int i = 0; i < 3; i++) {
            matrix.getColumn(i, tempColumn);

            final org.joml.Vector3d transformed = this.applyRotation(JOMLConversion.toMojang(tempColumn), (float) partialTick);
            matrix.setColumn(i, transformed.x, transformed.y, transformed.z);
        }

        return matrix.getNormalizedRotation(new Quaterniond());
    }

    @Override
    public boolean sable$isValid() {
        return !this.isRemoved();
    }

    @Override
    public boolean sable$shouldCollide() {
        return true;
    }

    @Override
    public FloatingClusterContainer sable$getFloatingClusterContainer() {
        return this.sable$floatingClusterContainer;
    }
}