package net.augustusnextgen.utils.rotation;


public class RotationDeltaCandidate {
   private final float pitchDelta;
   private final float deviation;
   private int hitCount = 0;
   private final float yawDelta;

   public static int incrementHitCount(RotationDeltaCandidate rotationDeltaCandidate) {
      return rotationDeltaCandidate.hitCount++;
   }

   public static double computeRotationDistance(RotationDeltaCandidate rotationDeltaCandidate, Rotation rotation, Rotation rotation2) {
      return rotationDeltaCandidate.distanceBetween(rotation, rotation2);
   }

   private double distanceBetween(Rotation rotation, Rotation rotation2) {
      float f = rotation.yaw - rotation2.yaw;
      float f2 = rotation.pitch - rotation2.pitch;
      return Math.sqrt((double)(f2 * f2 + f * f));
   }

   public float getYawDelta() {
      return this.yawDelta;
   }

   public void setHitCount(int n) {
      this.hitCount = n;
   }

   public float getPitchDelta() {
      return this.pitchDelta;
   }

   public int getHitCount() {
      return this.hitCount;
   }

   public boolean exceedsThreshold(double d, double d2) {
      return (double)Math.abs(this.getYawDelta()) > d && (double)Math.abs(this.getPitchDelta()) > d2;
   }

   public boolean isDeviationBelow(float f) {
      return this.deviation < f;
   }

   public RotationDeltaCandidate(float f, float f2, float f3) {
      this.yawDelta = f;
      this.pitchDelta = f2;
      this.deviation = f3;
   }

   public float computeDistanceToSegment(Rotation rotation, Rotation rotation2, Rotation rotation3) {
      return (float)computeAngleBetweenRotations(new Rotation(rotation3.yaw + this.getYawDelta(), rotation3.pitch + this.getPitchDelta()), rotation, rotation2);
   }

   public double computeHitScore(float f, float f2) {
      return (double)(this.hitCount * 10);
   }

   private static double rotationDistance2D(Rotation first, Rotation second) {
      float yaw = first.yaw - second.yaw;
      float pitch = first.pitch - second.pitch;
      return Math.sqrt((double)(pitch * pitch + yaw * yaw));
   }

   private static double computeAngleBetweenRotations(Rotation first, Rotation second, Rotation third) {
      if (third != null && second != null && first != null
         && !second.equalsRotation(third) && !third.equalsRotation(first) && !second.equalsRotation(first)) {
         double a = rotationDistance2D(second, third);
         double b = rotationDistance2D(first, second);
         double c = rotationDistance2D(first, third);
         if (!(a < 0.25) && !(b < 0.25) && !(c < 0.25)) {
            double angle = Math.acos((a * a + b * b - c * c) / (2.0 * a * b)) * (180.0 / Math.PI);
            return !Double.isFinite(angle) ? 0.0 : (double)((float)angle);
         }
      }
      return 0.0;
   }
}
