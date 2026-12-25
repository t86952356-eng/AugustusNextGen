package net.augustusnextgen.utils.simulation;

import net.augustusnextgen.viaversion.ViaAugustus;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/** Side-effect-free one-tick horizontal prediction used by Advanced MoveFix. */
public final class MoveFixMovementPredictor {
   private MoveFixMovementPredictor() {
   }

   /**
    * Predicts the next horizontal position from the actual input vector.
    *
    * <p>The supplied vector must be the value returned by
    * {@code LocalPlayer.modifyInput()}, including any MoveFix transform. Vanilla
    * has already applied its 0.98, item-use, sneak, and square-movement scaling
    * at that point. Applying those multipliers again would make Advanced drift
    * disagree with the real tick.</p>
    *
    * <p>This method only reads player state. Collision response is deliberately
    * left to the next real tick; the predicted heading is used for the drift
    * update, not to move the player.</p>
    */
   public static Vec3 predictNextPosition(LocalPlayer player, Vec2 input) {
      if (player == null) {
         return Vec3.ZERO;
      }

      double motionX = player.getDeltaMovement().x();
      double motionZ = player.getDeltaMovement().z();
      double motionZeroThreshold = ViaAugustus.getMotionZeroThreshold();
      if (Math.abs(motionX) < motionZeroThreshold) {
         motionX = 0.0;
      }
      if (Math.abs(motionZ) < motionZeroThreshold) {
         motionZ = 0.0;
      }

      float strafe = input == null ? 0.0F : input.x;
      float forward = input == null ? 0.0F : input.y;
      double inputLengthSquared = (double) strafe * strafe + (double) forward * forward;
      if (inputLengthSquared < 1.0E-7) {
         return new Vec3(player.getX() + motionX, player.getY(), player.getZ() + motionZ);
      }

      boolean grounded = player.onGround();
      float friction = 0.91F;
      if (grounded && player.level() != null) {
         BlockPos below = player.getBlockPosBelowThatAffectsMyMovement();
         friction = player.level().getBlockState(below).getBlock().getFriction() * 0.91F;
      }

      // LivingEntity.getFrictionInfluencedSpeed() in 1.21.11 uses 0.216 when
      // grounded. A local player's airborne flying speed is the 0.02 default.
      float acceleration = grounded
         ? player.getSpeed() * (0.216F / (friction * friction * friction))
         : 0.02F;

      // Entity.getInputVector() normalizes only vectors longer than one, then
      // scales by acceleration. In particular, sneak/bow-scaled input keeps its
      // reduced magnitude instead of being promoted to full strength.
      double normalization = inputLengthSquared > 1.0 ? Math.sqrt(inputLengthSquared) : 1.0;
      double scale = acceleration / normalization;
      double inputX = strafe * scale;
      double inputZ = forward * scale;
      float yawRadians = player.getYRot() * 0.017453292F;
      float sin = Mth.sin(yawRadians);
      float cos = Mth.cos(yawRadians);
      motionX += inputX * cos - inputZ * sin;
      motionZ += inputZ * cos + inputX * sin;

      return new Vec3(player.getX() + motionX, player.getY(), player.getZ() + motionZ);
   }
}
