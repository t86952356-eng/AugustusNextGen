package net.augustusnextgen.modules;

import java.util.ArrayList;
import java.util.List;

/**
 * Lean port of Augustus' FeatureBase: a named configuration node that owns
 * child properties (settings/properties). Config serialization lives in a
 * later phase.
 */
public abstract class FeatureBase {

   private final String name;
   private final List properties = new ArrayList();

   public FeatureBase(String str) {
      this.name = str;
   }

   public String getName() {
      return this.name;
   }

   public List getProperties() {
      return this.properties;
   }

   public void addProperty(Object property) {
      if (property != null) {
         this.properties.add(property);
      }
   }
}
