package net.augustusnextgen.utils.rotation;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Bounding-box and angle helpers using the modern entity dimension API. */
public final class EntityBoundsUtil {
   private EntityBoundsUtil() {
   }

   public static AABB getEntityBoundingBox(Entity entity, boolean expanded) {
      return getEntityBoundingBoxAt(entity, entity.getPosition(1.0F), expanded);
   }

   public static double getShortestAngleDistance(double first, double second) {
      double distance = Math.abs(first - second) % 360.0;
      return Math.min(distance, 360.0 - distance);
   }

   public static double getSignedAngleDifference(double first, double second) {
      double distance = getShortestAngleDistance(first, second);
      double positive = wrapAngle180(first + distance);
      double negative = wrapAngle180(first - distance);
      if (getShortestAngleDistance(positive, second) > getShortestAngleDistance(negative, second)) {
         distance = -distance;
      }
      return distance;
   }

   public static AABB createBoundingBox(Vec3 position, float border, float width, float height) {
      if (position == null) {
         return null;
      }
      float halfWidth = width / 2.0F;
      return new AABB(
         position.x() - halfWidth - border,
         position.y() - border,
         position.z() - halfWidth - border,
         position.x() + halfWidth + border,
         position.y() + height + border,
         position.z() + halfWidth + border
      );
   }

   public static double wrapAngle180(double angle) {
      return Mth.wrapDegrees(angle);
   }

   /** The old client used a 0.1 block hitbox border for normal entities. */
   public static float getCollisionBorderSize(Entity entity, boolean expanded) {
      if (!expanded || entity instanceof ItemFrame) {
         return 0.0F;
      }
      return entity instanceof Fireball ? 1.0F : 0.1F;
   }

   public static AABB getEntityBoundingBoxAt(Entity entity, Vec3 position, boolean expanded) {
      float border = getCollisionBorderSize(entity, expanded);
      float width = entity.getDimensions(entity.getPose()).width();
      float height = entity.getDimensions(entity.getPose()).height();
      return createBoundingBox(position, border, width, height);
   }

   public static double getShortestSignedAngleDelta(double first, double second) {
      double distance = HitboxAngleUtil.getShortestAngularDistance(first, second);
      double positive = Mth.wrapDegrees(first + distance);
      double negative = Mth.wrapDegrees(first - distance);
      if (HitboxAngleUtil.getShortestAngularDistance(positive, second)
         > HitboxAngleUtil.getShortestAngularDistance(negative, second)) {
         distance = -distance;
      }
      return distance;
   }

   public static AABB createPlayerBoundingBox(Vec3 position, boolean expanded) {
      return createBoundingBox(position, expanded ? 0.1F : 0.0F, 0.6F, 1.8F);
   }
}
