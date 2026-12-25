package net.augustusnextgen.utils.simulation;

import net.augustusnextgen.utils.simulation.EntityPredictionHistory;

import net.augustusnextgen.utils.CollisionUtil;

import net.augustusnextgen.utils.MoveUtil;
import net.augustusnextgen.viaversion.ViaAugustus;
import java.util.ArrayList;
import java.util.List;
import net.augustusnextgen.utils.interfaces.MC;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.SlimeBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class EntityMovementPredictor implements MC {

   public static ArrayList predictTrajectoryFromSnapshot(LivingEntity entity, EntityMotionSnapshot entityMotionSnapshot, int n, double d, double d2, double d3, boolean flag) {
      if (hasInvalidPositionHistory(entity)) {
         ArrayList list = new ArrayList();
         list.add(new Vec3(EntityPredictionHistory.get(entity).posX, EntityPredictionHistory.get(entity).posY, EntityPredictionHistory.get(entity).posZ));
         return list;
      } else {
         int[] ints = estimateStrafeForwardFromSnapshot(entity, entityMotionSnapshot);
         return simulateTrajectoryFromSnapshot(entity, entityMotionSnapshot, ints[0], ints[1], n, false, d, d2, d3, flag);
      }
   }

   private static double[] simulateStateFromServerPos(LivingEntity entity, int n, int n2, int n3) {
      double realPosX = EntityPredictionHistory.get(entity).realPosX;
      double realPosY = EntityPredictionHistory.get(entity).realPosY;
      double realPosZ = EntityPredictionHistory.get(entity).realPosZ;
      double d = Mth.clamp((EntityPredictionHistory.get(entity).realPosX - EntityPredictionHistory.get(entity).predictedPosX) / 2.0, -10.0, 10.0);
      double d2 = Mth.clamp((EntityPredictionHistory.get(entity).realPosY - EntityPredictionHistory.get(entity).predictedPosY) / 2.0, -10.0, 10.0);
      double d3 = Mth.clamp((EntityPredictionHistory.get(entity).realPosZ - EntityPredictionHistory.get(entity).predictedPosZ) / 2.0, -10.0, 10.0);
      double prevPosX = EntityPredictionHistory.get(entity).prevPosX;
      double prevPosY = EntityPredictionHistory.get(entity).prevPosY;
      double prevPosZ = EntityPredictionHistory.get(entity).prevPosZ;
      boolean onGround = EntityPredictionHistory.get(entity).onGround;
      float f = (float)n2;
      float f2 = (float)n;
      float f3 = EntityPredictionHistory.get(entity).width / 2.0F;
      AABB box = new AABB(
         realPosX - (double)f3, realPosY, realPosZ - (double)f3, realPosX + (double)f3, realPosY + (double)EntityPredictionHistory.get(entity).height, realPosZ + (double)f3
      );
      AABB box2 = new AABB(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
      boolean isCollidedHorizontally = EntityPredictionHistory.get(entity).isCollidedHorizontally;
      boolean isCollidedVertically = EntityPredictionHistory.get(entity).isCollidedVertically;
      float f4 = 0.91F;
      if (onGround) {
         f4 = CollisionUtil.blocks(entity.level()).getBlockState(realPosX, realPosY - 1.0, realPosZ).getBlock().getFriction() * 0.91F;
      }

      if (entity.level().isClientSide()
         && (
            !CollisionUtil.isLoaded(entity.level(), new BlockPos((int)realPosX, 0, (int)realPosZ))
         )) {
         if (realPosY > 0.0) {
            d2 = -0.1;
         } else {
            d2 = 0.0;
         }
      } else {
         d2 -= 0.08;
      }

      d2 *= 0.9800000190734863;
      d *= (double)f4;
      d3 *= (double)f4;

      for (int i = 0; i < n3; i++) {
         f = (float)n2;
         f2 = (float)n;
         if (entity instanceof Player) {
            if (((Player)entity).isUsingItem() && !entity.isPassenger()) {
               f *= 0.2F;
               f2 *= 0.2F;
            }
         }

         double motionZeroThreshold = ViaAugustus.getMotionZeroThreshold();
         if (Math.abs(d) < motionZeroThreshold) {
            d = 0.0;
         }

         if (Math.abs(d2) < motionZeroThreshold) {
            d2 = 0.0;
         }

         if (Math.abs(d3) < motionZeroThreshold) {
            d3 = 0.0;
         }

         f *= 0.98F;
         f2 *= 0.98F;
         float f5 = 0.91F;
         if (onGround) {
            f5 = CollisionUtil.blocks(entity.level()).getBlockState(new BlockPos(Mth.floor(realPosX), Mth.floor(realPosY) - 1, Mth.floor(realPosZ)))
                  .getBlock().getFriction()
               * 0.91F;
         }

         float f6 = 0.16277136F / (f5 * f5 * f5);
         float f7;
         if (onGround) {
            f7 = (float)(EntityPredictionHistory.get(mc.player).baseMoveSpeed * (double)f6);
         } else {
            f7 = EntityPredictionHistory.get(entity).jumpMovementFactor;
         }

         float f8 = f * f + f2 * f2;
         if (f8 >= 1.0E-4F) {
            f8 = Mth.sqrt(f8);
            if (f8 < 1.0F) {
               f8 = 1.0F;
            }

            f8 = f7 / f8;
            f *= f8;
            f2 *= f8;
            float f9 = Mth.sin(EntityPredictionHistory.get(entity).rotationYawHead * 3.1415927F / 180.0F);
            float f10 = Mth.cos(EntityPredictionHistory.get(entity).rotationYawHead * 3.1415927F / 180.0F);
            d += (double)(f * f10 - f2 * f9);
            d3 += (double)(f2 * f10 + f * f9);
         }

         f5 = 0.91F;
         if (onGround) {
            f5 = CollisionUtil.blocks(mc.level).getBlockState(new BlockPos(Mth.floor(realPosX), Mth.floor(realPosY) - 1, Mth.floor(realPosZ)))
                  .getBlock().getFriction()
               * 0.91F;
         }

         double d4 = d;
         double d5 = d2;
         double d6 = d3;
         double d7 = d;
         double d8 = d3;
         boolean isShiftKeyDown = entity.isShiftKeyDown();
         if (EntityPredictionHistory.get(entity).onGround && isShiftKeyDown) {
            double d9;
            for (d9 = 0.05; d4 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(d4, -1.0, 0.0)).isEmpty(); d7 = d4) {
               if (d4 < d9 && d4 >= -d9) {
                  d4 = 0.0;
               } else if (d4 > 0.0) {
                  d4 -= d9;
               } else {
                  d4 += d9;
               }
            }

            for (; d6 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(0.0, -1.0, d6)).isEmpty(); d8 = d6) {
               if (d6 < d9 && d6 >= -d9) {
                  d6 = 0.0;
               } else if (d6 > 0.0) {
                  d6 -= d9;
               } else {
                  d6 += d9;
               }
            }

            for (; d4 != 0.0 && d6 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(d4, -1.0, d6)).isEmpty(); d8 = d6) {
               if (d4 < d9 && d4 >= -d9) {
                  d4 = 0.0;
               } else if (d4 > 0.0) {
                  d4 -= d9;
               } else {
                  d4 += d9;
               }

               d7 = d4;
               if (d6 < d9 && d6 >= -d9) {
                  d6 = 0.0;
               } else if (d6 > 0.0) {
                  d6 -= d9;
               } else {
                  d6 += d9;
               }
            }
         }

         List list = CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.expandTowards(d4, d2, d6));
         AABB box3 = box2;

         for (AABB box4 : (Iterable<AABB>)(list)) {
            d5 = CollisionUtil.calculateYOffset(box4, box2, d5);
         }

         box2 = box2.move(0.0, d5, 0.0);
         boolean flag2 = onGround || d2 != d5 && d2 < 0.0;

         for (AABB box5 : (Iterable<AABB>)(list)) {
            d4 = CollisionUtil.calculateXOffset(box5, box2, d4);
         }

         box2 = box2.move(d4, 0.0, 0.0);

         for (AABB box6 : (Iterable<AABB>)(list)) {
            d6 = CollisionUtil.calculateZOffset(box6, box2, d6);
         }

         box2 = box2.move(0.0, 0.0, d6);
         if (EntityPredictionHistory.get(entity).stepHeight > 0.0F && flag2 && (d7 != d4 || d8 != d6)) {
            double d10 = d4;
            double d11 = d5;
            double d12 = d6;
            AABB box7 = box2;
            d5 = (double)EntityPredictionHistory.get(entity).stepHeight;
            List list2 = CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box3.expandTowards(d7, d5, d8));
            AABB box8 = box3.expandTowards(d7, 0.0, d8);
            double d13 = d5;

            for (AABB box9 : (Iterable<AABB>)(list2)) {
               d13 = CollisionUtil.calculateYOffset(box9, box8, d13);
            }

            AABB box10 = box3.move(0.0, d13, 0.0);
            double d14 = d7;

            for (AABB box11 : (Iterable<AABB>)(list2)) {
               d14 = CollisionUtil.calculateXOffset(box11, box10, d14);
            }

            box10 = box10.move(d14, 0.0, 0.0);
            double d15 = d8;

            for (AABB box12 : (Iterable<AABB>)(list2)) {
               d15 = CollisionUtil.calculateZOffset(box12, box10, d15);
            }

            box10 = box10.move(0.0, 0.0, d15);
            AABB box13 = box3;
            double d16 = d5;

            for (AABB box14 : (Iterable<AABB>)(list2)) {
               d16 = CollisionUtil.calculateYOffset(box14, box13, d16);
            }

            box13 = box13.move(0.0, d16, 0.0);
            double d17 = d7;

            for (AABB box15 : (Iterable<AABB>)(list2)) {
               d17 = CollisionUtil.calculateXOffset(box15, box13, d17);
            }

            box13 = box13.move(d17, 0.0, 0.0);
            double d18 = d8;

            for (AABB box16 : (Iterable<AABB>)(list2)) {
               d18 = CollisionUtil.calculateZOffset(box16, box13, d18);
            }

            box13 = box13.move(0.0, 0.0, d18);
            if ((d14 * d14 + d15 * d15) > (d17 * d17 + d18 * d18)) {
               d4 = d14;
               d6 = d15;
               d5 = -d13;
               box2 = box10;
            } else {
               d4 = d17;
               d6 = d18;
               d5 = -d16;
               box2 = box13;
            }

            for (AABB box17 : (Iterable<AABB>)(list2)) {
               d5 = CollisionUtil.calculateYOffset(box17, box2, d5);
            }

            box2 = box2.move(0.0, d5, 0.0);
            if (d10 * d10 + d12 * d12 >= d4 * d4 + d6 * d6) {
               d4 = d10;
               d5 = d11;
               d6 = d12;
               box2 = box7;
            }
         }

         realPosX = (box2.minX + box2.maxX) / 2.0;
         realPosY = box2.minY;
         realPosZ = (box2.minZ + box2.maxZ) / 2.0;
         isCollidedHorizontally = d7 != d4 || d8 != d6;
         isCollidedVertically = d2 != d5;
         onGround = isCollidedVertically && d2 < 0.0;
         if (!isCollidedHorizontally && !isCollidedVertically) {
            boolean flag3 = false;
         } else {
         }

         int n4 = Mth.floor(realPosX);
         int n5 = Mth.floor(realPosY - 0.20000000298023224);
         int n6 = Mth.floor(realPosZ);
         BlockPos pos = new BlockPos(n4, n5, n6);
         Block block = CollisionUtil.blocks(mc.level).getBlockState(pos).getBlock();
         if (block.defaultBlockState().isAir()) {
            Block block2 = CollisionUtil.blocks(mc.level).getBlockState(pos.below()).getBlock();
            if (block2 instanceof FenceBlock || block2 instanceof WallBlock || block2 instanceof FenceGateBlock) {
               block = block2;
               pos = pos.below();
            }
         }

         if (d7 != d4) {
            d = 0.0;
         }

         if (d8 != d6) {
            d3 = 0.0;
         }

         if (d2 != d5) {
            if (block instanceof SlimeBlock) {
               if (entity.isShiftKeyDown()) {
                  d2 = 0.0;
               } else if (d2 < 0.0) {
                  d2 = -d2;
               }
            } else {
               d2 = 0.0;
            }
         }

         if (entity.level().isClientSide()
            && (
               !CollisionUtil.isLoaded(entity.level(), new BlockPos((int)realPosX, 0, (int)realPosZ))
            )) {
            if (realPosY > 0.0) {
               d2 = -0.1;
            } else {
               d2 = 0.0;
            }
         } else {
            d2 -= 0.08;
         }

         d2 *= 0.9800000190734863;
         d *= (double)f5;
         d3 *= (double)f5;
      }

      return new double[]{realPosX, realPosY, realPosZ, prevPosX, prevPosY, prevPosZ, d, d2, d3, onGround ? 1.0 : 0.0, isCollidedHorizontally ? 1.0 : 0.0};
   }

   public static Vec3 predictConstantHorizontalPosition(LivingEntity entity, int n) {
      if (hasInvalidPositionHistory(entity)) {
         return new Vec3(EntityPredictionHistory.get(entity).posX, EntityPredictionHistory.get(entity).posY, EntityPredictionHistory.get(entity).posZ);
      } else {
         int[] ints = estimateStrafeForwardFromHistory(entity);
         return simulateConstantHorizontalFromHistory(entity, ints[0], ints[1], n, false);
      }
   }

   public static int[] estimateStrafeForwardFromHistory(LivingEntity entity) {
      if (hasInvalidPositionHistory(entity)) {
         return new int[]{0, 0};
      } else {
         double d = 1000.0;
         int[] ints = new int[2];

         for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
               double d2 = simulateFromHistory(entity, i, j, (byte)1, true).distanceToSqr(EntityPredictionHistory.get(entity).posX, EntityPredictionHistory.get(entity).posY, EntityPredictionHistory.get(entity).posZ);
               if (d > d2) {
                  d = d2;
                  ints = new int[]{i, j};
               }

               if (d2 < 0.01 && i == 0 && j == 0) {
                  ints = new int[2];
                  d = 0.0;
               }
            }
         }

         return ints;
      }
   }

   public static double[] predictFullState(LivingEntity entity, int n) {
      if (hasInvalidPositionHistory(entity)) {
         return new double[]{
            EntityPredictionHistory.get(entity).posX,
            EntityPredictionHistory.get(entity).posY,
            EntityPredictionHistory.get(entity).posZ,
            EntityPredictionHistory.get(entity).prevPosX,
            EntityPredictionHistory.get(entity).prevPosY,
            EntityPredictionHistory.get(entity).prevPosZ,
            EntityPredictionHistory.get(entity).motionX,
            EntityPredictionHistory.get(entity).motionY,
            EntityPredictionHistory.get(entity).motionZ,
            EntityPredictionHistory.get(entity).onGround ? 1.0 : 0.0,
            EntityPredictionHistory.get(entity).isCollidedHorizontally ? 1.0 : 0.0
         };
      } else {
         int[] ints = estimateStrafeForwardFromServerPos(entity);
         return simulateStateFromServerPos(entity, ints[0], ints[1], n);
      }
   }

   public static ArrayList predictTrajectoryFromClientPos(LivingEntity entity, int n) {
      if (hasInvalidPositionHistory(entity)) {
         return new ArrayList();
      } else {
         int[] ints = estimateStrafeForwardFromServerPos(entity);
         return simulateTrajectoryFromClientPos(entity, ints[0], ints[1], n);
      }
   }

   private static Vec3 simulateFromSnapshot(LivingEntity entity, EntityMotionSnapshot entityMotionSnapshot, int n, int n2, int n3, boolean flag) {
      Vec3 vec = flag ? entityMotionSnapshot.prevPos : entityMotionSnapshot.currentPos;
      Vec3 vec2 = flag ? entityMotionSnapshot.prevPrevPos : entityMotionSnapshot.prevPos;
      double xCoord = vec.x();
      double yCoord = vec.y();
      double zCoord = vec.z();
      double d = vec.x() - vec2.x();
      double d2 = vec.y() - vec2.y();
      double d3 = vec.z() - vec2.z();
      boolean onGround = entityMotionSnapshot.onGround;
      float f = (float)n2;
      float f2 = (float)n;
      float f3 = EntityPredictionHistory.get(entity).width / 2.0F;
      AABB box = new AABB(
         xCoord - (double)f3, yCoord, zCoord - (double)f3, xCoord + (double)f3, yCoord + (double)EntityPredictionHistory.get(entity).height, zCoord + (double)f3
      );
      AABB box2 = new AABB(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
      boolean isCollidedHorizontally = EntityPredictionHistory.get(entity).isCollidedHorizontally;
      boolean isCollidedVertically = EntityPredictionHistory.get(entity).isCollidedVertically;
      entity.isSprinting();

      for (int i = 0; i < n3; i++) {
         d = vec.x() - vec2.x();
         d3 = vec.z() - vec2.z();
         f = (float)n2;
         f2 = (float)n;
         if (entity instanceof Player) {
            if (((Player)entity).isUsingItem() && !entity.isPassenger()) {
               f *= 0.2F;
               f2 *= 0.2F;
            }
         }

         double motionZeroThreshold = ViaAugustus.getMotionZeroThreshold();
         if (Math.abs(d) < motionZeroThreshold) {
            d = 0.0;
         }

         if (Math.abs(d2) < motionZeroThreshold) {
            d2 = 0.0;
         }

         if (Math.abs(d3) < motionZeroThreshold) {
            d3 = 0.0;
         }

         f *= 0.98F;
         f2 *= 0.98F;
         float f4 = 0.91F;
         if (onGround) {
            f4 = CollisionUtil.blocks(entity.level()).getBlockState(new BlockPos(Mth.floor(xCoord), Mth.floor(yCoord) - 1, Mth.floor(zCoord)))
                  .getBlock().getFriction()
               * 0.91F;
         }

         float f5 = 0.16277136F / (f4 * f4 * f4);
         if (onGround) {
            float f6 = EntityPredictionHistory.get(entity).aiMoveSpeed * f5;
         } else {
            float jumpMovementFactor = EntityPredictionHistory.get(entity).jumpMovementFactor;
         }

         float f7 = f * f + f2 * f2;
         f4 = 0.91F;
         if (onGround) {
            f4 = CollisionUtil.blocks(mc.level).getBlockState(new BlockPos(Mth.floor(xCoord), Mth.floor(yCoord) - 1, Mth.floor(zCoord)))
                  .getBlock().getFriction()
               * 0.91F;
         }

         double d4 = d;
         double d5 = d2;
         double d6 = d3;
         double d7 = d;
         double d8 = d3;
         if (d > 100.0 || d2 > 100.0 || d3 > 100.0) {
            return new Vec3(xCoord, yCoord, zCoord);
         }

         boolean sneaking = entityMotionSnapshot.sneaking;
         if (entityMotionSnapshot.onGround && sneaking) {
            double d9;
            for (d9 = 0.05; d4 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(d4, -1.0, 0.0)).isEmpty(); d7 = d4) {
               if (d4 < d9 && d4 >= -d9) {
                  d4 = 0.0;
               } else if (d4 > 0.0) {
                  d4 -= d9;
               } else {
                  d4 += d9;
               }
            }

            for (; d6 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(0.0, -1.0, d6)).isEmpty(); d8 = d6) {
               if (d6 < d9 && d6 >= -d9) {
                  d6 = 0.0;
               } else if (d6 > 0.0) {
                  d6 -= d9;
               } else {
                  d6 += d9;
               }
            }

            for (; d4 != 0.0 && d6 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(d4, -1.0, d6)).isEmpty(); d8 = d6) {
               if (d4 < d9 && d4 >= -d9) {
                  d4 = 0.0;
               } else if (d4 > 0.0) {
                  d4 -= d9;
               } else {
                  d4 += d9;
               }

               d7 = d4;
               if (d6 < d9 && d6 >= -d9) {
                  d6 = 0.0;
               } else if (d6 > 0.0) {
                  d6 -= d9;
               } else {
                  d6 += d9;
               }
            }
         }

         List list = CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.expandTowards(d4, d2, d6));
         AABB box3 = box2;

         for (AABB box4 : (Iterable<AABB>)(list)) {
            d5 = CollisionUtil.calculateYOffset(box4, box2, d5);
         }

         box2 = box2.move(0.0, d5, 0.0);
         boolean flag3 = onGround || d2 != d5 && d2 < 0.0;

         for (AABB box5 : (Iterable<AABB>)(list)) {
            d4 = CollisionUtil.calculateXOffset(box5, box2, d4);
         }

         box2 = box2.move(d4, 0.0, 0.0);

         for (AABB box6 : (Iterable<AABB>)(list)) {
            d6 = CollisionUtil.calculateZOffset(box6, box2, d6);
         }

         box2 = box2.move(0.0, 0.0, d6);
         if (EntityPredictionHistory.get(entity).stepHeight > 0.0F && flag3 && (d7 != d4 || d8 != d6)) {
            double d10 = d4;
            double d11 = d5;
            double d12 = d6;
            AABB box7 = box2;
            d5 = (double)EntityPredictionHistory.get(entity).stepHeight;
            List list2 = CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box3.expandTowards(d7, d5, d8));
            AABB box8 = box3.expandTowards(d7, 0.0, d8);
            double d13 = d5;

            for (AABB box9 : (Iterable<AABB>)(list2)) {
               d13 = CollisionUtil.calculateYOffset(box9, box8, d13);
            }

            AABB box10 = box3.move(0.0, d13, 0.0);
            double d14 = d7;

            for (AABB box11 : (Iterable<AABB>)(list2)) {
               d14 = CollisionUtil.calculateXOffset(box11, box10, d14);
            }

            box10 = box10.move(d14, 0.0, 0.0);
            double d15 = d8;

            for (AABB box12 : (Iterable<AABB>)(list2)) {
               d15 = CollisionUtil.calculateZOffset(box12, box10, d15);
            }

            box10 = box10.move(0.0, 0.0, d15);
            AABB box13 = box3;
            double d16 = d5;

            for (AABB box14 : (Iterable<AABB>)(list2)) {
               d16 = CollisionUtil.calculateYOffset(box14, box13, d16);
            }

            box13 = box13.move(0.0, d16, 0.0);
            double d17 = d7;

            for (AABB box15 : (Iterable<AABB>)(list2)) {
               d17 = CollisionUtil.calculateXOffset(box15, box13, d17);
            }

            box13 = box13.move(d17, 0.0, 0.0);
            double d18 = d8;

            for (AABB box16 : (Iterable<AABB>)(list2)) {
               d18 = CollisionUtil.calculateZOffset(box16, box13, d18);
            }

            box13 = box13.move(0.0, 0.0, d18);
            if ((d14 * d14 + d15 * d15) > (d17 * d17 + d18 * d18)) {
               d4 = d14;
               d6 = d15;
               d5 = -d13;
               box2 = box10;
            } else {
               d4 = d17;
               d6 = d18;
               d5 = -d16;
               box2 = box13;
            }

            for (AABB box17 : (Iterable<AABB>)(list2)) {
               d5 = CollisionUtil.calculateYOffset(box17, box2, d5);
            }

            box2 = box2.move(0.0, d5, 0.0);
            if (d10 * d10 + d12 * d12 >= d4 * d4 + d6 * d6) {
               d4 = d10;
               d5 = d11;
               d6 = d12;
               box2 = box7;
            }
         }

         xCoord = (box2.minX + box2.maxX) / 2.0;
         yCoord = box2.minY;
         zCoord = (box2.minZ + box2.maxZ) / 2.0;
         isCollidedHorizontally = d7 != d4 || d8 != d6;
         isCollidedVertically = d2 != d5;
         onGround = isCollidedVertically && d2 < 0.0;
         if (!isCollidedHorizontally && !isCollidedVertically) {
            boolean flag4 = false;
         } else {
         }

         int n4 = Mth.floor(xCoord);
         int n5 = Mth.floor(yCoord - 0.20000000298023224);
         int n6 = Mth.floor(zCoord);
         BlockPos pos = new BlockPos(n4, n5, n6);
         Block block = CollisionUtil.blocks(mc.level).getBlockState(pos).getBlock();
         if (block.defaultBlockState().isAir()) {
            Block block2 = CollisionUtil.blocks(mc.level).getBlockState(pos.below()).getBlock();
            if (block2 instanceof FenceBlock || block2 instanceof WallBlock || block2 instanceof FenceGateBlock) {
               block = block2;
               pos = pos.below();
            }
         }

         if (d7 != d4) {
            d = 0.0;
         }

         if (d8 != d6) {
            d3 = 0.0;
         }

         if (d2 != d5) {
            if (block instanceof SlimeBlock) {
               if (entity.isShiftKeyDown()) {
                  d2 = 0.0;
               } else if (d2 < 0.0) {
                  d2 = -d2;
               }
            } else {
               d2 = 0.0;
            }
         }

         if (entity.level().isClientSide()
            && (
               !CollisionUtil.isLoaded(entity.level(), new BlockPos((int)xCoord, 0, (int)zCoord))
            )) {
            if (yCoord > 0.0) {
               d2 = -0.1;
            } else {
               d2 = 0.0;
            }
         } else {
            d2 -= 0.08;
         }

         d2 *= 0.9800000190734863;
         d *= (double)f4;
         d3 *= (double)f4;
      }

      return new Vec3(xCoord, yCoord, zCoord);
   }

   public static int[] estimateStrafeForwardFromServerPos(LivingEntity entity) {
      if (hasInvalidPositionHistory(entity)) {
         return new int[]{0, 0};
      } else {
         double d = 1000.0;
         int[] ints = new int[2];

         for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
               double d2 = simulateFromPrevServerPos(entity, i, j, (byte)2).distanceToSqr(EntityPredictionHistory.get(entity).realPosX, EntityPredictionHistory.get(entity).realPosY, EntityPredictionHistory.get(entity).realPosZ);
               if (d > d2) {
                  d = d2;
                  ints = new int[]{i, j};
               }

               if (d2 < 0.01 && i == 0 && j == 0) {
                  ints = new int[2];
                  d = 0.0;
               }
            }
         }

         return ints;
      }
   }

   public static Vec3 predictPositionFromSnapshot(LivingEntity entity, EntityMotionSnapshot entityMotionSnapshot, int n) {
      if (hasInvalidPositionHistory(entity)) {
         return new Vec3(EntityPredictionHistory.get(entity).posX, EntityPredictionHistory.get(entity).posY, EntityPredictionHistory.get(entity).posZ);
      } else {
         int[] ints = estimateStrafeForwardFromSnapshot(entity, entityMotionSnapshot);
         return simulateFromSnapshot(entity, entityMotionSnapshot, ints[0], ints[1], n, false);
      }
   }

   public static Vec3 predictPositionFromServerPos(LivingEntity entity, int n) {
      if (hasInvalidPositionHistory(entity)) {
         return new Vec3(EntityPredictionHistory.get(entity).posX, EntityPredictionHistory.get(entity).posY, EntityPredictionHistory.get(entity).posZ);
      } else {
         int[] ints = estimateStrafeForwardFromServerPos(entity);
         double[] doubles = simulateStateFromServerPos(entity, ints[0], ints[1], n);
         return new Vec3(doubles[0], doubles[1], doubles[2]);
      }
   }

   private static Vec3 simulateFromHistory(LivingEntity entity, int n, int n2, int n3, boolean flag) {
      int n4 = flag ? 1 : 0;
      Vec3 fromEnd = (Vec3)EntityPredictionHistory.get(entity).positionHistory.getFromEnd(n4);
      int n5 = 1 + n4;
      Vec3 fromEnd2 = (Vec3)EntityPredictionHistory.get(entity).positionHistory.getFromEnd(n5);
      double xCoord = fromEnd.x();
      double yCoord = fromEnd.y();
      double zCoord = fromEnd.z();
      double d = fromEnd.x() - fromEnd2.x();
      double d2 = fromEnd.y() - fromEnd2.y();
      double d3 = fromEnd.z() - fromEnd2.z();
      boolean onGround = EntityPredictionHistory.get(entity).onGround;
      float f = (float)n2;
      float f2 = (float)n;
      float f3 = EntityPredictionHistory.get(entity).width / 2.0F;
      AABB box = new AABB(
         xCoord - (double)f3, yCoord, zCoord - (double)f3, xCoord + (double)f3, yCoord + (double)EntityPredictionHistory.get(entity).height, zCoord + (double)f3
      );
      AABB box2 = new AABB(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
      boolean isCollidedHorizontally = EntityPredictionHistory.get(entity).isCollidedHorizontally;
      boolean isCollidedVertically = EntityPredictionHistory.get(entity).isCollidedVertically;
      entity.isSprinting();

      for (int i = 0; i < n3; i++) {
         f = (float)n2;
         f2 = (float)n;
         if (entity instanceof Player) {
            if (((Player)entity).isUsingItem() && !entity.isPassenger()) {
               f *= 0.2F;
               f2 *= 0.2F;
            }
         }

         double motionZeroThreshold = ViaAugustus.getMotionZeroThreshold();
         if (Math.abs(d) < motionZeroThreshold) {
            d = 0.0;
         }

         if (Math.abs(d2) < motionZeroThreshold) {
            d2 = 0.0;
         }

         if (Math.abs(d3) < motionZeroThreshold) {
            d3 = 0.0;
         }

         f *= 0.98F;
         f2 *= 0.98F;
         float f4 = 0.91F;
         if (onGround) {
            f4 = CollisionUtil.blocks(entity.level()).getBlockState(new BlockPos(Mth.floor(xCoord), Mth.floor(yCoord) - 1, Mth.floor(zCoord)))
                  .getBlock().getFriction()
               * 0.91F;
         }

         float f5 = 0.16277136F / (f4 * f4 * f4);
         float f6;
         if (onGround) {
            f6 = EntityPredictionHistory.get(entity).aiMoveSpeed * f5;
         } else {
            f6 = EntityPredictionHistory.get(entity).jumpMovementFactor;
         }

         float f7 = f * f + f2 * f2;
         if (f7 >= 1.0E-4F) {
            f7 = Mth.sqrt(f7);
            if (f7 < 1.0F) {
               f7 = 1.0F;
            }

            f7 = f6 / f7;
            f *= f7;
            f2 *= f7;
            float f8 = Mth.sin(EntityPredictionHistory.get(entity).prevRotationYawHead * 3.1415927F / 180.0F);
            float f9 = Mth.cos(EntityPredictionHistory.get(entity).prevRotationYawHead * 3.1415927F / 180.0F);
            d += (double)(f * f9 - f2 * f8);
            d3 += (double)(f2 * f9 + f * f8);
         }

         f4 = 0.91F;
         if (onGround) {
            f4 = CollisionUtil.blocks(mc.level).getBlockState(new BlockPos(Mth.floor(xCoord), Mth.floor(yCoord) - 1, Mth.floor(zCoord)))
                  .getBlock().getFriction()
               * 0.91F;
         }

         double d4 = d;
         double d5 = d2;
         double d6 = d3;
         double d7 = d;
         double d8 = d3;
         if (d > 100.0 || d2 > 100.0 || d3 > 100.0) {
            return new Vec3(xCoord, yCoord, zCoord);
         }

         boolean isShiftKeyDown = entity.isShiftKeyDown();
         if (EntityPredictionHistory.get(entity).onGround && isShiftKeyDown) {
            double d9;
            for (d9 = 0.05; d4 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(d4, -1.0, 0.0)).isEmpty(); d7 = d4) {
               if (d4 < d9 && d4 >= -d9) {
                  d4 = 0.0;
               } else if (d4 > 0.0) {
                  d4 -= d9;
               } else {
                  d4 += d9;
               }
            }

            for (; d6 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(0.0, -1.0, d6)).isEmpty(); d8 = d6) {
               if (d6 < d9 && d6 >= -d9) {
                  d6 = 0.0;
               } else if (d6 > 0.0) {
                  d6 -= d9;
               } else {
                  d6 += d9;
               }
            }

            for (; d4 != 0.0 && d6 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(d4, -1.0, d6)).isEmpty(); d8 = d6) {
               if (d4 < d9 && d4 >= -d9) {
                  d4 = 0.0;
               } else if (d4 > 0.0) {
                  d4 -= d9;
               } else {
                  d4 += d9;
               }

               d7 = d4;
               if (d6 < d9 && d6 >= -d9) {
                  d6 = 0.0;
               } else if (d6 > 0.0) {
                  d6 -= d9;
               } else {
                  d6 += d9;
               }
            }
         }

         List list = CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.expandTowards(d4, d2, d6));
         AABB box3 = box2;

         for (AABB box4 : (Iterable<AABB>)(list)) {
            d5 = CollisionUtil.calculateYOffset(box4, box2, d5);
         }

         box2 = box2.move(0.0, d5, 0.0);
         boolean flag3 = onGround || d2 != d5 && d2 < 0.0;

         for (AABB box5 : (Iterable<AABB>)(list)) {
            d4 = CollisionUtil.calculateXOffset(box5, box2, d4);
         }

         box2 = box2.move(d4, 0.0, 0.0);

         for (AABB box6 : (Iterable<AABB>)(list)) {
            d6 = CollisionUtil.calculateZOffset(box6, box2, d6);
         }

         box2 = box2.move(0.0, 0.0, d6);
         if (EntityPredictionHistory.get(entity).stepHeight > 0.0F && flag3 && (d7 != d4 || d8 != d6)) {
            double d10 = d4;
            double d11 = d5;
            double d12 = d6;
            AABB box7 = box2;
            d5 = (double)EntityPredictionHistory.get(entity).stepHeight;
            List list2 = CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box3.expandTowards(d7, d5, d8));
            AABB box8 = box3.expandTowards(d7, 0.0, d8);
            double d13 = d5;

            for (AABB box9 : (Iterable<AABB>)(list2)) {
               d13 = CollisionUtil.calculateYOffset(box9, box8, d13);
            }

            AABB box10 = box3.move(0.0, d13, 0.0);
            double d14 = d7;

            for (AABB box11 : (Iterable<AABB>)(list2)) {
               d14 = CollisionUtil.calculateXOffset(box11, box10, d14);
            }

            box10 = box10.move(d14, 0.0, 0.0);
            double d15 = d8;

            for (AABB box12 : (Iterable<AABB>)(list2)) {
               d15 = CollisionUtil.calculateZOffset(box12, box10, d15);
            }

            box10 = box10.move(0.0, 0.0, d15);
            AABB box13 = box3;
            double d16 = d5;

            for (AABB box14 : (Iterable<AABB>)(list2)) {
               d16 = CollisionUtil.calculateYOffset(box14, box13, d16);
            }

            box13 = box13.move(0.0, d16, 0.0);
            double d17 = d7;

            for (AABB box15 : (Iterable<AABB>)(list2)) {
               d17 = CollisionUtil.calculateXOffset(box15, box13, d17);
            }

            box13 = box13.move(d17, 0.0, 0.0);
            double d18 = d8;

            for (AABB box16 : (Iterable<AABB>)(list2)) {
               d18 = CollisionUtil.calculateZOffset(box16, box13, d18);
            }

            box13 = box13.move(0.0, 0.0, d18);
            if ((d14 * d14 + d15 * d15) > (d17 * d17 + d18 * d18)) {
               d4 = d14;
               d6 = d15;
               d5 = -d13;
               box2 = box10;
            } else {
               d4 = d17;
               d6 = d18;
               d5 = -d16;
               box2 = box13;
            }

            for (AABB box17 : (Iterable<AABB>)(list2)) {
               d5 = CollisionUtil.calculateYOffset(box17, box2, d5);
            }

            box2 = box2.move(0.0, d5, 0.0);
            if (d10 * d10 + d12 * d12 >= d4 * d4 + d6 * d6) {
               d4 = d10;
               d5 = d11;
               d6 = d12;
               box2 = box7;
            }
         }

         xCoord = (box2.minX + box2.maxX) / 2.0;
         yCoord = box2.minY;
         zCoord = (box2.minZ + box2.maxZ) / 2.0;
         isCollidedHorizontally = d7 != d4 || d8 != d6;
         isCollidedVertically = d2 != d5;
         onGround = isCollidedVertically && d2 < 0.0;
         if (!isCollidedHorizontally && !isCollidedVertically) {
            boolean flag4 = false;
         } else {
         }

         int n6 = Mth.floor(xCoord);
         int n7 = Mth.floor(yCoord - 0.20000000298023224);
         int n8 = Mth.floor(zCoord);
         BlockPos pos = new BlockPos(n6, n7, n8);
         Block block = CollisionUtil.blocks(mc.level).getBlockState(pos).getBlock();
         if (block.defaultBlockState().isAir()) {
            Block block2 = CollisionUtil.blocks(mc.level).getBlockState(pos.below()).getBlock();
            if (block2 instanceof FenceBlock || block2 instanceof WallBlock || block2 instanceof FenceGateBlock) {
               block = block2;
               pos = pos.below();
            }
         }

         if (d7 != d4) {
            d = 0.0;
         }

         if (d8 != d6) {
            d3 = 0.0;
         }

         if (d2 != d5) {
            if (block instanceof SlimeBlock) {
               if (entity.isShiftKeyDown()) {
                  d2 = 0.0;
               } else if (d2 < 0.0) {
                  d2 = -d2;
               }
            } else {
               d2 = 0.0;
            }
         }

         if (entity.level().isClientSide()
            && (
               !CollisionUtil.isLoaded(entity.level(), new BlockPos((int)xCoord, 0, (int)zCoord))
            )) {
            if (yCoord > 0.0) {
               d2 = -0.1;
            } else {
               d2 = 0.0;
            }
         } else {
            d2 -= 0.08;
         }

         d2 *= 0.9800000190734863;
         d *= (double)f4;
         d3 *= (double)f4;
      }

      return new Vec3(xCoord, yCoord, zCoord);
   }

   private static Vec3 simulateConstantHorizontalFromHistory(LivingEntity entity, int n, int n2, int n3, boolean flag) {
      int n4 = flag ? 1 : 0;
      Vec3 fromEnd = (Vec3)EntityPredictionHistory.get(entity).positionHistory.getFromEnd(n4);
      int n5 = 1 + n4;
      Vec3 fromEnd2 = (Vec3)EntityPredictionHistory.get(entity).positionHistory.getFromEnd(n5);
      double xCoord = fromEnd.x();
      double yCoord = fromEnd.y();
      double zCoord = fromEnd.z();
      double d = fromEnd.x() - fromEnd2.x();
      double d2 = fromEnd.y() - fromEnd2.y();
      double d3 = fromEnd.z() - fromEnd2.z();
      boolean onGround = EntityPredictionHistory.get(entity).onGround;
      float f = (float)n2;
      float f2 = (float)n;
      float f3 = EntityPredictionHistory.get(entity).width / 2.0F;
      AABB box = new AABB(
         xCoord - (double)f3, yCoord, zCoord - (double)f3, xCoord + (double)f3, yCoord + (double)EntityPredictionHistory.get(entity).height, zCoord + (double)f3
      );
      AABB box2 = new AABB(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
      boolean isCollidedHorizontally = EntityPredictionHistory.get(entity).isCollidedHorizontally;
      boolean isCollidedVertically = EntityPredictionHistory.get(entity).isCollidedVertically;
      entity.isSprinting();

      for (int i = 0; i < n3; i++) {
         d = fromEnd.x() - fromEnd2.x();
         d3 = fromEnd.z() - fromEnd2.z();
         f = (float)n2;
         f2 = (float)n;
         if (entity instanceof Player) {
            if (((Player)entity).isUsingItem() && !entity.isPassenger()) {
               f *= 0.2F;
               f2 *= 0.2F;
            }
         }

         double motionZeroThreshold = ViaAugustus.getMotionZeroThreshold();
         if (Math.abs(d) < motionZeroThreshold) {
            d = 0.0;
         }

         if (Math.abs(d2) < motionZeroThreshold) {
            d2 = 0.0;
         }

         if (Math.abs(d3) < motionZeroThreshold) {
            d3 = 0.0;
         }

         f *= 0.98F;
         f2 *= 0.98F;
         float f4 = 0.91F;
         if (onGround) {
            f4 = CollisionUtil.blocks(entity.level()).getBlockState(new BlockPos(Mth.floor(xCoord), Mth.floor(yCoord) - 1, Mth.floor(zCoord)))
                  .getBlock().getFriction()
               * 0.91F;
         }

         float f5 = 0.16277136F / (f4 * f4 * f4);
         float f6;
         if (onGround) {
            f6 = EntityPredictionHistory.get(entity).aiMoveSpeed * f5;
         } else {
            f6 = EntityPredictionHistory.get(entity).jumpMovementFactor;
         }

         float f7 = f * f + f2 * f2;
         if (f7 >= 1.0E-4F) {
            f7 = Mth.sqrt(f7);
            if (f7 < 1.0F) {
               f7 = 1.0F;
            }

            f7 = f6 / f7;
            f *= f7;
            f2 *= f7;
            float f8 = Mth.sin(EntityPredictionHistory.get(entity).prevRotationYawHead * 3.1415927F / 180.0F);
            float f9 = Mth.cos(EntityPredictionHistory.get(entity).prevRotationYawHead * 3.1415927F / 180.0F);
            d += (double)(f * f9 - f2 * f8);
            d3 += (double)(f2 * f9 + f * f8);
         }

         f4 = 0.91F;
         if (onGround) {
            f4 = CollisionUtil.blocks(mc.level).getBlockState(new BlockPos(Mth.floor(xCoord), Mth.floor(yCoord) - 1, Mth.floor(zCoord)))
                  .getBlock().getFriction()
               * 0.91F;
         }

         double d4 = d;
         double d5 = d2;
         double d6 = d3;
         double d7 = d;
         double d8 = d3;
         if (d > 100.0 || d2 > 100.0 || d3 > 100.0) {
            return new Vec3(xCoord, yCoord, zCoord);
         }

         boolean isShiftKeyDown = entity.isShiftKeyDown();
         if (EntityPredictionHistory.get(entity).onGround && isShiftKeyDown) {
            double d9;
            for (d9 = 0.05; d4 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(d4, -1.0, 0.0)).isEmpty(); d7 = d4) {
               if (d4 < d9 && d4 >= -d9) {
                  d4 = 0.0;
               } else if (d4 > 0.0) {
                  d4 -= d9;
               } else {
                  d4 += d9;
               }
            }

            for (; d6 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(0.0, -1.0, d6)).isEmpty(); d8 = d6) {
               if (d6 < d9 && d6 >= -d9) {
                  d6 = 0.0;
               } else if (d6 > 0.0) {
                  d6 -= d9;
               } else {
                  d6 += d9;
               }
            }

            for (; d4 != 0.0 && d6 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(d4, -1.0, d6)).isEmpty(); d8 = d6) {
               if (d4 < d9 && d4 >= -d9) {
                  d4 = 0.0;
               } else if (d4 > 0.0) {
                  d4 -= d9;
               } else {
                  d4 += d9;
               }

               d7 = d4;
               if (d6 < d9 && d6 >= -d9) {
                  d6 = 0.0;
               } else if (d6 > 0.0) {
                  d6 -= d9;
               } else {
                  d6 += d9;
               }
            }
         }

         List list = CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.expandTowards(d4, d2, d6));
         AABB box3 = box2;

         for (AABB box4 : (Iterable<AABB>)(list)) {
            d5 = CollisionUtil.calculateYOffset(box4, box2, d5);
         }

         box2 = box2.move(0.0, d5, 0.0);
         boolean flag3 = onGround || d2 != d5 && d2 < 0.0;

         for (AABB box5 : (Iterable<AABB>)(list)) {
            d4 = CollisionUtil.calculateXOffset(box5, box2, d4);
         }

         box2 = box2.move(d4, 0.0, 0.0);

         for (AABB box6 : (Iterable<AABB>)(list)) {
            d6 = CollisionUtil.calculateZOffset(box6, box2, d6);
         }

         box2 = box2.move(0.0, 0.0, d6);
         if (EntityPredictionHistory.get(entity).stepHeight > 0.0F && flag3 && (d7 != d4 || d8 != d6)) {
            double d10 = d4;
            double d11 = d5;
            double d12 = d6;
            AABB box7 = box2;
            d5 = (double)EntityPredictionHistory.get(entity).stepHeight;
            List list2 = CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box3.expandTowards(d7, d5, d8));
            AABB box8 = box3.expandTowards(d7, 0.0, d8);
            double d13 = d5;

            for (AABB box9 : (Iterable<AABB>)(list2)) {
               d13 = CollisionUtil.calculateYOffset(box9, box8, d13);
            }

            AABB box10 = box3.move(0.0, d13, 0.0);
            double d14 = d7;

            for (AABB box11 : (Iterable<AABB>)(list2)) {
               d14 = CollisionUtil.calculateXOffset(box11, box10, d14);
            }

            box10 = box10.move(d14, 0.0, 0.0);
            double d15 = d8;

            for (AABB box12 : (Iterable<AABB>)(list2)) {
               d15 = CollisionUtil.calculateZOffset(box12, box10, d15);
            }

            box10 = box10.move(0.0, 0.0, d15);
            AABB box13 = box3;
            double d16 = d5;

            for (AABB box14 : (Iterable<AABB>)(list2)) {
               d16 = CollisionUtil.calculateYOffset(box14, box13, d16);
            }

            box13 = box13.move(0.0, d16, 0.0);
            double d17 = d7;

            for (AABB box15 : (Iterable<AABB>)(list2)) {
               d17 = CollisionUtil.calculateXOffset(box15, box13, d17);
            }

            box13 = box13.move(d17, 0.0, 0.0);
            double d18 = d8;

            for (AABB box16 : (Iterable<AABB>)(list2)) {
               d18 = CollisionUtil.calculateZOffset(box16, box13, d18);
            }

            box13 = box13.move(0.0, 0.0, d18);
            if ((d14 * d14 + d15 * d15) > (d17 * d17 + d18 * d18)) {
               d4 = d14;
               d6 = d15;
               d5 = -d13;
               box2 = box10;
            } else {
               d4 = d17;
               d6 = d18;
               d5 = -d16;
               box2 = box13;
            }

            for (AABB box17 : (Iterable<AABB>)(list2)) {
               d5 = CollisionUtil.calculateYOffset(box17, box2, d5);
            }

            box2 = box2.move(0.0, d5, 0.0);
            if (d10 * d10 + d12 * d12 >= d4 * d4 + d6 * d6) {
               d4 = d10;
               d5 = d11;
               d6 = d12;
               box2 = box7;
            }
         }

         xCoord = (box2.minX + box2.maxX) / 2.0;
         yCoord = box2.minY;
         zCoord = (box2.minZ + box2.maxZ) / 2.0;
         isCollidedHorizontally = d7 != d4 || d8 != d6;
         isCollidedVertically = d2 != d5;
         onGround = isCollidedVertically && d2 < 0.0;
         if (!isCollidedHorizontally && !isCollidedVertically) {
            boolean flag4 = false;
         } else {
         }

         int n6 = Mth.floor(xCoord);
         int n7 = Mth.floor(yCoord - 0.20000000298023224);
         int n8 = Mth.floor(zCoord);
         BlockPos pos = new BlockPos(n6, n7, n8);
         Block block = CollisionUtil.blocks(mc.level).getBlockState(pos).getBlock();
         if (block.defaultBlockState().isAir()) {
            Block block2 = CollisionUtil.blocks(mc.level).getBlockState(pos.below()).getBlock();
            if (block2 instanceof FenceBlock || block2 instanceof WallBlock || block2 instanceof FenceGateBlock) {
               block = block2;
               pos = pos.below();
            }
         }

         if (d7 != d4) {
            d = 0.0;
         }

         if (d8 != d6) {
            d3 = 0.0;
         }

         if (d2 != d5) {
            if (block instanceof SlimeBlock) {
               if (entity.isShiftKeyDown()) {
                  d2 = 0.0;
               } else if (d2 < 0.0) {
                  d2 = -d2;
               }
            } else {
               d2 = 0.0;
            }
         }

         if (entity.level().isClientSide()
            && (
               !CollisionUtil.isLoaded(entity.level(), new BlockPos((int)xCoord, 0, (int)zCoord))
            )) {
            if (yCoord > 0.0) {
               d2 = -0.1;
            } else {
               d2 = 0.0;
            }
         } else {
            d2 -= 0.08;
         }

         d2 *= 0.9800000190734863;
         d *= (double)f4;
         d3 *= (double)f4;
      }

      return new Vec3(xCoord, yCoord, zCoord);
   }

   public static Vec3 predictPositionFromHistory(LivingEntity entity, int n) {
      if (hasInvalidPositionHistory(entity)) {
         return new Vec3(EntityPredictionHistory.get(entity).posX, EntityPredictionHistory.get(entity).posY, EntityPredictionHistory.get(entity).posZ);
      } else {
         int[] ints = estimateStrafeForwardFromHistory(entity);
         return simulateFromHistory(entity, ints[0], ints[1], n, false);
      }
   }

   public static boolean hasInvalidPositionHistory(LivingEntity entity) {
      return entity == null
         || EntityPredictionHistory.get(entity).trackedPosX == 1.7976931348623157E308
         || EntityPredictionHistory.get(entity).trackedPosY == 1.7976931348623157E308
         || EntityPredictionHistory.get(entity).trackedPosZ == 1.7976931348623157E308
         || EntityPredictionHistory.get(entity).realPosX == 1.7976931348623157E308
         || EntityPredictionHistory.get(entity).realPosY == 1.7976931348623157E308
         || EntityPredictionHistory.get(entity).realPosZ == 1.7976931348623157E308
         || EntityPredictionHistory.get(entity).predictedPosX == 1.7976931348623157E308
         || EntityPredictionHistory.get(entity).predictedPosY == 1.7976931348623157E308
         || EntityPredictionHistory.get(entity).predictedPosZ == 1.7976931348623157E308;
   }

   public static Vec3 extrapolateLinearHorizontal(LivingEntity entity, int n) {
      if (entity == null) {
         return new Vec3(0.0, 0.0, 0.0);
      } else {
         double[] doubles = MoveUtil.calculateMotion(0.15, 0.0F, 1.0F, EntityPredictionHistory.get(entity).rotationYaw);
         double d2 = EntityPredictionHistory.get(entity).posX + (EntityPredictionHistory.get(entity).posX - EntityPredictionHistory.get(entity).lastTickPosX);
         double d3 = EntityPredictionHistory.get(entity).posZ + (EntityPredictionHistory.get(entity).posZ - EntityPredictionHistory.get(entity).lastTickPosZ);

         for (int i = 0; i < n; i++) {
            d2 += doubles[0];
            d3 += doubles[1];
         }

         return new Vec3(d2, EntityPredictionHistory.get(entity).posY, d3);
      }
   }

   public static ArrayList predictTrajectoryFromServerPos(LivingEntity entity, int n) {
      if (hasInvalidPositionHistory(entity)) {
         return new ArrayList();
      } else {
         int[] ints = estimateStrafeForwardFromServerPos(entity);
         return simulateTrajectoryFromServerPos(entity, ints[0], ints[1], n);
      }
   }

   public static int[] estimateStrafeForwardFromSnapshot(LivingEntity entity, EntityMotionSnapshot entityMotionSnapshot) {
      if (hasInvalidPositionHistory(entity)) {
         return new int[]{0, 0};
      } else {
         double d = 1000.0;
         int[] ints = new int[2];

         for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
               double d2 = simulateFromSnapshot(entity, entityMotionSnapshot, i, j, (byte)1, true).distanceToSqr(entityMotionSnapshot.currentPos);
               if (d > d2) {
                  d = d2;
                  ints = new int[]{i, j};
               }

               if (d2 < 0.01 && i == 0 && j == 0) {
                  ints = new int[2];
                  d = 0.0;
               }
            }
         }

         return ints;
      }
   }

   private static ArrayList simulateTrajectoryFromClientPos(LivingEntity entity, int n, int n2, int n3) {
      ArrayList list = new ArrayList();
      double posX = EntityPredictionHistory.get(entity).posX;
      double posY = EntityPredictionHistory.get(entity).posY;
      double posZ = EntityPredictionHistory.get(entity).posZ;
      double lastTickPosX = EntityPredictionHistory.get(entity).lastTickPosX;
      double lastTickPosY = EntityPredictionHistory.get(entity).lastTickPosY;
      double lastTickPosZ = EntityPredictionHistory.get(entity).lastTickPosZ;
      double d = posX - lastTickPosX;
      double d2 = posY - lastTickPosY;
      double d3 = posZ - lastTickPosZ;
      boolean onGround = EntityPredictionHistory.get(entity).onGround;
      float f = (float)n2;
      float f2 = (float)n;
      float f3 = EntityPredictionHistory.get(entity).width / 2.0F;
      AABB box = new AABB(
         posX - (double)f3, posY, posZ - (double)f3, posX + (double)f3, posY + (double)EntityPredictionHistory.get(entity).height, posZ + (double)f3
      );
      AABB box2 = new AABB(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
      boolean isCollidedHorizontally = EntityPredictionHistory.get(entity).isCollidedHorizontally;
      boolean isCollidedVertically = EntityPredictionHistory.get(entity).isCollidedVertically;
      float f4 = 0.91F;
      if (onGround) {
         f4 = CollisionUtil.blocks(entity.level()).getBlockState(new BlockPos(Mth.floor(posX), Mth.floor(posY) - 1, Mth.floor(posZ)))
               .getBlock().getFriction()
            * 0.91F;
      }

      if (entity.level().isClientSide()
         && (
            !CollisionUtil.isLoaded(entity.level(), new BlockPos((int)posX, 0, (int)posZ))
         )) {
         if (posY > 0.0) {
            d2 = -0.1;
         } else {
            d2 = 0.0;
         }
      } else {
         d2 -= 0.08;
      }

      d2 *= 0.9800000190734863;
      d *= (double)f4;
      d3 *= (double)f4;

      for (int i = 0; i < n3; i++) {
         d = posX - lastTickPosX;
         d3 = posZ - lastTickPosZ;
         f = (float)n2;
         f2 = (float)n;
         if (entity instanceof Player) {
            if (((Player)entity).isUsingItem() && !entity.isPassenger()) {
               f *= 0.2F;
               f2 *= 0.2F;
            }
         }

         double motionZeroThreshold = ViaAugustus.getMotionZeroThreshold();
         if (Math.abs(d) < motionZeroThreshold) {
            d = 0.0;
         }

         if (Math.abs(d2) < motionZeroThreshold) {
            d2 = 0.0;
         }

         if (Math.abs(d3) < motionZeroThreshold) {
            d3 = 0.0;
         }

         f *= 0.98F;
         f2 *= 0.98F;
         float f5 = 0.91F;
         if (onGround) {
            f5 = CollisionUtil.blocks(entity.level()).getBlockState(new BlockPos(Mth.floor(posX), Mth.floor(posY) - 1, Mth.floor(posZ)))
                  .getBlock().getFriction()
               * 0.91F;
         }

         float f6 = 0.16277136F / (f5 * f5 * f5);
         float f7;
         if (onGround) {
            f7 = (float)(EntityPredictionHistory.get(mc.player).baseMoveSpeed * (double)f6);
         } else {
            f7 = EntityPredictionHistory.get(entity).jumpMovementFactor;
         }

         float f8 = f * f + f2 * f2;
         if (f8 >= 1.0E-4F) {
            f8 = Mth.sqrt(f8);
            if (f8 < 1.0F) {
               f8 = 1.0F;
            }

            f8 = f7 / f8;
            f *= f8;
            f2 *= f8;
            float f9 = Mth.sin(EntityPredictionHistory.get(entity).rotationYawHead * 3.1415927F / 180.0F);
            float f10 = Mth.cos(EntityPredictionHistory.get(entity).rotationYawHead * 3.1415927F / 180.0F);
            d += (double)(f * f10 - f2 * f9);
            d3 += (double)(f2 * f10 + f * f9);
         }

         f5 = 0.91F;
         if (onGround) {
            f5 = CollisionUtil.blocks(mc.level).getBlockState(new BlockPos(Mth.floor(posX), Mth.floor(posY) - 1, Mth.floor(posZ)))
                  .getBlock().getFriction()
               * 0.91F;
         }

         if (d > 10.0 || d2 > 10.0 || d3 > 10.0) {
            return list;
         }

         double d4 = d;
         double d5 = d2;
         double d6 = d3;
         double d7 = d;
         double d8 = d3;
         boolean isShiftKeyDown = entity.isShiftKeyDown();
         if (EntityPredictionHistory.get(entity).onGround && isShiftKeyDown) {
            double d9;
            for (d9 = 0.05; d4 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(d4, -1.0, 0.0)).isEmpty(); d7 = d4) {
               if (d4 < d9 && d4 >= -d9) {
                  d4 = 0.0;
               } else if (d4 > 0.0) {
                  d4 -= d9;
               } else {
                  d4 += d9;
               }
            }

            for (; d6 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(0.0, -1.0, d6)).isEmpty(); d8 = d6) {
               if (d6 < d9 && d6 >= -d9) {
                  d6 = 0.0;
               } else if (d6 > 0.0) {
                  d6 -= d9;
               } else {
                  d6 += d9;
               }
            }

            for (; d4 != 0.0 && d6 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(d4, -1.0, d6)).isEmpty(); d8 = d6) {
               if (d4 < d9 && d4 >= -d9) {
                  d4 = 0.0;
               } else if (d4 > 0.0) {
                  d4 -= d9;
               } else {
                  d4 += d9;
               }

               d7 = d4;
               if (d6 < d9 && d6 >= -d9) {
                  d6 = 0.0;
               } else if (d6 > 0.0) {
                  d6 -= d9;
               } else {
                  d6 += d9;
               }
            }
         }

         List list2 = CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.expandTowards(d4, d2, d6));
         AABB box3 = box2;

         for (AABB box4 : (Iterable<AABB>)(list2)) {
            d5 = CollisionUtil.calculateYOffset(box4, box2, d5);
         }

         box2 = box2.move(0.0, d5, 0.0);
         boolean flag2 = onGround || d2 != d5 && d2 < 0.0;

         for (AABB box5 : (Iterable<AABB>)(list2)) {
            d4 = CollisionUtil.calculateXOffset(box5, box2, d4);
         }

         box2 = box2.move(d4, 0.0, 0.0);

         for (AABB box6 : (Iterable<AABB>)(list2)) {
            d6 = CollisionUtil.calculateZOffset(box6, box2, d6);
         }

         box2 = box2.move(0.0, 0.0, d6);
         if (EntityPredictionHistory.get(entity).stepHeight > 0.0F && flag2 && (d7 != d4 || d8 != d6)) {
            double d10 = d4;
            double d11 = d5;
            double d12 = d6;
            AABB box7 = box2;
            d5 = (double)EntityPredictionHistory.get(entity).stepHeight;
            List list3 = CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box3.expandTowards(d7, d5, d8));
            AABB box8 = box3.expandTowards(d7, 0.0, d8);
            double d13 = d5;

            for (AABB box9 : (Iterable<AABB>)(list3)) {
               d13 = CollisionUtil.calculateYOffset(box9, box8, d13);
            }

            AABB box10 = box3.move(0.0, d13, 0.0);
            double d14 = d7;

            for (AABB box11 : (Iterable<AABB>)(list3)) {
               d14 = CollisionUtil.calculateXOffset(box11, box10, d14);
            }

            box10 = box10.move(d14, 0.0, 0.0);
            double d15 = d8;

            for (AABB box12 : (Iterable<AABB>)(list3)) {
               d15 = CollisionUtil.calculateZOffset(box12, box10, d15);
            }

            box10 = box10.move(0.0, 0.0, d15);
            AABB box13 = box3;
            double d16 = d5;

            for (AABB box14 : (Iterable<AABB>)(list3)) {
               d16 = CollisionUtil.calculateYOffset(box14, box13, d16);
            }

            box13 = box13.move(0.0, d16, 0.0);
            double d17 = d7;

            for (AABB box15 : (Iterable<AABB>)(list3)) {
               d17 = CollisionUtil.calculateXOffset(box15, box13, d17);
            }

            box13 = box13.move(d17, 0.0, 0.0);
            double d18 = d8;

            for (AABB box16 : (Iterable<AABB>)(list3)) {
               d18 = CollisionUtil.calculateZOffset(box16, box13, d18);
            }

            box13 = box13.move(0.0, 0.0, d18);
            if ((d14 * d14 + d15 * d15) > (d17 * d17 + d18 * d18)) {
               d4 = d14;
               d6 = d15;
               d5 = -d13;
               box2 = box10;
            } else {
               d4 = d17;
               d6 = d18;
               d5 = -d16;
               box2 = box13;
            }

            for (AABB box17 : (Iterable<AABB>)(list3)) {
               d5 = CollisionUtil.calculateYOffset(box17, box2, d5);
            }

            box2 = box2.move(0.0, d5, 0.0);
            if (d10 * d10 + d12 * d12 >= d4 * d4 + d6 * d6) {
               d4 = d10;
               d5 = d11;
               d6 = d12;
               box2 = box7;
            }
         }

         posX = (box2.minX + box2.maxX) / 2.0;
         posY = box2.minY;
         posZ = (box2.minZ + box2.maxZ) / 2.0;
         isCollidedHorizontally = d7 != d4 || d8 != d6;
         isCollidedVertically = d2 != d5;
         onGround = isCollidedVertically && d2 < 0.0;
         if (!isCollidedHorizontally && !isCollidedVertically) {
            boolean flag3 = false;
         } else {
         }

         int n4 = Mth.floor(posX);
         int n5 = Mth.floor(posY - 0.20000000298023224);
         int n6 = Mth.floor(posZ);
         BlockPos pos = new BlockPos(n4, n5, n6);
         Block block = CollisionUtil.blocks(mc.level).getBlockState(pos).getBlock();
         if (block.defaultBlockState().isAir()) {
            Block block2 = CollisionUtil.blocks(mc.level).getBlockState(pos.below()).getBlock();
            if (block2 instanceof FenceBlock || block2 instanceof WallBlock || block2 instanceof FenceGateBlock) {
               block = block2;
               pos = pos.below();
            }
         }

         if (d7 != d4) {
            d = 0.0;
         }

         if (d8 != d6) {
            d3 = 0.0;
         }

         if (d2 != d5) {
            if (block instanceof SlimeBlock) {
               if (entity.isShiftKeyDown()) {
                  d2 = 0.0;
               } else if (d2 < 0.0) {
                  d2 = -d2;
               }
            } else {
               d2 = 0.0;
            }
         }

         if (entity.level().isClientSide()
            && (
               !CollisionUtil.isLoaded(entity.level(), new BlockPos((int)posX, 0, (int)posZ))
            )) {
            if (posY > 0.0) {
               d2 = -0.1;
            } else {
               d2 = 0.0;
            }
         } else {
            d2 -= 0.08;
         }

         d2 *= 0.9800000190734863;
         d *= (double)f5;
         d3 *= (double)f5;
         list.add(new Vec3(posX, posY, posZ));
      }

      return list;
   }

   private static ArrayList simulateTrajectoryFromSnapshot(
      LivingEntity entity, EntityMotionSnapshot entityMotionSnapshot, int n, int n2, int n3, boolean flag, double d, double d2, double d3, boolean flag2
   ) {
      Vec3 vec = flag ? entityMotionSnapshot.prevPos : entityMotionSnapshot.currentPos;
      Vec3 vec2 = flag ? entityMotionSnapshot.prevPrevPos : entityMotionSnapshot.prevPos;
      double xCoord = vec.x();
      double yCoord = vec.y();
      double zCoord = vec.z();
      if (flag2) {
         xCoord = (double)EntityPredictionHistory.get(entity).realServerPosX / 32.0;
         yCoord = (double)EntityPredictionHistory.get(entity).realServerPosY / 32.0;
         zCoord = (double)EntityPredictionHistory.get(entity).realServerPosZ / 32.0;
      }

      double d4 = vec.x() - vec2.x();
      double d5 = d2;
      double d6 = vec.z() - vec2.z();
      boolean onGround = entityMotionSnapshot.onGround;
      float f = (float)n2;
      float f2 = (float)n;
      float f3 = EntityPredictionHistory.get(entity).width / 2.0F;
      AABB box = new AABB(
         xCoord - (double)f3, yCoord, zCoord - (double)f3, xCoord + (double)f3, yCoord + (double)EntityPredictionHistory.get(entity).height, zCoord + (double)f3
      );
      AABB box2 = new AABB(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
      boolean isCollidedHorizontally = EntityPredictionHistory.get(entity).isCollidedHorizontally;
      boolean isCollidedVertically = EntityPredictionHistory.get(entity).isCollidedVertically;
      entity.isSprinting();
      ArrayList list = new ArrayList();

      for (int i = 0; i < n3; i++) {
         d4 = d;
         d6 = d3;
         f = (float)n2;
         f2 = (float)n;
         if (entity instanceof Player) {
            if (((Player)entity).isUsingItem() && !entity.isPassenger()) {
               f *= 0.2F;
               f2 *= 0.2F;
            }
         }

         double motionZeroThreshold = ViaAugustus.getMotionZeroThreshold();
         if (Math.abs(d) < motionZeroThreshold) {
            d4 = 0.0;
         }

         if (Math.abs(d5) < motionZeroThreshold) {
            d5 = 0.0;
         }

         if (Math.abs(d3) < motionZeroThreshold) {
            d6 = 0.0;
         }

         f *= 0.98F;
         f2 *= 0.98F;
         float f4 = 0.91F;
         if (onGround) {
            f4 = CollisionUtil.blocks(entity.level()).getBlockState(new BlockPos(Mth.floor(xCoord), Mth.floor(yCoord) - 1, Mth.floor(zCoord)))
                  .getBlock().getFriction()
               * 0.91F;
         }

         float f5 = 0.16277136F / (f4 * f4 * f4);
         if (onGround) {
            float f6 = EntityPredictionHistory.get(entity).aiMoveSpeed * f5;
         } else {
            float jumpMovementFactor = EntityPredictionHistory.get(entity).jumpMovementFactor;
         }

         float f7 = f * f + f2 * f2;
         f4 = 0.91F;
         if (onGround) {
            f4 = CollisionUtil.blocks(mc.level).getBlockState(new BlockPos(Mth.floor(xCoord), Mth.floor(yCoord) - 1, Mth.floor(zCoord)))
                  .getBlock().getFriction()
               * 0.91F;
         }

         double d7 = d4;
         double d8 = d5;
         double d9 = d6;
         double d10 = d4;
         double d11 = d6;
         if (Math.abs(d4) > 100.0 || Math.abs(d5) > 100.0 || Math.abs(d6) > 100.0) {
            list.add(new Vec3(xCoord, yCoord, zCoord));
            break;
         }

         boolean sneaking = entityMotionSnapshot.sneaking;
         if (entityMotionSnapshot.onGround && sneaking) {
            double d12;
            for (d12 = 0.05; d7 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(d7, -1.0, 0.0)).isEmpty(); d10 = d7) {
               if (d7 < d12 && d7 >= -d12) {
                  d7 = 0.0;
               } else if (d7 > 0.0) {
                  d7 -= d12;
               } else {
                  d7 += d12;
               }
            }

            for (; d9 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(0.0, -1.0, d9)).isEmpty(); d11 = d9) {
               if (d9 < d12 && d9 >= -d12) {
                  d9 = 0.0;
               } else if (d9 > 0.0) {
                  d9 -= d12;
               } else {
                  d9 += d12;
               }
            }

            for (; d7 != 0.0 && d9 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(d7, -1.0, d9)).isEmpty(); d11 = d9) {
               if (d7 < d12 && d7 >= -d12) {
                  d7 = 0.0;
               } else if (d7 > 0.0) {
                  d7 -= d12;
               } else {
                  d7 += d12;
               }

               d10 = d7;
               if (d9 < d12 && d9 >= -d12) {
                  d9 = 0.0;
               } else if (d9 > 0.0) {
                  d9 -= d12;
               } else {
                  d9 += d12;
               }
            }
         }

         List list2 = CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.expandTowards(d7, d5, d9));
         AABB box3 = box2;

         for (AABB box4 : (Iterable<AABB>)(list2)) {
            d8 = CollisionUtil.calculateYOffset(box4, box2, d8);
         }

         box2 = box2.move(0.0, d8, 0.0);
         boolean flag4 = onGround || d5 != d8 && d5 < 0.0;

         for (AABB box5 : (Iterable<AABB>)(list2)) {
            d7 = CollisionUtil.calculateXOffset(box5, box2, d7);
         }

         box2 = box2.move(d7, 0.0, 0.0);

         for (AABB box6 : (Iterable<AABB>)(list2)) {
            d9 = CollisionUtil.calculateZOffset(box6, box2, d9);
         }

         box2 = box2.move(0.0, 0.0, d9);
         if (EntityPredictionHistory.get(entity).stepHeight > 0.0F && flag4 && (d10 != d7 || d11 != d9)) {
            double d13 = d7;
            double d14 = d8;
            double d15 = d9;
            AABB box7 = box2;
            d8 = (double)EntityPredictionHistory.get(entity).stepHeight;
            List list3 = CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box3.expandTowards(d10, d8, d11));
            AABB box8 = box3.expandTowards(d10, 0.0, d11);
            double d16 = d8;

            for (AABB box9 : (Iterable<AABB>)(list3)) {
               d16 = CollisionUtil.calculateYOffset(box9, box8, d16);
            }

            AABB box10 = box3.move(0.0, d16, 0.0);
            double d17 = d10;

            for (AABB box11 : (Iterable<AABB>)(list3)) {
               d17 = CollisionUtil.calculateXOffset(box11, box10, d17);
            }

            box10 = box10.move(d17, 0.0, 0.0);
            double d18 = d11;

            for (AABB box12 : (Iterable<AABB>)(list3)) {
               d18 = CollisionUtil.calculateZOffset(box12, box10, d18);
            }

            box10 = box10.move(0.0, 0.0, d18);
            AABB box13 = box3;
            double d19 = d8;

            for (AABB box14 : (Iterable<AABB>)(list3)) {
               d19 = CollisionUtil.calculateYOffset(box14, box13, d19);
            }

            box13 = box13.move(0.0, d19, 0.0);
            double d20 = d10;

            for (AABB box15 : (Iterable<AABB>)(list3)) {
               d20 = CollisionUtil.calculateXOffset(box15, box13, d20);
            }

            box13 = box13.move(d20, 0.0, 0.0);
            double d21 = d11;

            for (AABB box16 : (Iterable<AABB>)(list3)) {
               d21 = CollisionUtil.calculateZOffset(box16, box13, d21);
            }

            box13 = box13.move(0.0, 0.0, d21);
            if ((d17 * d17 + d18 * d18) > (d20 * d20 + d21 * d21)) {
               d7 = d17;
               d9 = d18;
               d8 = -d16;
               box2 = box10;
            } else {
               d7 = d20;
               d9 = d21;
               d8 = -d19;
               box2 = box13;
            }

            for (AABB box17 : (Iterable<AABB>)(list3)) {
               d8 = CollisionUtil.calculateYOffset(box17, box2, d8);
            }

            box2 = box2.move(0.0, d8, 0.0);
            if (d13 * d13 + d15 * d15 >= d7 * d7 + d9 * d9) {
               d7 = d13;
               d8 = d14;
               d9 = d15;
               box2 = box7;
            }
         }

         xCoord = (box2.minX + box2.maxX) / 2.0;
         yCoord = box2.minY;
         zCoord = (box2.minZ + box2.maxZ) / 2.0;
         isCollidedHorizontally = d10 != d7 || d11 != d9;
         isCollidedVertically = d5 != d8;
         onGround = isCollidedVertically && d5 < 0.0;
         if (!isCollidedHorizontally && !isCollidedVertically) {
            boolean flag5 = false;
         } else {
         }

         int n4 = Mth.floor(xCoord);
         int n5 = Mth.floor(yCoord - 0.20000000298023224);
         int n6 = Mth.floor(zCoord);
         BlockPos pos = new BlockPos(n4, n5, n6);
         Block block = CollisionUtil.blocks(mc.level).getBlockState(pos).getBlock();
         if (block.defaultBlockState().isAir()) {
            Block block2 = CollisionUtil.blocks(mc.level).getBlockState(pos.below()).getBlock();
            if (block2 instanceof FenceBlock || block2 instanceof WallBlock || block2 instanceof FenceGateBlock) {
               block = block2;
               pos = pos.below();
            }
         }

         if (d10 != d7) {
            d4 = 0.0;
         }

         if (d11 != d9) {
            d6 = 0.0;
         }

         if (d5 != d8) {
            if (block instanceof SlimeBlock) {
               if (entity.isShiftKeyDown()) {
                  d5 = 0.0;
               } else if (d5 < 0.0) {
                  d5 = -d5;
               }
            } else {
               d5 = 0.0;
            }
         }

         if (entity.level().isClientSide()
            && (
               !CollisionUtil.isLoaded(entity.level(), new BlockPos((int)xCoord, 0, (int)zCoord))
            )) {
            if (yCoord > 0.0) {
               d5 = -0.1;
            } else {
               d5 = 0.0;
            }
         } else {
            d5 -= 0.08;
         }

         d5 *= 0.9800000190734863;
         d4 *= (double)f4;
         d6 *= (double)f4;
         list.add(new Vec3(xCoord, yCoord, zCoord));
      }

      return list;
   }

   public static boolean isOnGroundAtBox(LocalPlayer player, AABB box) {

      for (AABB box2 : (Iterable<AABB>)(CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(player, box))) {
         if (CollisionUtil.calculateYOffset(box2, box, -0.078) != -0.078) {
            return true;
         }
      }

      return false;
   }

   public static ArrayList predictTrajectoryFromSnapshot(LivingEntity entity, EntityMotionSnapshot entityMotionSnapshot, int n, double d, double d2, double d3) {
      return predictTrajectoryFromSnapshot(entity, entityMotionSnapshot, n, d, d2, d3, false);
   }

   private static ArrayList simulateTrajectoryFromServerPos(LivingEntity entity, int n, int n2, int n3) {
      ArrayList list = new ArrayList();
      double d = (double)EntityPredictionHistory.get(entity).serverPosX / 32.0;
      double d2 = (double)EntityPredictionHistory.get(entity).serverPosY / 32.0;
      double d3 = (double)EntityPredictionHistory.get(entity).serverPosZ / 32.0;
      double d4 = (EntityPredictionHistory.get(entity).realPosX - EntityPredictionHistory.get(entity).predictedPosX) / 2.0;
      double d5 = (EntityPredictionHistory.get(entity).realPosY - EntityPredictionHistory.get(entity).predictedPosY) / 2.0;
      double d6 = (EntityPredictionHistory.get(entity).realPosZ - EntityPredictionHistory.get(entity).predictedPosZ) / 2.0;
      boolean onGround = EntityPredictionHistory.get(entity).onGround;
      float f = (float)n2;
      float f2 = (float)n;
      float f3 = EntityPredictionHistory.get(entity).width / 2.0F;
      AABB box = new AABB(
         d - (double)f3, d2, d3 - (double)f3, d + (double)f3, d2 + (double)EntityPredictionHistory.get(entity).height, d3 + (double)f3
      );
      AABB box2 = new AABB(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
      boolean isCollidedHorizontally = EntityPredictionHistory.get(entity).isCollidedHorizontally;
      boolean isCollidedVertically = EntityPredictionHistory.get(entity).isCollidedVertically;
      float f4 = 0.91F;
      if (onGround) {
         f4 = CollisionUtil.blocks(entity.level()).getBlockState(new BlockPos(Mth.floor(d), Mth.floor(d2) - 1, Mth.floor(d3)))
               .getBlock().getFriction()
            * 0.91F;
      }

      if (entity.level().isClientSide()
         && (
            !CollisionUtil.isLoaded(entity.level(), new BlockPos((int)d, 0, (int)d3))
         )) {
         if (d2 > 0.0) {
            d5 = -0.1;
         } else {
            d5 = 0.0;
         }
      } else {
         d5 -= 0.08;
      }

      d5 *= 0.9800000190734863;
      d4 *= (double)f4;
      d6 *= (double)f4;

      for (int i = 0; i < n3; i++) {
         f = (float)n2;
         f2 = (float)n;
         if (entity instanceof Player) {
            if (((Player)entity).isUsingItem() && !entity.isPassenger()) {
               f *= 0.2F;
               f2 *= 0.2F;
            }
         }

         double motionZeroThreshold = ViaAugustus.getMotionZeroThreshold();
         if (Math.abs(d4) < motionZeroThreshold) {
            d4 = 0.0;
         }

         if (Math.abs(d5) < motionZeroThreshold) {
            d5 = 0.0;
         }

         if (Math.abs(d6) < motionZeroThreshold) {
            d6 = 0.0;
         }

         f *= 0.98F;
         f2 *= 0.98F;
         float f5 = 0.91F;
         if (onGround) {
            f5 = CollisionUtil.blocks(entity.level()).getBlockState(new BlockPos(Mth.floor(d), Mth.floor(d2) - 1, Mth.floor(d3)))
                  .getBlock().getFriction()
               * 0.91F;
         }

         float f6 = 0.16277136F / (f5 * f5 * f5);
         float f7;
         if (onGround) {
            f7 = (float)(EntityPredictionHistory.get(mc.player).baseMoveSpeed * (double)f6);
         } else {
            f7 = EntityPredictionHistory.get(entity).jumpMovementFactor;
         }

         float f8 = f * f + f2 * f2;
         if (f8 >= 1.0E-4F) {
            f8 = Mth.sqrt(f8);
            if (f8 < 1.0F) {
               f8 = 1.0F;
            }

            f8 = f7 / f8;
            f *= f8;
            f2 *= f8;
            float f9 = Mth.sin(EntityPredictionHistory.get(entity).rotationYawHead * 3.1415927F / 180.0F);
            float f10 = Mth.cos(EntityPredictionHistory.get(entity).rotationYawHead * 3.1415927F / 180.0F);
            d4 += (double)(f * f10 - f2 * f9);
            d6 += (double)(f2 * f10 + f * f9);
         }

         f5 = 0.91F;
         if (onGround) {
            f5 = CollisionUtil.blocks(mc.level).getBlockState(new BlockPos(Mth.floor(d), Mth.floor(d2) - 1, Mth.floor(d3)))
                  .getBlock().getFriction()
               * 0.91F;
         }

         if (d4 > 10.0 || d5 > 10.0 || d6 > 10.0) {
            return list;
         }

         double d7 = d4;
         double d8 = d5;
         double d9 = d6;
         double d10 = d4;
         double d11 = d6;
         boolean isShiftKeyDown = entity.isShiftKeyDown();
         if (EntityPredictionHistory.get(entity).onGround && isShiftKeyDown) {
            double d12;
            for (d12 = 0.05; d7 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(d7, -1.0, 0.0)).isEmpty(); d10 = d7) {
               if (d7 < d12 && d7 >= -d12) {
                  d7 = 0.0;
               } else if (d7 > 0.0) {
                  d7 -= d12;
               } else {
                  d7 += d12;
               }
            }

            for (; d9 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(0.0, -1.0, d9)).isEmpty(); d11 = d9) {
               if (d9 < d12 && d9 >= -d12) {
                  d9 = 0.0;
               } else if (d9 > 0.0) {
                  d9 -= d12;
               } else {
                  d9 += d12;
               }
            }

            for (; d7 != 0.0 && d9 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(d7, -1.0, d9)).isEmpty(); d11 = d9) {
               if (d7 < d12 && d7 >= -d12) {
                  d7 = 0.0;
               } else if (d7 > 0.0) {
                  d7 -= d12;
               } else {
                  d7 += d12;
               }

               d10 = d7;
               if (d9 < d12 && d9 >= -d12) {
                  d9 = 0.0;
               } else if (d9 > 0.0) {
                  d9 -= d12;
               } else {
                  d9 += d12;
               }
            }
         }

         List list2 = CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.expandTowards(d7, d5, d9));
         AABB box3 = box2;

         for (AABB box4 : (Iterable<AABB>)(list2)) {
            d8 = CollisionUtil.calculateYOffset(box4, box2, d8);
         }

         box2 = box2.move(0.0, d8, 0.0);
         boolean flag2 = onGround || d5 != d8 && d5 < 0.0;

         for (AABB box5 : (Iterable<AABB>)(list2)) {
            d7 = CollisionUtil.calculateXOffset(box5, box2, d7);
         }

         box2 = box2.move(d7, 0.0, 0.0);

         for (AABB box6 : (Iterable<AABB>)(list2)) {
            d9 = CollisionUtil.calculateZOffset(box6, box2, d9);
         }

         box2 = box2.move(0.0, 0.0, d9);
         if (EntityPredictionHistory.get(entity).stepHeight > 0.0F && flag2 && (d10 != d7 || d11 != d9)) {
            double d13 = d7;
            double d14 = d8;
            double d15 = d9;
            AABB box7 = box2;
            d8 = (double)EntityPredictionHistory.get(entity).stepHeight;
            List list3 = CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box3.expandTowards(d10, d8, d11));
            AABB box8 = box3.expandTowards(d10, 0.0, d11);
            double d16 = d8;

            for (AABB box9 : (Iterable<AABB>)(list3)) {
               d16 = CollisionUtil.calculateYOffset(box9, box8, d16);
            }

            AABB box10 = box3.move(0.0, d16, 0.0);
            double d17 = d10;

            for (AABB box11 : (Iterable<AABB>)(list3)) {
               d17 = CollisionUtil.calculateXOffset(box11, box10, d17);
            }

            box10 = box10.move(d17, 0.0, 0.0);
            double d18 = d11;

            for (AABB box12 : (Iterable<AABB>)(list3)) {
               d18 = CollisionUtil.calculateZOffset(box12, box10, d18);
            }

            box10 = box10.move(0.0, 0.0, d18);
            AABB box13 = box3;
            double d19 = d8;

            for (AABB box14 : (Iterable<AABB>)(list3)) {
               d19 = CollisionUtil.calculateYOffset(box14, box13, d19);
            }

            box13 = box13.move(0.0, d19, 0.0);
            double d20 = d10;

            for (AABB box15 : (Iterable<AABB>)(list3)) {
               d20 = CollisionUtil.calculateXOffset(box15, box13, d20);
            }

            box13 = box13.move(d20, 0.0, 0.0);
            double d21 = d11;

            for (AABB box16 : (Iterable<AABB>)(list3)) {
               d21 = CollisionUtil.calculateZOffset(box16, box13, d21);
            }

            box13 = box13.move(0.0, 0.0, d21);
            if ((d17 * d17 + d18 * d18) > (d20 * d20 + d21 * d21)) {
               d7 = d17;
               d9 = d18;
               d8 = -d16;
               box2 = box10;
            } else {
               d7 = d20;
               d9 = d21;
               d8 = -d19;
               box2 = box13;
            }

            for (AABB box17 : (Iterable<AABB>)(list3)) {
               d8 = CollisionUtil.calculateYOffset(box17, box2, d8);
            }

            box2 = box2.move(0.0, d8, 0.0);
            if (d13 * d13 + d15 * d15 >= d7 * d7 + d9 * d9) {
               d7 = d13;
               d8 = d14;
               d9 = d15;
               box2 = box7;
            }
         }

         d = (box2.minX + box2.maxX) / 2.0;
         d2 = box2.minY;
         d3 = (box2.minZ + box2.maxZ) / 2.0;
         isCollidedHorizontally = d10 != d7 || d11 != d9;
         isCollidedVertically = d5 != d8;
         onGround = isCollidedVertically && d5 < 0.0;
         if (!isCollidedHorizontally && !isCollidedVertically) {
            boolean flag3 = false;
         } else {
         }

         int n4 = Mth.floor(d);
         int n5 = Mth.floor(d2 - 0.20000000298023224);
         int n6 = Mth.floor(d3);
         BlockPos pos = new BlockPos(n4, n5, n6);
         Block block = CollisionUtil.blocks(mc.level).getBlockState(pos).getBlock();
         if (block.defaultBlockState().isAir()) {
            Block block2 = CollisionUtil.blocks(mc.level).getBlockState(pos.below()).getBlock();
            if (block2 instanceof FenceBlock || block2 instanceof WallBlock || block2 instanceof FenceGateBlock) {
               block = block2;
               pos = pos.below();
            }
         }

         if (d10 != d7) {
            d4 = 0.0;
         }

         if (d11 != d9) {
            d6 = 0.0;
         }

         if (d5 != d8) {
            if (block instanceof SlimeBlock) {
               if (entity.isShiftKeyDown()) {
                  d5 = 0.0;
               } else if (d5 < 0.0) {
                  d5 = -d5;
               }
            } else {
               d5 = 0.0;
            }
         }

         if (entity.level().isClientSide()
            && (
               !CollisionUtil.isLoaded(entity.level(), new BlockPos((int)d, 0, (int)d3))
            )) {
            if (d2 > 0.0) {
               d5 = -0.1;
            } else {
               d5 = 0.0;
            }
         } else {
            d5 -= 0.08;
         }

         d5 *= 0.9800000190734863;
         d4 *= (double)f5;
         d6 *= (double)f5;
         list.add(new Vec3(d, d2, d3));
      }

      return list;
   }

   private static Vec3 simulateFromPrevServerPos(LivingEntity entity, int n, int n2, int n3) {
      double predictedPosX = EntityPredictionHistory.get(entity).predictedPosX;
      double predictedPosY = EntityPredictionHistory.get(entity).predictedPosY;
      double predictedPosZ = EntityPredictionHistory.get(entity).predictedPosZ;
      double d = Mth.clamp((EntityPredictionHistory.get(entity).predictedPosX - EntityPredictionHistory.get(entity).trackedPosX) / 2.0, -10.0, 10.0);
      double d2 = Mth.clamp((EntityPredictionHistory.get(entity).predictedPosY - EntityPredictionHistory.get(entity).trackedPosY) / 2.0, -10.0, 10.0);
      double d3 = Mth.clamp((EntityPredictionHistory.get(entity).predictedPosZ - EntityPredictionHistory.get(entity).trackedPosZ) / 2.0, -10.0, 10.0);
      boolean onGround = EntityPredictionHistory.get(entity).onGround;
      float f = (float)n2;
      float f2 = (float)n;
      float f3 = EntityPredictionHistory.get(entity).width / 2.0F;
      AABB box = new AABB(
         predictedPosX - (double)f3, predictedPosY, predictedPosZ - (double)f3, predictedPosX + (double)f3, predictedPosY + (double)EntityPredictionHistory.get(entity).height, predictedPosZ + (double)f3
      );
      AABB box2 = new AABB(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
      boolean isCollidedHorizontally = EntityPredictionHistory.get(entity).isCollidedHorizontally;
      boolean isCollidedVertically = EntityPredictionHistory.get(entity).isCollidedVertically;
      entity.isSprinting();

      for (int i = 0; i < n3; i++) {
         f = (float)n2;
         f2 = (float)n;
         if (entity instanceof Player) {
            if (((Player)entity).isUsingItem() && !entity.isPassenger()) {
               f *= 0.2F;
               f2 *= 0.2F;
            }
         }

         double motionZeroThreshold = ViaAugustus.getMotionZeroThreshold();
         if (Math.abs(d) < motionZeroThreshold) {
            d = 0.0;
         }

         if (Math.abs(d2) < motionZeroThreshold) {
            d2 = 0.0;
         }

         if (Math.abs(d3) < motionZeroThreshold) {
            d3 = 0.0;
         }

         f *= 0.98F;
         f2 *= 0.98F;
         float f4 = 0.91F;
         if (onGround) {
            f4 = CollisionUtil.blocks(entity.level()).getBlockState(new BlockPos(Mth.floor(predictedPosX), Mth.floor(predictedPosY) - 1, Mth.floor(predictedPosZ)))
                  .getBlock().getFriction()
               * 0.91F;
         }

         float f5 = 0.16277136F / (f4 * f4 * f4);
         float f6;
         if (onGround) {
            f6 = EntityPredictionHistory.get(entity).aiMoveSpeed * f5;
         } else {
            f6 = EntityPredictionHistory.get(entity).jumpMovementFactor;
         }

         float f7 = f * f + f2 * f2;
         if (f7 >= 1.0E-4F) {
            f7 = Mth.sqrt(f7);
            if (f7 < 1.0F) {
               f7 = 1.0F;
            }

            f7 = f6 / f7;
            f *= f7;
            f2 *= f7;
            float f8 = Mth.sin(EntityPredictionHistory.get(entity).prevRotationYawHead * 3.1415927F / 180.0F);
            float f9 = Mth.cos(EntityPredictionHistory.get(entity).prevRotationYawHead * 3.1415927F / 180.0F);
            d += (double)(f * f9 - f2 * f8);
            d3 += (double)(f2 * f9 + f * f8);
         }

         f4 = 0.91F;
         if (onGround) {
            f4 = CollisionUtil.blocks(mc.level).getBlockState(new BlockPos(Mth.floor(predictedPosX), Mth.floor(predictedPosY) - 1, Mth.floor(predictedPosZ)))
                  .getBlock().getFriction()
               * 0.91F;
         }

         double d4 = d;
         double d5 = d2;
         double d6 = d3;
         double d7 = d;
         double d8 = d3;
         if (d > 100.0 || d2 > 100.0 || d3 > 100.0) {
            return new Vec3(predictedPosX, predictedPosY, predictedPosZ);
         }

         boolean isShiftKeyDown = entity.isShiftKeyDown();
         if (EntityPredictionHistory.get(entity).onGround && isShiftKeyDown) {
            double d9;
            for (d9 = 0.05; d4 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(d4, -1.0, 0.0)).isEmpty(); d7 = d4) {
               if (d4 < d9 && d4 >= -d9) {
                  d4 = 0.0;
               } else if (d4 > 0.0) {
                  d4 -= d9;
               } else {
                  d4 += d9;
               }
            }

            for (; d6 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(0.0, -1.0, d6)).isEmpty(); d8 = d6) {
               if (d6 < d9 && d6 >= -d9) {
                  d6 = 0.0;
               } else if (d6 > 0.0) {
                  d6 -= d9;
               } else {
                  d6 += d9;
               }
            }

            for (; d4 != 0.0 && d6 != 0.0 && CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.move(d4, -1.0, d6)).isEmpty(); d8 = d6) {
               if (d4 < d9 && d4 >= -d9) {
                  d4 = 0.0;
               } else if (d4 > 0.0) {
                  d4 -= d9;
               } else {
                  d4 += d9;
               }

               d7 = d4;
               if (d6 < d9 && d6 >= -d9) {
                  d6 = 0.0;
               } else if (d6 > 0.0) {
                  d6 -= d9;
               } else {
                  d6 += d9;
               }
            }
         }

         List list = CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box2.expandTowards(d4, d2, d6));
         AABB box3 = box2;

         for (AABB box4 : (Iterable<AABB>)(list)) {
            d5 = CollisionUtil.calculateYOffset(box4, box2, d5);
         }

         box2 = box2.move(0.0, d5, 0.0);
         boolean flag2 = onGround || d2 != d5 && d2 < 0.0;

         for (AABB box5 : (Iterable<AABB>)(list)) {
            d4 = CollisionUtil.calculateXOffset(box5, box2, d4);
         }

         box2 = box2.move(d4, 0.0, 0.0);

         for (AABB box6 : (Iterable<AABB>)(list)) {
            d6 = CollisionUtil.calculateZOffset(box6, box2, d6);
         }

         box2 = box2.move(0.0, 0.0, d6);
         if (EntityPredictionHistory.get(entity).stepHeight > 0.0F && flag2 && (d7 != d4 || d8 != d6)) {
            double d10 = d4;
            double d11 = d5;
            double d12 = d6;
            AABB box7 = box2;
            d5 = (double)EntityPredictionHistory.get(entity).stepHeight;
            List list2 = CollisionUtil.collisions(mc.level).getCollidingBoundingBoxes(entity, box3.expandTowards(d7, d5, d8));
            AABB box8 = box3.expandTowards(d7, 0.0, d8);
            double d13 = d5;

            for (AABB box9 : (Iterable<AABB>)(list2)) {
               d13 = CollisionUtil.calculateYOffset(box9, box8, d13);
            }

            AABB box10 = box3.move(0.0, d13, 0.0);
            double d14 = d7;

            for (AABB box11 : (Iterable<AABB>)(list2)) {
               d14 = CollisionUtil.calculateXOffset(box11, box10, d14);
            }

            box10 = box10.move(d14, 0.0, 0.0);
            double d15 = d8;

            for (AABB box12 : (Iterable<AABB>)(list2)) {
               d15 = CollisionUtil.calculateZOffset(box12, box10, d15);
            }

            box10 = box10.move(0.0, 0.0, d15);
            AABB box13 = box3;
            double d16 = d5;

            for (AABB box14 : (Iterable<AABB>)(list2)) {
               d16 = CollisionUtil.calculateYOffset(box14, box13, d16);
            }

            box13 = box13.move(0.0, d16, 0.0);
            double d17 = d7;

            for (AABB box15 : (Iterable<AABB>)(list2)) {
               d17 = CollisionUtil.calculateXOffset(box15, box13, d17);
            }

            box13 = box13.move(d17, 0.0, 0.0);
            double d18 = d8;

            for (AABB box16 : (Iterable<AABB>)(list2)) {
               d18 = CollisionUtil.calculateZOffset(box16, box13, d18);
            }

            box13 = box13.move(0.0, 0.0, d18);
            if ((d14 * d14 + d15 * d15) > (d17 * d17 + d18 * d18)) {
               d4 = d14;
               d6 = d15;
               d5 = -d13;
               box2 = box10;
            } else {
               d4 = d17;
               d6 = d18;
               d5 = -d16;
               box2 = box13;
            }

            for (AABB box17 : (Iterable<AABB>)(list2)) {
               d5 = CollisionUtil.calculateYOffset(box17, box2, d5);
            }

            box2 = box2.move(0.0, d5, 0.0);
            if (d10 * d10 + d12 * d12 >= d4 * d4 + d6 * d6) {
               d4 = d10;
               d5 = d11;
               d6 = d12;
               box2 = box7;
            }
         }

         predictedPosX = (box2.minX + box2.maxX) / 2.0;
         predictedPosY = box2.minY;
         predictedPosZ = (box2.minZ + box2.maxZ) / 2.0;
         isCollidedHorizontally = d7 != d4 || d8 != d6;
         isCollidedVertically = d2 != d5;
         onGround = isCollidedVertically && d2 < 0.0;
         if (!isCollidedHorizontally && !isCollidedVertically) {
            boolean flag3 = false;
         } else {
         }

         int n4 = Mth.floor(predictedPosX);
         int n5 = Mth.floor(predictedPosY - 0.20000000298023224);
         int n6 = Mth.floor(predictedPosZ);
         BlockPos pos = new BlockPos(n4, n5, n6);
         Block block = CollisionUtil.blocks(mc.level).getBlockState(pos).getBlock();
         if (block.defaultBlockState().isAir()) {
            Block block2 = CollisionUtil.blocks(mc.level).getBlockState(pos.below()).getBlock();
            if (block2 instanceof FenceBlock || block2 instanceof WallBlock || block2 instanceof FenceGateBlock) {
               block = block2;
               pos = pos.below();
            }
         }

         if (d7 != d4) {
            d = 0.0;
         }

         if (d8 != d6) {
            d3 = 0.0;
         }

         if (d2 != d5) {
            if (block instanceof SlimeBlock) {
               if (entity.isShiftKeyDown()) {
                  d2 = 0.0;
               } else if (d2 < 0.0) {
                  d2 = -d2;
               }
            } else {
               d2 = 0.0;
            }
         }

         if (entity.level().isClientSide()
            && (
               !CollisionUtil.isLoaded(entity.level(), new BlockPos((int)predictedPosX, 0, (int)predictedPosZ))
            )) {
            if (predictedPosY > 0.0) {
               d2 = -0.1;
            } else {
               d2 = 0.0;
            }
         } else {
            d2 -= 0.08;
         }

         d2 *= 0.9800000190734863;
         d *= (double)f4;
         d3 *= (double)f4;
      }

      return new Vec3(predictedPosX, predictedPosY, predictedPosZ);
   }




}
