package net.augustusnextgen.modules.world.scaffold;

import net.augustusnextgen.settings.RandomizedRangeSettings;
import net.augustusnextgen.settings.StringValue;
import net.augustusnextgen.settings.BooleanValue;
import net.augustusnextgen.utils.ActionRateAccumulator;
import net.augustusnextgen.utils.math.DefaultRandomGenerator;
import net.augustusnextgen.utils.player.PlayerUtil;
import net.augustusnextgen.utils.rotation.RayCastUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of the 1.8.9 {@code modules/world/BridgeClickController}.
 *
 * Translation notes:
 * - the reference {@code handleBlockClick(hit, EventClick, condition, force)}
 *   drove vanilla's click counters through the EventClick object
 *   (allowMultiRightClick / addRightClicks); this port owns the placement
 *   entirely through {@code useItemOn} (vanilla clicks are suppressed by
 *   ClickControl), so the EventClick plumbing collapses into the condition's
 *   return value and no vanilla click is re-triggered;
 * - {@code PlayerUtil.predictPlayerPosition} maps to the already-ported
 *   {@link PlayerUtil#predictPlayerPosition}.
 */
public class BridgeClickController {
   private static final Minecraft mc = Minecraft.getInstance();

   private int postEdgePauseTicks;
   private final ActionRateAccumulator cpsAccumulator;
   private final ActionRateAccumulator dcpsAccumulator;
   private int remainingPostEdgeTicks;
   public int pendingClicks;
   private boolean clickDelayed;
   private boolean wasOnFullBlock;
   private int preEdgePredictTicks;
   private final RandomizedRangeSettings cpsSetting;
   private final RandomizedRangeSettings dcpsSetting;
   private final StringValue dcpsMode;
   private final BooleanValue alwaysPlaceWhenPossible;
   private final BooleanValue oneClick;
   private final BooleanValue delayClick;

   public BridgeClickController(RandomizedRangeSettings cps, StringValue dcpsMode,
      RandomizedRangeSettings dcps, BooleanValue alwaysPlaceWhenPossible,
      BooleanValue oneClick, BooleanValue delayClick) {
      this.cpsSetting = cps;
      this.dcpsMode = dcpsMode;
      this.dcpsSetting = dcps;
      this.alwaysPlaceWhenPossible = alwaysPlaceWhenPossible;
      this.delayClick = delayClick;
      this.oneClick = oneClick;
      this.preEdgePredictTicks = DefaultRandomGenerator.instance.nextInt(0, 2);
      this.postEdgePauseTicks = DefaultRandomGenerator.instance.nextInt(0, 2);
      this.cpsAccumulator = new ActionRateAccumulator(20, 0.0);
      this.dcpsAccumulator = new ActionRateAccumulator(20, 0.0);
      this.cpsSetting.nextValue();
      this.dcpsSetting.nextValue();
   }

   /** Reference {@code shouldClickAtEdge()} (edge click pause/anticipation). */
   public boolean shouldClickAtEdge() {
      if (mc.player == null || mc.level == null) {
         return false;
      }
      BlockPos below = BlockPos.containing(mc.player.getX(), mc.player.getY() - 0.5, mc.player.getZ());
      boolean isFullBlock = net.augustusnextgen.utils.world.BlockUtil.isFullBlock(below);
      if (isFullBlock && !this.wasOnFullBlock) {
         this.preEdgePredictTicks = DefaultRandomGenerator.instance.nextInt(0, 1);
         this.postEdgePauseTicks = DefaultRandomGenerator.instance.nextInt(0, 1);
      }

      if (!isFullBlock && this.wasOnFullBlock) {
         this.remainingPostEdgeTicks = this.postEdgePauseTicks;
      }

      boolean click = (this.preEdgePredictTicks >= 0 || !this.wasOnFullBlock) && !isFullBlock;
      this.wasOnFullBlock = isFullBlock;
      double[] predicted = PlayerUtil.predictPlayerPosition(this.preEdgePredictTicks - 1, mc.player);
      BlockPos predictedBelow = BlockPos.containing(predicted[0], mc.player.getY() - 1.0, predicted[2]);
      if (isFullBlock && !net.augustusnextgen.utils.world.BlockUtil.isFullBlock(predictedBelow)) {
         click = true;
      }

      if (isFullBlock && this.remainingPostEdgeTicks > 0) {
         click = true;
         this.remainingPostEdgeTicks--;
      }

      return click;
   }

   /** Reference {@code handleBlockClick(hit, event, condition, force)}. */
   public void handleBlockClick(BlockHitResult hit, ScaffoldPlaceCondition placeCondition, boolean forcePlace) {
      if (mc.player == null || mc.level == null || hit == null) {
         return;
      }
      if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK || mc.player.isUsingItem()) {
         return;
      }
      boolean delayedPlacePossible = false;
      if (this.delayClick.getValue()) {
         double[] predicted = PlayerUtil.predictPlayerPosition(0, mc.player);
         BlockHitResult predictedHit = RayCastUtil.rayCastBlocks(
            new Vec3(predicted[0], predicted[1], predicted[2]),
            mc.player.getYRot(), mc.player.getXRot(), mc.player.blockInteractionRange());
         if (predictedHit != null
            && predictedHit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
            && !mc.player.isShiftKeyDown()
            && predictedHit.getBlockPos().equals(hit.getBlockPos())
            && predictedHit.getDirection() == hit.getDirection()) {
            ItemStack held = mc.player.getMainHandItem();
            delayedPlacePossible = PlayerUtil.canPlaceBlockAt(held, predictedHit.getBlockPos(),
               predictedHit.getDirection(), predictedHit.getLocation());
         }
      }

      ItemStack held = mc.player.getMainHandItem();
      boolean canPlaceBlockAt = PlayerUtil.canPlaceBlockAt(held, hit.getBlockPos(), hit.getDirection(), hit.getLocation());
      boolean doDelayedPlace = false;
      if (delayedPlacePossible && canPlaceBlockAt && !this.clickDelayed && this.delayClick.getValue()) {
         doDelayedPlace = true;
         this.clickDelayed = true;
      } else {
         this.clickDelayed = false;
      }

      if (!doDelayedPlace) {
         boolean internalDcps = this.dcpsMode.getSelectedValue().equals("Internal");
         if (!internalDcps) {
            this.pendingClicks = 0;
         }

         this.pendingClicks = this.pendingClicks + this.cpsAccumulator.accumulate(this.cpsSetting.getLastIntValue());
         if (this.oneClick.getValue()) {
            this.pendingClicks = 0;
         }

         int clickBias = internalDcps ? DefaultRandomGenerator.instance.nextInt(-1, 0) : 0;
         boolean placed = false;
         boolean placedFromPending = false;

         for (int i = 0; i < 20 && this.pendingClicks + clickBias > 0; i++) {
            placeCondition.tryPlace();
            placedFromPending = true;
            placed = true;
            canPlaceBlockAt = false;
            this.pendingClicks--;
         }

         if (!this.oneClick.getValue()) {
            if (this.alwaysPlaceWhenPossible.getValue() && canPlaceBlockAt) {
               placeCondition.tryPlace();
               placed = true;
            }
         } else if (canPlaceBlockAt) {
            placeCondition.tryPlace();
            placed = true;
         }

         if (placed && !internalDcps) {
            int extra = this.dcpsAccumulator.accumulate(this.dcpsSetting.getLastIntValue());
            for (int j = 0; j < 20 && extra > 0; j++) {
               placeCondition.tryPlace();
               extra--;
            }
         }

         if (!placed && forcePlace) {
            if (PlayerUtil.canPlaceBlockAt(mc.player.getMainHandItem(), hit.getBlockPos(), hit.getDirection(), hit.getLocation())) {
               placeCondition.tryPlace();
            }
         }

         if (placedFromPending) {
            this.cpsSetting.nextValue();
            this.dcpsSetting.nextValue();
         }
      }
   }

   public void handleBlockClick(BlockHitResult hit, ScaffoldPlaceCondition placeCondition) {
      this.handleBlockClick(hit, placeCondition, false);
   }

   public void reset() {
      this.pendingClicks = 0;
      this.clickDelayed = false;
      this.wasOnFullBlock = false;
      this.remainingPostEdgeTicks = 0;
      this.preEdgePredictTicks = DefaultRandomGenerator.instance.nextInt(0, 2);
      this.postEdgePauseTicks = DefaultRandomGenerator.instance.nextInt(0, 2);
      this.cpsSetting.nextValue();
      this.dcpsSetting.nextValue();
   }
}
