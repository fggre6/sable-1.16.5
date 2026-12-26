package dev.ryanhcode.sable.mixinhelpers.camera.new_camera_types;

import net.minecraft.client.settings.PointOfView;

/**
 * 1.16.5 equivalent of the 1.21 {@code SableCameraTypes}: the two constants are
 * appended to {@link PointOfView} by {@code CameraTypeMixin} at mixin application time.
 * Resolved defensively by name so that loading this class before the enum mixin
 * (or with the enum mixin disabled) simply yields {@code null} instead of crashing.
 */
public final class SableCameraTypes {

    public static final PointOfView SUB_LEVEL_VIEW = find("SUB_LEVEL_VIEW");
    public static final PointOfView SUB_LEVEL_VIEW_UNLOCKED = find("SUB_LEVEL_VIEW_UNLOCKED");

    private static PointOfView find(final String name) {
        for (final PointOfView type : PointOfView.values()) {
            if (type.name().equals(name)) {
                return type;
            }
        }
        return null;
    }

    private SableCameraTypes() {
    }
}
