package net.augustusnextgen.utils.simulation;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/** Immutable input/position sample used by the prediction utilities. */
public class PlayerTickSnapshot {
   public float pitch;
   public float moveStrafe;
   public float moveForward;
   public boolean sneaking;
   public Vec3 position;
   public boolean onGround;
   public float aiMoveSpeed;
   public boolean sprinting;
   public Vec3 motion;
   public int ticksExisted;
   public AABB boundingBox;
   public boolean jumping;
   public float yaw;

   private PlayerTickSnapshot() {
   }

   public PlayerTickSnapshot(LocalPlayer player) {
      this.position = player.getPosition(1.0F);
      this.motion = player.getDeltaMovement();
      this.yaw = player.getYRot();
      this.pitch = player.getXRot();
      Vec2 move = player.input == null ? Vec2.ZERO : player.input.getMoveVector();
      this.moveStrafe = move.x;
      this.moveForward = move.y;
      this.onGround = player.onGround();
      this.sprinting = player.isSprinting();
      this.sneaking = player.input != null && player.input.keyPresses != null && player.input.keyPresses.shift();
      this.jumping = player.input != null && player.input.keyPresses != null && player.input.keyPresses.jump();
      this.ticksExisted = player.tickCount;
      this.aiMoveSpeed = player.getAttributes() != null && player.getAttributes().hasAttribute(Attributes.MOVEMENT_SPEED)
         ? (float) player.getAttributeValue(Attributes.MOVEMENT_SPEED) : 0.0F;
      this.boundingBox = player.getBoundingBox();
   }

   public PlayerTickSnapshot(Vec3 position, int tick) {
      this.position = position;
      this.ticksExisted = tick;
   }
}
