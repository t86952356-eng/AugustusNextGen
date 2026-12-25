package net.augustusnextgen.settings;

import java.util.ArrayList;
import java.util.List;
import net.augustusnextgen.utils.TuplePair;

/** Groups settings created by a composite value without adding another GUI row. */
public class SettingComposite {
   private SettingVisibilityCondition visibilityCondition;
   private final List<TuplePair> childSettings = new ArrayList<>();

   public SettingComposite() {
   }

   public Setting registerSetting(Setting setting) {
      this.childSettings.add(new TuplePair(null, setting));
      SettingVisibilityCondition condition = () -> this.visibilityCondition == null || this.visibilityCondition.isVisible();
      setting.addVisibilityCondition(condition);
      return setting;
   }

   public Setting registerNamedSetting(String name, Setting setting) {
      this.childSettings.add(new TuplePair(name, setting));
      SettingVisibilityCondition condition = () -> this.visibilityCondition == null || this.visibilityCondition.isVisible();
      setting.addVisibilityCondition(condition);
      return setting;
   }

   public SettingComposite withDisplayNamePrefix(String prefix) {
      for (TuplePair pair : this.childSettings) {
         if (pair.getFirst() != null) {
            ((Setting)pair.getSecond()).withDisplayName(prefix + pair.getFirst());
         }
      }
      return this;
   }

   public SettingComposite withVisibility(SettingVisibilityCondition condition) {
      this.visibilityCondition = condition;
      return this;
   }

   public SettingComposite markAllVisualOnly() {
      for (TuplePair pair : this.childSettings) {
         ((Setting)pair.getSecond()).markVisualOnly();
      }
      return this;
   }
}
