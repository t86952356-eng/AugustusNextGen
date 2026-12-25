package net.augustusnextgen.utils.rotation;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Tracks a smoothed target position without modifying the entity class. */
public class TargetPositionTracker {
   public double lastPosZ;
   public double offsetX;
   public double lastPosX;
   public double lastPosY;
   public int lastUpdateTick;
   public double offsetY;
   public double trackedPosY;
   public double offsetZ;
   public double trackedPosZ;
   public LivingEntity targetEntity;
   public double trackedPosX;

   public void updateTrackedPosition(double requestedProgress) {
      this.lastUpdateTick = this.targetEntity.tickCount;
      Vec3 current = this.targetEntity.getPosition(1.0F);
      Vec3 previous = this.targetEntity.getPosition(0.0F);
      double progress = requestedProgress;
      double xRatio = (this.trackedPosX - previous.x()) / (current.x() - previous.x());
      double yRatio = (this.trackedPosY - previous.y()) / (current.y() - previous.y());
      double zRatio = (this.trackedPosZ - previous.z()) / (current.z() - previous.z());
      if (!Double.isFinite(xRatio)) xRatio = 0.0;
      if (!Double.isFinite(yRatio)) yRatio = 0.0;
      if (!Double.isFinite(zRatio)) zRatio = 0.0;
      progress = Math.max(progress, Mth.clamp(Math.max(Math.max(Math.max(xRatio, yRatio), zRatio), -0.5), -1.0, 1.0) + Math.random() * 0.1);
      this.lastPosX = this.trackedPosX;
      this.lastPosY = this.trackedPosY;
      this.lastPosZ = this.trackedPosZ;
      this.trackedPosX = Mth.clamp(previous.x() + (current.x() - previous.x()) * progress, current.x() - 1.0, current.x() + 1.0);
      this.trackedPosY = Mth.clamp(previous.y() + (current.y() - previous.y()) * progress, current.y() - 1.0, current.y() + 1.0);
      this.trackedPosZ = Mth.clamp(previous.z() + (current.z() - previous.z()) * progress, current.z() - 1.0, current.z() + 1.0);
      this.lastPosX = current.x();
      this.lastPosY = current.y();
      this.lastPosZ = current.z();
   }

   public Vec3 getLastPosition() {
      return new Vec3(this.lastPosX, this.lastPosY, this.lastPosZ);
   }

   public TargetPositionTracker(LivingEntity entity) {
      this.targetEntity = entity;
      this.trackedPosX = entity.getX();
      this.trackedPosY = entity.getY();
      this.trackedPosZ = entity.getZ();
   }

   public Vec3 getTrackedPosition() {
      return new Vec3(this.trackedPosX, this.trackedPosY, this.trackedPosZ);
   }
}
