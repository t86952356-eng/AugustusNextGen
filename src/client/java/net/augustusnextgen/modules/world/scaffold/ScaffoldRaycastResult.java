package net.augustusnextgen.modules.world.scaffold;

import net.minecraft.world.phys.BlockHitResult;

/** Port of the 1.8.9 {@code modules/world/scaffold/ScaffoldRaycastResult}: a pitch-search raycast candidate. */
public class ScaffoldRaycastResult {
   public final BlockHitResult hitResult;
   public final float pitch;

   public ScaffoldRaycastResult(BlockHitResult hitResult, float pitch) {
      this.hitResult = hitResult;
      this.pitch = pitch;
   }
}
