package net.augustusnextgen.modules.modes;

import java.util.function.Supplier;
import net.augustusnextgen.modules.Module;
import net.augustusnextgen.settings.SettingGroup;

/**
 * Lean port of Augustus' AbstractSubMode (72 lines): a named sub-mode of a
 * MultiModeSetting with its own settings group and an enable/visibility
 * switch. The event-manager subscription parts arrive with the events phase.
 */
public abstract class AbstractSubMode {

   private final Module module;
   private final SettingGroup settingGroup;
   private final String name;
   private Supplier<Boolean> visibilitySupplier = () -> Boolean.TRUE;
   private boolean enabled;

   public AbstractSubMode(Module module, SettingGroup settingGroup, String str) {
      this.module = module;
      this.settingGroup = settingGroup;
      this.name = str;
   }

   public Module getModule() {
      return this.module;
   }

   public SettingGroup getSettingGroup() {
      return this.settingGroup;
   }

   public String getName() {
      return this.name;
   }

   public void setEnabled(boolean flag) {
      if (this.enabled == flag) {
         return;
      }
      this.enabled = flag;
      if (flag) {
         this.onEnable();
      } else {
         this.onDisable();
      }
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public void setVisibilitySupplier(Supplier<Boolean> supplier) {
      this.visibilitySupplier = supplier == null ? () -> Boolean.TRUE : supplier;
   }

   public boolean isVisible() {
      return Boolean.TRUE.equals(this.visibilitySupplier.get());
   }

   public void onEnable() {
   }

   public void onDisable() {
   }

   /** Called by MultiModeSetting when the owning module toggles. */
   public void onModuleToggled(boolean flag) {
   }
}
