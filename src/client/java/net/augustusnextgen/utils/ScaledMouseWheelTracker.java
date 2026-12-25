package net.augustusnextgen.utils;

/** Scales wheel deltas by four, matching the original scaled tracker. */
public class ScaledMouseWheelTracker extends MouseWheelTracker {
   public ScaledMouseWheelTracker() {
      super();
   }

   @Override
   public void addDelta(int delta) {
      super.addDelta(delta * 4);
   }

   @Override
   @Deprecated
   public void pollMouseWheel() {
      // Modern Minecraft supplies wheel events through addDelta.
   }
}
