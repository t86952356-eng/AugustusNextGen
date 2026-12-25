package net.augustusnextgen.utils.render;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public final class RenderSystemAssetLoader {
   private RenderSystemAssetLoader() {
   }

   public static String loadAssetString(String name) {
      try (InputStream stream = Objects.requireNonNull(
         RenderSystemAssetLoader.class.getResourceAsStream("/assets/rendersystem/" + name))) {
         return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
      } catch (IOException e) {
         return null;
      }
   }
}
