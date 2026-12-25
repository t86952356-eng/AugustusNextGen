package net.augustusnextgen.utils.combat;

import java.util.function.ToDoubleFunction;
import net.augustusnextgen.settings.EnumSettingOption;
import net.augustusnextgen.utils.rotation.Rotation;
import net.augustusnextgen.utils.target.TargetPriorityMetrics;
import net.augustusnextgen.utils.target.TargetSortEvaluator;
import net.minecraft.world.entity.Entity;

/** Modern target ordering modes; lower scores are preferred. */
public enum TargetSortMode implements EnumSettingOption {
   FOV("Fov", (rotation, current, border, switchInRange) -> TargetPriorityMetrics::fovScore),
   SHORT_AIM("ShortAim", (rotation, current, border, switchInRange) ->
      entity -> TargetPriorityMetrics.shortAimScore(entity, rotation, border)),
   SHORT_AIM_SWITCH("ShortAimSwitch", (rotation, current, border, switchInRange) ->
      entity -> TargetPriorityMetrics.shortAimSwitchScore(entity, rotation, border)),
   ULTIMATE_TARGET("UltimateTarget", (rotation, current, border, switchInRange) ->
      entity -> TargetPriorityMetrics.ultimateTargetScore(entity, rotation, current, border, switchInRange)),
   SINGLE_TARGET("SingleTarget", (rotation, current, border, switchInRange) ->
      entity -> TargetPriorityMetrics.singleTargetScore(entity, current)),
   HEALTH("Health", (rotation, current, border, switchInRange) -> TargetPriorityMetrics::healthScore),
   DISTANCE("Distance", (rotation, current, border, switchInRange) -> TargetPriorityMetrics::distanceScore);

   public final TargetSortEvaluator evaluator;
   public final String displayName;

   TargetSortMode(String displayName, TargetSortEvaluator evaluator) {
      this.displayName = displayName;
      this.evaluator = evaluator;
   }

   @Override
   public String getDisplayName() {
      return this.displayName;
   }

   public ToDoubleFunction<Entity> createComparatorKey(Rotation rotation, Entity currentTarget,
      double border, boolean switchOnlyInRange) {
      return this.evaluator.createKeyExtractor(rotation, currentTarget, border, switchOnlyInRange);
   }

   public static TargetSortMode fromDisplayName(String name) {
      for (TargetSortMode mode : values()) {
         if (mode.displayName.equals(name) || mode.name().equals(name)) {
            return mode;
         }
      }
      return DISTANCE;
   }

   public static String[] displayNames() {
      TargetSortMode[] modes = values();
      String[] names = new String[modes.length];
      for (int i = 0; i < modes.length; i++) {
         names[i] = modes[i].displayName;
      }
      return names;
   }
}
