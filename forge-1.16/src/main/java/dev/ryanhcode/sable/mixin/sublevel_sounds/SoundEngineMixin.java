package dev.ryanhcode.sable.mixin.sublevel_sounds;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.sound.MovingSoundInstanceDelegate;
import dev.ryanhcode.sable.sound.SoundInstanceDelegated;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.ITickableSound;
import net.minecraft.client.audio.ChannelManager;
import net.minecraft.client.audio.SoundEngine;
import net.minecraft.util.math.vector.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

import java.util.Iterator;

@Mixin(SoundEngine.class)
public class SoundEngineMixin {

    @ModifyVariable(method = "play", at = @At("HEAD"), argsOnly = true)
    private ISound sable$play(final ISound instance) {
        final ClientWorld level = Minecraft.getInstance().level;
        if (level == null) {
            return instance;
        }

        final SubLevel subLevel = Sable.HELPER.getContaining(level, instance.getX(), instance.getZ());
        if (subLevel != null) {
            return new MovingSoundInstanceDelegate(instance, subLevel);
        }

        return instance;
    }

    @ModifyVariable(method = "stop(Lnet/minecraft/client/audio/ISound;)V", at = @At("HEAD"), argsOnly = true)
    private ISound sable$stop(final ISound instance) {
        if (instance instanceof SoundInstanceDelegated) {
            final SoundInstanceDelegated delegated = (SoundInstanceDelegated) instance;
            if (delegated.getDelegate() != null) {
                return delegated.getDelegate();
            }
        }

        return instance;
    }

    @Inject(method = "tick(Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/audio/ChannelManager$Entry;execute(Ljava/util/function/Consumer;)V", shift = At.Shift.AFTER, ordinal = 0), locals = LocalCapture.CAPTURE_FAILEXCEPTION)
    private void sable$tick(final CallbackInfo ci, final Iterator<ITickableSound> sounds, final ITickableSound sound,
                            final float volume, final float pitch, final Vector3d pos, final ChannelManager.Entry access) {
        if (sound instanceof MovingSoundInstanceDelegate) {
            final MovingSoundInstanceDelegate delegated = (MovingSoundInstanceDelegate) sound;
            access.execute(delegated::tickWithChannel);
        }
    }

    @Inject(method = "stop(Lnet/minecraft/client/audio/ISound;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/audio/ChannelManager$Entry;execute(Ljava/util/function/Consumer;)V", shift = At.Shift.AFTER), locals = LocalCapture.CAPTURE_FAILEXCEPTION)
    private void sable$clear(final ISound sound, final CallbackInfo ci, final ChannelManager.Entry access) {
        if (sound instanceof MovingSoundInstanceDelegate) {
            final MovingSoundInstanceDelegate delegated = (MovingSoundInstanceDelegate) sound;
            access.execute(delegated::unload);
        }
    }
}