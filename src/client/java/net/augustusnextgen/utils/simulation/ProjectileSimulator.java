package net.augustusnextgen.utils.simulation;

import java.util.Objects;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Modern bow-arrow simulator used by BowAimbot's New mode.
 *
 * This is deliberately a bow-only implementation, not a fake full port of the
 * legacy multi-projectile ProjectileSimulator. It models the vanilla arrow
 * speed, drag and gravity and uses modern ClipContext/AABB intersection APIs.
 */
public final class ProjectileSimulator {
   public static final int NO_HIT = Integer.MAX_VALUE;
   private static final double ARROW_DRAG = 0.99;
   private static final double ARROW_WATER_INERTIA = 0.6;
   private static final double ARROW_GRAVITY = 0.05;

   private final Minecraft mc = Minecraft.getInstance();
   private LivingEntity shooter;
   private ItemStack itemStack = ItemStack.EMPTY;
   private Vec3 position = Vec3.ZERO;
   private Vec3 motion = Vec3.ZERO;
   private boolean initialized;

   public void initFromShooterAngles(LivingEntity entity, ItemStack stack, float yaw, float pitch) {
      this.shooter = Objects.requireNonNull(entity, "entity");
      this.itemStack = Objects.requireNonNull(stack, "stack");

      float power = 1.0F;
      if (entity instanceof LocalPlayer player && stack.getItem() instanceof BowItem bow
         && player.isUsingItem() && player.getUseItem().getItem() instanceof BowItem) {
         // While the client has not confirmed the use state yet, aim using a
         // full-charge preview. Once charging starts, use the real charge so
         // the simulated trajectory follows the arrow that will be fired.
         // getTicksUsingItem() is elapsed time: useDuration - remaining ticks,
         // exactly the value BowItem.releaseUsing passes to getPowerForTime.
         power = bow.getPowerForTime(player.getTicksUsingItem());
      }
      // AbstractArrow's LivingEntity constructor uses the shooter's exact
      // position and eye height; there is no legacy horizontal spawn offset.
      this.position = new Vec3(entity.getX(), entity.getEyeY() - 0.1, entity.getZ());

      // Vanilla does not launch a useful arrow below this charge threshold.
      // Keep the simulated motion empty so New mode reports NO_HIT instead of
      // aiming along a trajectory that cannot be produced.
      power = Math.min(power, 1.0F);
      if (power < 0.1F) {
         this.motion = Vec3.ZERO;
         this.initialized = true;
         return;
      }

      Vec3 direction = Vec3.directionFromRotation(pitch, yaw);
      this.motion = direction.scale(power * 3.0);
      // Projectile.shootFromRotation uses the shooter's known movement and
      // suppresses only its vertical component while the shooter is grounded.
      Vec3 shooterMotion = entity.getKnownMovement();
      this.motion = this.motion.add(
         shooterMotion.x(),
         entity.onGround() ? 0.0 : shooterMotion.y(),
         shooterMotion.z()
      );
      this.initialized = true;
   }

   /** Returns the zero-based flight tick of the first target hit, or NO_HIT. */
   public int simulateArrowHitTick(int maxTicks, LivingEntity entity, AABB targetBox) {
      Objects.requireNonNull(entity, "entity");
      Objects.requireNonNull(targetBox, "targetBox");
      if (!this.initialized || this.shooter == null || this.mc.level == null
         || this.motion.lengthSqr() < 1.0E-8) {
         return NO_HIT;
      }

      for (int tick = 0; tick < maxTicks; tick++) {
         // AbstractArrow saves the current motion before applying water
         // inertia. The saved vector is used for this tick's movement; the
         // inertia-scaled vector is retained for the following tick.
         Vec3 stepMotion = this.motion;
         boolean inWater = this.isInWater(this.position);
         if (inWater) {
            this.motion = this.motion.scale(ARROW_WATER_INERTIA);
         }

         Vec3 start = this.position;
         Vec3 end = start.add(stepMotion);
         HitResult blockHit = this.mc.level.clipIncludingBorder(new ClipContext(
            start,
            end,
            ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE,
            this.shooter
         ));
         boolean blocked = blockHit.getType() == HitResult.Type.BLOCK;
         // ProjectileUtil.computeMargin() uses the arrow's tickCount. ClientLevel
         // increments that counter before tick(), so loop tick zero corresponds
         // to tickCount one. The direct box is tried first; the inflated box is
         // only a fallback and must be checked against blocks as vanilla does.
         float hitMargin = Math.max(0.0F, Math.min(0.3F, (tick - 1) / 20.0F));
         Vec3 segmentEnd = blockHit.getLocation();
         Optional<Vec3> entityHit = this.findTargetHit(start, segmentEnd, targetBox, hitMargin);

         if (entityHit.isPresent()) {
            return tick;
         }
         if (blocked) {
            return NO_HIT;
         }

         this.position = segmentEnd;
         // Non-water drag is applied after movement; water already received
         // its pre-movement inertia above. Gravity is applied last.
         if (!this.isInWater(this.position)) {
            this.motion = this.motion.scale(ARROW_DRAG);
         }
         this.motion = this.motion.add(0.0, -ARROW_GRAVITY, 0.0);
      }
      return NO_HIT;
   }

   /**
    * Single-target equivalent of ProjectileUtil.getManyEntityHitResult. The
    * direct clip wins immediately. Otherwise, when the arrow margin is positive,
    * vanilla clips the inflated box and then verifies the original box from that
    * hit towards the target centre (shortened by a blocking collision).
    */
   private Optional<Vec3> findTargetHit(Vec3 start, Vec3 end, AABB targetBox, float hitMargin) {
      Optional<Vec3> directHit = targetBox.clip(start, end);
      if (directHit.isPresent() || hitMargin <= 0.0F) {
         return directHit;
      }

      Optional<Vec3> expandedHit = targetBox.inflate(hitMargin).clip(start, end);
      if (expandedHit.isEmpty()) {
         return Optional.empty();
      }

      Vec3 expandedLocation = expandedHit.get();
      Vec3 centre = targetBox.getCenter();
      HitResult fallbackBlock = this.mc.level.clipIncludingBorder(new ClipContext(
         expandedLocation,
         centre,
         ClipContext.Block.COLLIDER,
         ClipContext.Fluid.NONE,
         this.shooter
      ));
      if (fallbackBlock.getType() != HitResult.Type.MISS) {
         centre = fallbackBlock.getLocation();
      }
      return targetBox.clip(expandedLocation, centre);
   }

   private boolean isInWater(Vec3 position) {
      return this.mc.level != null
         && this.mc.level.getFluidState(BlockPos.containing(position)).is(FluidTags.WATER);
   }

   public Vec3 getPosition() {
      return this.position;
   }

   public Vec3 getMotion() {
      return this.motion;
   }

   public boolean isInitialized() {
      return this.initialized;
   }
}
