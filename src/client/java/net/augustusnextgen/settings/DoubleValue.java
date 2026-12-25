package net.augustusnextgen.settings;

import net.augustusnextgen.modules.Module;
import net.augustusnextgen.utils.math.MathStatisticsUtil;

/**
 * Lean port of Augustus' DoubleValue: clamped double with decimal places
 * (value semantics match the original: clamp on set, decimals rounding).
 */
public class DoubleValue extends Setting {

   private double value;
   private double defaultValue;
   private double minValue;
   private double maxValue;
   private int decimalPlaces;

   public DoubleValue(String str, double value, double min, double max, int decimals) {
      this(null, str, value, min, max, decimals, null);
   }

   public DoubleValue(Module module, String str, double value, double min, double max, int decimals) {
      this(module, str, value, min, max, decimals, null);
   }

   public DoubleValue(Module module, String str, double value, double min, double max, int decimals, SettingGroup group) {
      super(module, group, str);
      this.minValue = min;
      this.maxValue = max;
      this.decimalPlaces = decimals;
      this.value = clamp(value);
      this.defaultValue = this.value;
   }

   private double clamp(double v) {
      if (v < this.minValue) {
         return this.minValue;
      }
      if (v > this.maxValue) {
         return this.maxValue;
      }
      return v;
   }

   public double getValue() {
      return this.value;
   }

   public void setValue(double value) {
      double clamped = this.clamp(value);
      if (this.decimalPlaces <= 0) {
         clamped = (double)Math.round(clamped);
      }
      this.value = clamped;
      this.notifyValueChanged();
   }

   public double getMinValue() {
      return this.minValue;
   }

   public double getMaxValue() {
      return this.maxValue;
   }

   public int getDecimalPlaces() {
      return this.decimalPlaces;
   }

   public void setDecimalPlaces(int decimalPlaces) {
      this.decimalPlaces = decimalPlaces;
   }

   @Override
   public void randomize() {
      if (this.getName().contains("frequency") || this.getDisplayName().contains("Rate of change")) {
         this.setValue(MathStatisticsUtil.lerp(this.minValue, 5.0, Math.random()));
      } else {
         this.setValue(MathStatisticsUtil.lerp(this.minValue, this.maxValue, Math.random()));
      }
   }

   @Override
   public void resetToDefault() {
      this.value = this.defaultValue;
      this.notifyValueChanged();
   }

   public DoubleValue named(String str) {
      this.setDisplayName(str);
      return this;
   }

   @Override
   public DoubleValue visibleWhen(SettingVisibilityCondition condition) {
      super.visibleWhen(condition);
      return this;
   }
}
