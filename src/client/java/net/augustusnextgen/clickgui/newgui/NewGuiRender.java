package net.augustusnextgen.clickgui.newgui;

import java.awt.Color;
import net.augustusnextgen.render.RenderUtil;

/**
 * Small rendering helpers used by the NewGUI (ported to 1.21.11):
 * hover test, two-color gradients (row fills through the GUI pipeline),
 * shader-free drop shadow / glow layering and the rainbow hue strip.
 * Everything goes through RenderUtil, so it is GL4ES/Android safe.
 */
public final class NewGuiRender {

   private NewGuiRender() {
   }

   public static boolean hover(double x, double y, double w, double h, double mouseX, double mouseY) {
      return mouseX > x && mouseX < x + w && mouseY > y && mouseY < y + h;
   }

   /** Two color linear gradient rectangle (used by the color picker / theme cells). */
   public static void gradientRect(float x1, float y1, float x2, float y2, int color1, int color2, boolean vertical) {
      int r1 = color1 >> 16 & 255;
      int g1 = color1 >> 8 & 255;
      int b1 = color1 & 255;
      int a1 = color1 >>> 24;
      int r2 = color2 >> 16 & 255;
      int g2 = color2 >> 8 & 255;
      int b2 = color2 & 255;
      int a2 = color2 >>> 24;

      if (vertical) {
         int rows = Math.max(1, Math.round(y2 - y1));
         for (int i = 0; i < rows; i++) {
            float t = rows == 1 ? 0.0F : (float)i / (float)(rows - 1);
            float y = y1 + (y2 - y1) * ((float)i / (float)rows);
            float yNext = y1 + (y2 - y1) * ((float)(i + 1) / (float)rows);
            RenderUtil.drawRect(
               x1,
               y,
               x2,
               yNext,
               (r1 + (r2 - r1) * t) / 255.0F,
               (g1 + (g2 - g1) * t) / 255.0F,
               (b1 + (b2 - b1) * t) / 255.0F,
               (a1 + (a2 - a1) * t) / 255.0F
            );
         }
      } else {
         int cols = Math.max(1, Math.round(x2 - x1));
         for (int i = 0; i < cols; i++) {
            float t = cols == 1 ? 0.0F : (float)i / (float)(cols - 1);
            float x = x1 + (x2 - x1) * ((float)i / (float)cols);
            float xNext = x1 + (x2 - x1) * ((float)(i + 1) / (float)cols);
            RenderUtil.drawRect(
               x,
               y1,
               xNext,
               y2,
               (r1 + (r2 - r1) * t) / 255.0F,
               (g1 + (g2 - g1) * t) / 255.0F,
               (b1 + (b2 - b1) * t) / 255.0F,
               (a1 + (a2 - a1) * t) / 255.0F
            );
         }
      }
   }

   /**
    * Soft fake drop shadow behind a rounded panel: layered rounded rectangles
    * with growing spread and decreasing alpha (shader free, GL4ES safe).
    */
   public static void dropShadow(float x, float y, float w, float h, float radius, int layers, float spread, int maxAlpha) {
      for (int i = layers; i >= 1; i--) {
         float expand = spread * ((float)i / (float)layers);
         int alpha = (int)((float)maxAlpha * (1.0F - (float)i / ((float)layers + 1.0F)));
         if (alpha <= 0) {
            continue;
         }
         RenderUtil.drawRoundedRect(
            x - expand,
            y - expand,
            x + w + expand,
            y + h + expand,
            radius + expand,
            1,
            NewGuiColors.withAlpha(Color.BLACK.getRGB(), alpha)
         );
      }
   }

   /** Accent colored soft glow behind a rounded panel (shader free "bloom"). */
   public static void glow(float x, float y, float w, float h, float radius, int accent, int layers, float spread) {
      for (int i = layers; i >= 1; i--) {
         float expand = spread * ((float)i / (float)layers);
         int alpha = (int)(26.0F * (1.0F - (float)i / ((float)layers + 1.0F)));
         if (alpha <= 0) {
            continue;
         }
         RenderUtil.drawRoundedRect(
            x - expand,
            y - expand,
            x + w + expand,
            y + h + expand,
            radius + expand,
            1,
            NewGuiColors.withAlpha(accent, alpha)
         );
      }
   }

   /** Rainbow strip used by the color picker hue slider. */
   public static void rainbowRect(float x, float y, float w, float h, float radius) {
      int slices = 24;
      float sliceW = w / (float)slices;
      for (int i = 0; i < slices; i++) {
         Color c = Color.getHSBColor((float)i / (float)slices, 1.0F, 1.0F);
         RenderUtil.drawRect(
            x + sliceW * (float)i,
            y,
            x + sliceW * (float)(i + 1),
            y + h,
            (float)c.getRed() / 255.0F,
            (float)c.getGreen() / 255.0F,
            (float)c.getBlue() / 255.0F
         );
      }
   }
}
