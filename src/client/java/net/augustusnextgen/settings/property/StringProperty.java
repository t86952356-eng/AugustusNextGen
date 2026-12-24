package net.augustusnextgen.settings.property;

import net.augustusnextgen.modules.FeatureBase;

public class StringProperty extends AbstractConfigProperty {

   public StringProperty(FeatureBase featureBase, String str, String value) {
      super(featureBase, str, value);
   }

   public StringProperty(FeatureBase featureBase, String str, String value, String defaultValue) {
      super(featureBase, str, value, defaultValue);
   }

   public String getPropertyValue() {
      return (String)this.getValue();
   }

   public void setPropertyValue(String value) {
      this.setValue(value);
   }
}
