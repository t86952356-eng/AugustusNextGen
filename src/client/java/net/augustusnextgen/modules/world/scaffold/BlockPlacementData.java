package net.augustusnextgen.modules.world.scaffold;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** Direct port of the 1.8.9 {@code modules/world/scaffold/BlockPlacementData}. */
public class BlockPlacementData {
   private final BlockPos blockPos;
   private Direction facing;
   private Vec3 hitVec;
   private double score;

   public BlockPlacementData(BlockPos blockPos, Direction facing, Vec3 hitVec) {
      this.blockPos = blockPos;
      this.facing = facing;
      this.hitVec = hitVec;
      this.score = 0.0;
   }

   public BlockPlacementData(BlockPos blockPos, Direction facing, Vec3 hitVec, double score) {
      this.blockPos = blockPos;
      this.facing = facing;
      this.hitVec = hitVec;
      this.score = score;
   }

   public BlockPos getBlockPos() {
      return this.blockPos;
   }

   public Direction getFacing() {
      return this.facing;
   }

   public void setFacing(Direction facing) {
      this.facing = facing;
   }

   public Vec3 getHitVec() {
      return this.hitVec;
   }

   public void setHitVec(Vec3 hitVec) {
      this.hitVec = hitVec;
   }

   public double getScore() {
      return this.score;
   }

   public void setScore(double score) {
      this.score = score;
   }
}
