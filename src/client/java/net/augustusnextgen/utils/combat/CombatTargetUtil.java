package net.augustusnextgen.utils.combat;

import java.util.function.Supplier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Target validation rules ported from CombatTargetUtil. */
public final class CombatTargetUtil {
   private static Supplier<LivingEntity> activeTargetProvider;

   private CombatTargetUtil() {
   }

   /** The gameplay modules install the active target in priority order. */
   public static void setActiveTargetProvider(Supplier<LivingEntity> provider) {
      activeTargetProvider = provider;
   }

   public static LivingEntity getActiveTargetOrDefault(LivingEntity entity) {
      LivingEntity active = activeTargetProvider == null ? null : activeTargetProvider.get();
      return active != null ? active : entity;
   }

   public static LivingEntity getActiveTarget() {
      return getActiveTargetOrDefault(null);
   }

   public static boolean hasProtectionEffect(Player player) {
      return false;
   }

   public static boolean isValidTarget(Entity entity, boolean players, boolean mobs, boolean animals,
      boolean villagers, boolean armorStands, boolean seeInvisible, boolean ignoreTeammates,
      boolean ignoreFriends, boolean ignoreBots, boolean ignoreDead, boolean includeAlerts) {
      return evaluateTarget(entity, players, mobs, animals, villagers, armorStands, seeInvisible,
         ignoreTeammates, ignoreFriends, ignoreBots, ignoreDead, includeAlerts, false, true, true, false, 0);
   }

   public static boolean isValidTarget(Entity entity, boolean players, boolean mobs, boolean animals,
      boolean villagers, boolean armorStands, boolean seeInvisible, boolean ignoreTeammates,
      boolean ignoreFriends, boolean ignoreBots) {
      return evaluateTarget(entity, players, mobs, animals, villagers, armorStands, seeInvisible,
         ignoreTeammates, ignoreFriends, ignoreBots, false, true, false, false, true, false, 0);
   }

   private static boolean evaluateTarget(Entity entity, boolean players, boolean mobs, boolean animals,
      boolean villagers, boolean armorStands, boolean seeInvisible, boolean ignoreTeammates,
      boolean ignoreFriends, boolean ignoreBots, boolean ignoreDead, boolean includeAlerts,
      boolean includeSleeping, boolean includeTeammates, boolean includeLocalPlayers, boolean includeShop,
      int deathTicks) {
      if (!(entity instanceof LivingEntity living)) {
         return false;
      }
      boolean validBase = (seeInvisible || !living.isInvisible())
         && (includeAlerts || (living.deathTime <= deathTicks && living.tickCount > 1))
         && (!ignoreDead || living.isAlive())
         && (!includeShop || !EntityTypeUtil.isShopNpc(living));
      boolean matchesCategory =
         (living instanceof Player player && players
            && (includeSleeping || !player.isSleeping())
            && (!ignoreTeammates || !EntityTypeUtil.isTeammate(player))
            && (!ignoreFriends || EntityTypeUtil.isAutoUnfriendTriggered() || !EntityTypeUtil.isFriend(player)))
         || (includeLocalPlayers && EntityTypeUtil.isAlertTarget(living))
         || (EntityTypeUtil.isMob(living) && mobs)
         || (living instanceof net.minecraft.world.entity.animal.Animal && animals)
         || (living instanceof net.minecraft.world.entity.npc.villager.Villager && villagers)
         || (living instanceof net.minecraft.world.entity.decoration.ArmorStand && armorStands);
      boolean valid = validBase && matchesCategory && !(ignoreBots && EntityTypeUtil.isBot(living))
         && (!includeTeammates || !EntityTypeUtil.isTargetAreaEnabled()
            || EntityTypeUtil.isEntityInTargetArea(living));
      return valid && living instanceof Player player && hasProtectionEffect(player) ? false : valid;
   }
}
