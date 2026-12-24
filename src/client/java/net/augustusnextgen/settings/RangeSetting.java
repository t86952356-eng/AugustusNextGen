package net.augustusnextgen.settings;

import net.augustusnextgen.modules.Module;

/**
 * Lean port of Augustus' RangeSetting: a low/high pair with shared absolute
 * bounds exposed through the min/max DoubleValue widgets (NewGuiRange reads
 * min.getMinValue()/min.getMaxValue() as the absolute range, exactly like
 * the original).
 */
public class RangeSetting extends Setting {

   public DoubleValue min;
   public DoubleValue max;

   private double low;
   private double high;
   private double lowDefault;
   private double highDefault;
   private Runnable valueUpdatedCallback;

   public RangeSetting(Module module, String str, String str2, double low, double high, double absMin, double absMax, int decimals, SettingGroup group) {
      super(module, group, str + str2);
      this.low = low;
      this.high = high;
      this.lowDefault = low;
      this.highDefault = high;
      this.min = new DoubleValue(str, low, absMin, absMax, decimals).visibleWhen(this::isVisible);
      this.max = new DoubleValue(str2, high, absMin, absMax, decimals).visibleWhen(this::isVisible);
   }

   public RangeSetting(Module module, String str, double low, double high, double absMin, double absMax, int decimals) {
      this(module, str, "Min", low, high, absMin, absMax, decimals, null);
      this.min = new DoubleValue("Min" + str, low, absMin, absMax, decimals).visibleWhen(this::isVisible);
      this.max = new DoubleValue("Max" + str, high, absMin, absMax, decimals).visibleWhen(this::isVisible);
   }

   public RangeSetting(Module module, String str, String str2, double low, double high, double absMin, double absMax, int decimals) {
      this(module, str, str2, low, high, absMin, absMax, decimals, null);
   }

   public RangeSetting(Module module, String str, double low, double high, double absMin, double absMax, int decimals, SettingGroup group) {
      this(module, str, "Min", low, high, absMin, absMax, decimals, group);
      this.min = new DoubleValue("Min" + str, low, absMin, absMax, decimals).visibleWhen(this::isVisible);
      this.max = new DoubleValue("Max" + str, high, absMin, absMax, decimals).visibleWhen(this::isVisible);
   }

   public double getMinValue() {
      return this.low;
   }

   public double getMaxValue() {
      return this.high;
   }

   public void setMinValue(double minValue) {
      this.low = minValue;
      if (this.min != null) {
         this.min.setValue(minValue);
      }
      this.notifyValueChanged();
      if (this.valueUpdatedCallback != null) {
         this.valueUpdatedCallback.run();
      }
   }

   public void setMaxValue(double maxValue) {
      this.high = maxValue;
      if (this.max != null) {
         this.max.setValue(maxValue);
      }
      this.notifyValueChanged();
      if (this.valueUpdatedCallback != null) {
         this.valueUpdatedCallback.run();
      }
   }

   public void setDecimalPlaces(int decimalPlaces) {
      if (this.min != null) {
         this.min.setDecimalPlaces(decimalPlaces);
      }
      if (this.max != null) {
         this.max.setDecimalPlaces(decimalPlaces);
      }
   }

   public void setMinValueSilently(double minValue) {
      this.low = minValue;
      if (this.min != null) {
         this.min.setValue(minValue);
      }
   }

   public void setMaxValueSilently(double maxValue) {
      this.high = maxValue;
      if (this.max != null) {
         this.max.setValue(maxValue);
      }
   }

   public Runnable getValueUpdatedCallback() {
      return this.valueUpdatedCallback;
   }

   public void setValueUpdatedCallback(Runnable callback) {
      this.valueUpdatedCallback = callback;
   }

   @Override
   public void resetToDefault() {
      this.setMinValue(this.lowDefault);
      this.setMaxValue(this.highDefault);
   }
}
