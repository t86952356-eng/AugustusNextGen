package net.augustusnextgen.utils.world;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CauldronBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.DaylightDetectorBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DragonEggBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of Augustus 1.8.9 {@code net.augustus.utils.world.BlockUtil} — only
 * the block predicates Scaffold consumes.
 *
 * Translation notes (1.8.9 → 1.21.11):
 * - the original excluded liquids/air/containers/interactables by 1.8.9 block
 *   class; modern containers and signs carry block entities, so
 *   {@code hasBlockEntity()} replaces the container/sign family, and the
 *   interactable family is translated block-class by block-class;
 * - the original's ~60 blacklisted scaffold item ids map to vanilla
 *   {@link ResourceLocation}s below (all variants of a 1.8.9 id family, e.g.
 *   every bed color, every fence, are excluded as the modern equivalent of
 *   the single 1.8.9 id).
 */
public final class BlockUtil {
   private static final Minecraft mc = Minecraft.getInstance();

   /** Vanilla blocks excluded from scaffold placement (modern names of the 1.8.9 id blacklist). */
   private static final Set<Identifier> INVALID_SCAFFOLD_BLOCKS = new HashSet<>();

   static {
      // single vanilla blocks from the 1.8.9 id blacklist
      for (String name : new String[]{
         "minecraft:pumpkin", "minecraft:carved_pumpkin", "minecraft:jack_o_lantern",
         "minecraft:beacon", "minecraft:cobweb", "minecraft:rail",
         "minecraft:powered_rail", "minecraft:detector_rail", "minecraft:activator_rail",
         "minecraft:crafting_table", "minecraft:enchanting_table",
         "minecraft:dispenser", "minecraft:dropper",
         "minecraft:chest", "minecraft:trapped_chest", "minecraft:ender_chest",
         "minecraft:furnace", "minecraft:blast_furnace", "minecraft:smoker",
         "minecraft:sand", "minecraft:red_sand", "minecraft:gravel",
         "minecraft:tnt", "minecraft:torch", "minecraft:wall_torch",
         "minecraft:redstone_torch", "minecraft:redstone_wall_torch",
         "minecraft:cactus", "minecraft:lever",
         "minecraft:ladder", "minecraft:vine", "minecraft:lily_pad",
         "minecraft:iron_bars", "minecraft:glass_pane",
         "minecraft:flower_pot", "minecraft:end_portal_frame",
         "minecraft:slime_block",
         "minecraft:light_weighted_pressure_plate", "minecraft:heavy_weighted_pressure_plate",
         "minecraft:dandelion", "minecraft:poppy",
         "minecraft:brown_mushroom", "minecraft:red_mushroom",
         "minecraft:dead_bush", "minecraft:short_grass"
      }) {
         INVALID_SCAFFOLD_BLOCKS.add(Identifier.parse(name));
      }
      // whole vanilla families (one 1.8.9 id covered the entire family)
      for (Block block : BuiltInRegistries.BLOCK) {
         Identifier key = BuiltInRegistries.BLOCK.getKey(block);
         String path = key.getPath();
         boolean family = block instanceof BedBlock
            || block instanceof DoorBlock
            || block instanceof TrapDoorBlock
            || block instanceof FenceGateBlock
            || block instanceof ButtonBlock
            || block instanceof PressurePlateBlock
            || block instanceof LeavesBlock
            || block instanceof SlabBlock
            || block instanceof SnowLayerBlock
            || block instanceof BannerBlock
            || block instanceof CraftingTableBlock
            || block instanceof DragonEggBlock
            || block instanceof DaylightDetectorBlock
            || block instanceof CakeBlock
            || block instanceof CauldronBlock
            || block instanceof NoteBlock
            || block instanceof AnvilBlock;
         if (family
            || path.endsWith("_fence")
            || path.endsWith("_pane")
            || path.endsWith("_sapling") || path.equals("sapling")
            || path.endsWith("_bed")
            || path.endsWith("_carpet")
            || path.endsWith("_door")
            || path.endsWith("_trapdoor")
            || path.endsWith("_button")
            || path.endsWith("_pressure_plate")
            || path.startsWith("tall_") || path.startsWith("potted_")
            || path.endsWith("_flower")
            || path.endsWith("_sign") || path.endsWith("_wall_sign")
            || path.endsWith("_torch")
            || path.startsWith("repeater") || path.startsWith("comparator")
            || path.startsWith("command_block") || path.endsWith("_command_block")
            || path.startsWith("double_")) {
            INVALID_SCAFFOLD_BLOCKS.add(key);
         }
      }
      // explicit family members the suffix rules miss
      for (String name : new String[]{
         "minecraft:torchflower", "minecraft:oxeye_daisy", "minecraft:cornflower",
         "minecraft:lily_of_the_valley", "minecraft:wither_rose", "minecraft:azure_bluet",
         "minecraft:allium", "minecraft:orange_tulip", "minecraft:red_tulip",
         "minecraft:pink_tulip", "minecraft:white_tulip", "minecraft:sunflower",
         "minecraft:lilac", "minecraft:rose_bush", "minecraft:peony", "minecraft:pitcher_plant",
         "minecraft:tall_grass", "minecraft:large_fern", "minecraft:tall_seagrass",
         "minecraft:repeater", "minecraft:comparator", "minecraft:observer",
         "minecraft:conduit", "minecraft:end_portal", "minecraft:nether_portal",
         "minecraft:powder_snow", "minecraft:powder_snow_cauldron",
         "minecraft:water_cauldron", "minecraft:lava_cauldron", "minecraft:cauldron",
         "minecraft:structure_void", "minecraft:barrier", "minecraft:light",
         "minecraft:bamboo", "minecraft:sugar_cane", "minecraft:cocoa",
         "minecraft:wheat", "minecraft:carrots", "minecraft:potatoes", "minecraft:beetroots",
         "minecraft:nether_wart", "minecraft:sweet_berry_bush", "minecraft:cave_vines", "minecraft:cave_vines_plant",
         "minecraft:campfire", "minecraft:soul_campfire"
      }) {
         INVALID_SCAFFOLD_BLOCKS.add(Identifier.parse(name));
      }
   }

   private BlockUtil() {
   }

   /** Reference {@code isSolidBlock}: placeable-against, walkable ground candidate. */
   public static boolean isSolidBlock(BlockPos pos) {
      if (mc.level == null) {
         return false;
      }
      BlockState state = mc.level.getBlockState(pos);
      if (state.isAir()) {
         return false;
      }
      if (!state.getFluidState().isEmpty()) {
         return false;
      }
      // containers, signs, command blocks, chests, furnaces, hoppers... (BE family)
      if (state.hasBlockEntity()) {
         return false;
      }
      return !isInteractableBlock(state);
   }

   public static boolean isAirBlock(BlockPos pos) {
      if (mc.level == null) {
         return true;
      }
      return mc.level.getBlockState(pos).isAir();
   }

   /** Modern translation of the 1.8.9 INTERACTABLE_BLOCKS set. */
   private static boolean isInteractableBlock(BlockState state) {
      return state.getBlock() instanceof AnvilBlock
         || state.getBlock() instanceof BedBlock
         || state.getBlock() instanceof CakeBlock
         || state.getBlock() instanceof CauldronBlock
         || state.getBlock() instanceof ButtonBlock
         || state.getBlock() instanceof PressurePlateBlock
         || state.getBlock() instanceof DoorBlock
         || state.getBlock() instanceof TrapDoorBlock
         || state.getBlock() instanceof FenceGateBlock
         || state.getBlock() instanceof DaylightDetectorBlock
         || state.getBlock() instanceof DragonEggBlock
         || state.getBlock() instanceof NoteBlock
         || state.getBlock() instanceof CraftingTableBlock
         || isRepeaterOrComparator(state.getBlock());
   }

   private static boolean isRepeaterOrComparator(Block block) {
      String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
      return path.startsWith("repeater") || path.startsWith("comparator");
   }

   /** Reference {@code hasCollisionBox}. */
   public static boolean hasCollisionBox(BlockPos pos) {
      if (mc.level == null) {
         return false;
      }
      BlockState state = mc.level.getBlockState(pos);
      return !state.getCollisionShape(mc.level, pos).isEmpty();
   }

   /**
    * Reference {@code isWalkableBlock}: has collision, top surface above
    * 0.2 blocks and the player is not falling fast.
    */
   public static boolean isWalkableBlock(BlockPos pos) {
      if (mc.level == null || mc.player == null) {
         return false;
      }
      BlockState state = mc.level.getBlockState(pos);
      VoxelShape shape = state.getCollisionShape(mc.level, pos);
      if (shape.isEmpty()) {
         return false;
      }
      return shape.max(net.minecraft.core.Direction.Axis.Y) > 0.2 && mc.player.getDeltaMovement().y > -0.8;
   }

   /**
    * Reference {@code isValidScaffoldBlock(stack)}: block items that reliably
    * place and support bridging. Slabs, leaves, snow layers, banners and the
    * blacklisted families are rejected, like the original.
    */
   public static boolean isValidScaffoldBlock(ItemStack stack) {
      return isValidScaffoldBlock(stack, false);
   }

   @SuppressWarnings("unused")
   public static boolean isValidScaffoldBlock(ItemStack stack, boolean allowAnvil) {
      if (stack == null || stack.isEmpty()) {
         return false;
      }
      Item item = stack.getItem();
      if (!(item instanceof BlockItem)) {
         return false;
      }
      Block block = ((BlockItem) item).getBlock();
      if (block instanceof SlabBlock || block instanceof LeavesBlock
         || block instanceof SnowLayerBlock || block instanceof BannerBlock) {
         return false;
      }
      Identifier key = BuiltInRegistries.BLOCK.getKey(block);
      if (INVALID_SCAFFOLD_BLOCKS.contains(key)) {
         return allowAnvil && block instanceof AnvilBlock;
      }
      return true;
   }

   /** True when the block at the position is a full cube (used by expand paths). */
   public static boolean isFullBlock(BlockPos pos) {
      if (mc.level == null) {
         return false;
      }
      BlockState state = mc.level.getBlockState(pos);
      return state.isCollisionShapeFullBlock(mc.level, pos);
   }
}
