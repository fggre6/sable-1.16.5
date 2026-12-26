package dev.ryanhcode.sable;

import dev.ryanhcode.sable.network.client.SableClientNetworkEventLoop;
import dev.ryanhcode.sable.sublevel.render.SubLevelRenderer;

public class SableClient {

    public static SableClientNetworkEventLoop NETWORK_EVENT_LOOP = new SableClientNetworkEventLoop();

    public static void init() {
        SubLevelRenderer.setImpl(SubLevelRenderer.SelectedRenderer.VANILLA);
    }

    public static boolean useNativeTransport() {
        return true;
    }
}
