package net.augustusnextgen.utils.player;

/**
 * Static per-tick gate through which the Scaffold module suppresses vanilla
 * click processing — the modern equivalent of the reference EventClick
 * cancel + blockAllClicks(true) the 1.8.9 Scaffold issued from its click
 * handler. The MinecraftMixin reads these flags at startUseItem/startAttack.
 */
public final class ClickControl {
   /** Block vanilla right-click processing (startUseItem) this tick. */
   public static boolean blockVanillaUse;
   /** Block vanilla left-click processing (startAttack) this tick. */
   public static boolean blockVanillaAttack;

   private ClickControl() {
   }

   public static void reset() {
      blockVanillaUse = false;
      blockVanillaAttack = false;
   }
}
