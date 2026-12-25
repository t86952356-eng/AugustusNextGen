package net.augustusnextgen.modules.combat;

import java.awt.Color;
import java.util.Optional;
import net.augustusnextgen.AugustusNextGen;
import net.augustusnextgen.ClientManagers;
import net.augustusnextgen.clickgui.newgui.NewGuiScreen;
import net.augustusnextgen.modules.Categorys;
import net.augustusnextgen.modules.Module;
import net.augustusnextgen.settings.BooleanValue;
import net.augustusnextgen.settings.DoubleValue;
import net.augustusnextgen.settings.SettingGroup;
import net.augustusnextgen.settings.StringValue;
import net.augustusnextgen.settings.TargetSelectionSettings;
import net.augustusnextgen.utils.TuplePair;
import net.augustusnextgen.utils.combat.EntityTargetSelector;
import net.augustusnextgen.utils.combat.TargetFilterPresets;
import net.augustusnextgen.utils.rotation.EntityBoundsUtil;
import net.augustusnextgen.utils.rotation.HitboxAngleUtil;
import net.augustusnextgen.utils.rotation.Rotation;
import net.augustusnextgen.utils.rotation.RotationEngine;
import net.augustusnextgen.utils.input.MouseInputUtil;
import net.augustusnextgen.utils.simulation.ProjectileSimulator;
import net.augustusnextgen.utils.simulation.TrajectoryPredictionUtil;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * Modern BowAimbot test module for Minecraft 1.21.11.
 *
 * The module keeps the reference mode, FOV, target, AutoShoot, brute-force and
 * MoveFix controls. It uses LivingEntity/EntityType APIs instead of the old
 * EntityLivingBase and tag names. The New mode uses the modern bow-only
 * ProjectileSimulator; the legacy multi-projectile simulator is not required
 * for this module.
 */
public final class BowAimbot extends Module {
   private final StringValue mode;
   public final SettingGroup rotations;
   public final DoubleValue fovYaw;
   public final DoubleValue fovPitch;
   public final StringValue moveFix;
   public final BooleanValue moveFixIntave;
   public final BooleanValue autoShoot;
   public final BooleanValue noHorizontalBruteforce;
   private final TargetSelectionSettings targetSelection;
   private final RotationEngine rotationEngine;

   private LivingEntity target;
   private long aimTicks;
   private boolean hasValidTrajectory;
   private boolean wasFullyCharged;
   private boolean releaseRequested;
   private boolean useRequestPending = true;
   private int useRequestAttempts;
   private int nextUseRequestTick = -1;
   private int lastTargetId = -1;
   private int lastLoggedTargetId = -1;
   private long lastLoggedRotationTick = -1L;
   private String lastBlockedStatus = "";
   private long lastBlockedStatusLogMs;

   public BowAimbot() {
      super("BowAimbot", "BogenZiehlhilfe", new Color(12, 219, 77), Categorys.COMBAT);
      this.mode = new StringValue(this, "Mode", "Old", new String[]{"Old", "New"});
      this.rotations = new SettingGroup(this, "Rotations", true);
      this.fovYaw = new DoubleValue(this, "FovYaw", 90.0, 0.0, 180.0, 0);
      this.fovYaw.markVisualOnly();
      this.fovPitch = new DoubleValue(this, "FovPitch", 90.0, 0.0, 180.0, 0);
      this.fovPitch.markVisualOnly();
      this.moveFix = new StringValue(this, "MoveFix", "Default", new String[]{"None", "Default", "Advanced"});
      this.moveFix.withDisplayName("SilentMoveFix");
      this.moveFixIntave = new BooleanValue(this, "MoveFixIntave", true);
      this.moveFixIntave.withVisibility(() -> !"None".equals(this.moveFix.getSelectedValue()));
      this.autoShoot = new BooleanValue(this, "AutoShoot", true);
      this.noHorizontalBruteforce = new BooleanValue(this, "No horizontal bruteforce", false);
      this.noHorizontalBruteforce.withVisibility(this::isNewModeSelected);
      this.targetSelection = new TargetSelectionSettings(this, TargetFilterPresets.createCombatFilter());
      this.targetSelection.withSorting();
      this.rotationEngine = new RotationEngine(this, this.rotations);
   }

   @Override
   public void onEnable() {
      this.stopAiming();
      this.rotationEngine.reset();
      this.lastLoggedTargetId = -1;
      this.lastLoggedRotationTick = -1L;
      this.lastBlockedStatus = "";
      this.lastBlockedStatusLogMs = 0L;
      this.resetUseRequest();
      // Enabling from NewGUI should immediately return control to the game;
      // otherwise the module correctly waits forever behind the open screen.
      if (this.mc.screen instanceof NewGuiScreen) {
         this.mc.setScreen(null);
      }
      AugustusNextGen.LOGGER.info("[BowAimbot] enabled; hold Use/right mouse with a bow");
      AugustusNextGen.LOGGER.info("[BowAimbot] inventory: {}", this.getInventoryDiagnostic());
   }

   @Override
   public void onDisable() {
      this.stopAiming();
      this.rotationEngine.reset();
      this.resetUseRequest();
      AugustusNextGen.LOGGER.info("[BowAimbot] disabled");
   }

   /** Clears module state when a world or local player is replaced. */
   public void onWorldLoad() {
      this.clearTarget();
      this.rotationEngine.reset();
      this.resetUseRequest();
   }

   @Override
   public void onTick() {
      LocalPlayer player = this.mc.player;
      if (player != null && this.mc.level != null && this.mc.screen == null) {
         this.updateBowUse(player);
      }
      if (!this.canAimBow()) {
         this.logBlockedStatus(this.getBlockedReason());
         this.stopAiming();
         return;
      }

      this.targetSelection.setCurrentTarget(this.target);
      this.target = null;
      this.hasValidTrajectory = false;
      this.target = this.findTarget();
      if (this.target == null) {
         this.logBlockedStatus("no valid target in FOV with line of sight");
         this.stopAiming();
         return;
      }
      if (this.target.getId() != this.lastTargetId) {
         this.lastTargetId = this.target.getId();
         this.lastLoggedRotationTick = -1L;
         this.rotationEngine.reset();
      }
      if (this.target.getId() != this.lastLoggedTargetId) {
         this.lastLoggedTargetId = this.target.getId();
         AugustusNextGen.LOGGER.info("[BowAimbot] target acquired: id={}, name={}",
            this.target.getId(), this.target.getName().getString());
      }
      this.lastBlockedStatus = "";

      float yaw;
      float pitch;
      if (this.isNewModeSelected()) {
         TuplePair result = this.calculateTrajectoryAngles(this.target, this.getBowStack(), 4);
         int flightTick = (Integer) result.getFirst();
         if (flightTick == -1) {
            this.logBlockedStatus("no simulated arrow trajectory to the target");
            this.stopAiming();
            return;
         }
         float[] angles = (float[]) result.getSecond();
         yaw = angles[0];
         pitch = angles[1];
         this.hasValidTrajectory = true;
      } else {
         float[] angles = this.calculateOldModeAngles(player, this.target);
         yaw = angles[0];
         pitch = angles[1];
      }

      Rotation rotation = this.rotationEngine.rotateTowards(
         yaw, pitch, ClientManagers.rotationController.getPreviousRotation());
      ClientManagers.rotationController.requestRotation(rotation, 4, this);
      this.aimTicks++;
      if (this.lastLoggedRotationTick < 0L
         || this.mc.player.tickCount - this.lastLoggedRotationTick >= 20) {
         this.lastLoggedRotationTick = this.mc.player.tickCount;
         AugustusNextGen.LOGGER.info("[BowAimbot] rotation requested: target={}, yaw={}, pitch={}",
            this.target.getId(), rotation.yaw, rotation.pitch);
      }

      this.releaseRequested = false;
      if (this.autoShoot.getValue() && this.aimTicks > 1L
         && ClientManagers.rotationController.isPendingOwner(this)
         && this.hasArrowsInInventory(this.getBowStack()) && this.shouldReleaseBow()) {
         // RotationController invokes onRotationApplied after sending this
         // tick's rotation packet. Deferring the release preserves packet order.
         this.releaseRequested = true;
      }
   }

   @Override
   public void onRotationApplied() {
      if (!this.releaseRequested) {
         return;
      }
      this.releaseRequested = false;
      if (!ClientManagers.rotationController.isOwnedBy(this) || this.mc.player == null
         || this.mc.gameMode == null) {
         return;
      }
      this.mc.gameMode.releaseUsingItem(this.mc.player);
      this.wasFullyCharged = false;
   }

   public LivingEntity getTarget() {
      return this.target;
   }

   private LivingEntity findTarget() {
      if (this.mc.level == null || this.mc.player == null) {
         return null;
      }
      EntityTargetSelector selector = EntityTargetSelector.of(this.mc.level.entitiesForRendering())
         .withTargetFilter(this.targetSelection.getTargetFilter())
         .throughWalls(false)
         .withinHitboxFov(this.fovYaw.getValue(), this.fovPitch.getValue())
         .filterFocus();
      Optional<net.minecraft.world.entity.Entity> best = selector.sortBy(
         this.targetSelection.createTargetComparatorKey(
            ClientManagers.rotationController.getRealRotation(), -1.0)).findBest();
      return best.filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).orElse(null);
   }

   private boolean canAimBow() {
      LocalPlayer player = this.mc.player;
      if (player == null || this.mc.level == null || this.mc.screen != null) {
         return false;
      }

      ItemStack bowStack = this.getBowStack();
      if (!(bowStack.getItem() instanceof BowItem)) {
         return false;
      }

      // FCL can deliver a touch right-click without updating KeyMapping.
      // Accept either the key state, the actual GLFW button, or an already
      // active bow. AutoShoot still requires a real charge below.
      // Aiming/rotation must remain available even when ammunition state is
      // missing or a modded projectile is not recognized. AutoShoot checks
      // ammunition separately immediately before requesting a release.
      return this.isUseIntentDown() || this.isUsingBow(player);
   }

   /** Polls the native button as a fallback for FCL touch controls. */
   private boolean isUseIntentDown() {
      boolean keyDown = this.mc.options != null && this.mc.options.keyUse != null
         && this.mc.options.keyUse.isDown();
      return keyDown || MouseInputUtil.isButtonDown(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
   }

   private boolean isUsingBow(LocalPlayer player) {
      if (player == null || !(player.getUseItem().getItem() instanceof BowItem)) {
         return false;
      }
      // TicksUsingItem covers the brief interval before the entity flag is
      // synchronized by some client/server combinations.
      return player.isUsingItem() || player.getTicksUsingItem() > 0;
   }

   /**
    * If vanilla did not start the bow from the touch event, make at most three
    * spaced use requests for this press. Releasing Use rearms the request;
    * AutoShoot never uses these requests as a substitute for a real charge.
    */
   private void updateBowUse(LocalPlayer player) {
      if (!this.isUseIntentDown()) {
         this.resetUseRequest();
         return;
      }
      if (this.isUsingBow(player)) {
         this.useRequestPending = false;
         return;
      }
      if (!this.useRequestPending || this.mc.gameMode == null || this.useRequestAttempts >= 3
         || player.tickCount < this.nextUseRequestTick) {
         return;
      }

      ItemStack bowStack = this.getBowStack();
      if (!(bowStack.getItem() instanceof BowItem)) {
         return;
      }
      InteractionHand hand = this.getBowHand(player);
      if (hand == null) {
         return;
      }

      this.useRequestAttempts++;
      this.nextUseRequestTick = player.tickCount + 10;
      try {
         this.mc.gameMode.useItem(player, hand);
         AugustusNextGen.LOGGER.info("[BowAimbot] use requested: attempt={}, hand={}, keyUse={}, rightMouse={}",
            this.useRequestAttempts, hand, this.mc.options.keyUse.isDown(),
            MouseInputUtil.isButtonDown(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
      } catch (Throwable t) {
         AugustusNextGen.LOGGER.error("[BowAimbot] could not request bow use", t);
      }
   }

   private void resetUseRequest() {
      this.useRequestPending = true;
      this.useRequestAttempts = 0;
      this.nextUseRequestTick = -1;
   }

   private InteractionHand getBowHand(LocalPlayer player) {
      if (player.getUseItem().getItem() instanceof BowItem) {
         return player.getUsedItemHand();
      }
      if (player.getMainHandItem().getItem() instanceof BowItem) {
         return InteractionHand.MAIN_HAND;
      }
      if (player.getOffhandItem().getItem() instanceof BowItem) {
         return InteractionHand.OFF_HAND;
      }
      return null;
   }

   private String getBlockedReason() {
      LocalPlayer player = this.mc.player;
      if (player == null) {
         return "waiting for local player";
      }
      if (this.mc.level == null) {
         return "waiting for world";
      }
      if (this.mc.screen != null) {
         return "close the GUI before using BowAimbot";
      }
      ItemStack bowStack = this.getBowStack();
      if (!(bowStack.getItem() instanceof BowItem)) {
         return "no bow in main hand or off hand; " + this.getInventoryDiagnostic();
      }
      boolean keyDown = this.mc.options != null && this.mc.options.keyUse != null
         && this.mc.options.keyUse.isDown();
      boolean mouseDown = MouseInputUtil.isButtonDown(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
      if (!keyDown && !mouseDown && !this.isUsingBow(player)) {
         return "hold Use/right mouse; keyUse=false, rightMouse=false";
      }
      return "waiting for bow use state; keyUse=" + keyDown + ", rightMouse=" + mouseDown
         + ", using=" + this.isUsingBow(player);
   }

   private boolean hasArrowsInInventory(ItemStack bowStack) {
      LocalPlayer player = this.mc.player;
      if (player == null || player.getInventory() == null
         || !(bowStack.getItem() instanceof BowItem bow)) {
         return false;
      }
      // Inventory contains all compartments in 1.21.11. Keep the explicit
      // main-list and hand scans as fallbacks for client-side synchronization.
      try {
         if (player.getInventory().contains(stack -> this.isSupportedAmmo(stack, bow))) {
            return true;
         }
      } catch (Throwable ignored) {
         // Some client inventory implementations do not support predicates;
         // continue with the explicit list and hand scans below.
      }
      Iterable<ItemStack> mainStacks = null;
      try {
         mainStacks = player.getInventory().getNonEquipmentItems();
      } catch (Throwable ignored) {
         // Fall through to the hand checks.
      }
      if (mainStacks != null) {
         for (ItemStack stack : mainStacks) {
            if (this.isSupportedAmmo(stack, bow)) {
               return true;
            }
         }
      }
      return this.isSupportedAmmo(player.getMainHandItem(), bow)
         || this.isSupportedAmmo(player.getOffhandItem(), bow);
   }

   private boolean isSupportedAmmo(ItemStack stack, BowItem bow) {
      if (stack == null || stack.isEmpty()) {
         return false;
      }
      return stack.getItem() instanceof ArrowItem
         || bow.getAllSupportedProjectiles() != null && bow.getAllSupportedProjectiles().test(stack);
   }

   private String getInventoryDiagnostic() {
      LocalPlayer player = this.mc.player;
      if (player == null || player.getInventory() == null) {
         return "inventory unavailable";
      }
      int nonEmpty = 0;
      int arrows = 0;
      int slots = 0;
      Iterable<ItemStack> mainStacks = null;
      try {
         mainStacks = player.getInventory().getNonEquipmentItems();
      } catch (Throwable ignored) {
         return "inventory unavailable";
      }
      if (mainStacks != null) {
         for (ItemStack stack : mainStacks) {
            slots++;
            if (stack != null && !stack.isEmpty()) {
               nonEmpty++;
               if (stack.getItem() instanceof ArrowItem) {
                  arrows += stack.getCount();
               }
            }
         }
      }
      return "mainSlots=" + slots + ", nonEmpty=" + nonEmpty + ", arrowItems=" + arrows;
   }

   private ItemStack getBowStack() {
      LocalPlayer player = this.mc.player;
      if (player == null) {
         return ItemStack.EMPTY;
      }
      ItemStack using = player.getUseItem();
      if (using.getItem() instanceof BowItem) {
         return using;
      }
      ItemStack mainHand = player.getMainHandItem();
      if (mainHand.getItem() instanceof BowItem) {
         return mainHand;
      }
      ItemStack offHand = player.getOffhandItem();
      return offHand.getItem() instanceof BowItem ? offHand : ItemStack.EMPTY;
   }

   private boolean shouldReleaseBow() {
      if (!this.hasValidTrajectory && this.isNewModeSelected()) {
         return false;
      }
      LocalPlayer player = this.mc.player;
      if (player == null || !this.isUsingBow(player)
         || !(player.getUseItem().getItem() instanceof BowItem bow)) {
         this.wasFullyCharged = false;
         return false;
      }
      float power = bow.getPowerForTime(player.getTicksUsingItem());
      if (power >= 1.0F) {
         if (!this.wasFullyCharged) {
            this.wasFullyCharged = true;
            return false;
         }
         return true;
      }
      this.wasFullyCharged = false;
      return false;
   }

   private float[] calculateOldModeAngles(LocalPlayer player, LivingEntity entity) {
      double distance = player.distanceTo(entity);
      int flightTicks = Math.max(1, (int) (distance / 1.75));
      Vec3 predicted = TrajectoryPredictionUtil.predictTargetPosition(
         player, entity, player.tickCount + flightTicks);
      double displacement = predicted.distanceTo(player.position()) - distance;
      if (displacement > 3.0) {
         flightTicks = (int) (distance / (distance > 80.0 ? 1.25 : 1.5));
      } else if (displacement < 3.0) {
         flightTicks = (int) (distance / 1.8);
      }
      flightTicks = Math.max(1, flightTicks);
      predicted = TrajectoryPredictionUtil.predictTargetPosition(player, entity, player.tickCount + flightTicks);
      Vec3 aimPoint = predicted.add(0.0, entity.getEyeHeight(), 0.0);
      float[] angles = this.anglesTo(aimPoint);
      if (distance > 30.0) {
         distance += (distance - 30.0) * 0.75;
      }
      angles[1] -= (float) distance * 0.11F;
      return angles;
   }

   /** Searches predicted target positions and pitch/yaw candidates for an arrow hit. */
   private TuplePair calculateTrajectoryAngles(LivingEntity entity, ItemStack stack, int requestedTicks) {
      LocalPlayer player = this.mc.player;
      if (player == null) {
         return new TuplePair(-1, new float[]{0.0F, 0.0F});
      }
      for (int flightTick = 1; flightTick <= requestedTicks; flightTick++) {
         Vec3 predicted = TrajectoryPredictionUtil.predictTargetPosition(
            player, entity, player.tickCount + flightTick);
         AABB box = EntityBoundsUtil.getEntityBoundingBoxAt(entity, predicted, false);
         float[] base = this.anglesTo(box.getCenter());
         double[] yawRange = HitboxAngleUtil.getYawRange(player.getEyePosition(), box);

         // Keep the reference search order: pitch first, then horizontal
         // brute-force offsets. The first simulated hit wins.
         for (float pitchOffset = 0.15F; pitchOffset < 60.0F; pitchOffset += 0.2F) {
            for (float horizontal = 0.0F; horizontal < 0.5F; horizontal += 0.1F) {
               if (this.noHorizontalBruteforce.getValue() && horizontal > 0.0F) {
                  continue;
               }
               for (int side = -1; side <= 1; side += 2) {
                  if (side == 1 && horizontal == 0.0F) {
                     continue;
                  }
                  float candidatePitch = Mth.clamp(base[1] - pitchOffset, -90.0F, 90.0F);
                  float candidateYaw;
                  if (yawRange.length >= 2 && Double.isFinite(yawRange[0]) && Double.isFinite(yawRange[1])) {
                     candidateYaw = Mth.wrapDegrees((float) HitboxAngleUtil.lerpRange(
                        yawRange, 0.5 + horizontal * side));
                  } else {
                     candidateYaw = Mth.wrapDegrees(base[0] + horizontal * side * 90.0F);
                  }
                  ProjectileSimulator simulator = new ProjectileSimulator();
                  simulator.initFromShooterAngles(player, stack, candidateYaw, candidatePitch);
                  int hitTick = simulator.simulateArrowHitTick(50, entity, box);
                  if (hitTick != ProjectileSimulator.NO_HIT) {
                     return new TuplePair(hitTick + 1, new float[]{candidateYaw, candidatePitch});
                  }
               }
            }
         }
      }
      return new TuplePair(-1, new float[]{0.0F, 0.0F});
   }

   private float[] anglesTo(Vec3 point) {
      LocalPlayer player = this.mc.player;
      Vec3 eyes = player.getEyePosition();
      double dx = point.x() - eyes.x();
      double dy = point.y() - eyes.y();
      double dz = point.z() - eyes.z();
      double horizontal = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
      float pitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));
      return new float[]{yaw, pitch};
   }

   private boolean isNewModeSelected() {
      return "New".equals(this.mode.getSelectedValue());
   }

   private void logBlockedStatus(String status) {
      long now = System.currentTimeMillis();
      if (!status.equals(this.lastBlockedStatus) || now - this.lastBlockedStatusLogMs >= 2000L) {
         this.lastBlockedStatus = status;
         this.lastBlockedStatusLogMs = now;
         AugustusNextGen.LOGGER.info("[BowAimbot] {}", status);
      }
   }

   private void clearTarget() {
      this.target = null;
      this.aimTicks = 0L;
      this.hasValidTrajectory = false;
      this.wasFullyCharged = false;
      this.releaseRequested = false;
      this.lastTargetId = -1;
      this.lastLoggedTargetId = -1;
      this.lastLoggedRotationTick = -1L;
      this.targetSelection.setCurrentTarget(null);
   }

   /** Stops both target state and the server-side silent rotation. */
   private void stopAiming() {
      this.clearTarget();
      ClientManagers.rotationController.release(this);
   }

   /** Called by KeyboardInputMixin after vanilla builds its movement vector. */
   public static Vec2 correctMoveInput(ClientInput input, Vec2 original) {
      if (input == null || original == null) {
         return original;
      }
      BowAimbot module = ClientManagers.moduleManager.get(BowAimbot.class);
      return module == null ? original : module.applyMoveFix(original);
   }

   private static double snapMoveFixAngle(float difference) {
      // Match the reference sector boundaries, including exact negative
      // half-sector values (Math.round alone rounds those toward zero).
      double sectors = difference >= 0.0F
         ? Math.floor(difference / 45.0 + 0.5)
         : Math.ceil(difference / 45.0 - 0.5);
      return sectors * 45.0;
   }

   private Vec2 applyMoveFix(Vec2 original) {
      if (!this.isToggled() || !this.canAimBow() || this.target == null
         || !ClientManagers.rotationController.isOwnedBy(this)
         || "None".equals(this.moveFix.getSelectedValue()) || this.mc.player == null) {
         return original;
      }
      if (original.x == 0.0F && original.y == 0.0F) {
         return original;
      }

      Rotation requested = ClientManagers.rotationController.getCurrentRotation();
      float difference = Mth.wrapDegrees(requested.yaw - this.mc.player.getYRot());
      // The reference Default mode uses unscaled 45-degree sector matrices
      // followed by component clamping. Advanced keeps a continuous rotation.
      // Entity.moveRelative uses x*cos-z*sin / z*cos+x*sin for Vec2 input.
      boolean advanced = "Advanced".equals(this.moveFix.getSelectedValue());
      double sin;
      double cos;
      if (advanced) {
         double radians = Math.toRadians(difference);
         sin = Math.sin(radians);
         cos = Math.cos(radians);
      } else {
         int sector = (int) Math.round(snapMoveFixAngle(difference) / 45.0);
         sector = (sector % 8 + 8) % 8;
         switch (sector) {
            case 1 -> { cos = 1.0; sin = 1.0; }
            case 2 -> { cos = 0.0; sin = 1.0; }
            case 3 -> { cos = -1.0; sin = 1.0; }
            case 4 -> { cos = -1.0; sin = 0.0; }
            case 5 -> { cos = -1.0; sin = -1.0; }
            case 6 -> { cos = 0.0; sin = -1.0; }
            case 7 -> { cos = 1.0; sin = -1.0; }
            default -> { cos = 1.0; sin = 0.0; }
         }
      }
      double correctedX = original.x * cos - original.y * sin;
      double correctedY = original.x * sin + original.y * cos;

      if (this.moveFixIntave.getValue() && original.y != 0.0F && correctedY * original.y < 0.0) {
         correctedY = 0.0;
      }
      correctedX = Mth.clamp(correctedX, -1.0, 1.0);
      correctedY = Mth.clamp(correctedY, -1.0, 1.0);
      return new Vec2((float) correctedX, (float) correctedY);
   }
}
