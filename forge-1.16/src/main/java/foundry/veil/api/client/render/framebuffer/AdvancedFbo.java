package foundry.veil.api.client.render.framebuffer;

import org.lwjgl.opengl.GL30;

/**
 * Veil shim - Advanced framebuffer for 1.16.5.
 * Minimal implementation using raw OpenGL.
 */
public class AdvancedFbo {

    private int id;
    private int width;
    private int height;
    private int depthTexture;
    private int colorTexture;
    private int clearMask = GL30.GL_COLOR_BUFFER_BIT | GL30.GL_DEPTH_BUFFER_BIT;

    private AdvancedFbo(int width, int height) {
        this.width = width;
        this.height = height;
        this.id = GL30.glGenFramebuffers();
    }

    public static AdvancedFboBuilder withSize(int width, int height) {
        return new AdvancedFboBuilder(width, height);
    }

    public static void unbind() {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
    }

    public void bind(boolean viewport) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, id);
        if (viewport) {
            GL30.glViewport(0, 0, width, height);
        }
    }

    public void clear() {
        GL30.glClear(clearMask);
    }

    public void clear(float r, float g, float b, float a, float depth, int clearMask) {
        GL30.glClearColor(r, g, b, a);
        GL30.glClearDepth(depth);
        GL30.glClear(clearMask);
    }

    public int getClearMask() {
        return clearMask;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getDepthTextureAttachment() {
        return depthTexture;
    }

    public int getColorTextureAttachment() {
        return colorTexture;
    }

    public void free() {
        if (id != 0) {
            GL30.glDeleteFramebuffers(id);
            id = 0;
        }
        if (depthTexture != 0) {
            GL30.glDeleteTextures(depthTexture);
            depthTexture = 0;
        }
        if (colorTexture != 0) {
            GL30.glDeleteTextures(colorTexture);
            colorTexture = 0;
        }
    }

    public static class AdvancedFboBuilder {
        private final AdvancedFbo fbo;

        AdvancedFboBuilder(int width, int height) {
            this.fbo = new AdvancedFbo(width, height);
        }

        public AdvancedFboBuilder addColorTextureBuffer() {
            fbo.colorTexture = GL30.glGenTextures();
            GL30.glBindTexture(GL30.GL_TEXTURE_2D, fbo.colorTexture);
            GL30.glTexImage2D(GL30.GL_TEXTURE_2D, 0, GL30.GL_RGBA8, fbo.width, fbo.height, 0,
                    GL30.GL_RGBA, GL30.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
            GL30.glTexParameteri(GL30.GL_TEXTURE_2D, GL30.GL_TEXTURE_MIN_FILTER, GL30.GL_LINEAR);
            GL30.glTexParameteri(GL30.GL_TEXTURE_2D, GL30.GL_TEXTURE_MAG_FILTER, GL30.GL_LINEAR);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo.id);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0,
                    GL30.GL_TEXTURE_2D, fbo.colorTexture, 0);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            return this;
        }

        public AdvancedFboBuilder setDepthTextureBuffer() {
            fbo.depthTexture = GL30.glGenTextures();
            GL30.glBindTexture(GL30.GL_TEXTURE_2D, fbo.depthTexture);
            GL30.glTexImage2D(GL30.GL_TEXTURE_2D, 0, GL30.GL_DEPTH_COMPONENT24, fbo.width, fbo.height, 0,
                    GL30.GL_DEPTH_COMPONENT, GL30.GL_FLOAT, (java.nio.ByteBuffer) null);
            GL30.glTexParameteri(GL30.GL_TEXTURE_2D, GL30.GL_TEXTURE_MIN_FILTER, GL30.GL_LINEAR);
            GL30.glTexParameteri(GL30.GL_TEXTURE_2D, GL30.GL_TEXTURE_MAG_FILTER, GL30.GL_LINEAR);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo.id);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT,
                    GL30.GL_TEXTURE_2D, fbo.depthTexture, 0);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            return this;
        }

        public AdvancedFbo build(boolean readOnly) {
            return fbo;
        }
    }
}