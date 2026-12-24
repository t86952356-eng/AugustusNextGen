package net.augustusnextgen.settings;

import java.util.function.BiFunction;
import net.augustusnextgen.modules.Module;
import net.augustusnextgen.modules.ModuleToggleListener;
import net.augustusnextgen.modules.modes.AbstractSubMode;

import java.util.ArrayList;
import java.util.List;

/**
 * Lean port of Augustus' ModeSetting (extends StringValue like the
 * original). The custom-mode file subsystem and classic rendering are
 * deferred; the BiFunction[] constructors are kept so ported module code
 * matches Augustus call sites (sub-mode factories are applied when the
 * sub-mode system is wired in a later phase).
 */
public class ModeSetting extends StringValue implements ModuleToggleListener {

   private final List subModes = new ArrayList();
   private final boolean[] enabledStates;

   public ModeSetting(Module module, String str, String str2, BiFunction[] biFunctions) {
      this(module, str, str2, null, biFunctions);
   }

   public ModeSetting(Module module, String str, String str2, SettingGroup group, BiFunction[] biFunctions) {
      super(module, str, str2, extractOptionNames(biFunctions), group);
      this.enabledStates = new boolean[biFunctions != null ? biFunctions.length : 0];
      if (biFunctions != null) {
         for (int i = 0; i < biFunctions.length; i++) {
            try {
               Object first = biFunctions[i].apply(null, null);
               if (first instanceof AbstractSubMode) {
                  this.subModes.add(first);
               }
            } catch (Throwable t) {
               t.printStackTrace();
            }
         }
      }
   }

   /** Convenience ctor for plain string modes (no sub-mode objects). */
   public ModeSetting(Module module, String str, String[] options) {
      this(module, str, options != null && options.length > 0 ? options[0] : "", null, null);
      if (options != null) {
         this.setOptions(options);
      }
   }

   private static String[] extractOptionNames(BiFunction[] biFunctions) {
      if (biFunctions == null || biFunctions.length == 0) {
         return new String[0];
      }
      String[] names = new String[biFunctions.length];
      for (int i = 0; i < biFunctions.length; i++) {
         try {
            Object first = biFunctions[i].apply(null, null);
            names[i] = first instanceof AbstractSubMode ? ((AbstractSubMode)first).getName() : String.valueOf(first);
         } catch (Throwable t) {
            names[i] = "mode" + i;
         }
      }
      return names;
   }

   public List getSubModes() {
      return this.subModes;
   }

   public boolean[] getEnabledStates() {
      return this.enabledStates;
   }

   @Override
   public void onModuleToggled(boolean flag) {
      for (int i = 0; i < this.subModes.size(); i++) {
         ((AbstractSubMode)this.subModes.get(i)).onModuleToggled(flag);
      }
   }
}
