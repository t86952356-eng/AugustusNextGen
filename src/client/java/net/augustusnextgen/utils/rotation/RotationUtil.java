package net.augustusnextgen.utils.rotation;

import net.augustusnextgen.settings.RandomizedRangeSettings;
import net.augustusnextgen.utils.math.DefaultRandomGenerator;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Augustus 1.8.9 {@code net.augustus.utils.rotation.RotationUtil} —
 * the angle math Scaffold depends on: shortest-angle stepping, the
 * mouse-sensitivity GCD grid, accelerated yaw/pitch stepping and the
 * Intave-style sine-modulated pitch.
 *
 * Only the functions consumed by Scaffold (and its helpers) were ported;
 * the entity-aiming half of the original utility is combat-side and is not
 * part of this port.
 *
 * GCD facts verified against the decompiled 1.21.11 client
 * ({@code MouseHandler.turnPlayer} + {@code Entity.turn}): the smallest
 * mouse-produced rotation step is {@code 0.15 * (sens*0.6+0.2)^3 * 8} degrees
 * on both axes — the same grid the 1.8.9 client used.
 */
public final class RotationUtil {
   private static final Minecraft mc = Minecraft.getInstance();

   private RotationUtil() {
   }

   public static float wrapAngleTo180(float value) {
      value %= 360.0F;
      if (value > 180.0F) {
         value -= 360.0F;
      }
      if (value < -180.0F) {
         value += 360.0F;
      }
      return value;
   }

   /** Reference {@code updateAngle}: shortest-way step, clamped to maxStep. */
   public static float updateAngle(float current, float target, float maxStep) {
      float delta = wrapAngleTo180(target - current);
      if (delta >= maxStep) {
         delta = maxStep;
      }
      if (delta <= -maxStep) {
         delta = -maxStep;
      }
      return current + delta;
   }

   /** The mouse-sensitivity GCD unit for the current options, in degrees. */
   public static float getSensitivityGcd() {
      float sens = (float) (double) mc.options.sensitivity().get();
      float f = sens * 0.6F + 0.2F;
      return f * f * f * 8.0F;
   }

   /**
    * Reference {@code applyMouseSensitivityFix}: snap the step between prev
    * and target angles onto the mouse GCD grid. The shipped Augustus default
    * is {@code mouseSensMode="Advanced"}, but the mode's
    * {@code rotationHandler.framesPerTick} is initialized to 0 and never
    * written, so the advanced frame-distribution loop never executes and the
    * path degenerates to: yaw steps from the wrapped shortest delta (rounded),
    * pitch steps from the raw delta (truncated). That effective behavior is
    * ported 1:1 here.
    */
   public static Rotation applyGcdFix(float targetYaw, float targetPitch, float prevYaw, float prevPitch) {
      float gcd = getSensitivityGcd();
      int yawSteps = (int) Math.round(6.6666665F * shortestSignedAngleDelta(
         Mth.wrapDegrees(prevYaw), Mth.wrapDegrees(targetYaw)) / gcd);
      int pitchSteps = (int) ((6.6666665F * targetPitch - 6.6666665F * prevPitch) / gcd) * -1;
      float yawDelta = yawSteps * gcd;
      float pitchDelta = pitchSteps * gcd;
      Rotation result = new Rotation();
      result.yaw = prevYaw + yawDelta * 0.15F;
      result.pitch = Mth.clamp(prevPitch - pitchDelta * 0.15F, -90.0F, 90.0F);
      return result;
   }

   public static Rotation applyGcdFix(Rotation rotation, Rotation prev) {
      return applyGcdFix(rotation.yaw, rotation.pitch, prev.yaw, prev.pitch);
   }

   public static Rotation applyGcdFix(float yaw, float pitch, Rotation prev) {
      return applyGcdFix(yaw, pitch, prev.yaw, prev.pitch);
   }

   public static float applyYawGcd(float targetYaw, float prevYaw) {
      return applyGcdFix(targetYaw, 0.0F, prevYaw, 0.0F).yaw;
   }

   public static float applyPitchGcd(float targetPitch, float prevPitch) {
      return applyGcdFix(0.0F, targetPitch, 0.0F, prevPitch).pitch;
   }

   public static float updateYawWithGcd(float prevYaw, float targetYaw, float maxStep) {
      float stepped = updateAngle(prevYaw, targetYaw, maxStep);
      return stepped == prevYaw ? prevYaw : applyYawGcd(stepped, prevYaw);
   }

   /**
    * Reference {@code getRotationsToPos}: angles from the player eye position
    * to a world position, stepped from {@code rotation} by the given speeds,
    * optionally ±1.5° jitter.
    */
   public static Rotation getRotationsToPos(double x, double y, double z, Rotation rotation,
      float yawSpeed, float pitchSpeed, boolean randomize) {
      double dx = x - mc.player.getX();
      double dy = y - (mc.player.getY() + mc.player.getEyeHeight());
      double dz = z - mc.player.getZ();
      float targetYaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI - 90.0);
      float targetPitch = (float) (-(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0 / Math.PI));
      float yaw = updateAngle(rotation.yaw, targetYaw, yawSpeed);
      float pitch = updateAngle(rotation.pitch, targetPitch, pitchSpeed);
      if (randomize) {
         yaw += DefaultRandomGenerator.instance.nextFloat(-1.5F, 1.5F);
         pitch += DefaultRandomGenerator.instance.nextFloat(-1.5F, 1.5F);
      }
      return new Rotation(yaw, pitch);
   }

   /** Raw angles from the eye position to a world position (no stepping). */
   public static float[] getAnglesToPos(double x, double y, double z) {
      double dx = x - mc.player.getX();
      double dy = y - (mc.player.getY() + mc.player.getEyeHeight());
      double dz = z - mc.player.getZ();
      return new float[]{
         (float) (Math.atan2(dz, dx) * 180.0 / Math.PI - 90.0),
         (float) (-(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0 / Math.PI))
      };
   }

   /** Reference {@code isNearCardinalYaw}: within ~12.5° of a cardinal axis. */
   public static boolean isNearCardinalYaw(float yaw) {
      float wrapped = Mth.wrapDegrees(yaw);
      if (wrapped > 77.5 && wrapped < 102.5) {
         return true;
      }
      if (wrapped > 167.5 || wrapped < -167.0F) {
         return true;
      }
      return wrapped < -77.5 && wrapped > -102.5 || wrapped > -12.5 && wrapped < 12.5;
   }

   /** Legacy {@code getVectorForRotation}: direction vector for arbitrary angles. */
   public static Vec3 getVectorForRotation(float pitch, float yaw) {
      float pitchRad = pitch * (float) Math.PI / 180.0F;
      float yawRad = yaw * (float) Math.PI / 180.0F;
      float cosPitch = Mth.cos(pitchRad);
      float sinPitch = Mth.sin(pitchRad);
      float cosYaw = Mth.cos(yawRad);
      float sinYaw = Mth.sin(yawRad);
      return new Vec3(-sinYaw * cosPitch, -sinPitch, cosYaw * cosPitch);
   }

   /**
    * Reference {@code stepYawAccelerated}: step with a speed-plus-acceleration
    * model (accelerating away from the mid-range of the acceleration setting
    * while far from the target, decelerating when close), snapped to the GCD.
    */
   public static float stepYawAccelerated(float speed, float currentYaw, float targetYaw,
      RandomizedRangeSettings acceleration, float lastTickDelta) {
      lastTickDelta = Math.abs(lastTickDelta);
      float accel = (float) acceleration.nextValue();
      double mid = acceleration.getMinValue() + (acceleration.getMaxValue() - acceleration.getMinValue()) / 2.0;
      double remaining = Math.abs((updateAngle(currentYaw, targetYaw, 180.0F) - currentYaw) / Math.max(lastTickDelta, 1.0F));
      double threshold = Math.abs(lastTickDelta / mid);
      float stepped = updateAngle(currentYaw, targetYaw,
         Mth.clamp(Math.abs(lastTickDelta) + (remaining > threshold ? accel : -accel), 0.0F, speed));
      return stepped == currentYaw ? currentYaw : applyYawGcd(stepped, currentYaw);
   }

   /** Reference {@code stepPitchAccelerated}: pitch twin of {@link #stepYawAccelerated}. */
   public static float stepPitchAccelerated(float speed, float currentPitch, float targetPitch,
      RandomizedRangeSettings acceleration, float lastTickDelta) {
      lastTickDelta = Math.abs(lastTickDelta);
      float accel = (float) acceleration.nextValue();
      double mid = acceleration.getMinValue() + (acceleration.getMaxValue() - acceleration.getMinValue()) / 2.0;
      float stepped = updateAngle(currentPitch, targetPitch,
         Mth.clamp(lastTickDelta + (Math.abs((updateAngle(currentPitch, targetPitch, 180.0F) - currentPitch)
            / Math.max(lastTickDelta, 1.0F)) > Math.abs(lastTickDelta / mid) ? accel : -accel), 0.0F, speed));
      return stepped == currentPitch ? currentPitch : applyPitchGcd(stepped, currentPitch);
   }

   /**
    * Reference {@code updatePitchWithIntaveSin}: pitch stepping with the
    * sine-of-yaw modulation Intave heuristics expect, snapped to the GCD.
    */
   public static float updatePitchWithIntaveSin(float speed, float currentPitch, float targetPitch) {
      float stepped = updateAngle(currentPitch, targetPitch, speed);
      if (stepped != targetPitch && mc.player != null) {
         stepped += DefaultRandomGenerator.instance.nextFloat(1.0F, 2.0F)
            * Mth.sin(mc.player.getYRot() * (float) Math.PI);
      }
      return applyPitchGcd(stepped, currentPitch);
   }

   /** Reference {@code stepYawWithGcd}: yaw stepping, GCD-snapped when moving. */
   public static float stepYawWithGcd(float speed, float currentYaw, float targetYaw) {
      float stepped = updateAngle(currentYaw, targetYaw, speed);
      return stepped == currentYaw ? currentYaw : applyYawGcd(stepped, currentYaw);
   }

   /**
    * Records the rotation speeds used by the reference
    * {@code updateLastRotationSpeeds} so the next accelerated step inherits
    * the previous tick's angular velocity.
    */
   public static float updateLastRotationSpeeds(Rotation target, Rotation prev) {
      return Math.abs(wrapAngleTo180(target.yaw - prev.yaw));
   }

   /** Reference {@code captureCurrentKinematicState} equivalent speed probe. */
   public static float lastTickYawSpeed(Rotation prev, Rotation lastTick) {
      return Math.abs(prev.yaw - lastTick.yaw);
   }

   public static double shortestSignedAngleDelta(double from, double to) {
      double delta = (to - from) % 360.0;
      if (delta > 180.0) {
         delta -= 360.0;
      }
      if (delta < -180.0) {
         delta += 360.0;
      }
      return delta;
   }

   public static double shortestAngleDistance(double from, double to) {
      return Math.abs(shortestSignedAngleDelta(from, to));
   }

   public static boolean isRotationStationary(LivingEntity entity) {
      return entity == null || entity.getDeltaMovement().lengthSqr() < 1.0E-6;
   }
}
