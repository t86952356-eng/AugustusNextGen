package net.augustusnextgen.modules.combat;

import java.awt.Color;
import java.util.Optional;
import net.augustusnextgen.AugustusNextGen;
import net.augustusnextgen.ClientManagers;
import net.augustusnextgen.clickgui.newgui.NewGuiScreen;
import net.augustusnextgen.modules.Categorys;
import net.augustusnextgen.modules.Module;
import net.augustusnextgen.modules.combat.killaura.HysteresisRangeTracker;
import net.augustusnextgen.settings.BooleanValue;
import net.augustusnextgen.settings.DoubleValue;
import net.augustusnextgen.settings.SettingGroup;
import net.augustusnextgen.settings.StringValue;
import net.augustusnextgen.settings.TargetSelectionSettings;
import net.augustusnextgen.utils.combat.EntityTargetSelector;
import net.augustusnextgen.utils.combat.TargetFilterPresets;
import net.augustusnextgen.utils.rotation.EntityBoundsUtil;
import net.augustusnextgen.utils.rotation.MoveFixMode;
import net.augustusnextgen.utils.rotation.Rotation;
import net.augustusnextgen.utils.rotation.RotationEngine;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Compact modern KillAura checkpoint. It deliberately shares the same target
 * filters, rotation engine, arbitration, and world reset path as BowAimbot.
 * This is a functional module checkpoint, not a claim of full legacy parity.
 */
public final class KillAura extends Module {
   private final DoubleValue range;
   private final DoubleValue fovYaw;
   private final DoubleValue fovPitch;
   private final DoubleValue attackDelay;
   private final BooleanValue autoAttack;
   public final StringValue moveFix;
   public final BooleanValue moveFixIntave;
   private final TargetSelectionSettings targetSelection;
   private final RotationEngine rotationEngine;
   private final HysteresisRangeTracker rangeTracker = new HysteresisRangeTracker();

   private LivingEntity target;
   private long aimTicks;
   private long lastAttackMs;
   private boolean attackRequested;
   private int lastTargetId = -1;
   private int lastLoggedTargetId = -1;

   public KillAura() {
      super("KillAura", "Compact modern melee aura", new Color(255, 105, 180), Categorys.COMBAT);
      this.range = new DoubleValue(this, "Range", 3.0, 1.0, 6.0, 1);
      this.fovYaw = (DoubleValue)new DoubleValue(this, "FovYaw", 90.0, 0.0, 180.0, 0).markVisualOnly();
      this.fovPitch = (DoubleValue)new DoubleValue(this, "FovPitch", 90.0, 0.0, 180.0, 0).markVisualOnly();
      this.attackDelay = new DoubleValue(this, "AttackDelay", 100.0, 0.0, 1000.0, 0);
      this.autoAttack = new BooleanValue(this, "AutoAttack", true);
      this.moveFix = new StringValue(this, "MoveFix", "Default", new String[]{"None", "Default", "Advanced"});
      this.moveFix.withDisplayName("SilentMoveFix");
      this.moveFixIntave = new BooleanValue(this, "MoveFixIntave", true);
      this.moveFixIntave.withVisibility(() -> !"None".equals(this.moveFix.getSelectedValue()));
      this.targetSelection = new TargetSelectionSettings(this, TargetFilterPresets.createCombatFilter());
      this.targetSelection.withSorting();
      SettingGroup rotations = new SettingGroup(this, "Rotations", true);
      this.rotationEngine = new RotationEngine(this, rotations);
   }

   @Override
   public void onEnable() {
      this.clearTarget();
      this.rotationEngine.reset();
      this.rangeTracker.reset(this.range.getValue());
      this.lastAttackMs = 0L;
      this.lastLoggedTargetId = -1;
      if (this.mc.screen instanceof NewGuiScreen) {
         this.mc.setScreen(null);
      }
      AugustusNextGen.LOGGER.info("[KillAura] enabled");
   }

   @Override
   public void onDisable() {
      this.clearTarget();
      this.rotationEngine.reset();
      ClientManagers.rotationController.release(this);
      AugustusNextGen.LOGGER.info("[KillAura] disabled");
   }

   public void onWorldLoad() {
      this.clearTarget();
      this.rotationEngine.reset();
      this.rangeTracker.reset(this.range.getValue());
   }

   @Override
   public void onTick() {
      LocalPlayer player = this.mc.player;
      if (player == null || this.mc.level == null || this.mc.screen != null) {
         this.stopAiming();
         return;
      }

      this.targetSelection.setCurrentTarget(this.target);
      this.target = this.findTarget(player);
      if (this.target == null) {
         this.rangeTracker.update(null, this.range.getValue());
         this.stopAiming();
         return;
      }

      if (this.target.getId() != this.lastTargetId) {
         this.lastTargetId = this.target.getId();
         this.aimTicks = 0L;
         this.rotationEngine.reset();
      }
      if (this.target.getId() != this.lastLoggedTargetId) {
         this.lastLoggedTargetId = this.target.getId();
         AugustusNextGen.LOGGER.info("[KillAura] target acquired: id={}, name={}",
            this.target.getId(), this.target.getName().getString());
      }

      double distance = player.distanceTo(this.target);
      if (!this.rangeTracker.update(this.target, this.range.getValue())) {
         this.stopAiming();
         return;
      }

      Vec3 aimPoint = EntityBoundsUtil.getEntityBoundingBox(this.target, true).getCenter();
      float[] angles = this.anglesTo(player, aimPoint);
      Rotation rotation = this.rotationEngine.rotateTowards(
         angles[0], angles[1], ClientManagers.rotationController.getPreviousRotation());
      MoveFixMode moveFixMode = "None".equals(this.moveFix.getSelectedValue())
         ? MoveFixMode.NONE
         : "Advanced".equals(this.moveFix.getSelectedValue()) ? MoveFixMode.ADVANCED : MoveFixMode.DEFAULT;
      ClientManagers.rotationController.requestRotation(
         rotation, 3, this, moveFixMode, this.moveFixIntave.getValue());
      this.aimTicks++;

      boolean aligned = Math.abs(Mth.wrapDegrees(rotation.yaw - angles[0])) <= 12.0F
         && Math.abs(rotation.pitch - angles[1]) <= 12.0F;
      this.attackRequested = this.autoAttack.getValue() && aligned
         && ClientManagers.rotationController.isPendingOwner(this)
         && System.currentTimeMillis() - this.lastAttackMs >= this.attackDelay.getValue();
   }

   @Override
   public void onRotationApplied() {
      if (!this.attackRequested) {
         return;
      }
      this.attackRequested = false;
      LocalPlayer player = this.mc.player;
      if (!ClientManagers.rotationController.isOwnedBy(this) || player == null
         || this.mc.gameMode == null || this.target == null || !this.target.isAlive()
         || !player.hasLineOfSight(this.target)
         || player.distanceTo(this.target) > this.range.getValue() + 0.5) {
         return;
      }
      // Match vanilla's entity attack order: interact first, then swing.
      // RotationController invokes this only after the movement packet.
      this.mc.gameMode.attack(player, this.target);
      player.swing(InteractionHand.MAIN_HAND);
      this.lastAttackMs = System.currentTimeMillis();
      AugustusNextGen.LOGGER.info("[KillAura] attack sent: target={}, distance={}",
         this.target.getId(), player.distanceTo(this.target));
   }

   public LivingEntity getTarget() {
      return this.target;
   }

   private LivingEntity findTarget(LocalPlayer player) {
      EntityTargetSelector selector = EntityTargetSelector.of(this.mc.level.entitiesForRendering())
         .withTargetFilter(this.targetSelection.getTargetFilter())
         .throughWalls(false)
         .withinHitboxFov(this.fovYaw.getValue(), this.fovPitch.getValue())
         .maxDistance(this.range.getValue() + 0.5)
         .filterFocus();
      Optional<Entity> best = selector.sortBy(this.targetSelection.createTargetComparatorKey(
         ClientManagers.rotationController.getRealRotation(), -1.0)).findBest();
      return best.filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).orElse(null);
   }

   private float[] anglesTo(LocalPlayer player, Vec3 point) {
      Vec3 eyes = player.getEyePosition();
      double dx = point.x() - eyes.x();
      double dy = point.y() - eyes.y();
      double dz = point.z() - eyes.z();
      double horizontal = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
      float pitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));
      return new float[]{yaw, pitch};
   }

   private void clearTarget() {
      this.target = null;
      this.aimTicks = 0L;
      this.attackRequested = false;
      this.lastTargetId = -1;
      this.lastLoggedTargetId = -1;
      this.targetSelection.setCurrentTarget(null);
   }

   private void stopAiming() {
      this.clearTarget();
      ClientManagers.rotationController.release(this);
   }
}
