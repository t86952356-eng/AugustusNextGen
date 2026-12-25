package net.augustusnextgen.utils.simulation;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class EntityMotionSnapshot {
   public Vec3 prevPrevPos;
   public Vec3 currentPos;
   public float prevRotationYawHead;
   public Vec3 prevPos;
   public boolean sneaking;
   public boolean onGround;

   public EntityMotionSnapshot(LivingEntity entity) {
      EntityPredictionState state = EntityPredictionHistory.get(entity);
      this.currentPos = (Vec3) state.positionHistory.getFromEnd(0);
      this.prevPos = (Vec3) state.positionHistory.getFromEnd(1);
      this.prevPrevPos = (Vec3) state.positionHistory.getFromEnd(2);
      this.onGround = entity.onGround();
      this.sneaking = entity.isShiftKeyDown();
      this.prevRotationYawHead = state.prevRotationYawHead;
   }

   public EntityMotionSnapshot(Vec3 currentPos, Vec3 prevPos, Vec3 prevPrevPos, float previousYaw,
      boolean sneaking, boolean onGround) {
      this.currentPos = currentPos;
      this.prevPos = prevPos;
      this.prevPrevPos = prevPrevPos;
      this.prevRotationYawHead = previousYaw;
      this.sneaking = sneaking;
      this.onGround = onGround;
   }
}
