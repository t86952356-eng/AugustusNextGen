package net.augustusnextgen.settings;

import net.augustusnextgen.modules.Module;
import net.augustusnextgen.utils.math.MathStatisticsUtil;

/**
 * Two-ended range setting. The public min/max values are the widgets used by
 * NewGUI; low/high are the values consumed by gameplay code.
 */
public class RangeSetting extends Setting {

   public DoubleValue min;
   public DoubleValue max;

   private double low;
   private double high;
   private final double lowDefault;
   private final double highDefault;
   private Runnable valueUpdatedCallback;
   private boolean maxFirst;

   private RangeSetting(Module module, String name, String minName, String maxName,
      double low, double high, double absMin, double absMax, int decimals, SettingGroup group) {
      super(module, group, name);
      this.low = low;
      this.high = high;
      this.lowDefault = low;
      this.highDefault = high;
      this.min = new DoubleValue(minName, low, absMin, absMax, decimals).visibleWhen(this::isVisible);
      this.max = new DoubleValue(maxName, high, absMin, absMax, decimals).visibleWhen(this::isVisible);
   }

   public RangeSetting(Module module, String str, String str2, double low, double high,
      double absMin, double absMax, int decimals, SettingGroup group) {
      this(module, str + str2, str, str2, low, high, absMin, absMax, decimals, group);
   }

   public RangeSetting(Module module, String str, double low, double high,
      double absMin, double absMax, int decimals) {
      this(module, str, "Min" + str, "Max" + str, low, high, absMin, absMax, decimals, null);
   }

   public RangeSetting(Module module, String str, String str2, double low, double high,
      double absMin, double absMax, int decimals) {
      this(module, str + str2, str, str2, low, high, absMin, absMax, decimals, null);
   }

   public RangeSetting(Module module, String str, double low, double high,
      double absMin, double absMax, int decimals, SettingGroup group) {
      this(module, str, "Min" + str, "Max" + str, low, high, absMin, absMax, decimals, group);
   }

   public double getMinValue() {
      return this.low;
   }

   public double getMinValue(boolean clampToBounds) {
      return clampToBounds ? clamp(this.low, this.min.getMinValue(), this.min.getMaxValue()) : this.low;
   }

   public double getMaxValue() {
      return this.high;
   }

   public double getMaxValue(boolean clampToBounds) {
      return clampToBounds ? clamp(this.high, this.max.getMinValue(), this.max.getMaxValue()) : this.high;
   }

   private static double clamp(double value, double min, double max) {
      return Math.max(min, Math.min(max, value));
   }

   public void setMinValue(double value) {
      this.low = value;
      if (this.min != null) {
         this.min.setValue(value);
      }
      this.notifyValueChanged();
      if (this.valueUpdatedCallback != null) {
         this.valueUpdatedCallback.run();
      }
   }

   public void setMaxValue(double value) {
      this.high = value;
      if (this.max != null) {
         this.max.setValue(value);
      }
      this.notifyValueChanged();
      if (this.valueUpdatedCallback != null) {
         this.valueUpdatedCallback.run();
      }
   }

   public void setMinValueSilently(double value) {
      this.low = value;
      if (this.min != null) {
         this.min.setValue(value);
      }
   }

   public void setMaxValueSilently(double value) {
      this.high = value;
      if (this.max != null) {
         this.max.setValue(value);
      }
   }

   public void setDecimalPlaces(int decimals) {
      if (this.min != null) {
         this.min.setDecimalPlaces(decimals);
      }
      if (this.max != null) {
         this.max.setDecimalPlaces(decimals);
      }
   }

   public int getDecimalPlaces() {
      return this.min.getDecimalPlaces();
   }

   public Runnable getValueUpdatedCallback() {
      return this.valueUpdatedCallback;
   }

   public void setValueUpdatedCallback(Runnable callback) {
      this.valueUpdatedCallback = callback;
   }

   public RangeSetting withValueUpdatedCallback(Runnable callback) {
      this.valueUpdatedCallback = callback;
      return this;
   }

   public RangeSetting withBoundNames(String minName, String maxName) {
      this.min.setDisplayName(minName);
      this.max.setDisplayName(maxName);
      return this;
   }

   public RangeSetting named(String name) {
      return this.withBoundNames("Min" + name, "Max" + name);
   }

   @Override
   public RangeSetting withDisplayName(String name) {
      return this.named(name);
   }

   @Override
   public RangeSetting visibleWhen(SettingVisibilityCondition condition) {
      super.visibleWhen(condition);
      return this;
   }

   @Override
   public RangeSetting withVisibility(SettingVisibilityCondition condition) {
      super.withVisibility(condition);
      return this;
   }

   public RangeSetting onChange(SettingChangeListener listener) {
      this.changeListener = listener;
      this.min.withChangeListener(listener);
      this.max.withChangeListener(listener);
      return this;
   }

   public RangeSetting withMaxFirst() {
      this.maxFirst = true;
      return this;
   }

   public boolean isMaxFirst() {
      return this.maxFirst;
   }

   public double getMinimumBound() {
      return 0.0;
   }

   public double getMaximumBound() {
      return this.min.getMaxValue();
   }

   @Override
   public String[] getTranslationKeys() {
      return new String[]{this.min.getName(), this.max.getName()};
   }

   @Override
   public void applyTranslation(String name, String translated) {
      if ("English_Default".equals(translated)) {
         this.min.setTranslatedName("");
         this.max.setTranslatedName("");
      } else if (this.min.getName().equalsIgnoreCase(name)) {
         this.min.setTranslatedName(translated);
      } else if (this.max.getName().equalsIgnoreCase(name)) {
         this.max.setTranslatedName(translated);
      }
   }

   @Override
   public void resetToDefault() {
      this.setMinValue(this.lowDefault);
      this.setMaxValue(this.highDefault);
   }

   @Override
   public void randomize() {
      this.setMinValue(MathStatisticsUtil.lerp(this.min.getMinValue(), this.min.getMaxValue(), Math.random()));
      this.setMaxValue(MathStatisticsUtil.lerp(this.getMinValue(), this.max.getMaxValue(), Math.random()));
   }
}
