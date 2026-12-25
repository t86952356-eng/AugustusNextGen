package net.augustusnextgen.settings;

import java.util.concurrent.ThreadLocalRandom;
import net.augustusnextgen.modules.Module;

/** Lean port of Augustus' BooleanValue (value + default only). */
public class BooleanValue extends Setting {

   private boolean value;
   private boolean defaultValue;

   public BooleanValue(Module module, String str, boolean flag, SettingGroup group) {
      super(module, group, str);
      this.value = flag;
      this.defaultValue = flag;
   }

   public BooleanValue(Module module, String str, boolean flag) {
      this(module, str, flag, null);
   }

   public BooleanValue(String str, boolean flag) {
      this(null, str, flag, null);
   }

   public boolean getValue() {
      return this.value;
   }

   public void setValue(boolean value) {
      this.value = value;
      this.notifyValueChanged();
   }

   @Override
   public void randomize() {
      this.setValue(ThreadLocalRandom.current().nextBoolean());
   }

   @Override
   public void resetToDefault() {
      this.value = this.defaultValue;
      this.notifyValueChanged();
   }

   public boolean getDefaultValue() {
      return this.defaultValue;
   }

   public void setDefaultValue(boolean defaultValue) {
      this.defaultValue = defaultValue;
   }

   @Override
   public BooleanValue visibleWhen(SettingVisibilityCondition condition) {
      super.visibleWhen(condition);
      return this;
   }
}
