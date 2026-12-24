package net.augustusnextgen.settings.property;

import java.util.ArrayList;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.augustusnextgen.modules.FeatureBase;

/**
 * Lean port of Augustus' AbstractConfigProperty: typed value holder with
 * default/locked state, value suppliers and change callbacks. Config
 * (de)serialization is deferred to the config phase.
 */
public abstract class AbstractConfigProperty {

   private final ArrayList changeListeners = new ArrayList();
   private FeatureBase featureBase;
   private boolean locked;
   private Object defaultValue;
   private final String name;
   private Supplier valueSupplier;
   private Consumer onValueChanged;
   private Object value;
   private Consumer onValueApplied;

   public AbstractConfigProperty(FeatureBase featureBase, String str, Object value) {
      this(featureBase, str, value, value);
   }

   public AbstractConfigProperty(FeatureBase featureBase, String str, Object value, Object defaultValue) {
      this.featureBase = featureBase;
      this.name = str;
      this.value = value;
      this.defaultValue = defaultValue;
      if (featureBase != null) {
         featureBase.addProperty(this);
      }
   }

   public AbstractConfigProperty withValueSupplier(Supplier supplier) {
      this.valueSupplier = supplier;
      return this;
   }

   public AbstractConfigProperty withOnValueChanged(Consumer consumer) {
      this.onValueChanged = consumer;
      return this;
   }

   public AbstractConfigProperty withOnValueApplied(Consumer consumer) {
      this.onValueApplied = consumer;
      return this;
   }

   private void invokeConsumerSafely(Consumer consumer, Object obj) {
      if (consumer == null) {
         return;
      }
      try {
         consumer.accept(obj);
      } catch (Exception e) {
         e.printStackTrace();
      }
   }

   public void addChangeListener(Runnable runnable) {
      if (runnable != null) {
         this.changeListeners.add(runnable);
      }
   }

   public String getName() {
      return this.name;
   }

   public FeatureBase getFeatureBase() {
      return this.featureBase;
   }

   public void setFeatureBase(FeatureBase featureBase) {
      this.featureBase = featureBase;
   }

   public void setValue(Object obj) {
      if (this.isLocked()) {
         return;
      }
      this.value = obj;
      for (int i = 0; i < this.changeListeners.size(); i++) {
         ((Runnable)this.changeListeners.get(i)).run();
      }
      this.invokeConsumerSafely(this.onValueChanged, obj);
   }

   /** Applies a loaded/config value without firing user-change callbacks. */
   public void applyValue(Object obj) {
      this.value = obj;
      this.invokeConsumerSafely(this.onValueApplied, obj);
   }

   public Object getValue() {
      return this.valueSupplier != null ? this.valueSupplier.get() : this.value;
   }

   public Object getDefaultValue() {
      return this.defaultValue;
   }

   public void setDefaultValue(Object obj) {
      this.defaultValue = obj;
   }

   public void resetToDefault() {
      Object previous = this.value;
      this.value = this.defaultValue;
      if (previous != null && !previous.equals(this.defaultValue) || previous == null && this.defaultValue != null) {
         for (int i = 0; i < this.changeListeners.size(); i++) {
            ((Runnable)this.changeListeners.get(i)).run();
         }
         this.invokeConsumerSafely(this.onValueChanged, this.defaultValue);
      }
   }

   public boolean isLocked() {
      return this.locked;
   }

   public void setLocked(boolean locked) {
      this.locked = locked;
   }
}
