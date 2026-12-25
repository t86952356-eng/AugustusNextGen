package net.augustusnextgen.utils.network;

import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.resources.Identifier;

/**
 * Client-bound marker used by the latency/flush pipeline. It deliberately has
 * no payload; handle is a no-op because flushing is performed by the connection
 * pipeline rather than by a game packet listener.
 */
public class PacketFlushMarker implements Packet<PacketListener> {
   public static final PacketType<PacketFlushMarker> TYPE = new PacketType<>(
      PacketFlow.CLIENTBOUND, Identifier.fromNamespaceAndPath("augustusnextgen", "packet_flush_marker"));

   public boolean immediate;
   public boolean tickBoundary;

   public PacketFlushMarker() {
   }

   public PacketFlushMarker(boolean immediate) {
      this.immediate = immediate;
   }

   @Override
   public PacketType<PacketFlushMarker> type() {
      return TYPE;
   }

   @Override
   public void handle(PacketListener listener) {
      // Marker packets are consumed by the flush pipeline, not gameplay code.
   }
}
