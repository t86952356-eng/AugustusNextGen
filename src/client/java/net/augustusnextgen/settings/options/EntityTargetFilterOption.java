package net.augustusnextgen.settings.options;

import java.util.function.BiPredicate;
import net.augustusnextgen.settings.SelectableOption;
import net.augustusnextgen.utils.target.TargetConditionOperator;
import net.minecraft.world.entity.Entity;

public class EntityTargetFilterOption implements SelectableOption {
   private boolean visible = true;
   private boolean selected;
   public final TargetConditionOperator operator;
   private final BiPredicate<Entity, Boolean> predicate;
   private final String name;

   public EntityTargetFilterOption(String name, boolean selected, TargetConditionOperator operator,
      BiPredicate<Entity, Boolean> predicate) {
      this.name = name;
      this.selected = selected;
      this.predicate = predicate;
      this.operator = operator;
   }

   @Override
   public boolean isVisible() {
      return this.visible;
   }

   @Override
   public String getName() {
      return this.name;
   }

   @Override
   public boolean isSelected() {
      return this.selected;
   }

   public boolean matches(Entity entity) {
      return this.predicate.test(entity, this.selected && this.visible);
   }

   @Override
   public void setSelected(boolean selected) {
      this.selected = selected;
   }

   public EntityTargetFilterOption withVisible(boolean visible) {
      this.visible = visible;
      return this;
   }
}
