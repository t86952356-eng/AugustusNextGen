package net.augustusnextgen.font;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.augustusnextgen.render.RenderUtil;

/**
 * API-compatible replacement for Augustus' awt-based CustomFontUtil.
 *
 * The original rasterized a Java AWT font to a GL texture; here we draw
 * through vanilla's font pipeline (productsans/consolas TTFs shipped as
 * font definition files). Sizes map onto the 16px em base with a pose
 * scale, matching the old per-size font objects (13..32).
 *
 * Text is drawn at the current GuiGraphics pose, so callers get the same
 * double-precision x/y behavior as before (translate then draw at 0,0).
 */
public class CustomFontUtil {

   private static final FontDescription PRODUCT_SANS = new FontDescription.Resource(ClientFonts.PRODUCT_SANS_ID);
   private static final FontDescription CONSOLAS = new FontDescription.Resource(ClientFonts.CONSOLAS_ID);

   protected float size;
   protected float scale;
   protected boolean useConsolas;

   public CustomFontUtil(float size) {
      this(size, false);
   }

   public CustomFontUtil(float size, boolean useConsolas) {
      this.size = size;
      this.useConsolas = useConsolas;
      this.scale = size / ClientFonts.BASE_SIZE;
   }

   protected Font font() {
      return ClientFonts.get();
   }

   protected FontDescription description() {
      return this.useConsolas ? CONSOLAS : PRODUCT_SANS;
   }

   private MutableComponent sequence(String text) {
      Style style = Style.EMPTY.withFont(this.description());
      return Component.literal(text).withStyle(style);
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
      if (text == null || text.isEmpty()) {
         return;
      }
      GuiGraphics g = RenderUtil.getContext();
      if (g == null) {
         return;
      }
      g.pose().pushMatrix();
      g.pose().translate((float)x, (float)y);
      if (this.scale != 1.0F) {
         g.pose().scale(this.scale, this.scale);
      }
      g.drawString(this.font(), this.sequence(text), 0, 0, color, shadow);
      g.pose().popMatrix();
   }

   /** Width of the text in GUI units (scaled to this font's size). */
   public int getStringWidth(String text) {
      if (text == null || text.isEmpty()) {
         return 0;
      }
      return Math.round((float)this.font().width((net.minecraft.network.chat.FormattedText)this.sequence(text)) * this.scale);
   }

   /** Height of the font in GUI units (the requested size). */
   public float getFontHeight() {
      return this.size;
   }

   /** Height of the font in GUI units (alias kept for the ported components). */
   public float getStringHeight() {
      return this.size;
   }

   public float getSize() {
      return this.size;
   }
}
