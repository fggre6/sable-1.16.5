package dev.ryanhcode.sable.mixinterface.clip_overwrite;

import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.vector.Vector3d;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

public interface ClipContextExtension {
    @Nullable SubLevel sable$getIgnoredSubLevel();

    @Nullable Predicate<SubLevel> sable$getSubLevelIgnoring();

    void sable$setIgnoredSubLevel(@Nullable SubLevel sable$ignoredSubLevel);

    void sable$setSubLevelIgnoring(@Nullable Predicate<SubLevel> sable$subLevelIgnoring);

    void sable$setIgnoreMainLevel(boolean ignoreWorld);

    boolean sable$isIgnoreMainLevel();

    void sable$setDoNotProject(boolean doNotProject);

    boolean sable$doNotProject();

    /**
     * Creates a copy of this ray trace context with new endpoints, preserving block/fluid modes
     * and the selection context (collision context). Needed because 1.16.5's RayTraceContext
     * stores its fields as private final and only exposes an Entity-based constructor.
     */
    RayTraceContext sable$withEndpoints(Vector3d from, Vector3d to);
}
