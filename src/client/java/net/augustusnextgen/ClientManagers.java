package net.augustusnextgen;

import net.augustusnextgen.modules.ModuleManager;
import net.augustusnextgen.modules.render.NewGUI;

/**
 * Static managers, mirroring Augustus' ClientManagers. Kept minimal for
 * phase 2: only the module manager and the NewGUI module.
 */
public final class ClientManagers {

   public static ModuleManager moduleManager = new ModuleManager();

   private ClientManagers() {
   }

   /** Registers every module; called from the client entrypoint. */
   public static void init() {
      moduleManager.register(new NewGUI(), "Opens the Rise style NewGUI click menu (experimental port)");
   }
}
