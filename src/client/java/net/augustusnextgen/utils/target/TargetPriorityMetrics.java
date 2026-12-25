package net.augustusnextgen.utils.target;

import net.augustusnextgen.utils.interfaces.MC;
import net.augustusnextgen.utils.rotation.EntityBoundsUtil;
import net.augustusnextgen.utils.rotation.Rotation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Target scoring and angle helpers using Minecraft 1.21.11 entity APIs. */
public final class TargetPriorityMetrics implements MC {
   private TargetPriorityMetrics() {
   }

   public static double distanceScore(Entity entity) {
      return mc.player == null || entity == null ? 1_000_000.0 : mc.player.distanceTo(entity);
   }

   public static double healthScore(Entity entity) {
      return entity instanceof LivingEntity living ? living.getHealth() : 1_000_000.0;
   }

   public static double fovScore(Entity entity) {
      if (!(entity instanceof LivingEntity) || mc.player == null) {
         return 1_000_000.0;
      }
      return Math.abs(angleDiffToPos(entity.position(), mc.player.getYRot(), mc.player.getXRot())[0]);
   }

   public static double singleTargetScore(Entity entity, Entity currentTarget) {
      if (!(entity instanceof LivingEntity)) {
         return 1_000_000.0;
      }
      if (currentTarget != null && entity.getId() == currentTarget.getId()) {
         return -1.0;
      }
      if (mc.player == null) {
         return 1_000_000.0;
      }
      return Math.abs(angleDiffToPos(entity.position(), mc.player.getYRot(), mc.player.getXRot())[0]);
   }

   public static double shortAimScore(Entity entity, Rotation rotation, double border) {
      if (!(entity instanceof LivingEntity) || mc.player == null) {
         return 1_000_000.0;
      }
      double[] difference = angleDiffToNearestPoint(entity, rotation.yaw, rotation.pitch);
      double score = Math.sqrt(difference[0] * difference[0] + difference[1] * difference[1]);
      return mc.player.hasLineOfSight(entity) ? score : 11_000.0 + score;
   }

   public static double shortAimSwitchScore(Entity entity, Rotation rotation, double border) {
      if (!(entity instanceof LivingEntity)) {
         return 100_000.0;
      }
      double[] difference = angleDiffToNearestPoint(entity, rotation.yaw, rotation.pitch);
      double score = Math.sqrt(difference[0] * difference[0] + difference[1] * difference[1]);
      if (mc.player != null && mc.player.hasLineOfSight(entity)) {
         return ((entity instanceof LivingEntity living ? living.hurtTime : 0) * 1000.0) + score;
      }
      return 11_000.0 + score;
   }

   public static double ultimateTargetScore(Entity entity, Rotation rotation, Entity currentTarget,
      double border, boolean switchOnlyInRange) {
      if (!(entity instanceof LivingEntity living) || mc.player == null) {
         return 1_000_000.0;
      }
      if (mc.player.hasLineOfSight(entity)) {
         return living.hurtTime * 6.0 + mc.player.distanceTo(entity);
      }
      return switchOnlyInRange && currentTarget != null && entity.getId() == currentTarget.getId()
         ? 1000.0 : 1_000_000.0;
   }

   /** Returns yaw and pitch differences from the local player's eyes. */
   public static double[] angleDiffToEntityEyes(Entity entity, float yaw, float pitch) {
      if (entity == null || mc.player == null) {
         return new double[]{180.0, 180.0};
      }
      return angleDiffToPos(entity.getEyePosition(), yaw, pitch);
   }

   /** Returns yaw and pitch differences to the closest point on the hitbox. */
   public static double[] angleDiffToNearestPoint(Entity entity, float yaw, float pitch) {
      if (entity == null || mc.player == null) {
         return new double[]{180.0, 180.0};
      }
      LocalPlayer player = mc.player;
      AABB box = EntityBoundsUtil.getEntityBoundingBox(entity, true);
      Vec3 eyes = player.getEyePosition();
      Vec3 nearest = new Vec3(
         Mth.clamp(eyes.x(), box.minX, box.maxX),
         Mth.clamp(eyes.y(), box.minY, box.maxY),
         Mth.clamp(eyes.z(), box.minZ, box.maxZ)
      );
      return angleDiffToPos(nearest, yaw, pitch);
   }

   public static double[] angleDiffToPos(Vec3 point, float yaw, float pitch) {
      if (mc.player == null || point == null) {
         return new double[]{180.0, 180.0};
      }
      Vec3 eyes = mc.player.getEyePosition();
      double dx = point.x() - eyes.x();
      double dy = point.y() - eyes.y();
      double dz = point.z() - eyes.z();
      double horizontal = Math.sqrt(dx * dx + dz * dz);
      double targetYaw = Math.toDegrees(Math.atan2(dz, dx)) - 90.0;
      double targetPitch = -Math.toDegrees(Math.atan2(dy, horizontal));
      return new double[]{Mth.wrapDegrees(targetYaw - yaw), targetPitch - pitch};
   }
}
