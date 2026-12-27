package net.augustusnextgen.modules.world.scaffold;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of the 1.8.9 {@code modules/modes/anticheat/intave14/scaffold/
 * Intave14TimeBlockPlaceCheck} — the client-side emulation of Intave 14's
 * "suspicious block-placement time" check.
 *
 * PARITY AUDIT FINDING (important): in the shipped reference the
 * {@code placeIntervalHistory}, {@code lastPlaceTime} and
 * {@code placedBlockPositions} fields are initialized and read but never
 * written anywhere — no code ever records a placement into them. The copy
 * taken at the top of {@code computePlaceTimeDeficit} therefore always has
 * fewer than 8 entries and the method always returns 0.0, so the
 * {@code intaveSafe} gating in Scaffold (intaveBlockPlacePenalty) never
 * triggers on the shipped client. This port reproduces that effective
 * behavior 1:1 (no state writes; the deficit is always 0) instead of
 * "fixing" the check silently — wiring the bookkeeping would be a behavior
 * change and is deliberately not done here.
 *
 * Other translation notes:
 * - the reference extended the ModuleMode/AntiCheatCheckTracker framework
 *   that is not part of this port; only the deficit math Scaffold consumes
 *   is ported as a plain class;
 * - {@code onMoveUpdate} (jump timestamp) is kept and called by Scaffold
 *   exactly where the reference event fired it; its timestamps only affect
 *   the (dead) deficit path;
 * - {@code Potion.moveSpeed} maps to {@code MobEffects.SPEED}.
 */
public class Intave14TimeBlockPlaceCheck {
   private static final Minecraft mc = Minecraft.getInstance();

   private long lastSneakTime;
   private long lastJumpTime;
   private int sneakTicks;
   private long lastPlaceTime;
   private long lastSprintTime;
   private final List<Long> placeIntervalHistory = new ArrayList<>();
   private final List<BlockPos> placedBlockPositions = new ArrayList<>();

   public Intave14TimeBlockPlaceCheck() {
      this.lastPlaceTime = 0L;
      this.lastJumpTime = 0L;
      this.lastSneakTime = 0L;
      this.lastSprintTime = 0L;
   }

   /** Reference {@code onMoveUpdate}: jump timestamp bookkeeping. */
   public void onMoveUpdate() {
      this.lastJumpTime = System.currentTimeMillis();
   }

   /** Reference {@code onMoveInput}: sneak-tick bookkeeping (sneak ≥2 ticks stamps lastSneakTime). */
   public void onSneakInput(boolean sneaking) {
      if (sneaking) {
         ++this.sneakTicks;
         if (this.sneakTicks >= 2) {
            this.lastSneakTime = System.currentTimeMillis();
         }
      } else {
         this.sneakTicks = 0;
      }
   }

   /** Sprint timestamp used by the straight-bridging thresholds. */
   public void onSprintActive() {
      this.lastSprintTime = System.currentTimeMillis();
   }

   private boolean isBridgingStraight(List<BlockPos> list) {
      boolean sameXSeen = false;
      boolean sameZSeen = false;
      int lastX = 0;
      int lastY = 0;
      int lastZ = 0;
      boolean started = false;
      for (BlockPos pos : list) {
         if (started) {
            if (lastY != pos.getY()) {
               return false;
            }
            if (lastX == pos.getX()) {
               sameXSeen = true;
            } else if (sameXSeen) {
               return false;
            }
            if (lastZ == pos.getZ()) {
               sameZSeen = true;
            } else if (sameZSeen) {
               return false;
            }
         }
         lastX = pos.getX();
         lastY = pos.getY();
         lastZ = pos.getZ();
         started = true;
      }
      return sameXSeen || sameZSeen;
   }

   private boolean isBlockDirectlyBelowPlayer(BlockPos pos) {
      return Math.hypot(pos.getX() - mc.player.getX(), pos.getZ() - mc.player.getZ()) < 1.3
         && Math.abs(pos.getY() + 1.0 - mc.player.getY()) < 1.3;
   }

   private int countAdjacentSolidBlocks(BlockPos pos) {
      int count = 0;
      for (Direction dir : new Direction[]{Direction.SOUTH, Direction.EAST, Direction.NORTH, Direction.WEST}) {
         BlockState state = mc.level.getBlockState(pos.relative(dir));
         if (!state.isAir()) {
            ++count;
         }
      }
      return count;
   }

   /**
    * Reference {@code computePlaceTimeDeficit(placedPos, prevPos)}: positive
    * means the recent place intervals were shorter than the emulated Intave
    * threshold allows (in milliseconds). See the class note: the shipped
    * reference never records placement state, so this always returns 0.0 in
    * practice — reproduced here 1:1.
    */
   public double computePlaceTimeDeficit(BlockPos pos, BlockPos prevPos) {
      if (mc.player == null || mc.level == null) {
         return 0.0;
      }
      if (!this.isBlockDirectlyBelowPlayer(pos)) {
         return 0.0;
      }
      if (this.countAdjacentSolidBlocks(pos) >= 2) {
         return 0.0;
      }
      if (mc.player.hasEffect(MobEffects.SPEED)) {
         return 0.0;
      }
      List<Long> list = new ArrayList<>(this.placeIntervalHistory);
      if (list.size() >= 8) {
         list.remove(0);
      }
      if (pos.getY() != prevPos.getY()) {
         list.add(System.currentTimeMillis() - this.lastPlaceTime + 1000L);
      } else {
         list.add(System.currentTimeMillis() - this.lastPlaceTime);
      }
      if (list.size() < 8) {
         return 0.0;
      }
      double average = list.stream().mapToDouble(Long::doubleValue).average().orElse(500.0);
      boolean bridgingStraight = this.isBridgingStraight(this.placedBlockPositions);
      boolean longSinceSprint = System.currentTimeMillis() - this.lastSprintTime > 8000L;
      boolean longSinceSneak = System.currentTimeMillis() - this.lastSneakTime > 8000L;
      boolean recentJump = System.currentTimeMillis() - this.lastJumpTime < 750L;
      double requiredMs;
      if (bridgingStraight) {
         if (recentJump) {
            requiredMs = 450.0;
         } else if (longSinceSprint) {
            requiredMs = longSinceSneak ? 500.0 : 300.0;
         } else {
            requiredMs = longSinceSneak ? 350.0 : 200.0;
         }
      } else {
         requiredMs = 150.0;
      }
      int amplifier = 0;
      MobEffectInstance speed = mc.player.getEffect(MobEffects.SPEED);
      if (speed != null) {
         amplifier = speed.getAmplifier() + 1;
      }
      double requiredWithSpeed = requiredMs / (0.15 * amplifier * amplifier + 1.0);
      if (requiredWithSpeed <= average) {
         return 0.0;
      }
      return requiredWithSpeed - average;
   }

   public void reset() {
      this.placeIntervalHistory.clear();
      this.placedBlockPositions.clear();
      this.sneakTicks = 0;
      this.lastPlaceTime = 0L;
   }
}
