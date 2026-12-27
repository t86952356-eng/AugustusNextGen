package net.augustusnextgen.utils.player;

/**
 * Static per-tick bridge for the reference EventSafeWalk behavior: the
 * 1.8.9 Scaffold set {@code safeWalk} (force the vanilla sneak edge-clip
 * without sneaking) or {@code disableSneakSafeWalk} (RemoveSneakStop — kill
 * the vanilla edge-clip even while sneaking). The modern equivalent of that
 * 1.8.9 edge-clip is {@code Player.maybeBackOffFromEdge}, gated by
 * {@code isStayingOnGroundSurface()}, which the PlayerMixin forces through
 * this bridge.
 */
public final class SafeWalkBridge {
   /** True → force the vanilla sneak edge protection on. */
   public static boolean forceSafeWalk;
   /** True → force the vanilla sneak edge protection off. */
   public static boolean disableSneakSafeWalk;

   private SafeWalkBridge() {
   }

   public static void reset() {
      forceSafeWalk = false;
      disableSneakSafeWalk = false;
   }

   /** The effective override for isStayingOnGroundSurface; null = vanilla. */
   public static Boolean overrideForced() {
      if (forceSafeWalk) {
         return Boolean.TRUE;
      }
      if (disableSneakSafeWalk) {
         return Boolean.FALSE;
      }
      return null;
   }
}
