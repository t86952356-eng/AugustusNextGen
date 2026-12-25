package net.augustusnextgen.mixin;

import net.augustusnextgen.ClientManagers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Separates real mouse look from the rotation sent to the server. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
   @Unique
   private float augustusnextgen$beforeYaw = Float.NaN;
   @Unique
   private float augustusnextgen$beforePitch = Float.NaN;

   @Inject(method = "turnPlayer(D)V", at = @At("HEAD"))
   private void augustusnextgen$captureMouseRotation(double deltaTime, CallbackInfo ci) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         this.augustusnextgen$beforeYaw = player.getYRot();
         this.augustusnextgen$beforePitch = player.getXRot();
      } else {
         this.augustusnextgen$beforeYaw = Float.NaN;
         this.augustusnextgen$beforePitch = Float.NaN;
      }
   }

   @Inject(method = "turnPlayer(D)V", at = @At("RETURN"))
   private void augustusnextgen$separateMouseRotation(double deltaTime, CallbackInfo ci) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         ClientManagers.rotationController.onMouseTurn(
            this.augustusnextgen$beforeYaw,
            this.augustusnextgen$beforePitch,
            player.getYRot(),
            player.getXRot()
         );
      }
   }
}
