package net.augustusnextgen.utils.simulation;

import net.minecraft.client.ClientRecipeBook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.stats.StatsCounter;
import net.minecraft.world.entity.player.Input;

/**
 * Simulated local player using the Minecraft 1.21.11 LocalPlayer constructor.
 * The old four-argument EntityPlayerSP constructor no longer exists; the
 * recipe book and input are now explicit constructor arguments.
 */
public class SimulatedPlayerEntity extends LocalPlayer {
   public SimulatedPlayerEntity(
      Minecraft minecraft,
      ClientLevel level,
      ClientPacketListener connection,
      StatsCounter stats,
      ClientRecipeBook recipeBook,
      Input input,
      boolean flag
   ) {
      super(minecraft, level, connection, stats, recipeBook, input, flag);
   }
}
