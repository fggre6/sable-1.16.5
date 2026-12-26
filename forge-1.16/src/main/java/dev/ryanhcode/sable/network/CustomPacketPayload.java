package dev.ryanhcode.sable.network;

/**
 * Stub CustomPacketPayload interface to replace net.minecraft.network.common.custom.CustomPacketPayload (1.21+ only).
 */
public interface CustomPacketPayload {

    Type<? extends CustomPacketPayload> type();

    /**
     * Stub Type class to replace CustomPacketPayload.Type (1.21+ only).
     */
    class Type<T extends CustomPacketPayload> {
        private final Object id;

        public Type(Object id) {
            this.id = id;
        }

        public Object id() {
            return this.id;
        }
    }
}
