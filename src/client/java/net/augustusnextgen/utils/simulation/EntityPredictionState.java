package net.augustusnextgen.utils.simulation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.augustusnextgen.utils.BoundedHistoryList;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.phys.Vec3;

/**
 * External counterpart of the fields Augustus added to Entity/EntityLivingBase
 * with mixins. Keeping it beside the entity avoids modifying vanilla classes.
 */
public final class EntityPredictionState {
   public final BoundedHistoryList positionHistory = new BoundedHistoryList(23);
   public final BoundedHistoryList targetPosHistory = new BoundedHistoryList(23);
   public final BoundedHistoryList motionSnapshotHistory = new BoundedHistoryList(23);
   public final BoundedHistoryList tickSnapshotHistory = new BoundedHistoryList(23);
   public final BoundedHistoryList extraSnapshotHistory = new BoundedHistoryList(23);
   public final Map<Packet<?>, Vec3> packetPositionMap = new ConcurrentHashMap<>();

   public double posX;
   public double posY;
   public double posZ;
   public double prevPosX;
   public double prevPosY;
   public double prevPosZ;
   public double lastTickPosX;
   public double lastTickPosY;
   public double lastTickPosZ;
   public double motionX;
   public double motionY;
   public double motionZ;
   public double realPosX;
   public double realPosY;
   public double realPosZ;
   public double predictedPosX;
   public double predictedPosY;
   public double predictedPosZ;
   public double trackedPosX;
   public double trackedPosZ;
   public double trackedPosY;
   public double newPosX;
   public double newPosY;
   public double newPosZ;
   public double serverPosX;
   public double serverPosY;
   public double serverPosZ;
   public double realServerPosX;
   public double realServerPosY;
   public double realServerPosZ;
   public double lastMotionX;
   public double lastMotionY;
   public double lastMotionZ;
   public double newRotationYaw;
   public double newRotationPitch;
   public int realPosRotationIncrements;
   public int newPosRotationIncrements;

   public float rotationYaw;
   public float rotationPitch;
   public float prevRotationYaw;
   public float prevRotationPitch;
   public float rotationYawHead;
   public float prevRotationYawHead;
   public float rotationPitchHead;
   public float prevRotationPitchHead;
   public float width = 0.6F;
   public float height = 1.8F;
   public float stepHeight = 0.6F;
   public float jumpMovementFactor = 0.02F;
   public float jumpUpwardsMotion = 0.42F;
   public float moveForward;
   public float moveStrafe;
   public float rawMoveForward;
   public float rawMoveStrafe;
   public float aiMoveSpeed;
   public float baseMoveSpeed;
   public boolean sneak;
   public boolean jump;

   public boolean onGround;
   public boolean isSneaking;
   public boolean isSprinting;
   public boolean isCollidedHorizontally;
   public boolean isCollidedVertically;
   public boolean isRiding;
   public boolean isUsingItem;
   public boolean isDead;

   public Vec3 interpolatedServerPos = Vec3.ZERO;
   public Vec3 prevInterpolatedServerPos = Vec3.ZERO;
}
