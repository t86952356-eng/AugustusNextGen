package net.augustusnextgen.viaversion;

/** Protocol-independent motion threshold used by the ported physics code. */
public final class ViaAugustus {
   private static volatile double motionZeroThreshold = 0.005;

   private ViaAugustus() {
   }

   public static double getMotionZeroThreshold() {
      return motionZeroThreshold;
   }

   public static void setMotionZeroThreshold(double threshold) {
      motionZeroThreshold = threshold;
   }
}
