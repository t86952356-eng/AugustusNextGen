package net.augustusnextgen.modules;

import java.util.ArrayList;
import java.util.List;
import net.augustusnextgen.AugustusNextGen;

/**
 * Lean port of Augustus' ModuleManager: registration + lookup + tick
 * dispatch. The original851-line version wires the event bus, keybinds,
 * array list and config; those arrive with later phases.
 */
public class ModuleManager {

   private final List modules = new ArrayList();

   public void register(Module module) {
      this.register(module, null);
   }

   public void register(Module module, String description) {
      if (module == null || this.modules.contains(module)) {
         return;
      }
      if (description != null) {
         module.setDescription(description);
      }
      this.modules.add(module);
      Categorys category = module.getCategorys();
      if (category != null && !category.getModules().contains(module)) {
         category.getModules().add(module);
      }
   }

   public List getModules() {
      return this.modules;
   }

   @SuppressWarnings("unchecked")
   public <T extends Module> T get(Class<T> moduleClass) {
      for (Object object : this.modules) {
         Module module = (Module)object;
         if (moduleClass.isInstance(module)) {
            return (T)module;
         }
      }
      return null;
   }

   public List getModulesByCategory(Categorys categorys) {
      return categorys.getModules();
   }

   /** Dispatches the tick hook to every enabled module. */
   public void onTick() {
      for (Object object : this.modules) {
         Module module = (Module)object;
         if (module.isToggled()) {
            try {
               module.onTick();
            } catch (Throwable t) {
               AugustusNextGen.LOGGER.error("Module tick failed: {}", module.getModuleName(), t);
            }
         }
      }
   }

   /** Fires once a keybind toggles a module (hook for later phases). */
   public void onModuleToggled(Module module) {
   }
}
