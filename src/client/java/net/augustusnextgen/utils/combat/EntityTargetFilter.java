package net.augustusnextgen.utils.combat;

import java.util.function.Predicate;
import net.augustusnextgen.settings.options.EntityTargetFilterOption;
import net.augustusnextgen.utils.target.TargetConditionOperator;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class EntityTargetFilter {
   private final EntityTargetFilterOption[] options;
   private Predicate<Entity> predicate;

   private Predicate<Entity> combineAnd(Predicate<Entity> next) {
      return this.predicate == null ? next : this.predicate.and(next);
   }

   private Predicate<Entity> combineOr(Predicate<Entity> next) {
      return this.predicate == null ? next : this.predicate.or(next);
   }

   public Predicate<Entity> getPredicate() {
      return this.predicate;
   }

   public boolean matches(Entity entity) {
      return this.predicate != null && this.predicate.test(entity)
         && (!(entity instanceof Player player) || !CombatTargetUtil.hasProtectionEffect(player));
   }

   public EntityTargetFilterOption[] getOptions() {
      return this.options;
   }

   public EntityTargetFilter(EntityTargetFilterOption[] options) {
      this.options = options;
      for (EntityTargetFilterOption option : options) {
         if (option.operator == TargetConditionOperator.OR) {
            this.predicate = this.combineOr(option::matches);
         } else {
            this.predicate = this.combineAnd(option::matches);
         }
      }
   }
}
