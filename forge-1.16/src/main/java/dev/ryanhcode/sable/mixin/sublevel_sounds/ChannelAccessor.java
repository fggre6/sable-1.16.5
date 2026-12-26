package dev.ryanhcode.sable.mixin.sublevel_sounds;

import net.minecraft.client.audio.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SoundSource.class)
public interface ChannelAccessor {

    @Accessor
    int getSource();
}