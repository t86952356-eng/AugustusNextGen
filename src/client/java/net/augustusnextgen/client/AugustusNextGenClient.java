package net.augustusnextgen.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.augustusnextgen.AugustusNextGen;
import net.augustusnextgen.ClientManagers;
import net.augustusnextgen.modules.render.NewGUI;
import net.augustusnextgen.utils.simulation.EntityPredictionHistory;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Client entrypoint.
 *
 * Phase 2 wiring: the NewGUI module (main menu, opened with RShift) and
 * per-tick dispatch to enabled modules (Module.onTick). Rotation / place /
 * clicker / switch systems and Scaffold arrive in the next phases.
 */
public class AugustusNextGenClient implements ClientModInitializer {

   /** Key that opens the NewGUI main menu (same key Augustus used). */
   public static KeyMapping newGuiKey;
   private ClientLevel lastLevel;
   private LocalPlayer lastPlayer;

   @Override
   public void onInitializeClient() {
      AugustusNextGen.LOGGER.info("{} client initializing", AugustusNextGen.NAME);

      // module registry (NewGUI, ...)
      ClientManagers.init();
      ClientManagers.configManager.init();
      ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ClientManagers.configManager.save());

      // RShift opens the NewGUI (1.21.11 key categories are registered ids)
      KeyMapping.Category category = KeyMapping.Category.register(
         Identifier.fromNamespaceAndPath(AugustusNextGen.MOD_ID, "main")
      );
      newGuiKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
         "key.augustusnextgen.newgui",
         InputConstants.Type.KEYSYM,
         GLFW.GLFW_KEY_RIGHT_SHIFT,
         category
      ));

      ClientTickEvents.END_CLIENT_TICK.register(client -> {
         if (client.level != this.lastLevel || client.player != this.lastPlayer) {
            this.lastLevel = client.level;
            this.lastPlayer = client.player;
            ClientManagers.onWorldLoad();
            EntityPredictionHistory.clear();
         }
         if (newGuiKey.consumeClick()) {
            net.augustusnextgen.modules.Module module = findNewGui();
            if (module != null) {
               module.toggle();
            }
         }
         if (client.level != null) {
            try {
               EntityPredictionHistory.tick(client);
            } catch (Throwable t) {
               // Prediction is an aid, not a prerequisite for module ticking or
               // rotation packets. A bad entity must not disable BowAimbot.
               AugustusNextGen.LOGGER.error("Entity prediction tick failed", t);
            }
         }
         try {
            ClientManagers.moduleManager.onTick();
         } catch (Throwable t) {
            AugustusNextGen.LOGGER.error("Module dispatch failed", t);
         }
         // Rotation is applied by LocalPlayerMixin at the next player tick,
         // before input and vanilla movement packets. Applying it here would
         // be too late for this tick's movement and MoveFix.
         if (client.level == null || client.player == null) {
            EntityPredictionHistory.clear();
            ClientManagers.rotationController.reset();
         }
      });
   }

   private static net.augustusnextgen.modules.Module findNewGui() {
      for (Object object : ClientManagers.moduleManager.getModules()) {
         if (object instanceof NewGUI) {
            return (NewGUI)object;
         }
      }
      return null;
   }
}
