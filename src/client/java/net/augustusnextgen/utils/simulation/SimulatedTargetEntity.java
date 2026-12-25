package net.augustusnextgen.utils.simulation;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Empty simulated living entity for prediction code.
 *
 * Minecraft 1.21.11 requires an EntityType and Level in the LivingEntity
 * constructor. ItemStack.EMPTY is the modern no-item value. The legacy
 * accessors are retained so callers being ported do not lose their API.
 */
public class SimulatedTargetEntity extends LivingEntity {
   public SimulatedTargetEntity(EntityType<? extends LivingEntity> type, Level level) {
      super(type, level);
   }

   @Override
   public ItemStack getItemBySlot(EquipmentSlot slot) {
      return ItemStack.EMPTY;
   }

   @Override
   public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
      // The reference simulated entity has no mutable equipment inventory.
   }

   @Override
   public HumanoidArm getMainArm() {
      // Required by modern LivingEntity; the reference entity had no arm state.
      return HumanoidArm.RIGHT;
   }

   public ItemStack[] getInventory() {
      return new ItemStack[0];
   }

   public ItemStack getHeldItem() {
      return null;
   }

   public ItemStack getEquipmentInSlot(int slot) {
      return null;
   }

   public void setCurrentItemOrArmor(int slot, ItemStack stack) {
      // Kept as a no-op, matching the reference simulated entity.
   }

   public ItemStack getCurrentArmor(int slot) {
      return null;
   }
}
