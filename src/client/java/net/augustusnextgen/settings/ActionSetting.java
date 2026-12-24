package net.augustusnextgen.settings;

import net.augustusnextgen.modules.Module;

/** Lean port of Augustus' ActionSetting (a named runnable button). */
public class ActionSetting extends Setting {

   private final Runnable action;

   public ActionSetting(Module module, String str, Runnable runnable, SettingGroup group) {
      super(module, group, str);
      this.action = runnable;
   }

   public ActionSetting(Module module, String str, Runnable runnable) {
      this(module, str, runnable, null);
   }

   public Runnable getAction() {
      return this.action;
   }

   public void run() {
      if (this.action != null) {
         try {
            this.action.run();
         } catch (Throwable t) {
            t.printStackTrace();
         }
      }
   }

   @Override
   public void resetToDefault() {
   }
}
