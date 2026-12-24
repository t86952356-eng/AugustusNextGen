package net.augustusnextgen.settings;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import net.augustusnextgen.modules.Module;
import net.augustusnextgen.modules.ModuleToggleListener;
import net.augustusnextgen.modules.modes.AbstractSubMode;

/**
 * Lean port of Augustus' MultiModeSetting: independent on/off switches for
 * a set of sub-modes (flush conditions etc.). Classic rendering is gone;
 * value semantics (enabledStates + notify) match the original.
 */
public class MultiModeSetting extends Setting implements ModuleToggleListener {

   private final List subModes = new ArrayList();
   private final boolean[] enabledStates;
   private final Module ownerModule;

   public MultiModeSetting(Module module, String str, BiFunction[] biFunctions) {
      this(module, str, null, biFunctions);
   }

   public MultiModeSetting(Module module, String str, SettingGroup group, BiFunction[] biFunctions) {
      super(module, group, str);
      this.ownerModule = module;
      int count = biFunctions != null ? biFunctions.length : 0;
      this.enabledStates = new boolean[count];
      for (int i = 0; i < count; i++) {
         try {
            Object first = biFunctions[i].apply(module, group);
            if (first instanceof AbstractSubMode) {
               this.subModes.add(first);
            }
         } catch (Throwable t) {
            t.printStackTrace();
         }
      }
   }

   public boolean[] getEnabledStates() {
      return this.enabledStates;
   }

   public List getSubModes() {
      return this.subModes;
   }

   public Module getOwnerModule() {
      return this.ownerModule;
   }

   public void setEnabledState(int index, boolean enabled) {
      if (index >= 0 && index < this.enabledStates.length && this.enabledStates[index] != enabled) {
         this.enabledStates[index] = enabled;
         if (index < this.subModes.size()) {
            ((AbstractSubMode)this.subModes.get(index)).setEnabled(enabled);
         }
         this.notifyValueChanged();
      }
   }

   @Override
   public void onModuleToggled(boolean flag) {
      for (Object object : this.subModes) {
         ((AbstractSubMode)object).onModuleToggled(flag);
      }
   }

   @Override
   public void resetToDefault() {
      for (int i = 0; i < this.enabledStates.length; i++) {
         this.enabledStates[i] = false;
         if (i < this.subModes.size()) {
            ((AbstractSubMode)this.subModes.get(i)).setEnabled(false);
         }
      }
      this.notifyValueChanged();
   }
}
