package net.augustusnextgen.mixin;

import net.augustusnextgen.utils.player.SafeWalkBridge;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SafeWalk gate: the reference 1.8.9 Scaffold forced or killed the vanilla
 * sneak edge-clip via EventSafeWalk. The modern edge-clip lives in
 * {@code Player.maybeBackOffFromEdge} behind
 * {@code isStayingOnGroundSurface()}, so forcing that boolean is the exact
 * modern equivalent of the reference event's flags.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
   @Inject(method = "isStayingOnGroundSurface()Z", at = @At("RETURN"), cancellable = true)
   private void augustusnextgen$safeWalkGate(CallbackInfoReturnable<Boolean> cir) {
      Boolean override = SafeWalkBridge.overrideForced();
      if (override != null) {
         cir.setReturnValue(override);
      }
   }
}
