package net.augustusnextgen;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.augustusnextgen.config.ClientConfigManager;
import net.augustusnextgen.modules.Module;
import net.augustusnextgen.modules.ModuleManager;
import net.augustusnextgen.modules.combat.BowAimbot;
import net.augustusnextgen.modules.combat.KillAura;
import net.augustusnextgen.modules.render.NewGUI;
import net.augustusnextgen.modules.world.Scaffold;
import net.augustusnextgen.utils.rotation.RotationController;

/** Static managers shared by the client entrypoint and gameplay modules. */
public final class ClientManagers {
   public static ModuleManager moduleManager = new ModuleManager();
   public static RotationController rotationController = new RotationController();
   public static final ClientConfigManager configManager = new ClientConfigManager();
   private static boolean initialized;

   private ClientManagers() {
   }

   /** Resets gameplay state after a world/player transition. */
   public static void onWorldLoad() {
      resetModule(BowAimbot.class, BowAimbot::onWorldLoad);
      resetModule(KillAura.class, KillAura::onWorldLoad);
      resetModule(Scaffold.class, Scaffold::onWorldLoad);
      try {
         rotationController.reset();
      } catch (Throwable t) {
         AugustusNextGen.LOGGER.error("Rotation reset failed during world load", t);
      }
   }

   /** Registers every module independently so one bad module cannot stop tick dispatch. */
   public static void init() {
      if (initialized) {
         return;
      }
      initialized = true;
      registerModule(NewGUI::new, "Opens the Rise style NewGUI click menu (experimental port)");
      registerModule(BowAimbot::new, "Modern 1.21.11 bow aimbot test module");
      registerModule(KillAura::new, "Compact modern KillAura using shared target and rotation systems");
      registerModule(Scaffold::new, "Ported 1.8.9 bridging Scaffold (rotation/placement/movement core)");
      AugustusNextGen.LOGGER.info("[ClientManagers] registered modules: {}", moduleManager.getModules().size());
   }

   private static void registerModule(Supplier<Module> supplier, String description) {
      try {
         moduleManager.register(supplier.get(), description);
      } catch (Throwable t) {
         AugustusNextGen.LOGGER.error("Module registration failed: {}", description, t);
      }
   }

   private static <T extends Module> void resetModule(Class<T> type, Consumer<T> reset) {
      try {
         T module = moduleManager.get(type);
         if (module != null) {
            reset.accept(module);
         }
      } catch (Throwable t) {
         AugustusNextGen.LOGGER.error("Module world reset failed: {}", type.getSimpleName(), t);
      }
   }
}
