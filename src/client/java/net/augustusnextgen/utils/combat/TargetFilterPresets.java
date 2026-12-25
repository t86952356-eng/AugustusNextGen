package net.augustusnextgen.utils.combat;

import net.augustusnextgen.settings.options.EntityTargetFilterOption;
import net.augustusnextgen.utils.target.TargetConditionOperator;
import net.augustusnextgen.utils.target.TargetFilterPreset;

public final class TargetFilterPresets {
   private TargetFilterPresets() {
   }

   public static EntityTargetFilter createRenderFilter() {
      return createFilter(new EntityTargetFilterOption[]{
         TargetFilterPreset.MYSELF.createOption(false), TargetFilterPreset.PLAYER.createOption(true),
         TargetFilterPreset.MOB.createOption(true), TargetFilterPreset.ANIMAL.createOption(false),
         TargetFilterPreset.VILLAGER.createOption(true), TargetFilterPreset.ARMOR_STAND.createOption(false),
         TargetFilterPreset.TEAMMATE.createOption(true), TargetFilterPreset.FRIEND.createOption(true),
         TargetFilterPreset.ANTI_BOT.createOption(false), TargetFilterPreset.INVISIBLE.createOption(true),
         TargetFilterPreset.SLEEPING.createOption(true)
      });
   }

   public static EntityTargetFilter createRenderFilterWithSelf() {
      return createFilter(new EntityTargetFilterOption[]{
         TargetFilterPreset.MYSELF.createOption(false).withVisible(true), TargetFilterPreset.PLAYER.createOption(true),
         TargetFilterPreset.MOB.createOption(true), TargetFilterPreset.ANIMAL.createOption(false),
         TargetFilterPreset.VILLAGER.createOption(true), TargetFilterPreset.ARMOR_STAND.createOption(false),
         TargetFilterPreset.TEAMMATE.createOption(true), TargetFilterPreset.FRIEND.createOption(true),
         TargetFilterPreset.ANTI_BOT.createOption(false), TargetFilterPreset.INVISIBLE.createOption(true),
         TargetFilterPreset.SLEEPING.createOption(true)
      });
   }

   public static EntityTargetFilter createFilter(EntityTargetFilterOption[] options) {
      EntityTargetFilterOption[] copy = new EntityTargetFilterOption[options.length];
      TargetConditionOperator previous = TargetConditionOperator.OR;
      for (int i = 0; i < options.length; i++) {
         EntityTargetFilterOption option = options[i];
         if (option.operator == TargetConditionOperator.OR && previous == TargetConditionOperator.AND) {
            throw new RuntimeException("Wrong init order for the targets. Or conditions have to be first!");
         }
         copy[i] = option;
         previous = option.operator;
      }
      return new EntityTargetFilter(copy);
   }

   /** Filters backed by vanilla entities or modules included in this build. */
   public static EntityTargetFilter createCombatFilter() {
      // Friend and AntiBot require their respective gameplay modules, which
      // are not part of the modern-functional BowAimbot test module.
      return createFilter(new EntityTargetFilterOption[]{
         TargetFilterPreset.MYSELF.createOption(false), TargetFilterPreset.PLAYER.createOption(true),
         TargetFilterPreset.MOB.createOption(true), TargetFilterPreset.ANIMAL.createOption(false),
         TargetFilterPreset.VILLAGER.createOption(false), TargetFilterPreset.ARMOR_STAND.createOption(false),
         TargetFilterPreset.TEAMMATE.createOption(false),
         TargetFilterPreset.SHOP.createOption(false),
         TargetFilterPreset.INVISIBLE.createOption(true), TargetFilterPreset.SLEEPING.createOption(true),
         TargetFilterPreset.DEAD.createOption(true)
      });
   }
}
