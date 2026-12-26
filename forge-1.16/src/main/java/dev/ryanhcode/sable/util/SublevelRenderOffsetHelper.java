package dev.ryanhcode.sable.util;

import com.mojang.blaze3d.matrix.MatrixStack;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.vector.Quaternion;
import net.minecraft.util.math.vector.Vector3d;
import org.joml.Quaterniondc;
import org.joml.Vector3dc;

public class SublevelRenderOffsetHelper {
    /**
     * @param subLevel Sub-level to move MatrixStack from
     * @param ps       Matrix stack to be manipulated
     * @usage Called before the MatrixStack is translated to its plot position, or before anything is rendered with the plot position
     */
    public static void posePlotToProjected(final SubLevel subLevel, final MatrixStack ps) {
        if (subLevel instanceof ClientSubLevel && Minecraft.getInstance().level != null) {
            final Vector3d camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            final Pose3dc pose = ((ClientSubLevel) subLevel).renderPose();

            final Vector3dc pos = pose.position();
            final Vector3dc scale = pose.scale();
            final Quaterniondc orientation = pose.orientation();

            ps.translate(pos.x() - camera.x, pos.y() - camera.y, pos.z() - camera.z);
            ps.mulPose(new Quaternion((float) orientation.x(), (float) orientation.y(), (float) orientation.z(), (float) orientation.w()));
            ps.translate(camera.x, camera.y, camera.z);
            ps.scale((float) scale.x(), (float) scale.y(), (float) scale.z());
        }
    }

    public static Vector3d translation(final Vector3d center) {
        if (Minecraft.getInstance().level == null) {
            return Vector3d.ZERO;
        }
        // Sable.HELPER.getContainingClient delegates to getClientLevel(), which throws in ActiveSableCompanion.
        final SubLevelAccess subLevelAccess = Sable.HELPER.getContaining(Minecraft.getInstance().level, center);
        if (subLevelAccess instanceof ClientSubLevel) {
            final Pose3dc pose = ((ClientSubLevel) subLevelAccess).renderPose();
            return JOMLConversion.toMojang(pose.rotationPoint());
        }
        return Vector3d.ZERO;
    }
}
