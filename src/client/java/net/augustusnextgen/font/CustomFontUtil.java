package net.augustusnextgen.font;

import net.augustusnextgen.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Small compatibility wrapper around Minecraft's built-in font.
 *
 * Augustus' original AWT font renderer is not available on the modern client.
 * The NewGUI keeps its size-based API, but all glyphs now come from
 * {@link Minecraft#font}; no TTF files, font JSON, or private FontManager
 * reflection are needed. The requested size is preserved by scaling the
 * vanilla font around its normal line height.
 */
public class CustomFontUtil {

   /** Vanilla's default font line height in GUI units. */
   protected static final float VANILLA_FONT_HEIGHT = 9.0F;

   protected float size;
   protected float scale;
   protected boolean useConsolas;

   public CustomFontUtil(float size) {
      this(size, false);
   }

   public CustomFontUtil(float size, boolean useConsolas) {
      this.size = size;
      this.useConsolas = useConsolas;
      this.scale = size / VANILLA_FONT_HEIGHT;
   }

   /** Returns the current vanilla font, or null before Minecraft is ready. */
   protected Font font() {
      Minecraft minecraft = Minecraft.getInstance();
      return minecraft == null ? null : minecraft.font;
   }

   /** Draws text with its top-left at (x, y). */
   public void drawString(String text, double x, double y, int color) {
      this.drawInternal(text, x, y, color, false);
   }

   /** Draws text with a drop shadow at (x, y). */
   public void drawStringWithShadow(String text, double x, double y, int color) {
      this.drawInternal(text, x, y, color, true);
   }

   protected void drawInternal(String text, double x, double y, int color, boolean shadow) {
      // Vanilla treats a fully transparent text color as opaque, so skip it
      // here instead of letting faded-out text pop back to full opacity.
      if (text == null || text.isEmpty() || (color >>> 24) == 0 || this.scale <= 0.0F) {
         return;
      }
      GuiGraphics graphics = RenderUtil.getContext();
      Font font = this.font();
      if (graphics == null || font == null) {
         return;
      }
      graphics.pose().pushMatrix();
      try {
         graphics.pose().translate((float)x, (float)y);
         if (this.scale != 1.0F) {
            graphics.pose().scale(this.scale, this.scale);
         }
         graphics.drawString(font, text, 0, 0, color, shadow);
      } finally {
         graphics.pose().popMatrix();
      }
   }

   /** Width of the text in GUI units, including the requested size scaling. */
   public int getStringWidth(String text) {
      if (text == null || text.isEmpty()) {
         return 0;
      }
      Font font = this.font();
      if (font == null) {
         return 0;
      }
      return Math.round((float)font.width(text) * this.scale);
   }

   /** Height of the requested font in GUI units. */
   public float getFontHeight() {
      return this.size;
   }

   /** Alias kept for the ported components. */
   public float getStringHeight() {
      return this.size;
   }

   public float getSize() {
      return this.size;
   }
}
