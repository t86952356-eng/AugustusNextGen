package net.augustusnextgen.utils.combat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.augustusnextgen.utils.interfaces.MC;
import net.augustusnextgen.utils.rotation.Rotation;
import net.augustusnextgen.utils.target.TargetPriorityMetrics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Entity selection pipeline shared by combat modules. */
public final class EntityTargetSelector implements MC {
   private final List<Entity> entities = new ArrayList<>();
   private Predicate<Entity> filter = entity -> true;
   private ToDoubleFunction<Entity> sortKeyExtractor;

   private EntityTargetSelector(Iterable<? extends Entity> entities) {
      Objects.requireNonNull(entities, "entities cannot be null");
      for (Entity entity : entities) {
         if (entity != null) {
            this.entities.add(entity);
         }
      }
   }

   public static EntityTargetSelector of(Iterable<? extends Entity> entities) {
      return new EntityTargetSelector(entities);
   }

   public List<Entity> toList() {
      ArrayList<Entity> result = new ArrayList<>();
      this.forEach(result::add);
      return result;
   }

   public EntityTargetSelector filterFocus() {
      this.filter = this.filter.and(EntityTypeUtil::isFocusedTarget);
      return this;
   }

   public EntityTargetSelector minDistance(double distance) {
      this.filter = this.filter.and(entity -> this.playerDistance(entity) >= distance);
      return this;
   }

   public EntityTargetSelector maxDistance(double distance) {
      this.filter = this.filter.and(entity -> this.playerDistance(entity) <= distance);
      return this;
   }

   public EntityTargetSelector minTicksExisted(int ticks) {
      this.filter = this.filter.and(entity -> entity.tickCount >= ticks);
      return this;
   }

   public EntityTargetSelector maxDeathTime(int ticks) {
      this.filter = this.filter.and(entity -> !(entity instanceof LivingEntity living)
         || living.deathTime <= ticks && entity.tickCount > 1);
      return this;
   }

   public EntityTargetSelector throughWalls(boolean allowed) {
      if (!allowed) {
         this.filter = this.filter.and(entity -> mc.player != null && mc.player.hasLineOfSight(entity));
      }
      return this;
   }

   public EntityTargetSelector withTargetFilter(EntityTargetFilter targetFilter) {
      Objects.requireNonNull(targetFilter, "targets cannot be null");
      this.filter = this.filter.and(targetFilter::matches);
      return this;
   }

   public EntityTargetSelector filter(Predicate<Entity> predicate) {
      this.filter = this.filter.and(Objects.requireNonNull(predicate, "predicate cannot be null"));
      return this;
   }

   public EntityTargetSelector withinFov(double yawFov, double pitchFov) {
      this.filter = this.filter.and(entity -> {
         if (mc.player == null) {
            return false;
         }
         double[] difference = TargetPriorityMetrics.angleDiffToNearestPoint(
            entity, mc.player.getYRot(), mc.player.getXRot());
         return Math.abs(difference[0]) <= yawFov && Math.abs(difference[1]) <= pitchFov;
      });
      return this;
   }

   public EntityTargetSelector withinHitboxFov(double yawFov, double pitchFov) {
      this.filter = this.filter.and(entity -> {
         if (mc.player == null) {
            return false;
         }
         double[] difference = TargetPriorityMetrics.angleDiffToEntityEyes(
            entity, mc.player.getYRot(), mc.player.getXRot());
         return Math.abs(difference[0]) <= yawFov && Math.abs(difference[1]) <= pitchFov;
      });
      return this;
   }

   public EntityTargetSelector sortBy(ToDoubleFunction<Entity> keyExtractor) {
      this.sortKeyExtractor = Objects.requireNonNull(keyExtractor, "sorter cannot be null");
      return this;
   }

   public Optional<Entity> findBest() {
      Comparator<Entity> comparator = this.sortKeyExtractor == null
         ? Comparator.<Entity>comparingDouble(entity -> 0.0)
         : Comparator.comparingDouble(this.sortKeyExtractor);
      return this.streamEntities().min(comparator);
   }

   public void forEach(Consumer<Entity> consumer) {
      Objects.requireNonNull(consumer, "consumer cannot be null");
      if (this.sortKeyExtractor != null) {
         this.streamEntities().sorted(Comparator.comparingDouble(this.sortKeyExtractor)).forEach(consumer);
      } else {
         this.streamEntities().forEach(consumer);
      }
   }

   private java.util.stream.Stream<Entity> streamEntities() {
      LocalPlayer player = mc.player;
      this.filter = this.filter.and(entity -> entity != player && entity.isAlive() && !entity.isSpectator()
         && (!(entity instanceof Player) || !CombatTargetUtil.hasProtectionEffect((Player) entity)));
      return this.entities.stream().filter(this.filter);
   }

   private double playerDistance(Entity entity) {
      return mc.player == null ? Double.MAX_VALUE : mc.player.distanceTo(entity);
   }
}
