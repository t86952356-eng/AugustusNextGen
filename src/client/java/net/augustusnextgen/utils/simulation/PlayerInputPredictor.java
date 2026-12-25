package net.augustusnextgen.utils.simulation;

import java.util.HashMap;
import java.util.Map;
import net.augustusnextgen.utils.CollisionUtil;
import net.augustusnextgen.utils.interfaces.MC;
import net.augustusnextgen.utils.math.FastTrigTable;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Estimates player input from the same external position history as the movement predictor. */
public final class PlayerInputPredictor implements MC {
   public PlayerInputPredictor() {
   }

   public static boolean isLikelyOnGround(LivingEntity entity) {
      if (entity == null || mc.level == null) {
         return false;
      }
      EntityPredictionState state = EntityPredictionHistory.get(entity);
      double vertical = state.realPosY - state.predictedPosY - 0.08;
      vertical *= 0.9800000190734863;
      double horizontalX = state.realPosX - state.predictedPosX;
      double horizontalZ = state.realPosZ - state.predictedPosZ;
      float halfWidth = state.width / 2.0F;
      AABB box = new AABB(
         state.realPosX - halfWidth,
         state.realPosY,
         state.realPosZ - halfWidth,
         state.realPosX + halfWidth,
         state.realPosY + state.height,
         state.realPosZ + halfWidth
      );
      double oldVertical = vertical;
      for (AABB collision : CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity,
         box.move(horizontalX, vertical, horizontalZ))) {
         vertical = CollisionUtil.calculateYOffset(collision, box, vertical);
      }
      box = box.move(0.0, vertical, 0.0);
      return oldVertical != vertical && oldVertical < 0.0 || vertical == oldVertical;
   }

   public static Vec3 estimateMovementInput(AbstractClientPlayer clientPlayer) {
      if (clientPlayer == null || EntityMovementPredictor.hasInvalidPositionHistory(clientPlayer)) {
         return null;
      }
      EntityPredictionState state = EntityPredictionHistory.get(clientPlayer);
      HashMap<Vec3, Vec3> candidates = computeCandidateVelocities(clientPlayer, 0.2F);
      Vec3 expected = new Vec3(
         Mth.clamp(state.realPosX - state.predictedPosX, -20.0, 20.0),
         Mth.clamp(state.posY - state.lastTickPosY, -20.0, 20.0),
         Mth.clamp(state.realPosY - state.predictedPosY, -20.0, 20.0)
      );
      double bestDistance = Double.MAX_VALUE;
      Vec3 bestInput = null;
      for (Map.Entry<Vec3, Vec3> entry : candidates.entrySet()) {
         double distance = CollisionUtil.distanceToXZ(entry.getKey(), expected);
         if (distance < bestDistance) {
            bestDistance = distance;
            bestInput = entry.getValue();
         }
      }
      if (bestInput == null) {
         System.err.println("Unable to estimate player input from the prediction history.");
      }
      return bestInput;
   }

   public static Vec3 normalizeMoveInput(AbstractClientPlayer clientPlayer, Vec3 input) {
      if (clientPlayer == null || input == null) {
         return Vec3.ZERO;
      }
      float x;
      float z;
      if (clientPlayer.isShiftKeyDown()) {
         x = (float) (input.x() * 0.30000001192092896);
         z = (float) (input.z() * 0.30000001192092896);
      } else {
         x = Mth.clamp((float) Math.round(input.x()), -1.0F, 1.0F);
         z = Mth.clamp((float) Math.round(input.z()), -1.0F, 1.0F);
      }
      if (clientPlayer.isUsingItem()) {
         x *= 0.2F;
         z *= 0.2F;
      }
      Vec3 normalized = new Vec3(x, 0.0, z).scale(0.9800000190734863);
      normalized = new Vec3((float) normalized.x(), (float) normalized.y(), (float) normalized.z());
      if (normalized.lengthSqr() > 1.0) {
         normalized = normalized.normalize();
      }
      return normalized;
   }

   public static Vec3 rotateInputVector(Vec3 input, float scale, float yaw) {
      float sin = FastTrigTable.sin(yaw * 0.017453292F);
      float cos = FastTrigTable.cos(yaw * 0.017453292F);
      double x = input.x() * cos - input.z() * sin;
      double z = input.z() * cos + input.x() * sin;
      return new Vec3(x * scale, 0.0, z * scale);
   }

   public static HashMap<Vec3, Vec3> computeCandidateVelocities(AbstractClientPlayer clientPlayer, float scale) {
      HashMap<Vec3, Vec3> candidates = new HashMap<>();
      for (int x = -1; x <= 1; x++) {
         for (int z = -1; z <= 1; z++) {
            Vec3 input = new Vec3(x, 0.0, z);
            candidates.put(rotateInputVector(normalizeMoveInput(clientPlayer, input), scale,
               clientPlayer == null ? 0.0F : clientPlayer.getYRot()), input);
         }
      }
      return candidates;
   }
}
