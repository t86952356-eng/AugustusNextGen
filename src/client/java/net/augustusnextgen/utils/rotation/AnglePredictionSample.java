package net.augustusnextgen.utils.rotation;

import net.minecraft.util.Mth;

public class AnglePredictionSample {
   public double angularSlope;
   public double angularIntercept;
   public double baseAngle;
   public int predictionTicks;
   public double predictedAngle;

   public AnglePredictionSample(double d, double d2, double d3, double d4, int n) {
      this.angularSlope = d;
      this.angularIntercept = d2;
      this.predictedAngle = Mth.wrapDegrees(d3);
      this.baseAngle = d4;
      this.predictionTicks = n;
   }
}
