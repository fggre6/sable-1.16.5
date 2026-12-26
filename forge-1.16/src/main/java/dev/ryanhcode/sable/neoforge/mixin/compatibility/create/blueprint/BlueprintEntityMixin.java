package dev.ryanhcode.sable.neoforge.mixin.compatibility.create.blueprint;

import com.simibubi.create.content.equipment.blueprint.BlueprintEntity;
import dev.ryanhcode.sable.annotation.MixinModVersionConstraint;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@MixinModVersionConstraint("(,6.0.11)")
@Mixin(BlueprintEntity.class)
public abstract class BlueprintEntityMixin extends Entity {
	public BlueprintEntityMixin(final EntityType<?> entityType, final World level) {
		super(entityType, level);
	}

	/**
	 * @author IThundxr
	 * @reason Switch to Player#canInteractWithEntity, which is patched by sable.
	 */
	@Overwrite
	public boolean canPlayerUse(final Player player) {
		return player.canInteractWithEntity(this, 8);
	}
}