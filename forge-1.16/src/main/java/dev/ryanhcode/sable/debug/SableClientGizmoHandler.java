package dev.ryanhcode.sable.debug;

import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import foundry.veil.api.event.VeilRenderLevelStageEvent;
import foundry.veil.platform.VeilEventPlatform;
import net.minecraft.client.MainWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHelper;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.culling.ClippingHelper;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.util.Direction;
import net.minecraft.util.math.vector.Vector3i;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import org.jetbrains.annotations.Nullable;
import org.joml.*;

import java.lang.Math;


/**
 * Handler for debug client gizmos
 */
public class SableClientGizmoHandler {

    private Vector3d mouseDir = Vector3d.ZERO;
    private boolean enabled = false;
    private @Nullable GizmoSelection selection;

    public void init() {
        VeilEventPlatform.INSTANCE.onVeilRenderLevelStage(this::onRenderStage);
    }

    public static Vector3d getRay(final Matrix4fc projectionMatrix, final float normalizedMouseX, final float normalizedMouseY) {
        final Vector4f clipCoords = new Vector4f(-normalizedMouseX, -normalizedMouseY, -1.0F, 0.0F);
        final Vector4f eyeSpace = toEyeCoords(projectionMatrix, clipCoords);
        return new Vector3d(eyeSpace.x, eyeSpace.y, eyeSpace.z).normalize();
    }

    private static Vector4f toEyeCoords(final Matrix4fc projectionMatrix, final Vector4fc clipCoords) {
        final Matrix4f inverse = (projectionMatrix).invert(new Matrix4f());
        final Vector4f result = new Vector4f(clipCoords.x(), clipCoords.y(), clipCoords.z(), clipCoords.w());
        result.mul(inverse);
        result.set(result.x(), result.y(), 1.0F, 0.0F);
        return result;
    }

    /**
     * Gets the current mouse hover selection
     * @return the current gizmo selection, or null if none is found
     */
    public @Nullable GizmoSelection getSelection() {
        return this.selection;
    }


    private void onRenderStage(final VeilRenderLevelStageEvent.Stage stage,
                               final WorldRenderer levelRenderer,
                               final IRenderTypeBuffer.Impl bufferSource,
                               final com.mojang.blaze3d.matrix.MatrixStack matrixStack,
                               final net.minecraft.util.math.vector.Matrix4f modelViewMat,
                               final net.minecraft.util.math.vector.Matrix4f projMat,
                               final int renderTicks,
                               final float partialTick,
                               final ActiveRenderInfo camera,
                               final ClippingHelper frustum) {

        if (stage != VeilRenderLevelStageEvent.Stage.AFTER_WEATHER) {
            return;
        }

        if (!this.enabled) return;

        final float partialTicks = partialTick;

        final Minecraft minecraft = Minecraft.getInstance();
        final ClientWorld level = minecraft.level;
        final Vector3d cameraPos = camera.getPosition();
        final SubLevelContainer container = SubLevelContainer.getContainer(level);
        assert container != null;

        this.updateMouseDir(minecraft, partialTicks);
        this.updateSelection();

        for (final SubLevel subLevel : container.getAllSubLevels()) {
            final ClientSubLevel clientSubLevel = (ClientSubLevel) subLevel;

            final Pose3dc renderPose = clientSubLevel.renderPose();
            final org.joml.Vector3d renderPos = renderPose.position().sub(cameraPos.x, cameraPos.y, cameraPos.z, new org.joml.Vector3d());

            DebugRenderer.renderFilledBox(new AxisAlignedBB(0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f).inflate(0.1d).move(renderPos.x, renderPos.y, renderPos.z), 1.0f, 1.0f, 1.0f, 0.4f);

            for (final Direction.Axis axis : Direction.Axis.VALUES) {
                final Direction dir = Direction.get(Direction.AxisDirection.POSITIVE, axis);
                final Vector3i normal = dir.getNormal();

                float r = (float) (Math.max(normal.getX(), 0.2) * 0.8);
                float g = (float) (Math.max(normal.getY(), 0.2) * 0.8);
                float b = (float) (Math.max(normal.getZ(), 0.2) * 0.8);

                final Vector3d normalD = new Vector3d(normal.getX(), normal.getY(), normal.getZ());
                final Vector3d expandDir = normalD
                        .scale(2.0f);

                final float inflation = 0.04f;
                final AxisAlignedBB bb = new AxisAlignedBB(0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f).inflate(inflation).move(normalD.scale(0.125)).expandTowards(expandDir);


                if (this.selection != null && this.selection.subLevel().equals(clientSubLevel.getUniqueId()) && this.selection.axis() == axis) {
                    r *= 1.2f;
                    g *= 1.2f;
                    b *= 1.2f;
                }


                DebugRenderer.renderFilledBox(bb.move(renderPos.x, renderPos.y, renderPos.z), r, g, b, 0.9f);
            }
        }
    }

    private void updateSelection() {
        final Minecraft minecraft = Minecraft.getInstance();
        final ClientWorld level = minecraft.level;
        final Vector3d cameraPos = minecraft.gameRenderer.getMainCamera().getPosition();

        final SubLevelContainer container = SubLevelContainer.getContainer(level);
        assert container != null;

        for (final SubLevel subLevel : container.getAllSubLevels()) {
            final ClientSubLevel clientSubLevel = (ClientSubLevel) subLevel;

            final Pose3dc renderPose = clientSubLevel.renderPose();
            final org.joml.Vector3d renderPos = renderPose.position().sub(cameraPos.x, cameraPos.y, cameraPos.z, new org.joml.Vector3d());

            for (final Direction.Axis axis : Direction.Axis.VALUES) {
                final Direction dir = Direction.get(Direction.AxisDirection.POSITIVE, axis);
                final Vector3i normal = dir.getNormal();

                final Vector3d normalD = new Vector3d(normal.getX(), normal.getY(), normal.getZ());
                final Vector3d expandDir = normalD
                        .scale(2.0f);

                final float inflation = 0.04f;
                final AxisAlignedBB bb = new AxisAlignedBB(0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f).inflate(inflation).move(normalD.scale(0.125)).expandTowards(expandDir);

                if (bb.move(renderPos.x, renderPos.y, renderPos.z).inflate(0.1f).clip(Vector3d.ZERO, this.mouseDir.scale(100.0)).isPresent()) {
                    this.selection = new GizmoSelection(clientSubLevel.getUniqueId(), axis);
                    return;
                }
            }
        }

        // No selection found
        this.selection = null;
    }

    private void updateMouseDir(final Minecraft minecraft, final float partialTicks) {
        final ClientPlayerEntity player = minecraft.player;

        final MainWindow window = minecraft.getWindow();
        final MouseHelper mouseHandler = minecraft.mouseHandler;

        final double xPos = mouseHandler.xpos() / (double) window.getScreenWidth() * 2.0 - 1.0;
        final double yPos = mouseHandler.ypos() / (double) window.getScreenHeight() * 2.0 - 1.0;

        final GameRenderer gameRenderer = minecraft.gameRenderer;
        final ActiveRenderInfo camera = gameRenderer.getMainCamera();
        final net.minecraft.util.math.vector.Matrix4f mcProj = gameRenderer.getProjectionMatrix(camera, partialTicks, true);
        final org.joml.Matrix4f proj = new org.joml.Matrix4f(
                mcProj.m00, mcProj.m10, mcProj.m20, mcProj.m30,
                mcProj.m01, mcProj.m11, mcProj.m21, mcProj.m31,
                mcProj.m02, mcProj.m12, mcProj.m22, mcProj.m32,
                mcProj.m03, mcProj.m13, mcProj.m23, mcProj.m33
        );

        final float yaw = player.getViewYRot(partialTicks);
        final float pitch = player.getViewXRot(partialTicks);

        this.mouseDir = getRay(proj, (float) xPos, (float) yPos).xRot((float) -Math.toRadians(pitch)).yRot((float) -Math.toRadians(yaw));
    }

    public void start() {
        final Minecraft minecraft = Minecraft.getInstance();
        minecraft.setScreen(new GizmoScreen());
        this.enabled = true;
    }

    public void stop() {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof GizmoScreen) {
            minecraft.setScreen(null);
        }
        this.enabled = false;
    }

    public Vector3d getMouseDir() {
        return this.mouseDir;
    }
}
