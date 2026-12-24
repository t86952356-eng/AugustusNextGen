package net.augustusnextgen.settings;

import net.augustusnextgen.modules.Module;

/**
 * Lean port of Augustus' KeybindSetting: an integer key code (legacy
 * LWJGL2 style codes are translated at the NewGUI input boundary; see
 * KeyboardInputUtil).
 */
public class KeybindSetting extends Setting {

   private int keyCode;
   private int defaultKeyCode;

   public KeybindSetting(Module module, String str) {
      this(module, str, 0, null);
   }

   public KeybindSetting(Module module, String str, SettingGroup group) {
      this(module, str, 0, group);
   }

   public KeybindSetting(Module module, String str, int defaultKeyCode, SettingGroup group) {
      super(module, group, str);
      this.keyCode = defaultKeyCode;
      this.defaultKeyCode = defaultKeyCode;
   }

   public int getKeyCode() {
      return this.keyCode;
   }

   public void setKeyCode(int keyCode) {
      if (this.keyCode != keyCode) {
         this.keyCode = keyCode;
         this.notifyValueChanged();
      }
   }

   @Override
   public void resetToDefault() {
      this.keyCode = this.defaultKeyCode;
      this.notifyValueChanged();
   }
}
