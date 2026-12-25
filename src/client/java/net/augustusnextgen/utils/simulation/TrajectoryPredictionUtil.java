package net.augustusnextgen.utils.simulation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Target trajectory prediction for the modern bow module.
 *
 * The external EntityPredictionHistory supplies a short position history;
 * constant-velocity extrapolation is used beyond the recorded samples. This
 * class intentionally exposes only the target-prediction operations needed
 * by BowAimbot, not the legacy player/prediction-provider API.
 */
public final class TrajectoryPredictionUtil {
   private TrajectoryPredictionUtil() {
   }

   public static Vec3 predictTargetPosition(LocalPlayer player, LivingEntity entity, int targetTick) {
      if (player == null || entity == null) {
         return Vec3.ZERO;
      }
      int ticks = Math.max(0, targetTick - player.tickCount);
      return entity.getPosition(1.0F).add(estimateVelocity(entity).scale(ticks));
   }

   public static ArrayList<Vec3> predictTargetPositions(LocalPlayer player, LivingEntity entity,
      int startTick, int endTick) {
      return predictTargetPositions(player, entity, startTick, endTick, true);
   }

   public static ArrayList<Vec3> predictTargetPositions(LocalPlayer player, LivingEntity entity,
      int startTick, int endTick, boolean useHistory) {
      Objects.requireNonNull(player, "player");
      Objects.requireNonNull(entity, "entity");
      int ticks = Math.max(0, endTick - startTick);
      Vec3 velocity = useHistory ? estimateVelocity(entity) : entity.getDeltaMovement();
      Vec3 start = entity.getPosition(1.0F);
      ArrayList<Vec3> positions = new ArrayList<>(ticks + 1);
      for (int tick = 0; tick <= ticks; tick++) {
         positions.add(start.add(velocity.scale(tick)));
      }
      return positions;
   }

   public static Vec3 getClampedPosition(List<Vec3> positions, int tick) {
      Objects.requireNonNull(positions, "positions");
      if (positions.isEmpty()) {
         throw new IllegalArgumentException("positions cannot be empty");
      }
      if (tick < 0) {
         return positions.get(0);
      }
      return positions.get(Math.min(tick, positions.size() - 1));
   }

   private static Vec3 estimateVelocity(LivingEntity entity) {
      EntityPredictionState state = EntityPredictionHistory.get(entity);
      if (state.positionHistory.size() >= 2) {
         Vec3 latest = (Vec3) state.positionHistory.getFromEnd(0);
         Vec3 previous = (Vec3) state.positionHistory.getFromEnd(1);
         Vec3 estimated = latest.subtract(previous);
         if (estimated.lengthSqr() > 1.0E-8 && estimated.lengthSqr() < 25.0) {
            return estimated;
         }
      }
      return entity.getDeltaMovement();
   }
}
