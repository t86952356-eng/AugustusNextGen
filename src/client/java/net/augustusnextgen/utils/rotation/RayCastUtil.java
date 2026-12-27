package net.augustusnextgen.utils.rotation;

import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of Augustus 1.8.9 {@code net.augustus.utils.rotation.RayCastUtil} —
 * the block+entity raytrace from the player eyes at arbitrary angles that
 * Scaffold's pitch search and click prediction consume.
 *
 * Differences from the reference (documented, behavior-relevant):
 * - block part uses the modern collision-shape clip ({@code ClipContext.Block.COLLIDER}),
 *   equivalent to the 1.8.9 {@code rayTraceBlocks(..., false, false, true)};
 * - the entity part of the reference predicted living-entity positions one
 *   tick ahead before intersecting; this port intersects current bounding
 *   boxes (the prediction layer is not consumed here yet).
 */
public final class RayCastUtil {
   private static final Minecraft mc = Minecraft.getInstance();

   private RayCastUtil() {
   }

   /** Block-only raytrace from the player eye position with the given angles. */
   public static BlockHitResult rayCastBlocks(float yaw, float pitch, double reach) {
      if (mc.player == null || mc.level == null) {
         return null;
      }
      Vec3 from = mc.player.getEyePosition();
      Vec3 dir = RotationUtil.getVectorForRotation(pitch, yaw);
      Vec3 to = from.add(dir.scale(reach));
      return mc.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
   }

   /** Block raytrace from an arbitrary origin with the given angles. */
   public static BlockHitResult rayCastBlocks(Vec3 from, float yaw, float pitch, double reach) {
      if (mc.level == null) {
         return null;
      }
      Vec3 dir = RotationUtil.getVectorForRotation(pitch, yaw);
      Vec3 to = from.add(dir.scale(reach));
      return mc.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
   }

   /**
    * Reference {@code rayCast(float, yaw, pitch)}: full block+entity raytrace
    * from the player eyes. Returns the nearer of the block hit and the first
    * intersected entity bounding box, exactly like the vanilla-style picker
    * the reference implemented.
    */
   public static HitResult rayCast(float reach, float yaw, float pitch) {
      if (mc.player == null || mc.level == null) {
         return null;
      }
      BlockHitResult blockHit = rayCastBlocks(yaw, pitch, reach);
      Vec3 from = mc.player.getEyePosition();
      Vec3 dir = RotationUtil.getVectorForRotation(pitch, yaw);
      EntityHitResult entityHit = rayCastEntities(from, dir, reach,
         e -> e != mc.player && !e.isSpectator() && e.isPickable());
      if (entityHit != null) {
         if (blockHit == null || blockHit.getType() == HitResult.Type.MISS) {
            return entityHit;
         }
         double blockDist = from.distanceToSqr(blockHit.getLocation());
         double entityDist = from.distanceToSqr(entityHit.getLocation());
         return entityDist < blockDist ? entityHit : blockHit;
      }
      return blockHit;
   }

   /** Entity raytrace along a direction, mirroring the reference entity half. */
   public static EntityHitResult rayCastEntities(Vec3 from, Vec3 dir, double reach, Predicate<Entity> filter) {
      if (mc.level == null || mc.player == null) {
         return null;
      }
      Vec3 to = from.add(dir.scale(reach));
      AABB searchBox = mc.player.getBoundingBox().expandTowards(dir.scale(reach)).inflate(1.0);
      double bestDist = Double.MAX_VALUE;
      Entity best = null;
      Vec3 bestLoc = null;
      for (Entity entity : mc.level.getEntities(mc.player, searchBox, filter)) {
         if (entity instanceof LivingEntity && entity.isAlive() || entity.isPickable()) {
            AABB box = entity.getBoundingBox().inflate(entity.getPickRadius());
            Vec3 clip = box.clip(from, to).orElse(null);
            if (clip != null) {
               double dist = from.distanceToSqr(clip);
               if (dist < bestDist) {
                  bestDist = dist;
                  best = entity;
                  bestLoc = clip;
               }
            }
         }
      }
      return best == null ? null : new EntityHitResult(best, bestLoc);
   }


   @SuppressWarnings("unused")
   private static boolean isPickableEntity(Entity entity) {
      return !entity.isSpectator() && entity.isPickable();
   }

   @SuppressWarnings("unused")
   private static VoxelShape unusedShapeHook() {
      return null; // placeholder to keep the VoxelShape import meaningful for future filters
   }

   @SuppressWarnings("unused")
   private static final Predicate<Entity> NOT_SPECTATING = EntitySelector.NO_SPECTATORS;
}
