package net.augustusnextgen.settings.property;

import net.augustusnextgen.modules.FeatureBase;

public class DoubleProperty extends AbstractConfigProperty {

   public DoubleProperty(FeatureBase featureBase, String str, Double value) {
      super(featureBase, str, value);
   }

   public DoubleProperty(FeatureBase featureBase, String str, Double value, Double defaultValue) {
      super(featureBase, str, value, defaultValue);
   }

   public Double getPropertyValue() {
      return (Double)this.getValue();
   }

   public void setPropertyValue(Double value) {
      this.setValue(value);
   }
}
