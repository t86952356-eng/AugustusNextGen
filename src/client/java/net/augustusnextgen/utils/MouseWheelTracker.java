package net.augustusnextgen.utils;

/**
 * Lean port of Augustus' MouseWheelTracker: wheel deltas are fed by the
 * active screen (mouseScrolled) instead of polling LWJGL Mouse, and are
 * reset every frame after the GUI consumed them (same lastDelta semantics
 * the original event-bus version had).
 */
public class MouseWheelTracker {

   private static final MouseWheelTracker INSTANCE = new MouseWheelTracker();

   public int lastDelta;
   public int accumulatedDelta;

   public static MouseWheelTracker getInstance() {
      return INSTANCE;
   }

   /** Adds a wheel notch in LWJGL units (one notch = 120). */
   public void addDelta(int delta) {
      this.lastDelta = delta;
      this.accumulatedDelta += delta;
   }

   /** Clears the per-frame delta after the GUI read it. */
   public void endFrame() {
      this.lastDelta = 0;
      this.accumulatedDelta = 0;
   }

   /** @deprecated Wheel input is event-driven on modern Minecraft. */
   @Deprecated
   public void pollMouseWheel() {
      // Screen mouseScrolled events call addDelta instead of LWJGL2 polling.
   }

   public int consumeDelta() {
      int value = this.accumulatedDelta;
      this.accumulatedDelta = 0;
      return value;
   }
}
