package net.augustusnextgen;

import net.augustusnextgen.modules.ModuleManager;
import net.augustusnextgen.modules.combat.BowAimbot;
import net.augustusnextgen.modules.combat.KillAura;
import net.augustusnextgen.modules.render.NewGUI;
import net.augustusnextgen.utils.rotation.RotationController;

/** Static managers shared by the client entrypoint and gameplay modules. */
public final class ClientManagers {
   public static ModuleManager moduleManager = new ModuleManager();
   public static RotationController rotationController = new RotationController();

   private ClientManagers() {
   }

   /** Resets gameplay state after a world/player transition. */
   public static void onWorldLoad() {
      BowAimbot bowAimbot = moduleManager.get(BowAimbot.class);
      if (bowAimbot != null) {
         bowAimbot.onWorldLoad();
      }
      KillAura killAura = moduleManager.get(KillAura.class);
      if (killAura != null) {
         killAura.onWorldLoad();
      }
      rotationController.reset();
   }

   /** Registers every module; called from the client entrypoint. */
   public static void init() {
      moduleManager.register(new NewGUI(), "Opens the Rise style NewGUI click menu (experimental port)");
      moduleManager.register(new BowAimbot(), "Modern 1.21.11 bow aimbot test module");
      moduleManager.register(new KillAura(), "Compact modern KillAura using shared target and rotation systems");
   }
}
