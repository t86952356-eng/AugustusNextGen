package net.augustusnextgen.utils.player;

/**
 * Static per-tick bridge for the reference EventSprint behavior: the 1.8.9
 * Scaffold forced or suppressed the vanilla sprint state through the
 * sprint event. The modern equivalent is applied by the LocalPlayerMixin
 * after vanilla's own aiStep sprint decision (setSprinting true/false), so
 * the sprint packets and the attribute state follow the module's request.
 */
public final class SprintBridge {
   /** Force sprint on (AllDirection / AllDirectionMotion while moving). */
   public static boolean forceSprint;
   /** Suppress vanilla sprint entirely (Mode "None"). */
   public static boolean suppressSprint;

   private SprintBridge() {
   }

   public static void reset() {
      forceSprint = false;
      suppressSprint = false;
   }
}
