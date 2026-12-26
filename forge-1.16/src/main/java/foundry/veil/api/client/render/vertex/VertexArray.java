package foundry.veil.api.client.render.vertex;

import java.nio.ByteBuffer;

/**
 * Veil shim - Vertex array for 1.16.5.
 * Minimal OpenGL wrapper using LWJGL directly.
 * 
 * Future enhancement: Use Flywheel's GlVertexArray when available.
 */
public class VertexArray {

    public static final int VERTEX_BUFFER = 0;

    private final int id;

    private VertexArray(int id) {
        this.id = id;
    }

    public static VertexArray create() {
        int id = org.lwjgl.opengl.GL30.glGenVertexArrays();
        return new VertexArray(id);
    }

    public static void upload(int vbo, ByteBuffer data, DrawUsage usage) {
        org.lwjgl.opengl.GL30.glBindBuffer(org.lwjgl.opengl.GL30.GL_ARRAY_BUFFER, vbo);
        org.lwjgl.opengl.GL30.glBufferData(org.lwjgl.opengl.GL30.GL_ARRAY_BUFFER, data, usage.glConstant);
        org.lwjgl.opengl.GL30.glBindBuffer(org.lwjgl.opengl.GL30.GL_ARRAY_BUFFER, 0);
    }

    public int getOrCreateBuffer(int bufferIndex) {
        return org.lwjgl.opengl.GL30.glGenBuffers();
    }

    public void uploadIndexBuffer(ByteBuffer indices, IndexType type) {
        org.lwjgl.opengl.GL30.glBindBuffer(org.lwjgl.opengl.GL30.GL_ELEMENT_ARRAY_BUFFER, getOrCreateBuffer(1));
        org.lwjgl.opengl.GL30.glBufferData(org.lwjgl.opengl.GL30.GL_ELEMENT_ARRAY_BUFFER, indices, org.lwjgl.opengl.GL30.GL_STATIC_DRAW);
    }

    public VertexArrayBuilder editFormat() {
        return new VertexArrayBuilder(this);
    }

    public void bind() {
        org.lwjgl.opengl.GL30.glBindVertexArray(id);
    }

    public void unbind() {
        org.lwjgl.opengl.GL30.glBindVertexArray(0);
    }

    public void free() {
        org.lwjgl.opengl.GL30.glDeleteVertexArrays(id);
    }

    public int getId() {
        return id;
    }

    public enum DrawUsage {
        STATIC(org.lwjgl.opengl.GL30.GL_STATIC_DRAW),
        DYNAMIC(org.lwjgl.opengl.GL30.GL_DYNAMIC_DRAW),
        STREAM(org.lwjgl.opengl.GL30.GL_STREAM_DRAW);

        public final int glConstant;

        DrawUsage(int glConstant) {
            this.glConstant = glConstant;
        }
    }

    public enum IndexType {
        BYTE(org.lwjgl.opengl.GL30.GL_UNSIGNED_BYTE),
        SHORT(org.lwjgl.opengl.GL30.GL_UNSIGNED_SHORT),
        INT(org.lwjgl.opengl.GL30.GL_UNSIGNED_INT);

        public final int glConstant;

        IndexType(int glConstant) {
            this.glConstant = glConstant;
        }
    }
}