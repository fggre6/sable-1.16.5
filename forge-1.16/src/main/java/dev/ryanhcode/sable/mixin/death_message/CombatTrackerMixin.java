package dev.ryanhcode.sable.mixin.death_message;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.CombatTracker;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.CombatEntry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CombatTracker.class)
public abstract class CombatTrackerMixin {

    @Shadow(aliases = {"field_94554_b"})
    @Final
    private LivingEntity mob;

    @Shadow(aliases = {"func_94544_f"})
    protected abstract CombatEntry getMostSignificantFall();

    @Inject(method = "getDeathMessage", at = @At("HEAD"), cancellable = true)
    private void sable$getFallDeathMessage(final CallbackInfoReturnable<ITextComponent> cir) {
        final CombatEntry fallEntry = this.getMostSignificantFall();
        if (fallEntry == null) {
            return;
        }

        final String fallLocation = this.getFallLocation(fallEntry);
        if (!"death.attack.fall".equals(fallLocation)) {
            return;
        }

        final LivingEntity entity = this.mob;
        final Object subLevelAccess = Sable.HELPER.getLastTrackingSubLevel(entity);
        if (subLevelAccess instanceof SubLevel) {
            final SubLevel subLevel = (SubLevel) subLevelAccess;
            final String subLevelName = subLevel.getName();
            if (subLevelName != null && !subLevelName.isEmpty() 
                && Sable.HELPER.getTrackingSubLevel(entity) != subLevel) {
                final ITextComponent deathMessage = new TranslationTextComponent(
                    "death.attack.fall.from_sublevel",
                    entity.getDisplayName(),
                    subLevelName
                );
                cir.setReturnValue(deathMessage);
            }
        }
    }

    @Shadow(aliases = {"func_94548_b"})
    protected abstract String getFallLocation(final CombatEntry entry);
}