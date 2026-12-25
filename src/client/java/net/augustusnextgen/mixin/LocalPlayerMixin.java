package net.augustusnextgen.mixin;

import net.augustusnextgen.ClientManagers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Connects the shared rotation controller to the verified 1.21.11 player lifecycle. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
   @Inject(method = "tick()V", at = @At("HEAD"))
   private void augustusnextgen$beforePlayerTick(CallbackInfo ci) {
      LocalPlayer player = (LocalPlayer) (Object) this;
      ClientManagers.rotationController.onLocalPlayerTick(player);
      // This runs before AbstractClientPlayer.tick -> aiStep -> input.tick, so
      // MoveFix sees the active server rotation before vanilla builds movement.
      ClientManagers.rotationController.applyPendingRotation();
   }

   @Inject(method = "modifyInput", at = @At("RETURN"), cancellable = true)
   private void augustusnextgen$applyMoveFix(Vec2 input, CallbackInfoReturnable<Vec2> cir) {
      LocalPlayer player = (LocalPlayer) (Object) this;
      Vec2 original = cir.getReturnValue();
      Vec2 corrected = ClientManagers.rotationController.correctMoveInput(original);
      cir.setReturnValue(corrected);
      // A zero vector can accompany ClientInput.makeJump(), whose forced
      // keyPresses are intentional vanilla auto-jump state. Do not erase that
      // state; nonzero vectors still get the corrected digital input packet.
      if (original != null && original.lengthSquared() != 0.0F && player.input != null) {
         Input correctedKeys = ClientManagers.rotationController.correctKeyPresses(player.input.keyPresses, corrected);
         if (correctedKeys != player.input.keyPresses) {
            player.input.keyPresses = correctedKeys;
         }
      }
   }

   @ModifyArg(method = "sendPosition()V", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;send(Lnet/minecraft/network/protocol/Packet;)V"))
   private Packet augustusnextgen$trackMovementPacket(Packet packet) {
      if (packet instanceof ServerboundMovePlayerPacket.Rot
         || packet instanceof ServerboundMovePlayerPacket.PosRot) {
         ClientManagers.rotationController.onMovementPacketSent();
      }
      return packet;
   }

   @Inject(method = "tick()V", at = @At("RETURN"))
   private void augustusnextgen$afterPlayerTick(CallbackInfo ci) {
      // LocalPlayer.tick has now sent its vanilla movement packet (or the
      // passenger rotation packet), so attacks/releases cannot overtake it.
      ClientManagers.rotationController.onLocalPlayerTickComplete();
   }

   @Inject(method = "getViewYRot(F)F", at = @At("RETURN"), cancellable = true)
   private void augustusnextgen$realViewYaw(float partialTicks, CallbackInfoReturnable<Float> cir) {
      LocalPlayer player = (LocalPlayer) (Object) this;
      if (this.augustusnextgen$isLocalPlayer(player) && !player.isPassenger()) {
         cir.setReturnValue(ClientManagers.rotationController.getViewYaw(partialTicks));
      }
   }

   @Inject(method = "getViewXRot(F)F", at = @At("RETURN"), cancellable = true)
   private void augustusnextgen$realViewPitch(float partialTicks, CallbackInfoReturnable<Float> cir) {
      LocalPlayer player = (LocalPlayer) (Object) this;
      if (this.augustusnextgen$isLocalPlayer(player) && !player.isPassenger()) {
         cir.setReturnValue(ClientManagers.rotationController.getViewPitch(partialTicks));
      }
   }

   @Unique
   private boolean augustusnextgen$isLocalPlayer(LocalPlayer player) {
      return player == Minecraft.getInstance().player;
   }
}
