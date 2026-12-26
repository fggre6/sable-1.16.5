package dev.ryanhcode.sable.mixinhelpers.loaded_chunk_debug;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import dev.ryanhcode.sable.mixinterface.loaded_chunk_debug.DebugChunkProviderAttachments;
import dev.ryanhcode.sable.mixinterface.loaded_chunk_debug.DebugLevelChunkExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.world.chunk.Chunk;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public class SableChunkDebugRenderer {

    public static void render(final MatrixStack poseStack, final IRenderTypeBuffer bufferSource, final double camX, final double camY, final double camZ) {
        final long time = System.currentTimeMillis();

        final Minecraft minecraft = Minecraft.getInstance();
        final Entity entity = minecraft.gameRenderer.getMainCamera().getEntity();
        final IVertexBuilder builder = bufferSource.getBuffer(RenderType.lines());
        final Matrix4f pose = poseStack.last().pose();

        final ClientWorld level = minecraft.level;
        // 1.16.5 has a fixed world height of 256 (no ClientWorld#getMaxBuildHeight).
        final int minBuildHeight = 0;
        final int maxBuildHeight = 256;

        final DebugChunkProviderAttachments attachments = (DebugChunkProviderAttachments) level.getChunkSource();
        for (final Chunk chunk : attachments.sable$loadedChunks()) {
            final ChunkPos pos = chunk.getPos();
            final float diff = MathHelper.clamp(time - ((DebugLevelChunkExtension) chunk).sable$getLastUpdate(), 0, 1000) / 1000.0F;
            final float red = 1.0F - diff;
            final float blue = 0.0F;

            final float x = (float) (pos.getMinBlockX() - camX);
            final float z = (float) (pos.getMinBlockZ() - camZ);
            float y = (float) (minBuildHeight - camY);
            if (camY > minBuildHeight) {
                y += (10 * ((1 - diff) / 100));
            } else {
                y -= (10 * ((1 - diff) / 100));
            }
            float y1 = (float) (maxBuildHeight - camY);
            if (camY < maxBuildHeight) {
                y1 -= (10 * ((1 - diff) / 100));
            } else {
                y1 += (10 * ((1 - diff) / 100));
            }
            builder.vertex(pose, x, y, z).color(red, diff, blue, 0.0F).endVertex();

            builder.vertex(pose, x, y, z).color(red, diff, blue, 1.0F).endVertex();
            builder.vertex(pose, x + 16, y, z).color(red, diff, blue, 1.0F).endVertex();
            builder.vertex(pose, x + 16, y, z + 16).color(red, diff, blue, 1.0F).endVertex();
            builder.vertex(pose, x, y, z + 16).color(red, diff, blue, 1.0F).endVertex();

            builder.vertex(pose, x, y, z).color(red, diff, blue, 0.0F).endVertex();

            y = y1;
            builder.vertex(pose, x, y, z).color(red, diff, blue, 0.0F).endVertex();

            builder.vertex(pose, x, y, z).color(red, diff, blue, 1.0F).endVertex();
            builder.vertex(pose, x + 16, y, z).color(red, diff, blue, 1.0F).endVertex();
            builder.vertex(pose, x + 16, y, z + 16).color(red, diff, blue, 1.0F).endVertex();
            builder.vertex(pose, x, y, z + 16).color(red, diff, blue, 1.0F).endVertex();

            builder.vertex(pose, x, y, z).color(red, diff, blue, 0.0F).endVertex();
        }

        final ChunkPos ckPos = new ChunkPos(entity.blockPosition());
        final float x = (float) (ckPos.x * 16 - camX);
        float y = (float) (minBuildHeight - camY);
        float y1 = (float) (maxBuildHeight - camY);
        final float z = (float) (ckPos.z * 16 - camZ);

        for (int xO = 0; xO < 2; xO++) {
            for (int zO = 0; zO < 2; zO++) {
                builder.vertex(pose, x + xO * 16, y, z + zO * 16).color(1, 1, 0.0F, 0.0F).endVertex();

                builder.vertex(pose, x + xO * 16, y, z + zO * 16).color(1, 1, 0.0F, 1.0F).endVertex();
                builder.vertex(pose, x + xO * 16, y1, z + zO * 16).color(1, 1, 0.0F, 1.0F).endVertex();

                builder.vertex(pose, x + xO * 16, y1, z + zO * 16).color(1, 1, 0.0F, 0.0F).endVertex();
            }
        }

        y = minBuildHeight;
        y = ((int) (y / 16)) * 16;
        y1 = maxBuildHeight;

        for (int yO = (int) y; yO <= y1 + 1; yO += 16) {
            builder.vertex(pose, x, (float) (yO - camY), z).color(0, 0, 1.0F, 0.0F).endVertex();

            builder.vertex(pose, x, (float) (yO - camY), z).color(0, 0, 1.0F, 1.0F).endVertex();
            builder.vertex(pose, x + 16, (float) (yO - camY), z).color(0, 0, 1.0F, 1.0F).endVertex();
            builder.vertex(pose, x + 16, (float) (yO - camY), z + 16).color(0, 0, 1.0F, 1.0F).endVertex();
            builder.vertex(pose, x, (float) (yO - camY), z + 16).color(0, 0, 1.0F, 1.0F).endVertex();
            builder.vertex(pose, x, (float) (yO - camY), z).color(0, 0, 1.0F, 1.0F).endVertex();

            builder.vertex(pose, x, (float) (yO - camY), z).color(0, 0, 1.0F, 0.0F).endVertex();
        }
    }
}