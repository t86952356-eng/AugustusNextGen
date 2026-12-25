package net.augustusnextgen.utils.target;

import java.util.function.Function;
import net.augustusnextgen.settings.options.EntityTargetFilterOption;
import net.augustusnextgen.utils.combat.EntityTypeUtil;
import net.minecraft.world.entity.Entity;

public enum TargetFilterPreset {
   MYSELF(value -> createMyselfOption(value)),
   PLAYER(value -> createPlayerOption(value)),
   MOB(value -> createMobOption(value)),
   ANIMAL(value -> createAnimalOption(value)),
   VILLAGER(value -> createVillagerOption(value)),
   ARMOR_STAND(value -> new EntityTargetFilterOption("ArmorStand", value, TargetConditionOperator.OR,
      (entity, enabled) -> enabled && EntityTypeUtil.isArmorStand(entity))),
   INVISIBLE(value -> createInvisibleOption(value)),
   DEAD(value -> createDeadOption(value)),
   TEAMMATE(value -> createTeammateOption(value)),
   FRIEND(value -> createFriendOption(value)),
   ANTI_BOT(value -> createAntiBotOption(value)),
   SHOP(value -> createShopOption(value)),
   SLEEPING(value -> createSleepingOption(value));

   private final Function<Boolean, EntityTargetFilterOption> optionFactory;

   TargetFilterPreset(Function<Boolean, EntityTargetFilterOption> optionFactory) {
      this.optionFactory = optionFactory;
   }

   private static EntityTargetFilterOption createShopOption(boolean enabled) {
      return new EntityTargetFilterOption("Shop", enabled, TargetConditionOperator.AND,
         (entity, value) -> value || !EntityTypeUtil.isShopNpc(entity));
   }

   private static EntityTargetFilterOption createMobOption(boolean enabled) {
      return new EntityTargetFilterOption("Mob", enabled, TargetConditionOperator.OR,
         (entity, value) -> value && EntityTypeUtil.isMob(entity));
   }

   private static boolean matchesSleeping(Entity entity, boolean enabled) {
      return enabled || !EntityTypeUtil.isSleepingPlayer(entity);
   }

   private static EntityTargetFilterOption createPlayerOption(boolean enabled) {
      return new EntityTargetFilterOption("Player", enabled, TargetConditionOperator.OR,
         (entity, value) -> value && EntityTypeUtil.isPlayer(entity) && !EntityTypeUtil.isLocalPlayer(entity));
   }

   private static EntityTargetFilterOption createFriendOption(boolean enabled) {
      return new EntityTargetFilterOption("Friend", enabled, TargetConditionOperator.AND,
         (entity, value) -> value || !EntityTypeUtil.isFriend(entity));
   }

   private static EntityTargetFilterOption createAnimalOption(boolean enabled) {
      return new EntityTargetFilterOption("Animal", enabled, TargetConditionOperator.OR,
         (entity, value) -> value && EntityTypeUtil.isAnimal(entity));
   }

   private static EntityTargetFilterOption createAntiBotOption(boolean enabled) {
      return new EntityTargetFilterOption("AntiBot", enabled, TargetConditionOperator.AND,
         (entity, value) -> value || !EntityTypeUtil.isBot(entity));
   }

   private static EntityTargetFilterOption createDeadOption(boolean enabled) {
      return new EntityTargetFilterOption("Dead", enabled, TargetConditionOperator.AND,
         (entity, value) -> value || !EntityTypeUtil.isDead(entity));
   }

   private static EntityTargetFilterOption createTeammateOption(boolean enabled) {
      return new EntityTargetFilterOption("Teammate", enabled, TargetConditionOperator.AND,
         (entity, value) -> value || !EntityTypeUtil.isTeammate(entity));
   }

   public EntityTargetFilterOption createOption(boolean enabled) {
      return this.optionFactory.apply(enabled);
   }

   private static EntityTargetFilterOption createMyselfOption(boolean enabled) {
      return new EntityTargetFilterOption("Myself", enabled, TargetConditionOperator.OR,
         (entity, value) -> value && EntityTypeUtil.isLocalPlayer(entity)).withVisible(false);
   }

   private static EntityTargetFilterOption createSleepingOption(boolean enabled) {
      return new EntityTargetFilterOption("Sleeping", enabled, TargetConditionOperator.AND,
         (entity, value) -> matchesSleeping(entity, value));
   }

   private static EntityTargetFilterOption createInvisibleOption(boolean enabled) {
      return new EntityTargetFilterOption("Invisible", enabled, TargetConditionOperator.AND,
         (entity, value) -> value || !EntityTypeUtil.isInvisible(entity));
   }

   private static EntityTargetFilterOption createVillagerOption(boolean enabled) {
      return new EntityTargetFilterOption("Villager", enabled, TargetConditionOperator.OR,
         (entity, value) -> value && EntityTypeUtil.isVillager(entity));
   }
}
