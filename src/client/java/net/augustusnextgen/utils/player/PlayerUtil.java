package net.augustusnextgen.utils.player;

import net.augustusnextgen.utils.simulation.EntityMovementPredictor;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Augustus 1.8.9 {@code net.augustus.utils.player.PlayerUtil} — only
 * the placement-validation and position-prediction surface Scaffold consumes.
 *
 * Translation notes:
 * - reference {@code canPlaceBlockAt} asked vanilla
 *   {@code PlayerControllerMP.onPlayerRightClick} internals (world border,
 *   0..255 height, sneak gate, {@code ItemBlock.canPlaceBlockOnSide}); the
 *   modern client performs those checks inside {@code useItemOn} itself, so
 *   this pre-check keeps the world border / height / replaceable / canSurvive
 *   gates and lets the real placement call decide the rest;
 * - {@code predictPlayerPosition} delegates to the already-ported
 *   {@link EntityMovementPredictor#predictFullState} (same 11-slot layout:
 *   0..2 pos, 3..5 prevPos, 6..8 motion, 9 onGround flag, 10 collidedHorizontally).
 */
public final class PlayerUtil {
   private static final Minecraft mc = Minecraft.getInstance();

   private PlayerUtil() {
   }

   /** Placement pre-check: could a block from {@code stack} go at {@code pos}? */
   public static boolean canPlaceBlockAt(ItemStack stack, BlockPos pos, Direction direction, Vec3 hitVec) {
      if (mc.player == null || mc.level == null) {
         return false;
      }
      if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
         return false;
      }
      if (!mc.level.getWorldBorder().isWithinBounds(pos)) {
         return false;
      }
      if (pos.getY() < mc.level.getMinY() || pos.getY() > mc.level.getMaxY() - 1) {
         return false;
      }
      if (!mc.level.getBlockState(pos).canBeReplaced()) {
         return false;
      }
      return blockItem.getBlock().defaultBlockState().canSurvive(mc.level, pos);
   }

   /** Could the held item be placed where vanilla's crosshair hit result points? */
   public static boolean canPlaceHeldItemAtMouseOver(ItemStack stack) {
      if (mc.player == null || mc.level == null || mc.hitResult == null) {
         return false;
      }
      if (!(mc.hitResult instanceof BlockHitResult blockHit) || blockHit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
         return false;
      }
      return canPlaceBlockAt(stack, blockHit.getBlockPos(), blockHit.getDirection(), blockHit.getLocation());
   }

   /** Build a block hit result for a target placement (used for useItemOn). */
   public static BlockHitResult blockHitResult(BlockPos pos, Direction direction, Vec3 hitVec) {
      return new BlockHitResult(hitVec, direction, pos, false);
   }

   /**
    * Reference {@code predictPlayerPosition(ticks, player)}: 11-slot player
    * state {@code ticks} ahead. Index 9 is the onGround flag (1.0/0.0).
    */
   public static double[] predictPlayerPosition(int ticks, net.minecraft.world.entity.LivingEntity player) {
      return EntityMovementPredictor.predictFullState(player, Math.max(0, ticks));
   }

   /** The currently held main-hand stack (reference getHeldItem/currentEquippedItem). */
   public static ItemStack getHeldItem() {
      return mc.player == null ? ItemStack.EMPTY : mc.player.getItemInHand(InteractionHand.MAIN_HAND);
   }
}
