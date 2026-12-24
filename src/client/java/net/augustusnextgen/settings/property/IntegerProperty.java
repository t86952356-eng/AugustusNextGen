package net.augustusnextgen.settings.property;

import net.augustusnextgen.modules.FeatureBase;

public class IntegerProperty extends AbstractConfigProperty {

   public IntegerProperty(FeatureBase featureBase, String str, Integer value) {
      super(featureBase, str, value);
   }

   public IntegerProperty(FeatureBase featureBase, String str, Integer value, Integer defaultValue) {
      super(featureBase, str, value, defaultValue);
   }

   public Integer getPropertyValue() {
      return (Integer)this.getValue();
   }

   public void setPropertyValue(Integer value) {
      this.setValue(value);
   }
}
