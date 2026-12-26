package dev.ryanhcode.sable.mixin.camera.new_camera_types;

import com.llamalad7.mixinextras.lib.apache.commons.ArrayUtils;
import dev.ryanhcode.sable.mixinhelpers.camera.new_camera_types.SableCameraTypes;
import net.minecraft.client.settings.PointOfView;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * thank you thunder i love enum mixins
 */
@Mixin(PointOfView.class)
public class CameraTypeMixin {
    @Shadow
    @Final
    @Mutable
    private static PointOfView[] $VALUES;

    @Final
    @Shadow
    @Mutable
    private static PointOfView[] VALUES;

    static {
        final PointOfView subLevelView = create("SUB_LEVEL_VIEW", $VALUES.length, false, false);

        $VALUES = ArrayUtils.add($VALUES, subLevelView);

        VALUES = ArrayUtils.add(VALUES, subLevelView);

        final PointOfView subLevelViewUnlocked = create("SUB_LEVEL_VIEW_UNLOCKED", $VALUES.length, false, false);

        $VALUES = ArrayUtils.add($VALUES, subLevelViewUnlocked);

        VALUES = ArrayUtils.add(VALUES, subLevelViewUnlocked);
    }

    @Invoker(value = "<init>")
    private static PointOfView create(final String name, final int ordinal, final boolean firstPerson, final boolean mirrored) {
        throw new AssertionError("Unreachable");
    }

    /**
     * @author RyanH
     * @reason Sable camera type. TODO: Make this not as incompatible
     */
    @Overwrite
    public PointOfView cycle() {
        if ((Object) this == SableCameraTypes.SUB_LEVEL_VIEW) {
            return SableCameraTypes.SUB_LEVEL_VIEW_UNLOCKED;
        }

        if ((Object) this == SableCameraTypes.SUB_LEVEL_VIEW_UNLOCKED) {
            return PointOfView.THIRD_PERSON_FRONT;
        }

        switch ((PointOfView) (Object) this) {
            case FIRST_PERSON:
                return PointOfView.THIRD_PERSON_BACK;
            case THIRD_PERSON_BACK:
                return SableCameraTypes.SUB_LEVEL_VIEW;
            case THIRD_PERSON_FRONT:
                return PointOfView.FIRST_PERSON;
            default:
                return null;
        }
    }
}