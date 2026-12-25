package net.augustusnextgen.utils.rotation;

import java.util.concurrent.ThreadLocalRandom;
import net.augustusnextgen.modules.Module;
import net.augustusnextgen.settings.BooleanValue;
import net.augustusnextgen.settings.DoubleValue;
import net.augustusnextgen.settings.RandomizedRangeSettings;
import net.augustusnextgen.settings.SettingGroup;
import net.augustusnextgen.settings.StringValue;
import net.minecraft.util.Mth;

/**
 * Compact modern rotation stepping engine.
 *
 * The original UNoise3 noise layers are not copied as inert settings. The
 * four mode names remain useful here: Independent and Linear step directly,
 * Curve adds a sinusoidal perpendicular component, and Advanced applies
 * distance/acceleration scaling. This is functional rotation control, not a
 * claim of byte-for-byte UNoise3 parity.
 */
public final class RotationEngine {
   private final StringValue rotationEngineMode;
   private final RandomizedRangeSettings yawSpeed;
   private final RandomizedRangeSettings pitchSpeed;
   private final RandomizedRangeSettings yawAcceleration;
   private final RandomizedRangeSettings pitchAcceleration;
   private final RandomizedRangeSettings randomStrength;
   private final BooleanValue randomizeOnlyWhileRotating;
   private final BooleanValue betterAcceleration;
   private final DoubleValue interval;
   private final DoubleValue amplitude;
   private final DoubleValue frequency;
   private int curveTicks;

   public RotationEngine(Module module, SettingGroup group) {
      this.rotationEngineMode = new StringValue(module, "RotationEngineMode", "Independent",
         new String[]{"Independent", "Linear", "Curve", "Advanced"}, group);
      this.rotationEngineMode.withDisplayName("Mode");

      this.yawSpeed = createRange(module, group, "RotationEngineYawSpeed", "YawSpeed", 15.0, 20.0, 0.0, 180.0, 1);
      this.pitchSpeed = createRange(module, group, "RotationEnginePitchSpeed", "PitchSpeed", 15.0, 20.0, 0.0, 180.0, 1);
      this.yawAcceleration = createRange(module, group, "RotationEngineYawAcceleration", "YawAcceleration", 5.0, 10.0, 0.0, 180.0, 1);
      this.pitchAcceleration = createRange(module, group, "RotationEnginePitchAcceleration", "PitchAcceleration", 5.0, 10.0, 0.0, 180.0, 1);
      this.randomStrength = createRange(module, group, "RotationEngineRandomStrength", "RandomStrength", 0.0, 0.5, 0.0, 4.0, 2);

      this.randomizeOnlyWhileRotating = new BooleanValue(module, "RotationEngineRandomizeOnlyWhileRotating", true, group);
      this.randomizeOnlyWhileRotating.withDisplayName("RandomizeOnlyAtRotating");
      this.randomizeOnlyWhileRotating.visibleWhen(() -> !this.isCurve());
      this.betterAcceleration = new BooleanValue(module, "RotationEngineBetterAcceleration", false, group);
      this.betterAcceleration.withDisplayName("BetterAcceleration");
      this.betterAcceleration.visibleWhen(this::isAdvanced);

      this.interval = new DoubleValue(module, "RotationEngineInterval", 7.0, 1.0, 20.0, 0, group).named("Interval");
      this.interval.visibleWhen(this::isCurve);
      this.amplitude = new DoubleValue(module, "RotationEngineAmplitude", 1.0, 0.1, 5.0, 2, group).named("Amplitude");
      this.amplitude.visibleWhen(this::isCurve);
      this.frequency = new DoubleValue(module, "RotationEngineFrequency", 1.0, 1.0, 8.0, 0, group).named("Frequency");
      this.frequency.visibleWhen(this::isCurve);
   }

   private static RandomizedRangeSettings createRange(Module module, SettingGroup group, String name,
      String prefix, double defaultMin, double defaultMax, double min, double max, int decimals) {
      RandomizedRangeSettings setting = new RandomizedRangeSettings(
         module, name, defaultMin, defaultMax, min, max, decimals, group);
      setting.withoutNotInARow();
      setting.withDisplayNamePrefix(prefix);
      return setting;
   }

   public Rotation rotateTowards(float targetYaw, float targetPitch, Rotation current) {
      Rotation start = current == null ? new Rotation() : new Rotation(current);
      float wrappedTargetYaw = start.yaw + Mth.wrapDegrees(targetYaw - start.yaw);
      float wrappedTargetPitch = Mth.clamp(targetPitch, -90.0F, 90.0F);
      float yawStep = (float) this.yawSpeed.nextValue(true);
      float pitchStep = (float) this.pitchSpeed.nextValue(true);

      Rotation result;
      if (this.isLinear()) {
         result = linear(start, wrappedTargetYaw, wrappedTargetPitch, yawStep, pitchStep);
      } else if (this.isCurve()) {
         result = curved(start, wrappedTargetYaw, wrappedTargetPitch, yawStep, pitchStep);
      } else if (this.isAdvanced()) {
         result = advanced(start, wrappedTargetYaw, wrappedTargetPitch, yawStep, pitchStep);
      } else {
         result = independent(start, wrappedTargetYaw, wrappedTargetPitch, yawStep, pitchStep, 1.0);
      }

      return this.applyRandomJitter(result, wrappedTargetYaw, wrappedTargetPitch);
   }

   private Rotation independent(Rotation start, float targetYaw, float targetPitch,
      float yawStep, float pitchStep, double acceleration) {
      float yaw = start.yaw + approachDelta(targetYaw - start.yaw, yawStep * acceleration);
      float pitch = start.pitch + approachDelta(targetPitch - start.pitch, pitchStep * acceleration);
      return new Rotation(Mth.wrapDegrees(yaw), Mth.clamp(pitch, -90.0F, 90.0F));
   }

   private Rotation linear(Rotation start, float targetYaw, float targetPitch, float yawStep, float pitchStep) {
      double deltaYaw = targetYaw - start.yaw;
      double deltaPitch = targetPitch - start.pitch;
      double distance = Math.sqrt(deltaYaw * deltaYaw + deltaPitch * deltaPitch);
      double maxStep = Math.min(yawStep, pitchStep);
      if (distance < 1.0E-5 || maxStep <= 0.0) {
         return new Rotation(start);
      }
      double step = Math.min(distance, maxStep);
      float yaw = (float) (start.yaw + deltaYaw / distance * step);
      float pitch = (float) (start.pitch + deltaPitch / distance * step);
      return new Rotation(Mth.wrapDegrees(yaw), Mth.clamp(pitch, -90.0F, 90.0F));
   }

   private Rotation curved(Rotation start, float targetYaw, float targetPitch, float yawStep, float pitchStep) {
      double deltaYaw = targetYaw - start.yaw;
      double deltaPitch = targetPitch - start.pitch;
      double distance = Math.sqrt(deltaYaw * deltaYaw + deltaPitch * deltaPitch);
      if (distance < 1.0E-5) {
         this.curveTicks = 0;
         return new Rotation(start);
      }
      double maxStep = Math.min(yawStep, pitchStep);
      double step = Math.min(distance, Math.max(0.01, maxStep));
      double progress = step / distance;
      double wave = Math.sin(this.curveTicks * Math.max(0.1, this.frequency.getValue()))
         * this.amplitude.getValue() * Math.min(1.0, distance / 20.0);
      double perpendicularYaw = -deltaPitch / distance;
      double perpendicularPitch = deltaYaw / distance;
      float yaw = (float) (start.yaw + deltaYaw * progress + perpendicularYaw * wave);
      float pitch = (float) (start.pitch + deltaPitch * progress + perpendicularPitch * wave);
      this.curveTicks = (this.curveTicks + 1) % Math.max(1, (int) this.interval.getValue());
      return new Rotation(Mth.wrapDegrees(yaw), Mth.clamp(pitch, -90.0F, 90.0F));
   }

   private Rotation advanced(Rotation start, float targetYaw, float targetPitch, float yawStep, float pitchStep) {
      double distance = Math.abs(targetYaw - start.yaw) + Math.abs(targetPitch - start.pitch);
      double yawAcceleration = this.yawAcceleration.nextValue(true) / 10.0;
      double pitchAcceleration = this.pitchAcceleration.nextValue(true) / 10.0;
      double yawFactor = 1.0 + distance / 180.0 * yawAcceleration;
      double pitchFactor = 1.0 + distance / 180.0 * pitchAcceleration;
      if (this.betterAcceleration.getValue()) {
         yawFactor = Math.min(3.0, yawFactor * 1.25);
         pitchFactor = Math.min(3.0, pitchFactor * 1.25);
      }
      Rotation yawResult = independent(start, targetYaw, start.pitch, yawStep, pitchStep, yawFactor);
      return independent(yawResult, yawResult.yaw, targetPitch, yawStep, pitchStep, pitchFactor);
   }

   private Rotation applyRandomJitter(Rotation result, float targetYaw, float targetPitch) {
      double strength = this.randomStrength.nextValue(true);
      if (strength <= 0.0) {
         return result;
      }
      boolean rotating = Math.abs(targetYaw - result.yaw) > 0.16 || Math.abs(targetPitch - result.pitch) > 0.16;
      if (this.randomizeOnlyWhileRotating.getValue() && !rotating) {
         return result;
      }
      ThreadLocalRandom random = ThreadLocalRandom.current();
      result.yaw = Mth.wrapDegrees(result.yaw + (float) random.nextDouble(-strength, strength));
      result.pitch = Mth.clamp(result.pitch + (float) random.nextDouble(-strength, strength), -90.0F, 90.0F);
      return result;
   }

   private static float approachDelta(float delta, double maxStep) {
      if (Math.abs(delta) <= maxStep) {
         return delta;
      }
      return (float) Math.copySign(maxStep, delta);
   }

   private boolean isLinear() {
      return "Linear".equals(this.rotationEngineMode.getSelectedValue());
   }

   private boolean isCurve() {
      return "Curve".equals(this.rotationEngineMode.getSelectedValue());
   }

   private boolean isAdvanced() {
      return "Advanced".equals(this.rotationEngineMode.getSelectedValue());
   }

   public void reset() {
      this.curveTicks = 0;
   }
}
