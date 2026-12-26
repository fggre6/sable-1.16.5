package dev.ryanhcode.sable.compatibility;

import dev.ryanhcode.sable.mixinterface.compatibility.iris.ExtendedShaderExtension;
import net.minecraft.client.shader.ShaderInstance;

public class SableIrisCompat {

    public static void refreshModelMatrices(final ShaderInstance shader) {
        if (shader instanceof ExtendedShaderExtension) {
            final ExtendedShaderExtension ext = (ExtendedShaderExtension) shader;
            ext.sable$refreshModelMatrices();
        }
    }

}