package net.augustusnextgen.utils.target;

import net.augustusnextgen.utils.rotation.Rotation;
import java.util.function.ToDoubleFunction;
import net.minecraft.world.entity.Entity;

public interface TargetSortEvaluator {
   ToDoubleFunction createKeyExtractor(Rotation rotation, Entity entity, double d, boolean flag);
}
