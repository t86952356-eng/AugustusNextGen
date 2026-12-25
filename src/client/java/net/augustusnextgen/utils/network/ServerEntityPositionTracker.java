package net.augustusnextgen.utils.network;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.augustusnextgen.utils.interfaces.MC;
import net.augustusnextgen.utils.simulation.EntityPredictionHistory;
import net.augustusnextgen.utils.simulation.EntityPredictionState;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.protocol.game.VecDeltaCodec;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.Vec3;

/** Records clientbound entity position and velocity packets in the external prediction state. */
public final class ServerEntityPositionTracker implements MC {
   public static final ConcurrentHashMap<Integer, Entity> TRACKED_ENTITIES = new ConcurrentHashMap<>();

   private ServerEntityPositionTracker() {
   }

   public static void track(Entity entity) {
      if (entity != null) {
         TRACKED_ENTITIES.put(entity.getId(), entity);
      }
   }

   /** Call from a packet listener; updates are marshalled to the Minecraft client thread. */
   public static void onPacket(Packet<?> packet, PacketFlow flow) {
      if (packet == null || flow != PacketFlow.CLIENTBOUND) {
         return;
      }
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level == null) {
         return;
      }
      if (minecraft.isSameThread()) {
         handlePacket(minecraft, packet);
      } else {
         minecraft.execute(() -> handlePacket(minecraft, packet));
      }
   }

   private static void handlePacket(Minecraft minecraft, Packet<?> packet) {
      if (minecraft.level == null) {
         return;
      }
      if (packet instanceof ClientboundMoveEntityPacket move && move.hasPosition()) {
         Entity entity = move.getEntity(minecraft.level);
         if (entity instanceof LivingEntity living) {
            VecDeltaCodec codec = new VecDeltaCodec();
            codec.setBase(living.position());
            Vec3 position = codec.decode(move.getXa(), move.getYa(), move.getZa());
            updateServerPosition(packet, living, position);
            EntityPredictionHistory.get(living).onGround = move.isOnGround();
         }
      } else if (packet instanceof ClientboundTeleportEntityPacket teleport) {
         Entity entity = entity(minecraft, teleport.id());
         if (entity instanceof LivingEntity living) {
            Vec3 requested = teleport.change().position();
            Set<Relative> relatives = teleport.relatives();
            Vec3 current = living.position();
            Vec3 position = new Vec3(
               relatives.contains(Relative.X) ? current.x() + requested.x() : requested.x(),
               relatives.contains(Relative.Y) ? current.y() + requested.y() : requested.y(),
               relatives.contains(Relative.Z) ? current.z() + requested.z() : requested.z()
            );
            updateServerPosition(packet, living, position);
            EntityPredictionHistory.get(living).onGround = teleport.onGround();
         }
      } else if (packet instanceof ClientboundSetEntityMotionPacket motion) {
         Entity entity = entity(minecraft, motion.getId());
         if (entity instanceof LivingEntity living) {
            EntityPredictionState state = EntityPredictionHistory.get(living);
            Vec3 movement = motion.getMovement();
            state.lastMotionX = movement.x();
            state.lastMotionY = movement.y();
            state.lastMotionZ = movement.z();
         }
      }
   }

   private static Entity entity(Minecraft minecraft, int id) {
      Entity entity = minecraft.level == null ? null : minecraft.level.getEntity(id);
      return entity != null ? entity : TRACKED_ENTITIES.get(id);
   }

   private static void updateServerPosition(Packet<?> packet, LivingEntity entity, Vec3 position) {
      EntityPredictionState state = EntityPredictionHistory.get(entity);
      state.trackedPosX = state.predictedPosX;
      state.trackedPosY = state.predictedPosY;
      state.trackedPosZ = state.predictedPosZ;
      state.predictedPosX = state.realPosX;
      state.predictedPosY = state.realPosY;
      state.predictedPosZ = state.realPosZ;
      state.prevInterpolatedServerPos = state.interpolatedServerPos;
      state.interpolatedServerPos = position;
      state.realPosX = position.x();
      state.realPosY = position.y();
      state.realPosZ = position.z();
      state.realServerPosX = position.x() * 32.0;
      state.realServerPosY = position.y() * 32.0;
      state.realServerPosZ = position.z() * 32.0;
      state.serverPosX = state.realServerPosX;
      state.serverPosY = state.realServerPosY;
      state.serverPosZ = state.realServerPosZ;
      state.packetPositionMap.put(packet, position);
      state.realPosRotationIncrements = 3;
   }
}
