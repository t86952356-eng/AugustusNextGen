package net.augustusnextgen.utils.rotation;

import net.augustusnextgen.AugustusNextGen;
import net.augustusnextgen.modules.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;

/**
 * Small modern rotation arbiter used by combat modules.
 *
 * Rotations are sent as rotation-only movement packets. The local player's
 * camera yaw and pitch are deliberately left untouched; this is the silent
 * rotation path used by BowAimbot. The last sent rotation remains available
 * to the input hook for the following movement tick.
 */
public final class RotationController {
   private final Minecraft mc = Minecraft.getInstance();
   private Rotation realRotation = new Rotation();
   private Rotation previousRotation = new Rotation();
   private Rotation currentRotation = new Rotation();
   private Rotation pendingRotation;
   private Module pendingOwner;
   private int pendingPriority = Integer.MAX_VALUE;
   private Module activeOwner;
   private int activePriority = Integer.MAX_VALUE;
   private Module rotationOwner;
   private boolean rotationOverridden;
   private boolean initialized;

   private void ensureInitialized() {
      if (!this.initialized && this.mc.player != null) {
         Rotation real = new Rotation(this.mc.player.getYRot(), this.mc.player.getXRot());
         this.realRotation = real;
         this.previousRotation = new Rotation(real);
         this.currentRotation = new Rotation(real);
         this.initialized = true;
      }
   }

   public void requestRotation(Rotation rotation, int priority, Module owner) {
      if (rotation == null || owner == null) {
         return;
      }
      if (pendingOwner == null || pendingOwner == owner || priority <= pendingPriority) {
         this.pendingRotation = new Rotation(rotation);
         this.pendingOwner = owner;
         this.pendingPriority = priority;
      }
   }

   /** Sends the request made by module tick handlers during this client tick. */
   public void applyPendingRotation() {
      if (this.mc.player == null) {
         this.reset();
         return;
      }
      this.ensureInitialized();

      Rotation real = new Rotation(this.mc.player.getYRot(), this.mc.player.getXRot());
      this.realRotation = real;

      if (this.pendingOwner != null && this.pendingRotation != null && this.mc.player.connection != null) {
         Rotation requested = new Rotation(this.pendingRotation);
         requested.yaw = Mth.wrapDegrees(requested.yaw);
         requested.pitch = Mth.clamp(requested.pitch, -90.0F, 90.0F);
         this.currentRotation = new Rotation(requested);
         this.previousRotation = new Rotation(requested);
         this.activeOwner = this.pendingOwner;
         this.activePriority = this.pendingPriority;
         this.rotationOwner = this.pendingOwner;
         this.rotationOverridden = true;
         this.sendRotation(requested);
         // Modules that release an item in the same tick must do so after the
         // rotation packet, otherwise the server processes the release with
         // the previous rotation.
         try {
            this.activeOwner.onRotationApplied();
         } catch (Throwable t) {
            AugustusNextGen.LOGGER.error("Rotation-applied callback failed: {}",
               this.activeOwner.getModuleName(), t);
         }
      } else {
         // A position-only vanilla packet does not restore the camera rotation.
         // Keep the last dispatched rotation until this owner releases it, but
         // do not report that owner as active for this tick's MoveFix.
         if (!this.rotationOverridden) {
            this.currentRotation = new Rotation(real);
            this.previousRotation = new Rotation(real);
         }
         this.activeOwner = null;
         this.activePriority = Integer.MAX_VALUE;
      }

      this.pendingRotation = null;
      this.pendingOwner = null;
      this.pendingPriority = Integer.MAX_VALUE;
   }

   public boolean isOwnedBy(Module module) {
      return module != null && this.activeOwner == module;
   }

   public boolean isPendingOwner(Module module) {
      return module != null && this.pendingOwner == module;
   }

   public void release(Module module) {
      if (module == null) {
         return;
      }
      if (this.pendingOwner == module) {
         this.pendingOwner = null;
         this.pendingRotation = null;
         this.pendingPriority = Integer.MAX_VALUE;
      }
      boolean restoreCamera = this.rotationOverridden
         && (this.rotationOwner == module || this.activeOwner == module);
      if (this.activeOwner == module) {
         this.activeOwner = null;
         this.activePriority = Integer.MAX_VALUE;
      }
      if (this.rotationOwner == module) {
         this.rotationOwner = null;
      }
      if (restoreCamera) {
         Rotation real = this.mc.player == null
            ? new Rotation(this.realRotation)
            : new Rotation(this.mc.player.getYRot(), this.mc.player.getXRot());
         this.realRotation = real;
         this.currentRotation = new Rotation(real);
         this.previousRotation = new Rotation(real);
         this.rotationOverridden = false;
         if (this.mc.player != null && this.mc.player.connection != null) {
            this.sendRotation(real);
         }
      }
   }

   private void sendRotation(Rotation rotation) {
      this.mc.player.connection.send(new ServerboundMovePlayerPacket.Rot(
         rotation.yaw,
         rotation.pitch,
         this.mc.player.onGround(),
         this.mc.player.horizontalCollision
      ));
   }

   public void reset() {
      this.initialized = false;
      this.realRotation = new Rotation();
      this.previousRotation = new Rotation();
      this.currentRotation = new Rotation();
      this.pendingRotation = null;
      this.pendingOwner = null;
      this.pendingPriority = Integer.MAX_VALUE;
      this.activeOwner = null;
      this.activePriority = Integer.MAX_VALUE;
      this.rotationOwner = null;
      this.rotationOverridden = false;
   }

   public Rotation getPreviousRotation() {
      this.ensureInitialized();
      return new Rotation(this.previousRotation);
   }

   public Rotation getRealRotation() {
      this.ensureInitialized();
      return new Rotation(this.realRotation);
   }

   public Rotation getCurrentRotation() {
      this.ensureInitialized();
      return new Rotation(this.currentRotation);
   }

   public Rotation getMoveFixRotation() {
      return this.rotationOverridden ? this.getCurrentRotation() : this.getRealRotation();
   }

   public int getActivePriority() {
      return this.activePriority;
   }
}
