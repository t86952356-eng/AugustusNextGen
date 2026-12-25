package net.augustusnextgen.settings;

import java.util.Arrays;
import net.augustusnextgen.modules.Module;

/**
 * Lean port of Augustus' StringValue: a string value with an option list
 * (ModeSetting extends this, matching the original hierarchy).
 */
public class StringValue extends Setting {

   private String value;
   private String defaultValue;
   private String[] options;

   public StringValue(Module module, String str, String str2, String[] strings, SettingGroup group) {
      super(module, group, str);
      this.value = str2;
      this.defaultValue = str2;
      this.options = strings != null ? strings.clone() : new String[0];
   }

   public StringValue(Module module, String str, String str2, String[] strings) {
      this(module, str, str2, strings, null);
   }

   public String getSelectedValue() {
      return this.value;
   }

   public void setSelectedValue(String selectedValue) {
      if (selectedValue == null) {
         return;
      }
      if (!selectedValue.equals(this.value)) {
         this.value = selectedValue;
         this.notifyValueChanged();
      }
   }

   public String getValue() {
      return this.value;
   }

   public void setValue(String value) {
      this.setSelectedValue(value);
   }

   public String[] getOptions() {
      return this.options;
   }

   public void setOptions(String[] strings) {
      this.options = strings != null ? strings.clone() : new String[0];
   }

   public int getSelectedIndex() {
      return Arrays.asList(this.options).indexOf(this.getSelectedValue());
   }

   @Override
   public void randomize() {
      if (!this.getDisplayName().contains("Point selection mode") && this.options.length > 0) {
         this.setSelectedValue(this.options[java.util.concurrent.ThreadLocalRandom.current().nextInt(this.options.length)]);
      }
   }

   @Override
   public void resetToDefault() {
      this.setSelectedValue(this.defaultValue);
   }

   public String getDefaultValue() {
      return this.defaultValue;
   }

   public void setDefaultValue(String defaultValue) {
      this.defaultValue = defaultValue;
   }
}
