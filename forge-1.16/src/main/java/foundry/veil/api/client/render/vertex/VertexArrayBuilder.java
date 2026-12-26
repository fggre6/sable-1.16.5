package foundry.veil.api.client.render.vertex;

/**
 * Veil shim - Vertex array builder for 1.16.5.
 */
public class VertexArrayBuilder {

    private final VertexArray vertexArray;

    public VertexArrayBuilder(VertexArray vertexArray) {
        this.vertexArray = vertexArray;
    }

    public VertexArrayBuilder defineVertexBuffer(int index, int vbo, int offset, int stride, int divisor) {
        // 1.16.5: glBindVertexBuffer/glVertexBindingDivisor are GL43+ functions, not GL30
        org.lwjgl.opengl.GL43.glBindVertexBuffer(index, vbo, offset, stride);
        if (divisor > 0) {
            org.lwjgl.opengl.GL43.glVertexBindingDivisor(index, divisor);
        }
        return this;
    }

    public VertexArrayBuilder setVertexAttribute(int attributeIndex, int bufferIndex, int size, DataType type, boolean normalized, int offset) {
        org.lwjgl.opengl.GL30.glEnableVertexAttribArray(attributeIndex);
        // 1.16.5: glVertexAttribFormat/glVertexAttribBinding are GL43+ functions
        org.lwjgl.opengl.GL43.glVertexAttribFormat(attributeIndex, size, type.glConstant, normalized, offset);
        org.lwjgl.opengl.GL43.glVertexAttribBinding(attributeIndex, bufferIndex);
        return this;
    }

    public VertexArrayBuilder setVertexIAttribute(int attributeIndex, int bufferIndex, int size, DataType type, int offset) {
        org.lwjgl.opengl.GL30.glEnableVertexAttribArray(attributeIndex);
        // 1.16.5: glVertexAttribIFormat is a GL43+ function
        org.lwjgl.opengl.GL43.glVertexAttribIFormat(attributeIndex, size, type.glConstant, offset);
        org.lwjgl.opengl.GL43.glVertexAttribBinding(attributeIndex, bufferIndex);
        return this;
    }

    public enum DataType {
        BYTE(org.lwjgl.opengl.GL30.GL_BYTE),
        UNSIGNED_BYTE(org.lwjgl.opengl.GL30.GL_UNSIGNED_BYTE),
        SHORT(org.lwjgl.opengl.GL30.GL_SHORT),
        UNSIGNED_SHORT(org.lwjgl.opengl.GL30.GL_UNSIGNED_SHORT),
        INT(org.lwjgl.opengl.GL30.GL_INT),
        UNSIGNED_INT(org.lwjgl.opengl.GL30.GL_UNSIGNED_INT),
        FLOAT(org.lwjgl.opengl.GL30.GL_FLOAT);

        public final int glConstant;

        DataType(int glConstant) {
            this.glConstant = glConstant;
        }
    }
}