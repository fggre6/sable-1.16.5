package dev.ryanhcode.sable.index;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.attributes.Attribute;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.player.PlayerEntity;

import java.util.UUID;

public final class SableAttributes {
    private static final UUID PUSH_COOLDOWN_UUID = UUID.fromString("8a4f6f5a-1b2c-3d4e-5f6a-7b8c9d0e1f2a");

    private SableAttributes() {
    }

    public static int getPushCooldownTicks(final PlayerEntity player) {
        final AttributeModifier modifier = player.getAttribute(Attributes.ATTACK_SPEED).getModifier(PUSH_COOLDOWN_UUID);
        if (modifier != null) {
            return (int) modifier.getAmount();
        }
        return 0;
    }

    public static void setPushCooldownTicks(final PlayerEntity player, final int ticks) {
        player.getAttribute(Attributes.ATTACK_SPEED).removeModifier(PUSH_COOLDOWN_UUID);
        if (ticks > 0) {
            player.getAttribute(Attributes.ATTACK_SPEED).addTransientModifier(
                new AttributeModifier(PUSH_COOLDOWN_UUID, "sable.push_cooldown", ticks, AttributeModifier.Operation.ADDITION)
            );
        }
    }
}