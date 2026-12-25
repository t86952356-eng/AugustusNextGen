package net.augustusnextgen.utils.rotation;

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
      // Keep the last dispatched rotation as the starting point for the next
      // RotationEngine step. The real camera rotation is tracked separately.
      this.previousRotation = new Rotation(this.currentRotation);

      if (this.pendingOwner != null && this.pendingRotation != null && this.mc.player.connection != null) {
         Rotation requested = new Rotation(this.pendingRotation);
         requested.yaw = Mth.wrapDegrees(requested.yaw);
         requested.pitch = Mth.clamp(requested.pitch, -90.0F, 90.0F);
         this.currentRotation = new Rotation(requested);
         this.activeOwner = this.pendingOwner;
         this.activePriority = this.pendingPriority;
         this.mc.player.connection.send(new ServerboundMovePlayerPacket.Rot(
            requested.yaw,
            requested.pitch,
            this.mc.player.onGround(),
            this.mc.player.horizontalCollision
         ));
      } else {
         this.currentRotation = new Rotation(real);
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
      if (this.pendingOwner == module) {
         this.pendingOwner = null;
         this.pendingRotation = null;
         this.pendingPriority = Integer.MAX_VALUE;
      }
      if (this.activeOwner == module) {
         this.activeOwner = null;
         this.activePriority = Integer.MAX_VALUE;
         this.currentRotation = new Rotation(this.realRotation);
      }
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
      return this.activeOwner == null ? this.getRealRotation() : this.getCurrentRotation();
   }

   public int getActivePriority() {
      return this.activePriority;
   }
}
