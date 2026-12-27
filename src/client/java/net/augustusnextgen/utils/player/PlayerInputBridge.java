package net.augustusnextgen.utils.player;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

/**
 * Static per-tick bridge through which the Scaffold module applies its
 * reference EventMoveInput behavior onto the modern LocalPlayer input:
 * forced sneak/jump booleans (they drive the ServerboundPlayerInputPacket,
 * the sneak pose and the sneak edge protection), the reference
 * SneakSlowDown multiplier (rescaling the modern SNEAKING_SPEED-scaled
 * impulse), and hard movement stops (StopAtRotation / StopNoBlocks /
 * StopAtStart).
 *
 * The Scaffold module writes the requests during its client tick; the
 * LocalPlayerMixin consumes them at modifyInput RETURN and the fields are
 * re-evaluated every tick (no cleanup needed beyond nulling by the module).
 */
public final class PlayerInputBridge {
   /** True → force sneak on; False → force sneak off; null → no override. */
   public static Boolean forcedSneak;
   /** True → force jump on; False → force jump off; null → no override. */
   public static Boolean forcedJump;
   /** Reference SneakSlowDown multiplier (null = vanilla sneak speed). */
   public static Float sneakSlowDownMultiplier;
   /** True → zero the movement impulse this tick. */
   public static boolean stopMovement;
   /** Full key-press override (moonwalk recombinations); null = none. */
   public static net.minecraft.world.entity.player.Input pendingKeyOverride;

   private PlayerInputBridge() {
   }

   /** Applies the bridge overrides to the corrected impulse vector. */
   public static Vec2 applyToImpulse(Vec2 impulse, LocalPlayer player) {
      if (impulse == null) {
         return null;
      }
      if (stopMovement) {
         return Vec2.ZERO;
      }
      if (sneakSlowDownMultiplier != null && player != null && player.isShiftKeyDown()) {
         // modern code scaled by SNEAKING_SPEED inside modifyInput already;
         // rescale to the reference multiplier, like the 1.8.9 sneak event
         // multipliers did
         float modern = (float) player.getAttributeValue(Attributes.SNEAKING_SPEED);
         float factor = modern <= 0.0F ? 1.0F : sneakSlowDownMultiplier / modern;
         return impulse.scale(factor);
      }
      return impulse;
   }

   /** Applies the forced sneak/jump booleans onto the key presses record. */
   public static Input applyToKeyPresses(Input original) {
      if (original == null) {
         return original;
      }
      if (pendingKeyOverride != null) {
         Input override = pendingKeyOverride;
         pendingKeyOverride = null;
         boolean shift = forcedSneak == null ? override.shift() : forcedSneak;
         boolean jump = forcedJump == null ? override.jump() : forcedJump;
         if (shift == override.shift() && jump == override.jump()) {
            return override;
         }
         return new Input(override.forward(), override.backward(), override.left(), override.right(),
            jump, shift, override.sprint());
      }
      boolean shift = forcedSneak == null ? original.shift() : forcedSneak;
      boolean jump = forcedJump == null ? original.jump() : forcedJump;
      if (shift == original.shift() && jump == original.jump()) {
         return original;
      }
      return new Input(original.forward(), original.backward(), original.left(), original.right(),
         jump, shift, original.sprint());
   }

   /** Clears every override (module disable / world unload). */
   public static void reset() {
      forcedSneak = null;
      forcedJump = null;
      sneakSlowDownMultiplier = null;
      stopMovement = false;
      pendingKeyOverride = null;
   }
}
