package net.augustusnextgen.mixin;

import net.augustusnextgen.modules.combat.BowAimbot;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies BowAimbot MoveFix after KeyboardInput has built the real input vector. */
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends ClientInput {
   @Inject(method = "tick", at = @At("RETURN"))
   private void augustusnextgen$applyMoveFix(CallbackInfo ci) {
      Vec2 original = this.getMoveVector();
      Vec2 corrected = BowAimbot.correctMoveInput((ClientInput) (Object) this, original);
      if (corrected != original) {
         this.moveVector = corrected;
      }
   }
}
