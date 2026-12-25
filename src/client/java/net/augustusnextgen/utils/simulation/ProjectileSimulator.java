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
         power = bow.getPowerForTime(player.getTicksUsingItem());
      }
      double yawRadians = Math.toRadians(yaw);
      Vec3 eye = entity.position().add(0.0, entity.getEyeHeight() - 0.1, 0.0);
      this.position = eye.add(-Math.cos(yawRadians) * 0.16, 0.0, -Math.sin(yawRadians) * 0.16);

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
         Vec3 start = this.position;
         Vec3 end = start.add(this.motion);
         HitResult blockHit = this.mc.level.clip(new ClipContext(
            start,
            end,
            ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE,
            this.shooter
         ));
         boolean blocked = blockHit.getType() == HitResult.Type.BLOCK;
         Optional<Vec3> entityHit = targetBox.clip(start, end);

         if (entityHit.isPresent()) {
            if (!blocked || start.distanceTo(entityHit.get()) <= start.distanceTo(blockHit.getLocation())) {
               return tick;
            }
            return NO_HIT;
         }
         if (blocked) {
            return NO_HIT;
         }

         this.position = end;
         boolean inWater = this.mc.level.getFluidState(BlockPos.containing(this.position)).is(FluidTags.WATER);
         this.motion = this.motion.scale(inWater ? 0.6 : ARROW_DRAG).add(0.0, -ARROW_GRAVITY, 0.0);
         if (this.position.y() < targetBox.minY && this.motion.y() < 0.0) {
            return NO_HIT;
         }
      }
      return NO_HIT;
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
