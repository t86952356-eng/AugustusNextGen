package net.augustusnextgen.utils;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Modern collision/geometry counterparts for the old AxisAlignedBB helpers. */
public final class CollisionUtil {
   private CollisionUtil() {
   }

   public static List<AABB> getCollidingBoundingBoxes(Level level, Entity entity, AABB box) {
      List<AABB> result = new ArrayList<>();
      if (level == null) {
         return result;
      }
      for (VoxelShape shape : level.getCollisions(entity, box)) {
         result.addAll(shape.toAabbs());
      }
      return result;
   }

   public static Collisions collisions(Level level) {
      return new Collisions(level);
   }

   public static BlockAccess blocks(Level level) {
      return new BlockAccess(level);
   }

   public static final class Collisions {
      private final Level level;

      private Collisions(Level level) {
         this.level = level;
      }

      public List<AABB> getCollidingBoundingBoxes(Entity entity, AABB box) {
         return CollisionUtil.getCollidingBoundingBoxes(this.level, entity, box);
      }
   }

   public static final class BlockAccess {
      private final Level level;

      private BlockAccess(Level level) {
         this.level = level;
      }

      public BlockState getBlockState(BlockPos pos) {
         return this.level.getBlockState(pos);
      }

      public BlockState getBlockState(double x, double y, double z) {
         return this.level.getBlockState(blockPos(x, y, z));
      }

      public boolean isLoaded(BlockPos pos) {
         return CollisionUtil.isLoaded(this.level, pos);
      }
   }

   public static double calculateXOffset(AABB obstacle, AABB moving, double offset) {
      if (moving.maxY > obstacle.minY && moving.minY < obstacle.maxY
         && moving.maxZ > obstacle.minZ && moving.minZ < obstacle.maxZ) {
         if (offset > 0.0 && moving.maxX <= obstacle.minX) {
            offset = Math.min(offset, obstacle.minX - moving.maxX);
         } else if (offset < 0.0 && moving.minX >= obstacle.maxX) {
            offset = Math.max(offset, obstacle.maxX - moving.minX);
         }
      }
      return offset;
   }

   public static double calculateYOffset(AABB obstacle, AABB moving, double offset) {
      if (moving.maxX > obstacle.minX && moving.minX < obstacle.maxX
         && moving.maxZ > obstacle.minZ && moving.minZ < obstacle.maxZ) {
         if (offset > 0.0 && moving.maxY <= obstacle.minY) {
            offset = Math.min(offset, obstacle.minY - moving.maxY);
         } else if (offset < 0.0 && moving.minY >= obstacle.maxY) {
            offset = Math.max(offset, obstacle.maxY - moving.minY);
         }
      }
      return offset;
   }

   public static double calculateZOffset(AABB obstacle, AABB moving, double offset) {
      if (moving.maxX > obstacle.minX && moving.minX < obstacle.maxX
         && moving.maxY > obstacle.minY && moving.minY < obstacle.maxY) {
         if (offset > 0.0 && moving.maxZ <= obstacle.minZ) {
            offset = Math.min(offset, obstacle.minZ - moving.maxZ);
         } else if (offset < 0.0 && moving.minZ >= obstacle.maxZ) {
            offset = Math.max(offset, obstacle.maxZ - moving.minZ);
         }
      }
      return offset;
   }

   public static BlockPos blockPos(double x, double y, double z) {
      return new BlockPos(Mth.floor(x), Mth.floor(y), Mth.floor(z));
   }

   public static boolean isLoaded(Level level, BlockPos pos) {
      return level != null && level.isLoaded(pos);
   }

   public static double distanceToXZ(Vec3 first, Vec3 second) {
      double x = first.x() - second.x();
      double z = first.z() - second.z();
      return Math.sqrt(x * x + z * z);
   }

   /** Friction values used by the 1.8 movement simulation; vanilla's default is 0.91. */
   public static float friction(Block block) {
      if (block == Blocks.ICE || block == Blocks.PACKED_ICE || block == Blocks.FROSTED_ICE) {
         return 0.98F;
      }
      if (block == Blocks.SLIME_BLOCK) {
         return 0.8F;
      }
      if (block == Blocks.HONEY_BLOCK) {
         return 0.9F;
      }
      if (block == Blocks.SOUL_SAND || block == Blocks.SOUL_SOIL) {
         return 0.4F;
      }
      return 0.91F;
   }
}
