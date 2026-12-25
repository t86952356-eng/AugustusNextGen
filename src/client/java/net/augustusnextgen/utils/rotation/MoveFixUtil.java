package net.augustusnextgen.utils.rotation;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;

/** Pure rotation/move-fix math shared by the local-player and input hooks. */
public final class MoveFixUtil {
   private MoveFixUtil() {
   }

   /** Equivalent to the legacy atan2 input heading: +X points to yaw -90. */
   public static float getInputHeading(Vec2 input) {
      return (float) (Math.toDegrees(Math.atan2(input.x, input.y)) + 90.0F);
   }

   public static Vec2 rotateContinuous(Vec2 input, float yawDifference) {
      return rotate(input, yawDifference, 1.0F);
   }

   /**
    * Legacy default MoveFix: select one of eight unscaled sector matrices.
    * These are the same boundary conditions and signs as the reference
    * MovementInputFromOptions implementation. In particular, a 45-degree
    * difference maps (x, y) to (x - y, y + x), rather than snapping after a
    * continuous rotation.
    */
   public static Vec2 rotateSector(Vec2 input, float yawDifference) {
      float difference = Mth.wrapDegrees(yawDifference);
      float x = input.x;
      float y = input.y;
      if (difference >= 22.5F && difference < 67.5F) {
         return new Vec2(x - y, y + x);
      } else if (difference >= 67.5F && difference < 112.5F) {
         return new Vec2(-y, x);
      } else if (difference >= 112.5F && difference < 157.5F) {
         return new Vec2(-x - y, x - y);
      } else if (difference >= 157.5F || difference <= -157.5F) {
         return new Vec2(-x, -y);
      } else if (difference > -157.5F && difference <= -112.5F) {
         return new Vec2(-x + y, -y - x);
      } else if (difference > -112.5F && difference <= -67.5F) {
         return new Vec2(y, -x);
      } else if (difference > -67.5F && difference <= -22.5F) {
         return new Vec2(x + y, y - x);
      }
      return new Vec2(x, y);
   }

   public static float updateAngle(float source, float target, float maxDifference) {
      float difference = Mth.wrapDegrees(target - source);
      if (Math.abs(difference) > maxDifference) {
         difference = Math.signum(difference) * maxDifference;
      }
      return Mth.wrapDegrees(source + difference);
   }

   public static float closestDiagonal(float yaw) {
      float wrapped = Mth.wrapDegrees(yaw + 45.0F);
      float quadrant = Mth.floor(wrapped / 90.0F) * 90.0F;
      return Mth.wrapDegrees(quadrant - 45.0F);
   }

   private static Vec2 rotate(Vec2 input, float yawDegrees, float scale) {
      float radians = (float) Math.toRadians(yawDegrees);
      float sin = Mth.sin(radians);
      float cos = Mth.cos(radians);
      float x = input.x * cos - input.y * sin;
      float y = input.y * cos + input.x * sin;
      return new Vec2(x * scale, y * scale);
   }
}
