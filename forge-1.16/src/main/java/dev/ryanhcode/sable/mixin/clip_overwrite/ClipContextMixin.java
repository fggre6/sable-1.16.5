package dev.ryanhcode.sable.mixin.clip_overwrite;

import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.shapes.EntitySelectionContext;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.vector.Vector3d;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.function.Predicate;

@Mixin(RayTraceContext.class)
public class ClipContextMixin implements ClipContextExtension {

    @Shadow(aliases = {"field_222256_c"}) @Final
    private RayTraceContext.BlockMode block;

    @Shadow(aliases = {"field_222257_d"}) @Final
    private RayTraceContext.FluidMode fluid;

    @Shadow(aliases = {"field_222258_e"}) @Final
    private ISelectionContext collisionContext;

    @Unique
    @Nullable
    private SubLevel sable$ignoredSubLevel = null;

    @Unique
    private boolean sable$ignoreMainLevel = false;

    @Unique
    private boolean sable$doNotProject = false;

    @Unique
    @Nullable
    private Predicate<SubLevel> sable$subLevelIgnoring = null;

    @Override
    public @Nullable SubLevel sable$getIgnoredSubLevel() {
        return this.sable$ignoredSubLevel;
    }

    @Override
    public @Nullable Predicate<SubLevel> sable$getSubLevelIgnoring() {
        return this.sable$subLevelIgnoring;
    }

    @Override
    public void sable$setIgnoredSubLevel(@Nullable final SubLevel ignoredSubLevel) {
        this.sable$ignoredSubLevel = ignoredSubLevel;
    }

    @Override
    public void sable$setSubLevelIgnoring(@Nullable final Predicate<SubLevel> subLevelIgnoring) {
        this.sable$subLevelIgnoring = subLevelIgnoring;
    }

    @Override
    public void sable$setIgnoreMainLevel(final boolean ignoreWorld) {
        this.sable$ignoreMainLevel = ignoreWorld;
    }

    @Override
    public boolean sable$isIgnoreMainLevel() {
        return this.sable$ignoreMainLevel;
    }

    @Override
    public void sable$setDoNotProject(final boolean doNotProject) {
        this.sable$doNotProject = doNotProject;
    }

    @Override
    public boolean sable$doNotProject() {
        return this.sable$doNotProject;
    }

    @Override
    public RayTraceContext sable$withEndpoints(final Vector3d from, final Vector3d to) {
        // ISelectionContext.of(entity) constructs an EntitySelectionContext in 1.16.5, so we can
        // recover the originating entity and rebuild the context with identical block/fluid modes
        // and collision context without accessing the private final fields of a new instance.
        final Entity entity = this.collisionContext instanceof EntitySelectionContext
                ? ((EntitySelectionContext) this.collisionContext).getEntity() : null;
        return new RayTraceContext(from, to, this.block, this.fluid, entity);
    }
}
