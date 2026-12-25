package net.augustusnextgen.utils.player;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.augustusnextgen.utils.InventorySlotEntry;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Fluent queries over the slots of a modern container menu. */
public final class ContainerSlotQuery {
   private static final Predicate<InventorySlotEntry> NON_NULL_STACK =
      entry -> entry.stack != null && !entry.stack.isEmpty();
   private static final Predicate<InventorySlotEntry> EMPTY_SLOT =
      entry -> entry.stack == null || entry.stack.isEmpty();
   private static final Predicate<InventorySlotEntry> NON_EMPTY_STACK =
      entry -> entry.stack != null && !entry.stack.isEmpty() && entry.stack.getCount() > 0;

   private final AbstractContainerMenu container;
   private int startSlot;
   private int endSlot;
   private Predicate<InventorySlotEntry> slotPredicate;

   private ContainerSlotQuery(AbstractContainerMenu container) {
      this.container = Objects.requireNonNull(container, "container");
      this.startSlot = 0;
      this.endSlot = container.slots.size();
      this.slotPredicate = entry -> true;
   }

   public static ContainerSlotQuery of(AbstractContainerMenu container) {
      return new ContainerSlotQuery(container);
   }

   private Stream<InventorySlotEntry> streamEntries() {
      return IntStream.range(this.startSlot, this.endSlot).<InventorySlotEntry>mapToObj(index -> {
         Slot slot = this.container.getSlot(index);
         ItemStack stack = slot.getItem();
         return new InventorySlotEntry(index, slot, stack, null);
      }).filter(this.slotPredicate);
   }

   private Stream<ItemStack> streamStacks() {
      return this.streamEntries().map(entry -> entry.stack);
   }

   private Stream<Slot> streamSlots() {
      return this.streamEntries().map(entry -> entry.slot);
   }

   private IntStream streamSlotIndices() {
      return this.streamEntries().mapToInt(entry -> entry.slotIndex);
   }

   private static Item itemOrNull(ItemStack stack) {
      return stack == null || stack.isEmpty() ? null : stack.getItem();
   }

   public boolean hasAnyNonEmpty() {
      return this.streamEntries().anyMatch(NON_EMPTY_STACK);
   }

   public boolean hasNoNonEmpty() {
      return this.streamEntries().noneMatch(NON_EMPTY_STACK);
   }

   public boolean allNonEmpty() {
      return this.streamEntries().allMatch(NON_EMPTY_STACK);
   }

   public boolean hasNoEmptySlot() {
      return this.streamEntries().noneMatch(EMPTY_SLOT);
   }

   public boolean hasAnyEmptySlot() {
      return this.streamEntries().anyMatch(EMPTY_SLOT);
   }

   public boolean allEmpty() {
      return this.streamEntries().allMatch(EMPTY_SLOT);
   }

   public ContainerSlotQuery nonEmpty() {
      this.slotPredicate = this.slotPredicate.and(NON_EMPTY_STACK);
      return this;
   }

   public ContainerSlotQuery emptyOnly() {
      this.slotPredicate = this.slotPredicate.and(EMPTY_SLOT);
      return this;
   }

   public ContainerSlotQuery nonEmptyOrNonNull(boolean nonNull) {
      this.slotPredicate = this.slotPredicate.and(nonNull ? NON_NULL_STACK : NON_EMPTY_STACK);
      return this;
   }

   public ContainerSlotQuery fromSlot(int slot) {
      this.startSlot = Math.max(0, slot);
      return this;
   }

   public ContainerSlotQuery toSlot(int slot) {
      this.endSlot = Math.min(slot, this.container.slots.size());
      return this;
   }

   public ContainerSlotQuery filterStackAndSlot(BiPredicate<ItemStack, Integer> filter) {
      Objects.requireNonNull(filter, "filter");
      this.slotPredicate = this.slotPredicate.and(entry -> filter.test(entry.stack, entry.slotIndex));
      return this;
   }

   public ContainerSlotQuery filterItem(Predicate<Item> filter) {
      Objects.requireNonNull(filter, "filter");
      this.slotPredicate = this.slotPredicate.and(entry -> filter.test(itemOrNull(entry.stack)));
      return this;
   }

   public ContainerSlotQuery filterItemExact(Item item) {
      Objects.requireNonNull(item, "filter");
      this.slotPredicate = this.slotPredicate.and(entry -> itemOrNull(entry.stack) == item);
      return this;
   }

   public boolean noneMatchStackAndSlot(BiPredicate<ItemStack, Integer> predicate) {
      return this.streamEntries().noneMatch(entry -> predicate.test(entry.stack, entry.slotIndex));
   }

   public boolean anyMatchStackAndSlot(BiPredicate<ItemStack, Integer> predicate) {
      return this.streamEntries().anyMatch(entry -> predicate.test(entry.stack, entry.slotIndex));
   }

   public boolean allMatchStackAndSlot(BiPredicate<ItemStack, Integer> predicate) {
      return this.streamEntries().allMatch(entry -> predicate.test(entry.stack, entry.slotIndex));
   }

   public boolean hasAnyOfItem(Item item) {
      return this.streamEntries().anyMatch(entry -> itemOrNull(entry.stack) == item);
   }

   public boolean hasNoneOfItem(Item item) {
      return this.streamEntries().noneMatch(entry -> itemOrNull(entry.stack) == item);
   }

   public boolean allMatchItem(Item item) {
      return this.streamEntries().allMatch(entry -> itemOrNull(entry.stack) == item);
   }

   public boolean noneMatchItem(Predicate<Item> predicate) {
      return this.streamEntries().noneMatch(entry -> predicate.test(itemOrNull(entry.stack)));
   }

   public boolean anyMatchItem(Predicate<Item> predicate) {
      return this.streamEntries().anyMatch(entry -> predicate.test(itemOrNull(entry.stack)));
   }

   public boolean allMatchItemPredicate(Predicate<Item> predicate) {
      return this.streamEntries().allMatch(entry -> predicate.test(itemOrNull(entry.stack)));
   }

   public Optional<Slot> findFirstSlot() {
      return this.streamSlots().findFirst();
   }

   public Optional<ItemStack> findFirstStack() {
      return this.streamStacks().findFirst();
   }

   public OptionalInt findFirstSlotIndex() {
      return this.streamSlotIndices().findFirst();
   }

   public List<ItemStack> toStackList() {
      return this.streamStacks().collect(Collectors.toList());
   }

   public List<Slot> toSlotList() {
      return this.streamSlots().collect(Collectors.toList());
   }

   public List<Integer> toSlotIndexList() {
      return this.streamSlotIndices().boxed().collect(Collectors.toList());
   }

   public long count() {
      return this.streamEntries().count();
   }
}
