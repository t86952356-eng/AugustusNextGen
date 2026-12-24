package net.augustusnextgen.modules;

/**
 * Lean port of Augustus' AbstractFeature without the config (gson)
 * machinery: links a feature to its owning FeatureBase (module or group).
 */
public abstract class AbstractFeature extends FeatureBase {

   private FeatureBase featureBase;

   public AbstractFeature(FeatureBase featureBase, String str) {
      super(str);
      this.featureBase = featureBase;
      if (featureBase != null) {
         featureBase.addProperty(this);
      }
   }

   public AbstractFeature(String str) {
      super(str);
   }

   public FeatureBase getFeatureBase() {
      return this.featureBase;
   }

   public void setFeatureBase(FeatureBase featureBase) {
      this.featureBase = featureBase;
   }
}
