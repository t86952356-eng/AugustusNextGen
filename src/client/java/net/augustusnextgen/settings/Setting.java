package net.augustusnextgen.settings;

import java.util.ArrayList;
import net.augustusnextgen.modules.AbstractFeature;
import net.augustusnextgen.modules.Categorys;
import net.augustusnextgen.modules.Module;

/**
 * Lean port of Augustus' Setting: identity, visibility, change listeners
 * and group/module registration. Classic-ClickGui rendering, translations
 * and config (de)serialization live outside this phase; the NewGUI talks
 * only to this value-level API.
 */
public abstract class Setting extends AbstractFeature {

   public SettingVisibilityCondition visibilityCondition;
   public SettingChangeListener changeListener;
   public SettingChangeListener userChangeListener;

   private String displayName;
   private String description = "";
   private String translatedName = "";
   private boolean cachedVisible;
   private boolean visualOnly;
   private final SettingGroup parentGroup;

   public Setting(Module module, SettingGroup group, String str) {
      this(module, group, str, true);
   }

   public Setting(Module module, SettingGroup group, String str, boolean register) {
      super(module, str);
      this.displayName = str;
      this.parentGroup = group;
      if (module != null && register) {
         ArrayList list = group != null ? group.getChildren() : module.getSettings();
         list.removeIf(obj -> obj instanceof Setting && ((Setting)obj).getName().equals(this.getName()));
         list.add(this);
         this.visualOnly = module.getCategorys() == Categorys.RENDER || module.getCategorys() == Categorys.FUN;
      }
   }

   public String getDisplayName() {
      return this.translatedName.isEmpty() ? this.displayName : this.translatedName;
   }

   public Setting withDisplayName(String str) {
      this.displayName = str;
      return this;
   }

   public void setDisplayName(String str) {
      this.displayName = str;
   }

   public String getDescription() {
      return this.description;
   }

   public void setDescription(String str) {
      this.description = str == null ? "" : str;
   }

   public boolean hasDescription() {
      return this.description.length() > 0;
   }

   public String getTranslatedName() {
      return this.translatedName;
   }

   public void setTranslatedName(String str) {
      this.translatedName = str == null ? "" : str;
   }

   public void applyTranslation(String name, String translated) {
      this.translatedName = "English_Default".equals(translated) ? "" : translated;
   }

   public SettingGroup getParentGroup() {
      return this.parentGroup;
   }

   public Module getParentModule() {
      return this.getFeatureBase() instanceof Module ? (Module)this.getFeatureBase() : null;
   }

   public String getParentModuleName() {
      Module module = this.getParentModule();
      return module != null ? module.getName() : "";
   }

   public void setParentModule(Module module) {
      this.setFeatureBase(module);
   }

   public boolean isVisible() {
      return this.visibilityCondition == null || this.visibilityCondition.isVisible();
   }

   public void setVisibilityCondition(SettingVisibilityCondition condition) {
      this.visibilityCondition = condition;
   }

   public Setting withVisibility(SettingVisibilityCondition condition) {
      this.visibilityCondition = condition;
      return this;
   }

   /** NewGUI module style: new DoubleValue(...).visibleWhen(() -> false). */
   public Setting visibleWhen(SettingVisibilityCondition condition) {
      this.visibilityCondition = condition;
      return this;
   }

   public void addVisibilityCondition(SettingVisibilityCondition condition) {
      SettingVisibilityCondition previous = this.visibilityCondition;
      this.visibilityCondition = () -> (previous == null || previous.isVisible()) && condition.isVisible();
   }

   public boolean isCachedVisible() {
      return this.cachedVisible;
   }

   public void setCachedVisible(boolean flag) {
      this.cachedVisible = flag;
   }

   public boolean isVisualOnly() {
      return this.visualOnly;
   }

   public Setting markVisualOnly() {
      this.visualOnly = true;
      return this;
   }

   public boolean isFocused() {
      return false;
   }

   public void setFocused(boolean flag) {
   }

   /** Recomputes visibility; groups override to cascade into children. */
   public void updateVisibility() {
   }

   public synchronized void notifyValueChanged() {
      this.dispatchChangeListener(this.changeListener);
   }

   public synchronized void notifyUserChanged() {
      this.dispatchChangeListener(this.userChangeListener);
      this.dispatchChangeListener(this.changeListener);
   }

   public void dispatchChangeListener(SettingChangeListener listener) {
      if (listener != null) {
         try {
            listener.onChanged();
         } catch (Throwable t) {
            t.printStackTrace();
         }
      }
   }

   public void dispatchUserChangeListener(SettingChangeListener listener) {
      this.dispatchChangeListener(listener);
   }

   public Setting withChangeListener(SettingChangeListener listener) {
      this.changeListener = listener;
      return this;
   }

   public Setting withUserChangeListener(SettingChangeListener listener) {
      this.userChangeListener = listener;
      return this;
   }

   public String[] getTranslationKeys() {
      return new String[]{this.getName()};
   }

   public void onAfterDeserialize() {
   }

   public void resetToDefault() {
   }

   public void randomize() {
   }
}
