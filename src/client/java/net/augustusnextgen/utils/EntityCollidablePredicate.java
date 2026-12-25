package net.augustusnextgen.utils;

import java.util.function.Predicate;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;

public final class EntityCollidablePredicate implements Predicate<Entity> {
   public final EntityRenderer<?, ?> entityRenderer;

   public EntityCollidablePredicate(EntityRenderer<?, ?> entityRenderer) {
      this.entityRenderer = entityRenderer;
   }

   @Override
   public boolean test(Entity entity) {
      return this.apply2(entity);
   }

   public boolean apply2(Entity entity) {
      return entity.canBeHitByProjectile();
   }
}
