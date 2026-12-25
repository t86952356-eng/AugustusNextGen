package net.augustusnextgen.utils.combat;

import java.util.HashSet;
import net.augustusnextgen.utils.interfaces.MC;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ProtectedPlayerCheck {
   private static final HashSet<String> PROTECTED_NAMES = new HashSet<>();

   private ProtectedPlayerCheck() {
   }

   public static boolean isProtectedPlayer(Entity entity) {
      if (!(entity instanceof Player player) || player.getGameProfile() == null
         || !PROTECTED_NAMES.contains(player.getGameProfile().name()) || MC.mc.player == null) {
         return false;
      }
      AABB box = entity.getBoundingBox();
      Vec3 position = MC.mc.player.position();
      double x = Math.max(box.minX, Math.min(box.maxX, position.x));
      double y = Math.max(box.minY, Math.min(box.maxY, position.y));
      double z = Math.max(box.minZ, Math.min(box.maxZ, position.z));
      double dx = position.x - x;
      double dy = position.y - y;
      double dz = position.z - z;
      return Math.sqrt(dx * dx + dy * dy + dz * dz) >= 2.55;
   }
}
