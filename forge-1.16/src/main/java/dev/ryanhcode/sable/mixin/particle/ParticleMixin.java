package dev.ryanhcode.sable.mixin.particle;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.*;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.mixinterface.particle.ParticleExtension;
import dev.ryanhcode.sable.mixinterface.particle.ParticleSubLevelKickable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import net.minecraft.block.BlockState;
import net.minecraft.client.particle.DiggingParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.LightType;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(Particle.class)
public abstract class ParticleMixin implements ParticleExtension {

    @Unique
    private static final double LIGHT_QUERY_AREA = 8.0F;
    @Unique
    private final static BoundingBox3d TEMP_BOX = new BoundingBox3d();
    @Unique
    private final org.joml.Vector3d sable$inheritedVelocity = new org.joml.Vector3d();
    @Shadow(aliases = {"field_187126_f"})
    public double x;
    @Shadow(aliases = {"field_187127_g"})
    public double y;
    @Shadow(aliases = {"field_187128_h"})
    public double z;
    @Shadow(aliases = {"field_187129_i"})
    protected double xd;
    @Shadow(aliases = {"field_187131_k"})
    protected double zd;
    @Shadow(aliases = {"field_187130_j"})
    protected double yd;
    @Shadow(aliases = {"field_187123_c"})
    protected double xo;
    @Shadow(aliases = {"field_187125_e"})
    protected double zo;
    @Shadow(aliases = {"field_187124_d"})
    protected double yo;
    @Shadow(aliases = {"field_187122_b"})
    @Final
    protected ClientWorld level;
    @Shadow(aliases = {"field_187132_l"})
    protected boolean onGround;
    @Unique
    private boolean sable$checkedInitialKick = false;
    @Unique
    @Nullable
    private ClientSubLevel sable$trackingSubLevel = null;
    @Unique
    @Nullable
    private org.joml.Vector3d sable$localTrackingAnchor = null;
    @Unique
    private List<ClientSubLevel> sable$nearbySubLevels;
    @Shadow(aliases = {"func_187109_b"})
    public abstract void setPos(double d, double e, double g);

    @Shadow(aliases = {"func_187116_l"})
    public abstract AxisAlignedBB getBoundingBox();

    //#region stupid vanilla velocity
    // 1.16.5 Particle.<init> adds a hardcoded +0.1F (widened to double) upward velocity.
    @ModifyConstant(method = "Lnet/minecraft/client/particle/Particle;<init>(Lnet/minecraft/client/world/ClientWorld;DDDDDD)V", constant = @Constant(doubleValue = 0.1F))
    private double sable$removeUpwardsVelocity(final double originalBlockDamageDistanceConstant) {
        return 0.0;
    }
    //#endregion

    @Inject(method = "Lnet/minecraft/client/particle/Particle;<init>(Lnet/minecraft/client/world/ClientWorld;DDDDDD)V", at = @At("TAIL"))
    private void sable$addUpwardsVelocity(final ClientWorld clientLevel, final double d, final double e, final double f, final double g, final double h, final double i, final CallbackInfo ci) {
        final org.joml.Vector3d particlePosition = new org.joml.Vector3d(this.x, this.y, this.z);
        final ClientSubLevel subLevel = (ClientSubLevel) Sable.HELPER.getContainingClient(particlePosition);

        if (subLevel != null) {
            final org.joml.Vector3d stupidVanillaVelocity = subLevel.logicalPose().transformNormalInverse(new org.joml.Vector3d(0.0, 0.1, 0.0));

            this.xd += stupidVanillaVelocity.x;
            this.yd += stupidVanillaVelocity.y;
            this.zd += stupidVanillaVelocity.z;

            this.sable$setTrackingSubLevel(subLevel, JOMLConversion.toMojang(particlePosition));
        }
    }

    @Override
    public void sable$initialKickOut() {
        final org.joml.Vector3d particlePosition = new org.joml.Vector3d(this.x, this.y, this.z);

        if (!this.sable$checkedInitialKick) {
            final ClientSubLevel subLevel = (ClientSubLevel) Sable.HELPER.getContainingClient(particlePosition);

            if (subLevel != null) {
                // Kick the particle out!
                final Pose3d pose = subLevel.logicalPose();
                final org.joml.Vector3d particlePositionOld = new org.joml.Vector3d(this.xo, this.yo, this.zo);

                final org.joml.Vector3d globalPosition = pose.transformPosition(particlePosition);
                final org.joml.Vector3d globalPositionOld = pose.transformPosition(particlePositionOld);
                final org.joml.Vector3d globalVelocity = pose.transformNormal(new org.joml.Vector3d(this.xd, this.yd, this.zd));

                this.x = globalPosition.x;
                this.y = globalPosition.y;
                this.z = globalPosition.z;

                this.xo = globalPositionOld.x;
                this.yo = globalPositionOld.y;
                this.zo = globalPositionOld.z;

                this.xd = globalVelocity.x;
                this.yd = globalVelocity.y;
                this.zd = globalVelocity.z;

                this.setPos(this.x, this.y, this.z);

                this.sable$setTrackingSubLevel(subLevel, JOMLConversion.toMojang(particlePosition));
            }

            this.sable$checkedInitialKick = true;
        }
    }

    @Override
    public Particle sable$onCrack(final float power) {
        final org.joml.Vector3d particlePosition = new org.joml.Vector3d(this.x, this.y, this.z);
        final SubLevelAccess access = Sable.HELPER.getContaining(this.level, particlePosition);
        final DiggingParticle diggingParticle = (DiggingParticle) (Object) this;
        if (!(access instanceof ClientSubLevel)) {
            return diggingParticle.setPower(power);
        }

        final ClientSubLevel subLevel = (ClientSubLevel) access;
        final Pose3dc pose = subLevel.logicalPose();
        final org.joml.Vector3d globalVelocity = pose.transformNormal(new org.joml.Vector3d(this.xd, this.yd, this.zd));

        this.xd = globalVelocity.x;
        this.yd = globalVelocity.y;
        this.zd = globalVelocity.z;

        final Particle result = diggingParticle.setPower(power);

        final org.joml.Vector3d localVelocity = pose.transformNormalInverse(new org.joml.Vector3d(this.xd, this.yd, this.zd));

        this.xd = localVelocity.x;
        this.yd = localVelocity.y;
        this.zd = localVelocity.z;
        this.sable$setTrackingSubLevel(subLevel, JOMLConversion.toMojang(particlePosition));

        return result;
    }

    private void sable$kickFromTracking() {
        final org.joml.Vector3d currentLocalPos = this.sable$trackingSubLevel.logicalPose().transformPositionInverse(new org.joml.Vector3d(this.x, this.y, this.z));
        Sable.HELPER.getVelocity(this.level, currentLocalPos, this.sable$inheritedVelocity);

        // from m/s to m/t
        this.sable$inheritedVelocity.mul(1.0 / 20.0);
        this.sable$localTrackingAnchor = null;
        this.sable$trackingSubLevel = null;
    }

    @Override
    public void sable$moveWithInheritedVelocity() {

    }

    @Override
    public void sable$setTrackingSubLevel(final ClientSubLevel subLevel, final Vector3d particlePosition) {
        this.sable$trackingSubLevel = subLevel;
        this.sable$localTrackingAnchor = new org.joml.Vector3d();
        this.sable$localTrackingAnchor.set(particlePosition.x, particlePosition.y, particlePosition.z);
        this.sable$inheritedVelocity.zero();
    }

    @Override
    public SubLevel sable$getTrackingSubLevel() {
        return this.sable$trackingSubLevel;
    }

    @WrapMethod(method = "move")
    private void sable$moveWithSubLevels(final double motionX, final double motionY, final double motionZ, final Operation<Void> original) {
        final AxisAlignedBB bounds = this.getBoundingBox();
        final BoundingBox3d globalBounds = new BoundingBox3d(bounds).expand(0.5);
        final ObjectSet<SubLevel> intersecting = new ObjectOpenHashSet<>();

        final boolean ignoreIntersecting = this instanceof ParticleSubLevelKickable && !((ParticleSubLevelKickable) this).sable$shouldCareAboutIntersectingSubLevels();

        if (!ignoreIntersecting) {
            final Iterable<SubLevel> subLevels = Sable.HELPER.getAllIntersecting(this.level, globalBounds);
            for (final SubLevel subLevel : subLevels) {
                intersecting.add(subLevel);
            }
        }

        if (this.sable$trackingSubLevel != null) {
            intersecting.add(this.sable$trackingSubLevel);
        }

        if (this.sable$trackingSubLevel != null && this.sable$trackingSubLevel.isRemoved()) {
            this.sable$trackingSubLevel = null;
            this.sable$localTrackingAnchor = null;
        }

        final org.joml.Vector3d movementFromPushing = new org.joml.Vector3d();
        final org.joml.Vector3d localPosition = new org.joml.Vector3d();
        final org.joml.Vector3d globalBoundsCenter = new org.joml.Vector3d();
        final org.joml.Vector3d localRayStart = new org.joml.Vector3d();
        final org.joml.Vector3d localRayEnd = new org.joml.Vector3d();

        final org.joml.Vector3d movement = new org.joml.Vector3d(motionX, motionY, motionZ);
        movement.add(this.sable$inheritedVelocity);

        boolean isGrounded = false;
        for (final SubLevel subLevel : intersecting) {
            final Pose3dc pose = subLevel.logicalPose();
            final Pose3dc last = subLevel.lastPose();

            movementFromPushing.zero();

            if (this.sable$trackingSubLevel == subLevel) {
                // Move with our current tracking sub-level
                JOMLConversion.getAABBCenter(bounds, globalBoundsCenter);
                last.transformPositionInverse(globalBoundsCenter, localPosition);
                final org.joml.Vector3d newGlobalPosition = pose.transformPosition(localPosition);
                movementFromPushing.add(newGlobalPosition).sub(globalBoundsCenter);
            } else {
                // Handle sub-levels moving into the particle and pushing it
                JOMLConversion.getAABBCenter(bounds, globalBoundsCenter);
                last.transformPositionInverse(globalBoundsCenter, localRayStart);
                pose.transformPositionInverse(globalBoundsCenter, localRayEnd);

                final RayTraceContext clipContext = new RayTraceContext(JOMLConversion.toMojang(localRayStart),
                        JOMLConversion.toMojang(localRayEnd),
                        RayTraceContext.BlockMode.COLLIDER,
                        RayTraceContext.FluidMode.NONE,
                        null);
                ((ClipContextExtension) clipContext).sable$setDoNotProject(true);
                final BlockRayTraceResult result = this.level.clip(clipContext);

                if (result.getType() == RayTraceResult.Type.BLOCK) {
                    pose.transformPosition(JOMLConversion.toJOML(result.getLocation(), movementFromPushing)).sub(globalBoundsCenter);

                    if (this.sable$trackingSubLevel == null) {
                        this.sable$setTrackingSubLevel((ClientSubLevel) subLevel, result.getLocation());
                    }
                }
            }

            final boolean shouldCollide = !(this.sable$trackingSubLevel == subLevel &&
                    this instanceof ParticleSubLevelKickable &&
                    !((ParticleSubLevelKickable) this).sable$shouldCollideWithTrackingSubLevel());

            if (shouldCollide) {
                final org.joml.Vector3d pushedPosition = JOMLConversion.getAABBCenter(bounds, globalBoundsCenter).add(movementFromPushing);
                pose.transformPositionInverse(pushedPosition, localRayStart);
                pose.transformPositionInverse(pushedPosition.add(movement, localRayEnd), localRayEnd);

                final RayTraceContext clipContext = new RayTraceContext(JOMLConversion.toMojang(localRayStart),
                        JOMLConversion.toMojang(localRayEnd),
                        RayTraceContext.BlockMode.COLLIDER,
                        RayTraceContext.FluidMode.NONE,
                        null);
                ((ClipContextExtension) clipContext).sable$setDoNotProject(true);
                final BlockRayTraceResult result = this.level.clip(clipContext);

                if (result != null && result.getType() == RayTraceResult.Type.BLOCK) {
                    final org.joml.Vector3d diff = pose.transformPosition(JOMLConversion.toJOML(result.getLocation(), new org.joml.Vector3d()))
                            .sub(pushedPosition.x(), pushedPosition.y(), pushedPosition.z());
                    movement.set(diff.x, diff.y, diff.z);
                }
            }

            movement.add(movementFromPushing);

            //#region run cube collision to push us away from the block
            if (shouldCollide) {
                final org.joml.Vector3d collisionBoxCenter = pose.transformPositionInverse(
                        JOMLConversion.toJOML(bounds.getCenter()).add(movement.x, movement.y, movement.z));
                final double radius = Math.max(bounds.getXsize(), Math.max(bounds.getYsize(), bounds.getZsize())) / 2.0;
                final BoundingBox3d collisionBounds = new BoundingBox3d();
                collisionBounds.set(collisionBoxCenter.x - radius, collisionBoxCenter.y - radius, collisionBoxCenter.z - radius,
                        collisionBoxCenter.x + radius, collisionBoxCenter.y + radius, collisionBoxCenter.z + radius
                );
                final org.joml.Vector3d mtv = this.resolveAABBCollision(collisionBounds);
                if (mtv.lengthSquared() > 0.0) {
                    subLevel.logicalPose().transformNormal(mtv);

                    final org.joml.Vector3d nmtv = mtv.normalize(new org.joml.Vector3d());

                    Vector3dc upDirection = ParticleSubLevelKickable.UP;
                    if (this instanceof ParticleSubLevelKickable) {
                        final ParticleSubLevelKickable kickable = (ParticleSubLevelKickable) this;
                        upDirection = kickable.sable$getUpDirection();
                    }

                    final double verticalDot = nmtv.dot(upDirection);
                    if (verticalDot > 0.6) {
                        isGrounded = true;
                    }

                    final double dot = nmtv.dot(this.xd, this.yd, this.zd);
                    this.xd -= dot * nmtv.x;
                    this.yd -= dot * nmtv.y;
                    this.zd -= dot * nmtv.z;

                    if (verticalDot > 0.6 || verticalDot < 0.6) {
                        this.xd = upDirection.x() * this.xd;
                        this.yd = upDirection.y() * this.yd;
                        this.zd = upDirection.z() * this.zd;
                    }

                    movement.add(mtv);

                    if (this.sable$trackingSubLevel == null) {
                        this.sable$setTrackingSubLevel((ClientSubLevel) subLevel, JOMLConversion.toMojang(collisionBoxCenter));
                    }
                }
            }
            //#endregion
        }

        if (!Double.isFinite(movement.x) || !Double.isFinite(movement.y) || !Double.isFinite(movement.z) || movement.lengthSquared() > 64.0) {
            // Guard against runaway movement reaching Entity.collideBoundingBox (e.g. from a coordinate-space mismatch)
            movement.set(motionX, motionY, motionZ);
        }

        original.call(movement.x, movement.y, movement.z);
        this.onGround |= isGrounded;

        if (this.sable$trackingSubLevel != null && this.sable$localTrackingAnchor != null &&
                !(this instanceof ParticleSubLevelKickable && !((ParticleSubLevelKickable) this).sable$shouldKickFromTracking())) {
            if (this.sable$trackingSubLevel.logicalPose().transformPosition(this.sable$localTrackingAnchor, new org.joml.Vector3d()).distanceSquared(this.x, this.y, this.z) > 0.5 * 0.5) {
                this.sable$kickFromTracking();
            }
        }
    }

    /**
     * Resolves collisions between an AxisAlignedBB and nearby blocks, pushing the AxisAlignedBB out by the maximum MTV.
     */
    private org.joml.Vector3d resolveAABBCollision(final BoundingBox3d box) {
        final org.joml.Vector3d totalMTV = new org.joml.Vector3d();
        final org.joml.Vector3d mtv = new org.joml.Vector3d();
        final double[] maxMTVLengthSq = {0.0};

        final int minX = (int) Math.floor(box.minX());
        final int minY = (int) Math.floor(box.minY());
        final int minZ = (int) Math.floor(box.minZ());
        final int maxX = (int) Math.floor(box.maxX());
        final int maxY = (int) Math.floor(box.maxY());
        final int maxZ = (int) Math.floor(box.maxZ());

        final BlockPos.Mutable mpos = new BlockPos.Mutable();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    final BlockPos blockPos = mpos.set(x, y, z);
                    final BlockState state = this.level.getBlockState(blockPos);

                    if (!state.isAir()) {
                        final VoxelShape shape = state.getCollisionShape(this.level, blockPos);
                        if (!shape.isEmpty()) {
                            final int finalX = x;
                            final int finalY = y;
                            final int finalZ = z;

                            if (state.isCollisionShapeFullBlock(this.level, blockPos)) {
                                TEMP_BOX.set(
                                        0.0 + finalX, 0.0 + finalY, 0.0 + finalZ,
                                        1.0 + finalX, 1.0 + finalY, 1.0 + finalZ
                                );

                                mtv.zero();
                                this.resolveAABBAABBCollision(box, TEMP_BOX, mtv);

                                final double lenSq = mtv.lengthSquared();
                                if (lenSq > maxMTVLengthSq[0]) {
                                    maxMTVLengthSq[0] = lenSq;
                                    totalMTV.set(mtv);
                                }
                            } else {
                                shape.forAllBoxes((minXb, minYb, minZb, maxXb, maxYb, maxZb) -> {
                                    TEMP_BOX.set(
                                            minXb + finalX, minYb + finalY, minZb + finalZ,
                                            maxXb + finalX, maxYb + finalY, maxZb + finalZ
                                    );

                                    mtv.zero();
                                    this.resolveAABBAABBCollision(box, TEMP_BOX, mtv);

                                    final double lenSq = mtv.lengthSquared();
                                    if (lenSq > maxMTVLengthSq[0]) {
                                        maxMTVLengthSq[0] = lenSq;
                                        totalMTV.set(mtv);
                                    }
                                });
                            }
                        }
                    }
                }
            }
        }

        return totalMTV;
    }

    /**
     * Resolves collision between two AABBs, outputs MTV into mtv.
     * Only resolves if they intersect.
     */
    private void resolveAABBAABBCollision(final BoundingBox3d a, final BoundingBox3dc b, final org.joml.Vector3d mtv) {
        final double dx1 = b.maxX() - a.minX();
        final double dx2 = a.maxX() - b.minX();
        if (dx1 <= 0 || dx2 <= 0) {
            return;
        }

        final double dy1 = b.maxY() - a.minY();
        final double dy2 = a.maxY() - b.minY();
        if (dy1 <= 0 || dy2 <= 0) {
            return;
        }

        final double dz1 = b.maxZ() - a.minZ();
        final double dz2 = a.maxZ() - b.minZ();
        if (dz1 <= 0 || dz2 <= 0) {
            return;
        }

        double minOverlap = dx1;
        mtv.set(dx1, 0, 0);

        if (dx2 < minOverlap) {
            minOverlap = dx2;
            mtv.set(-dx2, 0, 0);
        }

        if (dy1 < minOverlap) {
            minOverlap = dy1;
            mtv.set(0, dy1, 0);
        }
        if (dy2 < minOverlap) {
            minOverlap = dy2;
            mtv.set(0, -dy2, 0);
        }

        if (dz1 < minOverlap) {
            minOverlap = dz1;
            mtv.set(0, 0, dz1);
        }
        if (dz2 < minOverlap) {
            minOverlap = dz2;
            mtv.set(0, 0, -dz2);
        }
    }

    @Inject(method = "getLightColor", at = @At("HEAD"), cancellable = true)
    private void sable$checkSubLevelLightColor(final float f, final CallbackInfoReturnable<Integer> cir) {
        final BlockPos pos = new BlockPos(this.x, this.y, this.z);
        final boolean hasChunk = this.level.hasChunkAt(pos);

        if (!hasChunk) {
            return;
        }

        final BlockState state = this.level.getBlockState(pos);
        if (state.emissiveRendering(this.level, pos)) {
            cir.setReturnValue(LightTexture.pack(15, 15));
            return;
        }

        int blockLight;
        int skyLight;

        // If tracking a sub-level, then don't bother checking against others
        if (this.sable$trackingSubLevel != null) {
            blockLight = this.level.getBrightness(LightType.BLOCK, pos);
            skyLight = this.level.getBrightness(LightType.SKY, pos);

            final org.joml.Vector3d particlePos = new org.joml.Vector3d();
            final BlockPos.Mutable localBlockPos = new BlockPos.Mutable();
            final BlockPos.Mutable heightmapPos = new BlockPos.Mutable();

            final Pose3d pose = this.sable$trackingSubLevel.logicalPose();
            pose.transformPositionInverse(particlePos.set(this.x, this.y, this.z));
            localBlockPos.set(particlePos.x, particlePos.y, particlePos.z);
            blockLight = Math.max(blockLight, this.sable$trackingSubLevel.getLevel().getBrightness(LightType.BLOCK, localBlockPos));

            heightmapPos.set(localBlockPos.getX(), localBlockPos.getY() + 1, localBlockPos.getZ());
            final LevelPlot plot = this.sable$trackingSubLevel.getPlot();
            boolean isAboveGround = false;

            while (heightmapPos.getY() >= plot.getBoundingBox().minY()) {
                if (!this.level.getBlockState(heightmapPos).isAir()) {
                    isAboveGround = true;
                    break;
                }

                heightmapPos.move(0, -1, 0);
            }

            if (isAboveGround) {
                skyLight = Math.min(skyLight, this.sable$trackingSubLevel.scaleSkyLight(this.level.getBrightness(LightType.SKY, localBlockPos)));
            }
        } else {
            if (this.sable$nearbySubLevels == null) {
                this.sable$nearbySubLevels = new ObjectArrayList<>(6);
                final Iterable<SubLevel> all = Sable.HELPER.getAllIntersecting(this.level, new BoundingBox3d(pos).expand(LIGHT_QUERY_AREA));
                for (final SubLevel subLevel : all) {
                    if (subLevel instanceof ClientSubLevel) {
                        this.sable$nearbySubLevels.add((ClientSubLevel) subLevel);
                    }
                }
            }
            if (this.sable$nearbySubLevels.isEmpty()) {
                return;
            }

            blockLight = this.level.getBrightness(LightType.BLOCK, pos);
            skyLight = this.level.getBrightness(LightType.SKY, pos);

            final org.joml.Vector3d particlePos = new org.joml.Vector3d();
            final BlockPos.Mutable localBlockPos = new BlockPos.Mutable();
            final BlockPos.Mutable heightmapPos = new BlockPos.Mutable();
            final BoundingBox3d box = new BoundingBox3d(pos).expand(0.5);

            for (final ClientSubLevel subLevel : this.sable$nearbySubLevels) {
                if (!subLevel.boundingBox().intersects(box)) {
                    continue;
                }

                final Pose3d pose = subLevel.logicalPose();
                pose.transformPositionInverse(particlePos.set(this.x, this.y, this.z));
                localBlockPos.set(particlePos.x, particlePos.y, particlePos.z);
                blockLight = Math.max(blockLight, subLevel.getLevel().getBrightness(LightType.BLOCK, localBlockPos));

                heightmapPos.set(localBlockPos.getX(), localBlockPos.getY() + 1, localBlockPos.getZ());
                final LevelPlot plot = subLevel.getPlot();
                boolean isAboveGround = false;

                while (heightmapPos.getY() >= plot.getBoundingBox().minY()) {
                    if (!this.level.getBlockState(heightmapPos).isAir()) {
                        isAboveGround = true;
                        break;
                    }

                    heightmapPos.move(0, -1, 0);
                }

                if (isAboveGround) {
                    skyLight = Math.min(skyLight, subLevel.scaleSkyLight(this.level.getBrightness(LightType.SKY, localBlockPos)));
                }
            }
        }

        final int k = state.getLightEmission();
        if (blockLight < k) {
            blockLight = k;
        }

        cir.setReturnValue(LightTexture.pack(blockLight, skyLight));
    }
}
