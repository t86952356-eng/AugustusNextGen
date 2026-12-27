package net.augustusnextgen.utils.rotation;

import net.augustusnextgen.AugustusNextGen;
import net.augustusnextgen.modules.Module;
import net.augustusnextgen.utils.simulation.MoveFixMovementPredictor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/**
 * Shared server-rotation arbiter for the combat modules.
 *
 * The player rotation is the rotation sent to the server. Mouse look is kept
 * separately in {@link #realRotation}; Camera and movement code use that real
 * rotation where the legacy client did. A requested rotation is applied to the
 * local player before its vanilla movement packets are sent, then the owner is
 * notified so attacks/releases cannot overtake the rotation packet.
 *
 * Parity notes against the reference 1.8.9 RotationController (Augustus
 * {@code utils/rotation/RotationController}):
 * - the reference smooth-back rotation is driven by the RotationHandler
 *   module whose shipped default {@code SmoothBackRotate} is "None" — an
 *   instant return, which is what {@link #restoreRealRotation()} does here;
 * - reference {@code holdTicks} keeps the last server rotation for N ticks
 *   after the owner stops requesting it; ported via the {@code holdTicks}
 * argument of {@link #requestRotation(Rotation, int, Module, MoveFixMode,
 * boolean, int)}.
 */
public final class RotationController {
   private static final int NO_PRIORITY = Integer.MAX_VALUE;

   private final net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
   private LocalPlayer initializedPlayer;
   private Rotation realRotation = new Rotation();
   private Rotation previousRealRotation = new Rotation();
   private Rotation previousRotation = new Rotation();
   private Rotation currentRotation = new Rotation();
   private Rotation lastTickRotation = new Rotation();
   private Rotation lastSentRotation;
   private Rotation pendingRotation;
   private Module pendingOwner;
   private int pendingPriority = NO_PRIORITY;
   private MoveFixMode pendingMoveFixMode = MoveFixMode.NONE;
   private boolean pendingPreventInstantReverse;
   private int pendingHoldTicks;
   private Module activeOwner;
   private int activePriority = NO_PRIORITY;
   private Module rotationOwner;
   private Module lastRotationOwner;
   private int holdTicksRemaining;
   private boolean rotationOverridden;
   private MoveFixMode activeMoveFixMode = MoveFixMode.NONE;
   private boolean activePreventInstantReverse;
   private float yawDriftOffset;
   private boolean moveFixActive;
   private float previousForwardInput;
   private boolean initialized;
   private boolean rotationAppliedThisTick;
   private boolean rotationPacketPending;
   private boolean rotationPacketReady;
   private Module callbackOwner;
   private boolean callbackPending;
   private int sentRotationCount;
   private int lastRotationLogTick = -1;

   private void ensureInitialized() {
      LocalPlayer player = this.mc.player;
      if (player == null) {
         return;
      }
      if (!this.initialized || this.initializedPlayer != player) {
         Rotation real = new Rotation(player.getYRot(), player.getXRot());
         this.initializedPlayer = player;
         this.realRotation = new Rotation(real);
         this.previousRealRotation = new Rotation(real);
         this.previousRotation = new Rotation(real);
         this.currentRotation = new Rotation(real);
         this.lastTickRotation = new Rotation(real);
         this.pendingRotation = null;
         this.pendingOwner = null;
         this.pendingPriority = NO_PRIORITY;
         this.activeOwner = null;
         this.activePriority = NO_PRIORITY;
         this.rotationOwner = null;
         this.rotationOverridden = false;
         this.activeMoveFixMode = MoveFixMode.NONE;
         this.activePreventInstantReverse = false;
         this.yawDriftOffset = 0.0F;
         this.moveFixActive = false;
         this.previousForwardInput = 0.0F;
         this.lastSentRotation = null;
         this.rotationAppliedThisTick = false;
         this.rotationPacketPending = false;
         this.rotationPacketReady = false;
         this.callbackOwner = null;
         this.callbackPending = false;
         this.initialized = true;
      }
   }

   /** Called at the start of the local-player tick as a fallback synchronization point. */
   public void onLocalPlayerTick(LocalPlayer player) {
      if (player == null) {
         this.reset();
         return;
      }
      this.ensureInitialized();
      // A request is applied by LocalPlayerMixin before AbstractClientPlayer.tick.
      // Reset the per-tick gate so sendPosition can be used as a fallback without
      // applying the same request twice.
      this.rotationAppliedThisTick = false;
      this.rotationPacketPending = false;
      this.rotationPacketReady = false;
      this.callbackOwner = null;
      this.callbackPending = false;
      this.previousRealRotation = new Rotation(this.realRotation);
      if (!this.rotationOverridden) {
         Rotation actual = new Rotation(player.getYRot(), player.getXRot());
         if (!actual.equalsRotation(this.realRotation)) {
            this.realRotation = new Rotation(actual);
         }
         this.currentRotation = new Rotation(actual);
         this.previousRotation = new Rotation(actual);
         this.lastTickRotation = new Rotation(actual);
      }
   }

   /**
    * Receives the before/after angles from MouseHandler.turnPlayer. Vanilla
    * has already applied the mouse delta; this method separates the real view
    * from the rotation currently being sent to the server.
    */
   public void onMouseTurn(float beforeYaw, float beforePitch, float afterYaw, float afterPitch) {
      if (this.mc.player == null || !Float.isFinite(beforeYaw) || !Float.isFinite(beforePitch)
         || !Float.isFinite(afterYaw) || !Float.isFinite(afterPitch)) {
         return;
      }
      this.ensureInitialized();
      float deltaYaw = Mth.wrapDegrees(afterYaw - beforeYaw);
      float deltaPitch = afterPitch - beforePitch;
      this.previousRealRotation = new Rotation(this.realRotation);
      this.realRotation.yaw = Mth.wrapDegrees(this.realRotation.yaw + deltaYaw);
      this.realRotation.pitch = Mth.clamp(this.realRotation.pitch + deltaPitch, -90.0F, 90.0F);

      LocalPlayer player = this.mc.player;
      if (this.rotationOverridden) {
         // Do not let the mouse overwrite the angles used by this tick's
         // movement packet. The real view still advances independently.
         player.setYRot(this.currentRotation.yaw);
         player.setXRot(this.currentRotation.pitch);
      } else {
         player.setYRot(this.realRotation.yaw);
         player.setXRot(this.realRotation.pitch);
         this.currentRotation = new Rotation(this.realRotation);
         this.previousRotation = new Rotation(this.realRotation);
      }
   }

   public void requestRotation(Rotation rotation, int priority, Module owner) {
      this.requestRotation(rotation, priority, owner, MoveFixMode.NONE, false, 0);
   }

   public void requestRotation(Rotation rotation, int priority, Module owner,
      MoveFixMode moveFixMode, boolean preventInstantReverse) {
      this.requestRotation(rotation, priority, owner, moveFixMode, preventInstantReverse, 0);
   }

   /**
    * Reference {@code requestRotation(rotation, priority, module, holdTicks)}:
    * {@code holdTicks} keeps the requested rotation alive for N ticks after
    * the module stops re-requesting it (the reference decremented the counter
    * in beginRotationTick and re-adopted the previous rotation in
    * applyServerRotation).
    */
   public void requestRotation(Rotation rotation, int priority, Module owner,
      MoveFixMode moveFixMode, boolean preventInstantReverse, int holdTicks) {
      if (rotation == null || owner == null || this.mc.player == null) {
         return;
      }
      this.ensureInitialized();
      // Lower numeric values have higher priority, matching the legacy
      // RotationController. The same owner may replace its own request.
      if (this.pendingOwner == null || this.pendingOwner == owner || priority < this.pendingPriority) {
         this.pendingRotation = new Rotation(rotation);
         this.pendingOwner = owner;
         this.pendingPriority = priority;
         this.pendingMoveFixMode = moveFixMode == null ? MoveFixMode.NONE : moveFixMode;
         this.pendingPreventInstantReverse = preventInstantReverse;
         this.pendingHoldTicks = Math.max(0, holdTicks);
      }
   }

   /** Applies the winning request before vanilla movement and input processing. */
   public void applyPendingRotation() {
      LocalPlayer player = this.mc.player;
      if (player == null) {
         this.reset();
         return;
      }
      this.ensureInitialized();
      if (this.rotationAppliedThisTick) {
         return;
      }
      if (player.connection == null || !player.connection.hasClientLoaded()) {
         // Keep the request pending until the connection is ready. Sending a
         // rotation packet while the client is still loading can be dropped.
         return;
      }
      this.rotationAppliedThisTick = true;
      this.rotationPacketPending = false;
      this.rotationPacketReady = false;

      if (this.pendingOwner != null && this.pendingRotation != null) {
         Rotation requested = new Rotation(this.pendingRotation);
         requested.yaw = Mth.wrapDegrees(requested.yaw);
         requested.pitch = Mth.clamp(requested.pitch, -90.0F, 90.0F);
         boolean alreadySent = this.lastSentRotation != null
            && this.lastSentRotation.equalsRotation(requested);
         this.lastTickRotation = new Rotation(this.previousRotation);
         // Keep the last requested angles as the smoothing base. This matches
         // the reference controller's next-tick rotation stage.
         this.previousRotation = new Rotation(requested);
         this.currentRotation = new Rotation(requested);
         this.activeOwner = this.pendingOwner;
         this.activePriority = this.pendingPriority;
         this.rotationOwner = this.pendingOwner;
         this.rotationOverridden = true;
         this.activeMoveFixMode = this.pendingMoveFixMode;
         this.activePreventInstantReverse = this.pendingPreventInstantReverse;
         this.lastRotationOwner = this.pendingOwner;
         this.holdTicksRemaining = this.pendingHoldTicks;

         // Do not send a second rotation packet here. Vanilla's sendPosition
         // (or its passenger branch) emits the requested angles later in this
         // same LocalPlayer.tick. The camera remains independent through the
         // real view-angle mixin.
         player.setYRot(requested.yaw);
         player.setXRot(requested.pitch);
         this.rotationPacketPending = !alreadySent;
         this.rotationPacketReady = alreadySent;

         // Invoke the module only after LocalPlayer.tick has finished its
         // vanilla movement packet. This keeps rotation -> movement -> attack
         // and rotation -> movement -> bow release packet ordering.
         this.callbackOwner = this.activeOwner;
         this.callbackPending = this.activeOwner != null;
      } else {
         this.callbackOwner = null;
         this.callbackPending = false;
         this.activeOwner = null;
         this.activePriority = NO_PRIORITY;
         this.activeMoveFixMode = MoveFixMode.NONE;
         this.activePreventInstantReverse = false;
         if (this.rotationOverridden && this.holdTicksRemaining > 0 && this.lastRotationOwner != null) {
            // Reference applyServerRotation hold: re-adopt the previous
            // rotation for N ticks after the owner stopped requesting it.
            this.holdTicksRemaining--;
            this.lastTickRotation = new Rotation(this.previousRotation);
            Rotation held = new Rotation(this.previousRotation);
            this.currentRotation = held;
            player.setYRot(held.yaw);
            player.setXRot(held.pitch);
         } else if (this.rotationOverridden) {
            this.holdTicksRemaining = 0;
            this.lastRotationOwner = null;
            this.restoreRealRotation();
         } else {
            Rotation actual = new Rotation(player.getYRot(), player.getXRot());
            if (!actual.equalsRotation(this.realRotation)) {
               this.previousRealRotation = new Rotation(this.realRotation);
               this.realRotation = new Rotation(actual);
            }
            this.currentRotation = new Rotation(actual);
            this.previousRotation = new Rotation(actual);
         }
      }

      this.pendingRotation = null;
      this.pendingOwner = null;
      this.pendingPriority = NO_PRIORITY;
      this.pendingMoveFixMode = MoveFixMode.NONE;
      this.pendingPreventInstantReverse = false;
      this.pendingHoldTicks = 0;
   }

   /**
    * Vanilla omits a rotation packet when its angles and status have not
    * changed. Keep the callback from stalling on an unchanged request, while
    * normal changed rotations continue to use vanilla's single movement packet.
    */
   public void ensureRotationPacketSent() {
      LocalPlayer player = this.mc.player;
      if (!this.rotationPacketPending || player == null || player.connection == null
         || !this.rotationOverridden || this.activeOwner == null) {
         return;
      }
      Rotation requested = new Rotation(this.currentRotation);
      player.setYRot(requested.yaw);
      player.setXRot(requested.pitch);
      player.connection.send(new ServerboundMovePlayerPacket.Rot(
         requested.yaw,
         requested.pitch,
         player.onGround(),
         player.horizontalCollision
      ));
      this.onMovementPacketSent();
   }

   /** Records the rotation emitted by vanilla's movement packet. */
   public void onMovementPacketSent() {
      LocalPlayer player = this.mc.player;
      if (player == null) {
         return;
      }
      Rotation actual = new Rotation(player.getYRot(), player.getXRot());
      this.lastSentRotation = new Rotation(actual);
      if (this.rotationPacketPending && this.rotationOverridden && this.activeOwner != null
         && actual.equalsRotation(this.currentRotation)) {
         this.rotationPacketPending = false;
         this.rotationPacketReady = true;
         this.sentRotationCount++;
         this.logRotationIfNeeded(player, this.currentRotation);
      }
   }

   /** Runs after LocalPlayer.tick, after vanilla has sent its movement packet. */
   public void onLocalPlayerTickComplete() {
      LocalPlayer player = this.mc.player;
      if (player != null && player.isPassenger()) {
         // The passenger branch sends ServerboundMovePlayerPacket.Rot directly
         // and does not call sendPosition(). LocalPlayer.tick() can return
         // before that branch when the connection is not loaded, so only
         // acknowledge a packet after the connection has actually been ready.
         if (player.connection != null && player.connection.hasClientLoaded()) {
            this.onMovementPacketSent();
         }
      } else if (this.rotationPacketPending) {
         // Vanilla sent no rotation-bearing packet (most commonly because the
         // angles were unchanged). Send the requested rotation explicitly so
         // the callback never runs against an older server rotation.
         this.ensureRotationPacketSent();
      }
      if (!this.callbackPending) {
         return;
      }
      Module owner = this.callbackOwner;
      this.callbackOwner = null;
      this.callbackPending = false;
      if (owner == null || !this.isOwnedBy(owner) || !this.rotationPacketReady) {
         return;
      }
      try {
         owner.onRotationApplied();
      } catch (Throwable t) {
         AugustusNextGen.LOGGER.error("Rotation-applied callback failed: {}", owner.getModuleName(), t);
      }
   }

   private void logRotationIfNeeded(LocalPlayer player, Rotation requested) {
      if (player.tickCount - this.lastRotationLogTick < 20
         && this.lastSentRotation != null
         && Math.abs(Mth.wrapDegrees(requested.yaw - this.lastSentRotation.yaw)) < 0.5F
         && Math.abs(requested.pitch - this.lastSentRotation.pitch) < 0.5F) {
         return;
      }
      this.lastRotationLogTick = player.tickCount;
      AugustusNextGen.LOGGER.info("[Rotation] applied owner={} yaw={} pitch={} packet={}",
         this.activeOwner == null ? "none" : this.activeOwner.getModuleName(),
         requested.yaw, requested.pitch, this.sentRotationCount);
   }

   private void restoreRealRotation() {
      Rotation real = new Rotation(this.realRotation);
      this.currentRotation = new Rotation(real);
      this.previousRotation = new Rotation(real);
      this.activeOwner = null;
      this.activePriority = NO_PRIORITY;
      this.rotationOwner = null;
      this.rotationOverridden = false;
      this.activeMoveFixMode = MoveFixMode.NONE;
      this.activePreventInstantReverse = false;
      if (this.mc.player != null) {
         this.mc.player.setYRot(real.yaw);
         this.mc.player.setXRot(real.pitch);
      }
   }

   public boolean isOwnedBy(Module module) {
      return module != null && this.activeOwner == module && this.rotationOverridden;
   }

   public boolean isPendingOwner(Module module) {
      return module != null && this.pendingOwner == module;
   }

   public boolean hasNoActiveOwner() {
      return this.activeOwner == null;
   }

   public void release(Module module) {
      if (module == null) {
         return;
      }
      if (this.callbackOwner == module) {
         this.callbackOwner = null;
         this.callbackPending = false;
      }
      if (this.pendingOwner == module) {
         this.pendingOwner = null;
         this.pendingRotation = null;
         this.pendingPriority = NO_PRIORITY;
         this.pendingMoveFixMode = MoveFixMode.NONE;
         this.pendingPreventInstantReverse = false;
         this.pendingHoldTicks = 0;
      }
      boolean ownsRotation = this.rotationOwner == module || this.activeOwner == module;
      if (!ownsRotation) {
         return;
      }
      // If another module already won this tick, let applyPendingRotation
      // transfer ownership instead of sending a temporary real-rotation packet.
      if (this.pendingOwner != null && this.pendingOwner != module) {
         return;
      }
      this.restoreRealRotation();
   }

   public void reset() {
      this.initialized = false;
      this.initializedPlayer = null;
      this.realRotation = new Rotation();
      this.previousRealRotation = new Rotation();
      this.previousRotation = new Rotation();
      this.currentRotation = new Rotation();
      this.lastTickRotation = new Rotation();
      this.lastSentRotation = null;
      this.pendingRotation = null;
      this.pendingOwner = null;
      this.pendingPriority = NO_PRIORITY;
      this.pendingMoveFixMode = MoveFixMode.NONE;
      this.pendingPreventInstantReverse = false;
      this.activeOwner = null;
      this.activePriority = NO_PRIORITY;
      this.rotationOwner = null;
      this.rotationOverridden = false;
      this.activeMoveFixMode = MoveFixMode.NONE;
      this.activePreventInstantReverse = false;
      this.lastRotationOwner = null;
      this.holdTicksRemaining = 0;
      this.yawDriftOffset = 0.0F;
      this.moveFixActive = false;
      this.previousForwardInput = 0.0F;
      this.rotationAppliedThisTick = false;
      this.rotationPacketPending = false;
      this.rotationPacketReady = false;
      this.callbackOwner = null;
      this.callbackPending = false;
      this.sentRotationCount = 0;
      this.lastRotationLogTick = -1;
   }

   public Rotation getPreviousRotation() {
      this.ensureInitialized();
      return new Rotation(this.previousRotation);
   }

   public Rotation getLastTickRotation() {
      this.ensureInitialized();
      return new Rotation(this.lastTickRotation);
   }

   public Rotation getRealRotation() {
      this.ensureInitialized();
      return new Rotation(this.realRotation);
   }

   public Rotation getRealPreviousRotation() {
      this.ensureInitialized();
      return new Rotation(this.previousRealRotation);
   }

   public Rotation getCurrentRotation() {
      this.ensureInitialized();
      return new Rotation(this.currentRotation);
   }

   public Rotation getLastSentRotation() {
      return this.lastSentRotation == null ? null : new Rotation(this.lastSentRotation);
   }

   public Rotation getMoveFixRotation() {
      return this.rotationOverridden ? this.getCurrentRotation() : this.getRealRotation();
   }

   public float getViewYaw(float partialTicks) {
      this.ensureInitialized();
      float delta = Mth.wrapDegrees(this.realRotation.yaw - this.previousRealRotation.yaw);
      return this.previousRealRotation.yaw + delta * Mth.clamp(partialTicks, 0.0F, 1.0F);
   }

   public float getViewPitch(float partialTicks) {
      this.ensureInitialized();
      return Mth.lerp(Mth.clamp(partialTicks, 0.0F, 1.0F),
         this.previousRealRotation.pitch, this.realRotation.pitch);
   }

   public boolean isRotationOverridden() {
      return this.rotationOverridden;
   }

   public int getActivePriority() {
      return this.activePriority;
   }

   public MoveFixMode getActiveMoveFixMode() {
      return this.rotationOverridden ? this.activeMoveFixMode : MoveFixMode.NONE;
   }

   public boolean isPreventInstantReverse() {
      return this.rotationOverridden && this.activePreventInstantReverse;
   }

   public int getSentRotationCount() {
      return this.sentRotationCount;
   }

   /**
    * Converts the corrected analog vector to the boolean input state sent to
    * the server. Modern ServerboundPlayerInputPacket contains key booleans,
    * not a Vec2; without this, the server would keep using raw movement even
    * though the local player used MoveFix.
    */
   public Input correctKeyPresses(Input original, Vec2 corrected) {
      if (original == null || corrected == null) {
         return original;
      }
      boolean forward = corrected.y > 0.0F;
      boolean backward = corrected.y < 0.0F;
      boolean left = corrected.x > 0.0F;
      boolean right = corrected.x < 0.0F;
      if (forward == original.forward() && backward == original.backward()
         && left == original.left() && right == original.right()) {
         return original;
      }
      return new Input(forward, backward, left, right,
         original.jump(), original.shift(), original.sprint());
   }

   /**
    * Applies the reference MoveFix state machine to vanilla's normalized input.
    * NONE is pass-through except for the final tick after Default/Advanced.
    * Advanced drift is updated after the current tick's sector transform.
    */
   public Vec2 correctMoveInput(Vec2 original) {
      LocalPlayer player = this.mc.player;
      if (original == null || player == null) {
         return original;
      }

      MoveFixMode mode = this.getActiveMoveFixMode();
      if (!this.moveFixActive && mode == MoveFixMode.NONE) {
         this.yawDriftOffset = 0.0F;
         this.moveFixActive = false;
         this.previousForwardInput = Math.signum(original.y);
         return original;
      }

      float realYaw = this.realRotation.yaw;
      float serverYaw = this.currentRotation.yaw;
      float difference = Mth.wrapDegrees(realYaw + this.yawDriftOffset - serverYaw);
      Vec2 corrected = MoveFixUtil.rotateSector(original, difference);
      float inputLimit = 1.0F;
      if (player.isShiftKeyDown()) {
         inputLimit = 0.3F;
         if (player.getAttributes() != null) {
            inputLimit = (float) player.getAttributeValue(Attributes.SNEAKING_SPEED);
         }
      }
      float correctedX = Mth.clamp(corrected.x, -inputLimit, inputLimit);
      float correctedY = Mth.clamp(corrected.y, -inputLimit, inputLimit);

      // The legacy check compares the previous forward impulse with the
      // corrected one. KeyboardInput normalizes diagonals, so use its sign as
      // the equivalent -1/0/+1 impulse for this threshold check.
      float correctedForwardImpulse = Math.signum(correctedY);
      if (!player.isShiftKeyDown() && this.activePreventInstantReverse) {
         float reverseDelta = this.previousForwardInput - correctedForwardImpulse;
         if (reverseDelta >= 2.0F || reverseDelta <= -2.0F) {
            correctedY = 0.0F;
            correctedForwardImpulse = 0.0F;
         }
      }

      if (mode == MoveFixMode.ADVANCED) {
         float inputYaw = realYaw;
         float forward = original.y;
         float strafe = original.x;
         if (forward < 0.0F) {
            inputYaw += 180.0F;
         }
         float multiplier = forward < 0.0F ? -0.5F : forward > 0.0F ? 0.5F : 1.0F;
         if (strafe > 0.0F) {
            inputYaw -= 90.0F * multiplier;
         }
         if (strafe < 0.0F) {
            inputYaw += 90.0F * multiplier;
         }

         Vec3 predicted = MoveFixMovementPredictor.predictNextPosition(player, new Vec2(correctedX, correctedY));
         double dx = predicted.x() - player.getX();
         double dz = predicted.z() - player.getZ();
         if (dx * dx + dz * dz > 1.0E-8) {
            float predictedYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
            float steppedYaw = MoveFixUtil.updateAngle(inputYaw, predictedYaw, 180.0F);
            this.yawDriftOffset += inputYaw - steppedYaw;
         }
      } else {
         this.yawDriftOffset = 0.0F;
      }

      this.moveFixActive = mode != MoveFixMode.NONE;
      // The reference passes the previous post-MoveFix moveForward into the
      // next update. Compare impulse signs because modern KeyboardInput
      // normalizes diagonals to sqrt(0.5), while the legacy threshold expects
      // full forward/back impulses.
      this.previousForwardInput = correctedForwardImpulse;
      return new Vec2(correctedX, correctedY);
   }
}
