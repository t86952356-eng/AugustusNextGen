package net.augustusnextgen.utils.rotation;

import net.augustusnextgen.utils.math.Vec2d;
import java.util.ArrayList;
import net.minecraft.util.Mth;

public class BezierCurve2D {
   public int durationTicks;
   public double[] targetPitchRange;
   public double[] targetYawRange;
   private double previousProgress;
   private double progress;
   public double speedScale;
   public ArrayList controlPoints = new ArrayList();
   public double targetCenterYaw = 0.0;
   public boolean stationary;

   public Vec2d evaluate(double d) {
      if (this.stationary) {
         return Vec2d.ZERO;
      } else {
         ArrayList list = new ArrayList(this.controlPoints);

         for (ArrayList i = new ArrayList(); list.size() > 1; i = new ArrayList()) {
            Vec2d vec2d = null;

            for (Vec2d vec2d2 : (Iterable<Vec2d>)(list)) {
               if (vec2d != null) {
                  i.add(vec2d.lerp(vec2d2, d));
               }

               vec2d = vec2d2;
            }

            list = i;
         }

         return (Vec2d)list.get(0);
      }
   }

   public void advanceProgress(double d) {
      this.setProgress(Mth.clamp(this.progress + d, 0.0, 1.0));
   }

   public double getPreviousProgress() {
      return this.previousProgress;
   }

   public BezierCurve2D() {
      this.speedScale = 1.0;
      this.stationary = false;
   }

   /**
    * Reference {@code RotationUtil.createBezierCurve(yaw, pitch, yaw2, pitch2,
    * segments, controlScale, maxOrthogonal, duplicateEnd)}: a quadratic curve
    * between the two rotations with a perpendicular control point jittered by
    * controlScale/maxOrthogonal. Ported 1:1 (Vec2d math is identical).
    */
   public static BezierCurve2D createBezierCurve(double fromYaw, double fromPitch, double toYaw, double toPitch,
      int segments, double controlScale, double maxOrthogonal, boolean duplicateEnd) {
      Vec2d from = new Vec2d(Mth.wrapDegrees(fromYaw), Mth.clamp(fromPitch, -90.0, 90.0));
      Vec2d delta = new Vec2d(EntityBoundsUtil.getShortestSignedAngleDelta(from.x, Mth.wrapDegrees(toYaw)), toPitch - from.y);
      Vec2d perpendicular = delta.perpendicular();
      if (delta.length() == 0.0) {
         perpendicular = delta;
      }
      perpendicular = perpendicular.normalize();
      if (!Double.isFinite(perpendicular.x) || !Double.isFinite(perpendicular.y)) {
         perpendicular = new Vec2d(0.0, 0.0);
      }
      double anchor = java.util.concurrent.ThreadLocalRandom.current().nextDouble(0.4, 0.6);
      double orthogonal = Mth.clamp(
         java.util.concurrent.ThreadLocalRandom.current().nextDouble(-1.0, 1.0) * delta.length() * controlScale,
         -maxOrthogonal, maxOrthogonal);
      Vec2d control = delta.scale(anchor).add(perpendicular.scale(orthogonal));
      if (perpendicular.length() == 0.0) {
         control = new Vec2d(0.0, 0.0);
      }
      BezierCurve2D curve = new BezierCurve2D();
      curve.controlPoints.add(from);
      curve.controlPoints.add(control.add(from));
      curve.controlPoints.add(delta.add(from));
      if (duplicateEnd) {
         curve.controlPoints.add(delta.add(from));
      }
      curve.setProgress(1.0 / (double) (segments + 1));
      curve.durationTicks = segments;
      return curve;
   }

   public double getProgress() {
      return this.progress;
   }

   public void setProgress(double d) {
      this.previousProgress = this.progress;
      this.progress = d;
   }
}
