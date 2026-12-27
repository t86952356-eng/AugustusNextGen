package net.augustusnextgen.mixin;

import net.augustusnextgen.utils.player.ClickControl;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla click suppression for the Scaffold module — the modern equivalent
 * of the reference EventClick cancel / blockAllClicks gate the 1.8.9
 * Scaffold used to own the whole right-click path while bridging.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
   @Inject(method = "startUseItem()V", at = @At("HEAD"), cancellable = true)
   private void augustusnextgen$blockVanillaUse(CallbackInfo ci) {
      if (ClickControl.blockVanillaUse) {
         ci.cancel();
      }
   }

   @Inject(method = "startAttack()Z", at = @At("HEAD"), cancellable = true)
   private void augustusnextgen$blockVanillaAttack(CallbackInfoReturnable<Boolean> cir) {
      if (ClickControl.blockVanillaAttack) {
         cir.setReturnValue(false);
      }
   }
}
