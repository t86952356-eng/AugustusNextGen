package net.augustusnextgen.font;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontManager;
import net.minecraft.resources.Identifier;

/**
 * Holds the Font instance backed by our font definition files
 * (assets/augustusnextgen/font/productsans.json, consolas.json).
 *
 * Minecraft keeps its FontManager private, so the instance is fetched once
 * via reflection (field name is a stable Mojang-mapping name); the returned
 * Font resolves any FontDescription through the vanilla glyph pipeline,
 * which means our TTFs are baked exactly like vanilla fonts (FCL/GL4ES
 * safe).
 */
public final class ClientFonts {

   public static final Identifier PRODUCT_SANS_ID = Identifier.fromNamespaceAndPath("augustusnextgen", "productsans");
   public static final Identifier CONSOLAS_ID = Identifier.fromNamespaceAndPath("augustusnextgen", "consolas");

   /** Font definition files use size 16 as the em base. */
   public static final float BASE_SIZE = 16.0F;

   private static Font customFont;
   private static boolean initialized;

   private ClientFonts() {
   }

   public static void init() {
      if (initialized) {
         return;
      }
      initialized = true;
      try {
         Minecraft mc = Minecraft.getInstance();
         Field field = Minecraft.class.getDeclaredField("fontManager");
         field.setAccessible(true);
         FontManager manager = (FontManager)field.get(mc);
         customFont = manager.createFont();
      } catch (Throwable t) {
         t.printStackTrace();
         customFont = Minecraft.getInstance().font;
      }
   }

   public static Font get() {
      if (!initialized) {
         init();
      }
      return customFont;
   }
}
