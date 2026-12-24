package net.augustusnextgen.settings;

import net.augustusnextgen.modules.Module;

/** Lean port of Augustus' TextInputSetting (free text value). */
public class TextInputSetting extends Setting {

   private String value;
   private String defaultValue;

   public TextInputSetting(Module module, String str, String str2, boolean hidden, SettingGroup group) {
      super(module, group, str);
      this.value = str2;
      this.defaultValue = str2;
   }

   public TextInputSetting(Module module, String str, boolean hidden) {
      this(module, str, "", hidden, null);
   }

   public TextInputSetting(Module module, String str, SettingGroup group) {
      this(module, str, "", false, group);
   }

   public TextInputSetting(Module module, String str, String str2, SettingGroup group) {
      this(module, str, str2, false, group);
   }

   public TextInputSetting(Module module, String str, String str2, boolean hidden) {
      this(module, str, str2, hidden, null);
   }

   public TextInputSetting(Module module, String str) {
      this(module, str, "", false, null);
   }

   public TextInputSetting(Module module, String str, SettingGroup group, boolean hidden) {
      this(module, str, "", hidden, group);
   }

   public String getValue() {
      return this.value;
   }

   public void setValue(String value) {
      this.setTextFieldValue(value);
   }

   public void setTextFieldValue(String textFieldValue) {
      if (textFieldValue == null) {
         return;
      }
      if (!textFieldValue.equals(this.value)) {
         this.value = textFieldValue;
         this.notifyValueChanged();
      }
   }

   @Override
   public void resetToDefault() {
      this.value = this.defaultValue;
      this.notifyValueChanged();
   }
}
