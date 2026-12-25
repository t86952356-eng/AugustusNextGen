package net.augustusnextgen.modules.combat.killaura;

import net.augustusnextgen.utils.interfaces.MC;
import net.minecraft.world.entity.LivingEntity;

/**
 * Small range-hysteresis helper used by the compact KillAura module.
 * It keeps a target briefly inside its extended range instead of dropping it
 * on every tick at the exact boundary. This is a modern compact adaptation,
 * not a claim of byte-for-byte parity with the legacy implementation.
 */
public final class HysteresisRangeTracker implements MC {
   private double currentThreshold;
   private double lastDistance;
   private boolean withinRange;
   private boolean initialized;

   public void reset(double range) {
      this.currentThreshold = Math.max(0.0, range);
      this.lastDistance = 0.0;
      this.withinRange = false;
      this.initialized = true;
   }

   /** Updates the range state and returns whether the entity may be attacked. */
   public boolean update(LivingEntity entity, double range) {
      if (!this.initialized) {
         this.reset(range);
      }
      this.currentThreshold = Math.max(0.0, range);
      if (entity == null || mc.player == null) {
         this.withinRange = false;
         this.lastDistance = 0.0;
         return false;
      }

      double distance = mc.player.distanceTo(entity);
      double hysteresis = Math.max(0.15, this.currentThreshold * 0.12);
      if (!this.withinRange) {
         this.withinRange = distance <= this.currentThreshold;
      } else if (distance > this.currentThreshold + hysteresis) {
         this.withinRange = false;
      }
      this.lastDistance = distance;
      return this.withinRange;
   }

   public boolean isWithinRange() {
      return this.withinRange;
   }

   public double getCurrentThreshold() {
      return this.currentThreshold;
   }

   public double getLastDistance() {
      return this.lastDistance;
   }
}
