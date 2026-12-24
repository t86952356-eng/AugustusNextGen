package net.augustusnextgen.settings.property;

import net.augustusnextgen.modules.FeatureBase;

public class BooleanProperty extends AbstractConfigProperty {

   public BooleanProperty(FeatureBase featureBase, String str, Boolean value) {
      super(featureBase, str, value);
   }

   public BooleanProperty(FeatureBase featureBase, String str, Boolean value, Boolean defaultValue) {
      super(featureBase, str, value, defaultValue);
   }

   public Boolean getPropertyValue() {
      return (Boolean)this.getValue();
   }

   public void setPropertyValue(Boolean value) {
      this.setValue(value);
   }
}
