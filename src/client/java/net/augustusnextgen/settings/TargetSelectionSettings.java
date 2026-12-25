package net.augustusnextgen.settings;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import net.augustusnextgen.modules.Module;
import net.augustusnextgen.utils.combat.EntityTargetFilter;
import net.augustusnextgen.utils.combat.TargetSortMode;
import net.augustusnextgen.settings.options.EntityTargetFilterOption;
import net.augustusnextgen.utils.rotation.Rotation;
import net.minecraft.world.entity.Entity;

/**
 * Target controls exposed by NewGUI. Each filter option is a real boolean
 * setting; the underlying EntityTargetFilter remains the single predicate
 * used by EntityTargetSelector.
 */
public final class TargetSelectionSettings {
   private final Module module;
   private final EntityTargetFilter targetFilter;
   private final SettingGroup targetsGroup;
   private final StringValue targetSortingSetting;
   private final BooleanValue switchOnlyToTargetsInRange;
   private final Map<String, BooleanValue> targetValues = new LinkedHashMap<>();
   private Entity currentTarget;

   public TargetSelectionSettings(Module module, EntityTargetFilter targetFilter) {
      this.module = module;
      this.targetFilter = targetFilter;
      this.targetsGroup = new SettingGroup(module, "Targets", true);

      for (EntityTargetFilterOption option : targetFilter.getOptions()) {
         if (!option.isVisible()) {
            continue;
         }
         BooleanValue value = new BooleanValue(module, "Target" + option.getName(), option.isSelected(), this.targetsGroup);
         value.withDisplayName(option.getName());
         value.withChangeListener(this::syncFilter);
         this.targetValues.put(option.getName(), value);
      }

      this.targetSortingSetting = new StringValue(module, "TargetSorting", "Distance",
         TargetSortMode.displayNames());
      this.targetSortingSetting.withDisplayName("TargetSorting");
      this.switchOnlyToTargetsInRange = new BooleanValue(module, "SwitchOnlyToTargetsInRange", false);
      this.switchOnlyToTargetsInRange.withDisplayName("SwitchOnlyToTargetsInRange");
      this.switchOnlyToTargetsInRange.withVisibility(() -> this.getTargetSorting() == TargetSortMode.ULTIMATE_TARGET
         && this.targetSortingSetting.isVisible());
      this.syncFilter();
   }

   public TargetSelectionSettings withSorting() {
      // Sorting is created with the settings so it is always available in NewGUI.
      return this;
   }

   public TargetSelectionSettings withTargetsDisplayName(String name) {
      this.targetsGroup.withDisplayName(name);
      return this;
   }

   public TargetSelectionSettings withVisibility(SettingVisibilityCondition condition) {
      this.targetsGroup.withVisibility(condition);
      this.targetSortingSetting.withVisibility(condition);
      this.switchOnlyToTargetsInRange.withVisibility(() -> condition.isVisible()
         && this.getTargetSorting() == TargetSortMode.ULTIMATE_TARGET);
      return this;
   }

   public void setCurrentTarget(Entity entity) {
      this.currentTarget = entity;
   }

   public EntityTargetFilter getTargetFilter() {
      this.syncFilter();
      return this.targetFilter;
   }

   public TargetSortMode getTargetSorting() {
      return TargetSortMode.fromDisplayName(this.targetSortingSetting.getSelectedValue());
   }

   public ToDoubleFunction<Entity> createTargetComparatorKey(Rotation rotation, double border) {
      return this.getTargetSorting().createComparatorKey(rotation, this.currentTarget, border,
         this.switchOnlyToTargetsInRange.getValue());
   }

   private void syncFilter() {
      for (EntityTargetFilterOption option : this.targetFilter.getOptions()) {
         BooleanValue value = this.targetValues.get(option.getName());
         if (value != null) {
            option.setSelected(value.getValue());
         }
      }
   }
}
