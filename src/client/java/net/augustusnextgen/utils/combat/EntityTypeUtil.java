package net.augustusnextgen.utils.combat;

import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.augustusnextgen.utils.interfaces.MC;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.animal.squid.Squid;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;

/** Entity classification shared by target filters and combat modules. */
public final class EntityTypeUtil implements MC {
   private static Predicate<Entity> teammateResolver = EntityTypeUtil::isVanillaTeammate;
   private static Predicate<Entity> friendResolver = entity -> false;
   private static Predicate<Entity> botResolver = entity -> false;
   private static Predicate<Entity> alertResolver = entity -> false;
   private static Predicate<Entity> targetAreaResolver = entity -> true;
   private static BooleanSupplier autoUnfriendTriggered = () -> false;
   private static BooleanSupplier targetAreaEnabled = () -> false;

   private EntityTypeUtil() {
   }

   /** Optional hooks for gameplay modules; absent modules are not emulated. */
   public static void setTeammateResolver(Predicate<Entity> resolver) {
      teammateResolver = resolver == null ? EntityTypeUtil::isVanillaTeammate : resolver;
   }

   private static boolean isVanillaTeammate(Entity entity) {
      if (!(entity instanceof Player player) || mc.player == null) {
         return false;
      }
      return player.getTeam() != null && player.getTeam() == mc.player.getTeam();
   }

   public static void setFriendResolver(Predicate<Entity> resolver) {
      friendResolver = resolver == null ? entity -> false : resolver;
   }

   public static void setBotResolver(Predicate<Entity> resolver) {
      botResolver = resolver == null ? entity -> false : resolver;
   }

   public static void setAlertResolver(Predicate<Entity> resolver) {
      alertResolver = resolver == null ? entity -> false : resolver;
   }

   public static void setTargetAreaResolver(Predicate<Entity> resolver, BooleanSupplier enabled) {
      targetAreaResolver = resolver == null ? entity -> true : resolver;
      targetAreaEnabled = enabled == null ? () -> false : enabled;
   }

   public static void setAutoUnfriendTriggered(BooleanSupplier supplier) {
      autoUnfriendTriggered = supplier == null ? () -> false : supplier;
   }

   public static boolean isVillager(Entity entity) {
      // AbstractVillager also covers WanderingTrader in modern Minecraft.
      return entity instanceof AbstractVillager;
   }

   public static boolean isPlayer(Entity entity) {
      return entity instanceof Player;
   }

   public static boolean isAnimal(Entity entity) {
      return entity instanceof Animal;
   }

   public static boolean isLocalPlayer(Entity entity) {
      return entity == mc.player || entity instanceof LocalPlayer;
   }

   public static boolean isShopNpc(Entity entity) {
      if (!isPlayer(entity) && !isVillager(entity) && !isMob(entity)) {
         return false;
      }
      String name = entity.getName().getString();
      return name.equals("§aShop") || name.equals("§e§lITEM SHOP") || name.equals("SHOP")
         || name.equals("UPGRADES") || name.contains("§lUpgrades") || name.contains("§lShop");
   }

   public static boolean isArmorStand(Entity entity) {
      return entity instanceof ArmorStand;
   }

   public static boolean isSleepingPlayer(Entity entity) {
      return entity instanceof Player player && player.isSleeping();
   }

   public static boolean isTeammate(Entity entity) {
      return isPlayer(entity) && !isLocalPlayer(entity) && teammateResolver.test(entity);
   }

   public static boolean isInvisible(Entity entity) {
      return entity.isInvisible();
   }

   public static boolean isAlertTarget(Entity entity) {
      return isPlayer(entity) && alertResolver.test(entity);
   }

   public static boolean isDead(Entity entity) {
      return !entity.isAlive();
   }

   public static boolean isFriend(Entity entity) {
      return isPlayer(entity) && !isLocalPlayer(entity) && !autoUnfriendTriggered.getAsBoolean()
         && friendResolver.test(entity);
   }

   public static boolean isMob(Entity entity) {
      // Mob covers current and future hostile/passive mob subclasses; retain
      // the non-Mob golem/squid categories from the reference filter. Npc
      // excludes Villager, WanderingTrader, and other modern NPC entities.
      return (entity instanceof Mob || entity instanceof Monster || entity instanceof IronGolem
         || entity instanceof SnowGolem || entity instanceof Squid)
         && !(entity instanceof WitherBoss) && !(entity instanceof Npc);
   }

   public static boolean isBot(Entity entity) {
      return botResolver.test(entity);
   }

   public static boolean isFocusedTarget(Entity entity) {
      return !targetAreaEnabled.getAsBoolean() || targetAreaResolver.test(entity);
   }

   public static boolean isAutoUnfriendTriggered() {
      return autoUnfriendTriggered.getAsBoolean();
   }

   public static boolean isTargetAreaEnabled() {
      return targetAreaEnabled.getAsBoolean();
   }

   public static boolean isEntityInTargetArea(Entity entity) {
      return targetAreaResolver.test(entity);
   }
}
