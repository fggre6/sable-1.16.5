package dev.ryanhcode.sable.neoforge.mixin.sound;

import dev.ryanhcode.sable.sound.MovingSoundInstanceDelegate;
import net.minecraft.client.audio.Sound;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.AudioStream;
import net.minecraft.client.audio.SoundBufferLibrary;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.concurrent.CompletableFuture;

@Mixin(MovingSoundInstanceDelegate.class)
public abstract class MovingSoundInstanceDelegateMixin implements SoundInstance {

    @Shadow
    public SoundInstance instance;

    @Override
    public @NotNull CompletableFuture<AudioStream> getStream(final SoundBufferLibrary soundBuffers, final Sound sound, final boolean looping) {
        return this.instance.getStream(soundBuffers, sound, looping);
    }

}