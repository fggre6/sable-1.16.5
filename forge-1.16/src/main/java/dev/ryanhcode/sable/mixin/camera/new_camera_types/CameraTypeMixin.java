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
 *
 * <p>1.16.5 port: {@code PointOfView} has the same (String, int, boolean, boolean) bytecode
 * enum constructor and the same {@code VALUES} / {@code $VALUES} arrays as 1.21's
 * {@code CameraType}. Mixin 0.8.4 merges the static initializer into {@code PointOfView.<clinit>},
 * appending two new enum constants.
 */
@Mixin(PointOfView.class)
public class CameraTypeMixin {
    @Shadow(remap = false)
    @Final
    @Mutable
    private static PointOfView[] $VALUES;

    @Shadow(aliases = {"field_243189_d"})
    @Final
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
    private static PointOfView create(final String name, final int ordinal,
                                      final boolean firstPerson, final boolean mirrored) {
        throw new AssertionError("Unreachable");
    }

    /**
     * @author RyanH
     * @reason Sable camera type. TODO: Make this not as incompatible
     */
    @Overwrite(aliases = {"func_243194_c"})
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
                return SableCameraTypes.SUB_LEVEL_VIEW != null
                        ? SableCameraTypes.SUB_LEVEL_VIEW : PointOfView.THIRD_PERSON_FRONT;
            case THIRD_PERSON_FRONT:
                return PointOfView.FIRST_PERSON;
            default:
                return PointOfView.FIRST_PERSON;
        }
    }
}
