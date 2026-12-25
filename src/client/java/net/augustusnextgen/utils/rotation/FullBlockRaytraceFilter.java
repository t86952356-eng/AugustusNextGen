package net.augustusnextgen.utils.rotation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.client.Minecraft;

public final class FullBlockRaytraceFilter {
   public static final FullBlockRaytraceFilter INSTANCE = new FullBlockRaytraceFilter();
   private boolean active;

   private FullBlockRaytraceFilter() {
   }

   public void enable() {
      this.active = true;
   }

   public void disable() {
      this.active = false;
   }

   public boolean isBlockRaytraceable(Block block) {
      if (!this.active) {
         return true;
      }
      if (block instanceof SlabBlock) {
         return false;
      }
      BlockGetter level = Minecraft.getInstance().level;
      AABB bounds = block.defaultBlockState().getCollisionShape(level, BlockPos.ZERO).bounds();
      return bounds.minX == 0.0 && bounds.minY == 0.0 && bounds.minZ == 0.0
         && bounds.maxX == 1.0 && bounds.maxY == 1.0 && bounds.maxZ == 1.0;
   }
}
