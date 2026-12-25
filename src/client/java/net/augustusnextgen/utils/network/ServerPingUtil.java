package net.augustusnextgen.utils.network;

import java.net.InetAddress;
import java.net.Socket;
import java.net.SocketAddress;
import java.util.concurrent.CompletableFuture;
import net.augustusnextgen.utils.interfaces.MC;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;

/** Cached latency probe with the modern client connection as fallback. */
public final class ServerPingUtil implements MC {
   private static volatile long lastCheckTime;
   private static volatile int cachedPing;
   private static volatile SocketAddress proxyAddress;

   private ServerPingUtil() {
   }

   public static void setProxyAddress(SocketAddress address) {
      proxyAddress = address;
   }

   public static int getPing() {
      if (System.currentTimeMillis() - lastCheckTime > 15000L) {
         lastCheckTime = System.currentTimeMillis();
         CompletableFuture.runAsync(() -> {
            int proxyPing = 0;
            try {
               SocketAddress address = proxyAddress;
               if (address != null) {
                  long started = System.currentTimeMillis();
                  try (Socket socket = new Socket()) {
                     socket.connect(address, 4000);
                  }
                  proxyPing = (int) (System.currentTimeMillis() - started);
               }
               ServerData server = mc.getCurrentServer();
               String host = server == null ? "www.youtube.com"
                  : server.ip != null && server.ip.contains("gommehd.net") ? "gomme.sexy" : server.ip;
               if (host == null || host.isBlank()) {
                  host = "www.youtube.com";
               }
               long started = System.currentTimeMillis();
               if (InetAddress.getByName(host).isReachable(4000)) {
                  setCachedPing((int) (System.currentTimeMillis() - started) + proxyPing);
               }
            } catch (Exception ignored) {
               setCachedPing(fallbackLatency());
            }
         });
      }
      return cachedPing;
   }

   private static int fallbackLatency() {
      if (mc.getConnection() != null) {
         if (mc.player != null) {
            PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            if (info != null) {
               return info.getLatency();
            }
         }
         ServerData server = mc.getCurrentServer();
         return server == null ? 0 : (int) server.ping;
      }
      return 0;
   }

   private static synchronized void setCachedPing(int ping) {
      cachedPing = ping;
   }
}
