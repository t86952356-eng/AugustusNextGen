package net.augustusnextgen.utils.rotation;

import net.augustusnextgen.utils.math.Vec2d;
import net.augustusnextgen.utils.interfaces.MC;
import net.minecraft.util.Mth;

public class RotationKinematicState implements MC {
   private double yaw;
   private int createdTick;
   private double[] targetYawBounds;
   private Vec2d angularVelocity;
   private double pitch;

   public int getCreatedTick() {
      return this.createdTick;
   }

   public double getYaw() {
      return this.yaw;
   }

   public RotationKinematicState(Vec2d vec2d, double d, double d2) {
      this.yaw = Mth.wrapDegrees(d);
      this.pitch = Mth.clamp(d2, -90.0, 90.0);
      this.angularVelocity = vec2d;
      if (MC.mc.player != null) {
         this.createdTick = MC.mc.player.tickCount;
      }
   }

   public void setTargetYawBounds(double[] doubles) {
      this.targetYawBounds = doubles;
   }

   public double[] getTargetYawBounds() {
      return this.targetYawBounds;
   }

   public void setAngularVelocity(Vec2d vec2d) {
      this.angularVelocity = vec2d;
   }

   public void setAngles(double d, double d2) {
      this.yaw = Mth.wrapDegrees(d);
      this.pitch = d2;
   }

   public double getPitch() {
      return this.pitch;
   }

   public Vec2d getAngularVelocity() {
      return this.angularVelocity;
   }
}
