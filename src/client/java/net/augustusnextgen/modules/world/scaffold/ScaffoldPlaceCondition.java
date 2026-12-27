package net.augustusnextgen.modules.world.scaffold;

/** Direct port of the 1.8.9 {@code modules/world/ScaffoldPlaceCondition}. */
@FunctionalInterface
public interface ScaffoldPlaceCondition {
   boolean tryPlace();
}
