package net.augustusnextgen.utils.target;

import java.util.function.ToDoubleFunction;
import net.augustusnextgen.utils.rotation.Rotation;
import net.minecraft.world.entity.Entity;

/** Creates the entity score used by a target sorting mode. */
public interface TargetSortEvaluator {
   ToDoubleFunction<Entity> createKeyExtractor(Rotation rotation, Entity currentTarget, double border,
      boolean switchOnlyInRange);
}
