package net.augustusnextgen.utils.simulation;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.augustusnextgen.AugustusNextGen;
import net.augustusnextgen.utils.rotation.EntityBoundsUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Registry and tick synchronization for {@link EntityPredictionState}. */
public final class EntityPredictionHistory {
   private static final Map<Integer, EntityPredictionState> STATES = new ConcurrentHashMap<>();
   private static final Set<Integer> FAILED_ENTITIES = ConcurrentHashMap.newKeySet();

   private EntityPredictionHistory() {
   }

   public static EntityPredictionState get(Entity entity) {
      if (entity == null) {
         throw new IllegalArgumentException("entity");
      }
      return STATES.computeIfAbsent(entity.getId(), ignored -> new EntityPredictionState());
   }

   public static EntityPredictionState get(int entityId) {
      return STATES.computeIfAbsent(entityId, ignored -> new EntityPredictionState());
   }

   /** Records the current vanilla state once per client tick. */
   public static void tick(Minecraft minecraft) {
      if (minecraft.level == null) {
         return;
      }
      for (Entity entity : minecraft.level.entitiesForRendering()) {
         if (entity != minecraft.player) {
            try {
               record(entity);
               FAILED_ENTITIES.remove(entity.getId());
            } catch (Throwable t) {
               logPredictionFailure(entity, t);
            }
         }
      }
      if (minecraft.player != null) {
         try {
            recordPlayer(minecraft.player);
            FAILED_ENTITIES.remove(minecraft.player.getId());
         } catch (Throwable t) {
            logPredictionFailure(minecraft.player, t);
         }
      }
   }

   private static void logPredictionFailure(Entity entity, Throwable failure) {
      // Keep trying on later ticks, but do not flood the Android/FCL log with
      // the same broken entity every frame.
      if (FAILED_ENTITIES.add(entity.getId())) {
         AugustusNextGen.LOGGER.error("Entity prediction record failed for entity id={}", entity.getId(), failure);
      }
   }

   public static void record(Entity entity) {
      EntityPredictionState state = get(entity);
      Vec3 position = entity.getPosition(1.0F);
      state.posX = entity.getX();
      state.posY = entity.getY();
      state.posZ = entity.getZ();
      state.prevPosX = entity.xOld;
      state.prevPosY = entity.yOld;
      state.prevPosZ = entity.zOld;
      state.lastTickPosX = entity.xOld;
      state.lastTickPosY = entity.yOld;
      state.lastTickPosZ = entity.zOld;
      Vec3 motion = entity.getDeltaMovement();
      state.motionX = motion.x();
      state.motionY = motion.y();
      state.motionZ = motion.z();
      state.rotationYaw = entity.getYRot();
      state.rotationPitch = entity.getXRot();
      state.prevRotationYaw = entity.yRotO;
      state.prevRotationPitch = entity.xRotO;
      state.width = entity.getBbWidth();
      state.height = entity.getBbHeight();
      state.stepHeight = entity.maxUpStep();
      state.onGround = entity.onGround();
      state.isSneaking = entity.isShiftKeyDown();
      state.isSprinting = entity.isSprinting();
      state.isCollidedHorizontally = entity.horizontalCollision;
      state.isCollidedVertically = entity.verticalCollision;
      state.isRiding = entity.isPassenger();
      state.isDead = !entity.isAlive();
      if (entity instanceof LivingEntity living) {
         state.rotationYawHead = living.getYHeadRot();
         state.prevRotationYawHead = living.yHeadRotO;
         state.rotationPitchHead = living.getXRot();
         state.prevRotationPitchHead = living.xRotO;
         state.isUsingItem = living.isUsingItem();
         state.jumpMovementFactor = living.getSpeed();
         state.jumpUpwardsMotion = living.getJumpBoostPower();
         state.aiMoveSpeed = living.getSpeed();
         state.baseMoveSpeed = getMovementSpeed(living);
         state.isDead = living.isDeadOrDying();
         if (entity instanceof LocalPlayer player) {
            state.moveForward = player.input == null ? 0.0F : player.input.getMoveVector().y;
            state.moveStrafe = player.input == null ? 0.0F : player.input.getMoveVector().x;
            state.rawMoveForward = player.input == null || player.input.keyPresses == null ? 0.0F
               : (player.input.keyPresses.forward() ? 1.0F : 0.0F) - (player.input.keyPresses.backward() ? 1.0F : 0.0F);
            state.rawMoveStrafe = player.input == null || player.input.keyPresses == null ? 0.0F
               : (player.input.keyPresses.right() ? 1.0F : 0.0F) - (player.input.keyPresses.left() ? 1.0F : 0.0F);
            state.sneak = player.input != null && player.input.keyPresses != null && player.input.keyPresses.shift();
            state.jump = player.input != null && player.input.keyPresses != null && player.input.keyPresses.jump();
         }
      }
      state.positionHistory.add(position);
      if (entity instanceof LivingEntity && entity.tickCount > 5 && state.positionHistory.size() >= 3) {
         state.motionSnapshotHistory.add(new EntityMotionSnapshot((LivingEntity) entity));
      }
   }

   private static float getMovementSpeed(LivingEntity living) {
      return living.getAttributes() != null && living.getAttributes().hasAttribute(Attributes.MOVEMENT_SPEED)
         ? (float) living.getAttributeValue(Attributes.MOVEMENT_SPEED) : 0.0F;
   }

   public static void recordPlayer(LocalPlayer player) {
      record(player);
      EntityPredictionState state = get(player);
      state.extraSnapshotHistory.add(new PlayerTickSnapshot(player));
   }

   public static void recordServerPosition(Entity entity, Vec3 position) {
      EntityPredictionState state = get(entity);
      state.realPosX = position.x();
      state.realPosY = position.y();
      state.realPosZ = position.z();
      state.serverPosX = position.x() * 32.0;
      state.serverPosY = position.y() * 32.0;
      state.serverPosZ = position.z() * 32.0;
      state.realServerPosX = position.x() * 32.0;
      state.realServerPosY = position.y() * 32.0;
      state.realServerPosZ = position.z() * 32.0;
      state.interpolatedServerPos = state.predictedPosX == 0.0 && state.predictedPosY == 0.0
         && state.predictedPosZ == 0.0 ? position : state.interpolatedServerPos;
      state.predictedPosX = state.realPosX;
      state.predictedPosY = state.realPosY;
      state.predictedPosZ = state.realPosZ;
      state.realPosRotationIncrements = 3;
   }

   public static float collisionBorderSize(Entity entity) {
      return EntityBoundsUtil.getCollisionBorderSize(entity, true);
   }

   public static void clear() {
      STATES.clear();
      FAILED_ENTITIES.clear();
   }
}
