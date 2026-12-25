package net.augustusnextgen.utils;

import net.augustusnextgen.events.EventMoveEntity;
import net.augustusnextgen.utils.simulation.EntityPredictionHistory;
import net.augustusnextgen.utils.simulation.EntityPredictionState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/**
 * Modern counterpart of Augustus' movement helper. Player input is read from
 * the external prediction state so this class does not require mixins.
 */
public final class MoveUtil {
   public static final double JUMP_MOTION_Y = 0.41999998688697815;

   private MoveUtil() {
   }

   private static LocalPlayer player() {
      return Minecraft.getInstance().player;
   }

   private static EntityPredictionState state(LocalPlayer player) {
      return player == null ? null : EntityPredictionHistory.get(player);
   }

   private static void setHorizontalMotion(LocalPlayer player, double x, double z) {
      if (player != null) {
         Vec3 motion = player.getDeltaMovement();
         player.setDeltaMovement(x, motion.y(), z);
      }
   }

   public static double getJumpMotion(double motion) {
      LocalPlayer player = player();
      if (player == null) {
         return motion;
      }
      MobEffectInstance effect = player.getEffect(MobEffects.JUMP_BOOST);
      return effect == null ? motion : motion + (effect.getAmplifier() + 1) * 0.1;
   }

   /** Uses the player yaw until the rotation manager is connected to this utility. */
   public static float getMovementYaw() {
      LocalPlayer player = player();
      return player == null ? 0.0F : player.getYRot();
   }

   public static boolean isMoving() {
      LocalPlayer player = player();
      EntityPredictionState state = state(player);
      return state != null && (state.moveForward != 0.0F || state.moveStrafe != 0.0F)
         && !player.horizontalCollision;
   }

   public static void strafe(double speed, float multiplier) {
      LocalPlayer player = player();
      if (player == null || !isMoving()) {
         return;
      }
      Vec3 motion = player.getDeltaMovement();
      double retained = 1.0 - multiplier;
      double direction = getDirection();
      setHorizontalMotion(player,
         motion.x() * retained - Math.sin(direction) * speed * multiplier,
         motion.z() * retained + Math.cos(direction) * speed * multiplier);
   }

   public static void setSpeed(double speed) {
      LocalPlayer player = player();
      EntityPredictionState state = state(player);
      if (player != null && state != null) {
         setSpeed(speed, player.getYRot(), state.moveStrafe, state.moveForward);
      }
   }

   public static void setMotionWithOffsetAndSprint(double offset, double sprintOffset, float yaw, boolean sprint) {
      LocalPlayer player = player();
      EntityPredictionState state = state(player);
      if (player == null || state == null) {
         return;
      }
      float rawMoveStrafe = state.rawMoveStrafe;
      float rawMoveForward = state.rawMoveForward;
      float speed = (float) offset;
      if (rawMoveStrafe != 0.0F && rawMoveForward != 0.0F) {
         if (rawMoveStrafe > 0.0F) {
            yaw = (float) (rawMoveForward > 0.0F ? yaw - sprintOffset : yaw + sprintOffset);
         } else {
            yaw = (float) (rawMoveForward > 0.0F ? yaw + sprintOffset : yaw - sprintOffset);
         }
         rawMoveStrafe = 0.0F;
      }
      float sin = Mth.sin(yaw * 3.1415927F / 180.0F);
      float cos = Mth.cos(yaw * 3.1415927F / 180.0F);
      double x = rawMoveStrafe * speed * cos - rawMoveForward * speed * sin;
      double z = rawMoveForward * speed * cos + rawMoveStrafe * speed * sin;
      if (sprint && player.isSprinting()) {
         float radians = yaw * 0.017453292F;
         x -= Mth.sin(radians) * 0.2;
         z += Mth.cos(radians) * 0.2;
      }
      setHorizontalMotion(player, x, z);
   }

   public static void strafe() {
      strafe(1.0);
   }

   public static void setSpeed(double speed, float yaw, double strafe, double forward) {
      LocalPlayer player = player();
      if (player == null) {
         return;
      }
      if (forward != 0.0) {
         if (strafe > 0.0) {
            yaw += (float) (forward > 0.0 ? -45 : 45);
         } else if (strafe < 0.0) {
            yaw += (float) (forward > 0.0 ? 45 : -45);
         }
         forward = forward > 0.0 ? 1.0 : forward < 0.0 ? -1.0 : 0.0;
      }
      if (strafe > 0.0) {
         strafe = 1.0;
      } else if (strafe < 0.0) {
         strafe = -1.0;
      }
      double cos = Math.cos(Math.toRadians(yaw + 90.0F));
      double sin = Math.sin(Math.toRadians(yaw + 90.0F));
      setHorizontalMotion(player, strafe * speed * cos + forward * speed * sin,
         strafe * speed * sin - forward * speed * cos);
   }

   public static double getDirection() {
      return getDirection(getMovementYaw());
   }

   public static int[] getCorrectedMoveInputs() {
      LocalPlayer player = player();
      EntityPredictionState state = state(player);
      if (player == null || state == null) {
         return new int[]{0, 0};
      }
      int rawMoveStrafe = (int) state.rawMoveStrafe;
      int rawMoveForward = (int) state.rawMoveForward;
      float difference = Mth.wrapDegrees(getMovementYaw() - player.getYRot());
      int forward = 0;
      int strafe = 0;
      if (difference >= 22.5F && difference < 67.5F) {
         strafe += rawMoveStrafe;
         forward += rawMoveForward;
         strafe -= rawMoveForward;
         forward += rawMoveStrafe;
      } else if (difference >= 67.5F && difference < 112.5F) {
         strafe -= rawMoveForward;
         forward += rawMoveStrafe;
      } else if (difference >= 112.5F && difference < 157.5F) {
         strafe -= rawMoveStrafe;
         forward -= rawMoveForward;
         strafe -= rawMoveForward;
         forward += rawMoveStrafe;
      } else if (difference >= 157.5F || difference <= -157.5F) {
         strafe -= rawMoveStrafe;
         forward -= rawMoveForward;
      } else if (difference > -157.5F && difference <= -112.5F) {
         strafe -= rawMoveStrafe;
         forward -= rawMoveForward;
         strafe += rawMoveForward;
         forward -= rawMoveStrafe;
      } else if (difference > -112.5F && difference <= -67.5F) {
         forward += rawMoveForward;
         forward -= rawMoveStrafe;
      } else if (difference > -67.5F && difference <= -22.5F) {
         strafe += rawMoveStrafe;
         forward += rawMoveForward;
         strafe += rawMoveForward;
         forward -= rawMoveStrafe;
      } else {
         strafe += rawMoveStrafe;
         forward += rawMoveForward;
      }
      return new int[]{Mth.clamp(forward, -1, 1), Mth.clamp(strafe, -1, 1)};
   }

   public static double getBaseMoveSpeed() {
      LocalPlayer player = player();
      if (player == null) {
         return 0.0;
      }
      double speed = player.getAbilities().getWalkingSpeed() * 2.873;
      MobEffectInstance slowness = player.getEffect(MobEffects.SLOWNESS);
      if (slowness != null) {
         speed /= 1.0 + 0.2 * (slowness.getAmplifier() + 1);
      }
      MobEffectInstance haste = player.getEffect(MobEffects.SPEED);
      if (haste != null) {
         speed *= 1.0 + 0.2 * (haste.getAmplifier() + 1);
      }
      return speed;
   }

   public static void setMoveSpeed(double moveSpeed) {
      LocalPlayer player = player();
      EntityPredictionState state = state(player);
      if (player == null || state == null) {
         return;
      }
      double yaw = getMovementYaw();
      boolean moving = state.rawMoveForward != 0.0F || state.rawMoveStrafe != 0.0F;
      boolean forward = state.rawMoveForward > 0.0F;
      boolean backward = state.rawMoveForward < 0.0F;
      boolean right = state.rawMoveStrafe > 0.0F;
      boolean left = state.rawMoveStrafe < 0.0F;
      boolean strafe = left || right;
      boolean vertical = forward || backward;
      if (!moving) {
         return;
      }
      if (forward && !strafe) {
         yaw += 0.0;
      } else if (backward && !strafe) {
         yaw += 180.0;
      } else if (forward && left) {
         yaw += 45.0;
      } else if (forward) {
         yaw -= 45.0;
      } else if (!vertical && left) {
         yaw += 90.0;
      } else if (!vertical && right) {
         yaw -= 90.0;
      } else if (backward && left) {
         yaw += 135.0;
      } else if (backward) {
         yaw -= 135.0;
      }
      double radians = Math.toRadians(yaw);
      setHorizontalMotion(player, -Math.sin(radians) * moveSpeed, Math.cos(radians) * moveSpeed);
   }

   public static double getDirection(float forward, float strafe, float yaw) {
      if (forward < 0.0F) {
         yaw += 180.0F;
      }
      float multiplier = 1.0F;
      if (forward < 0.0F) {
         multiplier = -0.5F;
      } else if (forward > 0.0F) {
         multiplier = 0.5F;
      }
      if (strafe > 0.0F) {
         yaw -= 90.0F * multiplier;
      }
      if (strafe < 0.0F) {
         yaw += 90.0F * multiplier;
      }
      return Math.toRadians(yaw);
   }

   public static void strafe(float multiplier) {
      strafe(getSpeed(), multiplier);
   }

   public static boolean isNearEdge() {
      LocalPlayer player = player();
      if (player == null || player.level() == null) {
         return false;
      }
      Vec3 motion = player.getDeltaMovement();
      double x = motion.x();
      double z = motion.z();
      double step = 0.05;
      while (x != 0.0 && CollisionUtil.collisions(player.level()).getCollidingBoundingBoxes(player,
         player.getBoundingBox().move(x, -1.0, 0.0)).isEmpty()) {
         if (x < step && x >= -step) {
            x = 0.0;
         } else if (x > 0.0) {
            x -= step;
         } else {
            x += step;
         }
      }
      while (z != 0.0 && CollisionUtil.collisions(player.level()).getCollidingBoundingBoxes(player,
         player.getBoundingBox().move(0.0, -1.0, z)).isEmpty()) {
         if (z < step && z >= -step) {
            z = 0.0;
         } else if (z > 0.0) {
            z -= step;
         } else {
            z += step;
         }
      }
      while (x != 0.0 && z != 0.0 && CollisionUtil.collisions(player.level()).getCollidingBoundingBoxes(player,
         player.getBoundingBox().move(x, -1.0, z)).isEmpty()) {
         if (x < step && x >= -step) {
            x = 0.0;
         } else if (x > 0.0) {
            x -= step;
         } else {
            x += step;
         }
         if (z < step && z >= -step) {
            z = 0.0;
         } else if (z > 0.0) {
            z -= step;
         } else {
            z += step;
         }
      }
      return motion.x() != x || motion.z() != z;
   }

   public static double getJumpMotion() {
      return getJumpMotion(JUMP_MOTION_Y);
   }

   public static void setSpeed(float speed) {
      double direction = getDirection();
      setHorizontalMotion(player(), -Math.sin(direction) * speed, Math.cos(direction) * speed);
   }

   public static double getDirection(float yaw) {
      LocalPlayer player = player();
      EntityPredictionState state = state(player);
      return state == null ? Math.toRadians(yaw)
         : getDirection(state.rawMoveForward, state.rawMoveStrafe, yaw);
   }

   public static float getDirectionDegrees(boolean corrected) {
      return corrected ? (float) Math.toDegrees(getDirection()) : getMovementYaw();
   }

   public static double[] calculateForwardMotion(double speed, float yaw) {
      LocalPlayer player = player();
      EntityPredictionState state = state(player);
      float strafe = 0.0F;
      float forward = state == null ? 0.0F : state.moveForward;
      float magnitude = (float) speed;
      float length = strafe * strafe + forward * forward;
      if (length < 1.0E-4F) {
         return new double[]{0.0, 0.0};
      }
      length = Mth.sqrt(length);
      if (length < 1.0F) {
         length = 1.0F;
      }
      length = magnitude / length;
      strafe *= length;
      forward *= length;
      float sin = Mth.sin(yaw * 3.1415927F / 180.0F);
      float cos = Mth.cos(yaw * 3.1415927F / 180.0F);
      return new double[]{strafe * cos - forward * sin, forward * cos + strafe * sin};
   }

   public static void strafeCurrentSpeed() {
      LocalPlayer player = player();
      EntityPredictionState state = state(player);
      if (player == null || state == null || !isMoving()) {
         return;
      }
      double speed = getSpeed();
      float yaw = getMovementYaw();
      if (state.rawMoveForward < 0.0F) {
         yaw += 180.0F;
      } else {
         float multiplier = 1.0F;
         if (state.rawMoveForward > 0.0F) {
            multiplier = 0.5F;
         }
         if (state.rawMoveStrafe > 0.0F) {
            yaw -= 90.0F * multiplier;
         }
         if (state.rawMoveStrafe < 0.0F) {
            yaw += 90.0F * multiplier;
         }
      }
      double radians = Math.toRadians(yaw);
      setHorizontalMotion(player, -Math.sin(radians) * speed, Math.cos(radians) * speed);
   }

   public static void strafe(double speed) {
      strafe(speed, 1.0F);
   }

   /** Converts strafe/forward input and yaw into the two horizontal motion components. */
   public static double[] calculateMotion(double speed, float strafe, float forward, float yaw) {
      float scaledSpeed = (float) speed;
      float sin = Mth.sin(yaw * 3.1415927F / 180.0F);
      float cos = Mth.cos(yaw * 3.1415927F / 180.0F);
      double x = strafe * scaledSpeed * cos - forward * scaledSpeed * sin;
      double z = forward * scaledSpeed * cos + strafe * scaledSpeed * sin;
      return new double[]{x, z};
   }

   public static void setMotionWithOffset(double offset, double sprintOffset, float yaw) {
      setMotionWithOffsetAndSprint(offset, sprintOffset, yaw, false);
   }

   public static void setEventSpeed(double speed, boolean corrected, EventMoveEntity event) {
      double direction = Math.toRadians(getDirectionDegrees(corrected));
      event.setX(-(Math.sin(direction) * speed));
      event.setZ(Math.cos(direction) * speed);
   }

   public static void setSpeed(float speed, boolean corrected) {
      double direction = Math.toRadians(getDirectionDegrees(corrected));
      setHorizontalMotion(player(), -(Math.sin(direction) * speed), Math.cos(direction) * speed);
   }

   public static void addEventMotion(double speed, boolean corrected, EventMoveEntity event) {
      float radians = getDirectionDegrees(corrected) * 0.017453292F;
      event.setX(event.getX() - Mth.sin(radians) * speed);
      event.setZ(event.getZ() + Mth.cos(radians) * speed);
   }

   public static boolean hasHorizontalMotion() {
      LocalPlayer player = player();
      if (player == null) {
         return false;
      }
      Vec3 motion = player.getDeltaMovement();
      return motion.x() != 0.0 || motion.z() != 0.0;
   }

   public static void strafeEvent(double speed, float multiplier, EventMoveEntity event) {
      if (isMoving()) {
         double added = speed * multiplier;
         double retained = 1.0F - multiplier;
         double direction = getDirection();
         event.setX(event.getX() * retained - Math.sin(direction) * added);
         event.setZ(event.getZ() * retained + Math.cos(direction) * added);
      }
   }

   public static void addMotion(double speed, boolean corrected) {
      float radians = getDirectionDegrees(corrected) * 0.017453292F;
      LocalPlayer player = player();
      if (player != null) {
         Vec3 motion = player.getDeltaMovement();
         setHorizontalMotion(player, motion.x() - Mth.sin(radians) * speed,
            motion.z() + Mth.cos(radians) * speed);
      }
   }

   public static double getSpeed() {
      LocalPlayer player = player();
      if (player == null) {
         return 0.0;
      }
      Vec3 motion = player.getDeltaMovement();
      return Math.sqrt(motion.x() * motion.x() + motion.z() * motion.z());
   }
}
