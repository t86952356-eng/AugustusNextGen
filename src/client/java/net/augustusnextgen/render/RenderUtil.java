package net.augustusnextgen.render;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Rendering helpers for the ported NewGUI on Minecraft 1.21.11.
 *
 * All drawing goes through public GuiGraphics methods. In particular, this
 * class deliberately does not reflect on GuiGraphics' private render-state or
 * scissor fields: those names are changed by Loom when the mod jar is remapped
 * for Fabric Loader, so string-based reflection is not safe in a shipped mod.
 * Vanilla fill and scissor calls also keep blending, pose transforms and
 * clipping consistent with the rest of the screen.
 */
public final class RenderUtil {

   /** Current frame's GuiGraphics; drawing methods no-op when it is null. */
   private static GuiGraphics context;

   private static boolean clipActive;

   private RenderUtil() {
   }

   public static void beginFrame(GuiGraphics graphics) {
      context = graphics;
      clipActive = false;
   }

   public static void endFrame() {
      if (context != null && clipActive) {
         endScissor();
      }
      context = null;
   }

   public static GuiGraphics getContext() {
      return context;
   }

   // ------------------------------------------------------------------
   // clipping
   // ------------------------------------------------------------------

   /**
    * Replaces the current NewGUI clip. Coordinates are in the same local
    * coordinate space as the other draw calls; GuiGraphics applies the
    * current pose when it transforms the scissor rectangle.
    */
   public static void scissorRect(float x, float y, float x2, float y2) {
      GuiGraphics g = context;
      if (g == null) {
         return;
      }
      if (x > x2) {
         float t = x;
         x = x2;
         x2 = t;
      }
      if (y > y2) {
         float t = y;
         y = y2;
         y2 = t;
      }
      int ix1 = (int)Math.floor((double)x);
      int iy1 = (int)Math.floor((double)y);
      int ix2 = Math.max(ix1, (int)Math.ceil((double)x2));
      int iy2 = Math.max(iy1, (int)Math.ceil((double)y2));
      if (clipActive) {
         g.disableScissor();
      }
      g.enableScissor(ix1, iy1, ix2, iy2);
      clipActive = true;
   }

   /** Ends the clip started by scissorRect. */
   public static void endScissor() {
      GuiGraphics g = context;
      if (g != null && clipActive) {
         g.disableScissor();
      }
      clipActive = false;
   }

   // ------------------------------------------------------------------
   // plain rectangles
   // ------------------------------------------------------------------

   /** RGBA float rect (normalized components), like the old GL drawRect. */
   public static void drawRect(float x, float y, float x2, float y2, float r, float g, float b) {
      drawRect(x, y, x2, y2, r, g, b, 1.0F);
   }

   /** RGBA float rect (normalized components), like the old GL drawRect. */
   public static void drawRect(float x, float y, float x2, float y2, float r, float g, float b, float a) {
      drawRect(x, y, x2, y2, rgba(r, g, b, a));
   }

   /** ARGB int rect. */
   public static void drawRect(float x, float y, float x2, float y2, int color) {
      fill(x, y, x2, y2, color);
   }

   // ------------------------------------------------------------------
   // rounded rectangles
   // ------------------------------------------------------------------

   /** Filled rounded rect, all corners. The smoothness argument is ignored. */
   public static void drawRoundedRect(float x1, float y1, float x2, float y2, float radius, int smoothness, int color) {
      drawRoundedRect(x1, y1, x2, y2, radius, smoothness, true, true, true, true, color);
   }

   /**
    * Filled rounded rect with per-corner enable flags (tl, tr, br, bl).
    * The center and straight edges are filled as rectangles; only the four
    * corner squares need horizontal strips for their arcs. This avoids any
    * private render-state access and keeps the draw count reasonable on GL4ES.
    */
   public static void drawRoundedRect(
      float x1,
      float y1,
      float x2,
      float y2,
      float radius,
      int smoothness,
      boolean tl,
      boolean tr,
      boolean br,
      boolean bl,
      int color
   ) {
      if (x1 > x2) {
         float t = x1;
         x1 = x2;
         x2 = t;
         boolean corner = tl;
         tl = tr;
         tr = corner;
         corner = bl;
         bl = br;
         br = corner;
      }
      if (y1 > y2) {
         float t = y1;
         y1 = y2;
         y2 = t;
         boolean corner = tl;
         tl = bl;
         bl = corner;
         corner = tr;
         tr = br;
         br = corner;
      }
      if (x2 - x1 <= 0.0F || y2 - y1 <= 0.0F || (color >>> 24) == 0) {
         return;
      }

      float r = Math.max(0.0F, Math.min(radius, Math.min(x2 - x1, y2 - y1) / 2.0F));
      if (r <= 0.5F || (!tl && !tr && !br && !bl)) {
         fill(x1, y1, x2, y2, color);
         return;
      }

      float centerX1 = x1 + r;
      float centerX2 = x2 - r;
      float centerY1 = y1 + r;
      float centerY2 = y2 - r;

      // Central vertical strip and the straight left/right edges.
      fill(centerX1, y1, centerX2, y2, color);
      fill(x1, centerY1, centerX1, centerY2, color);
      fill(centerX2, centerY1, x2, centerY2, color);

      // Corner squares. Disabled corners remain sharp, as in the original API.
      drawCorner(x1, y1, centerX1, centerY1, true, true, tl, r, color);
      drawCorner(centerX2, y1, x2, centerY1, false, true, tr, r, color);
      drawCorner(centerX2, centerY2, x2, y2, false, false, br, r, color);
      drawCorner(x1, centerY2, centerX1, y2, true, false, bl, r, color);
   }

   /** Rounded outline with a stroke thickness measured in GUI units. */
   public static void drawRoundedRectOutline(float x1, float y1, float x2, float y2, float radius, int smoothness, int lineWidth, int color) {
      if (x1 > x2) {
         float t = x1;
         x1 = x2;
         x2 = t;
      }
      if (y1 > y2) {
         float t = y1;
         y1 = y2;
         y2 = t;
      }
      if (x2 - x1 <= 0.0F || y2 - y1 <= 0.0F || (color >>> 24) == 0) {
         return;
      }
      float stroke = Math.max(1.0F, (float)lineWidth);
      float innerX1 = x1 + stroke;
      float innerY1 = y1 + stroke;
      float innerX2 = x2 - stroke;
      float innerY2 = y2 - stroke;
      if (innerX2 <= innerX1 || innerY2 <= innerY1) {
         return;
      }

      float r = Math.max(0.0F, Math.min(radius, Math.min(x2 - x1, y2 - y1) / 2.0F));
      float innerR = Math.max(0.0F, r - stroke);
      int firstRow = (int)Math.floor((double)y1);
      int lastRow = (int)Math.ceil((double)y2);
      for (int row = firstRow; row < lastRow; row++) {
         double sampleY = (double)row + 0.5;
         if (sampleY < (double)y1 || sampleY > (double)y2) {
            continue;
         }
         float outerLeft = leftAt(x1, y1, x2, y2, r, sampleY);
         float outerRight = rightAt(x1, y1, x2, y2, r, sampleY);
         boolean insideInner = sampleY >= (double)innerY1 && sampleY <= (double)innerY2;
         if (!insideInner) {
            fill(outerLeft, row, outerRight, row + 1.0F, color);
            continue;
         }
         float innerLeft = innerR <= 0.5F ? innerX1 : leftAt(innerX1, innerY1, innerX2, innerY2, innerR, sampleY);
         float innerRight = innerR <= 0.5F ? innerX2 : rightAt(innerX1, innerY1, innerX2, innerY2, innerR, sampleY);
         if (innerLeft > outerLeft) {
            fill(outerLeft, row, innerLeft, row + 1.0F, color);
         }
         if (innerRight < outerRight) {
            fill(innerRight, row, outerRight, row + 1.0F, color);
         }
      }
   }

   // ------------------------------------------------------------------
   // geometry helpers
   // ------------------------------------------------------------------

   /** Draws one rounded corner square, or a sharp square when disabled. */
   private static void drawCorner(float x1, float y1, float x2, float y2, boolean left, boolean top, boolean enabled, float r, int color) {
      if (!enabled) {
         fill(x1, y1, x2, y2, color);
         return;
      }
      float centerX = left ? x2 : x1;
      float centerY = top ? y2 : y1;
      int firstRow = (int)Math.floor((double)y1);
      int lastRow = (int)Math.ceil((double)y2);
      for (int row = firstRow; row < lastRow; row++) {
         double sampleY = (double)row + 0.5;
         if (sampleY < (double)y1 || sampleY > (double)y2) {
            continue;
         }
         double dy = top ? (double)centerY - sampleY : sampleY - (double)centerY;
         double dx = Math.sqrt(Math.max(0.0, (double)r * (double)r - dy * dy));
         if (left) {
            fill((float)(centerX - dx), row, centerX, row + 1.0F, color);
         } else {
            fill(centerX, row, (float)(centerX + dx), row + 1.0F, color);
         }
      }
   }

   /** Left edge of a rounded rectangle at a horizontal sample position. */
   private static float leftAt(float x1, float y1, float x2, float y2, float r, double y) {
      if (r <= 0.5F) {
         return x1;
      }
      if (y < (double)(y1 + r)) {
         double dy = (double)(y1 + r) - y;
         return (float)((double)(x1 + r) - Math.sqrt(Math.max(0.0, (double)r * (double)r - dy * dy)));
      }
      if (y > (double)(y2 - r)) {
         double dy = y - (double)(y2 - r);
         return (float)((double)(x1 + r) - Math.sqrt(Math.max(0.0, (double)r * (double)r - dy * dy)));
      }
      return x1;
   }

   /** Right edge of a rounded rectangle at a horizontal sample position. */
   private static float rightAt(float x1, float y1, float x2, float y2, float r, double y) {
      if (r <= 0.5F) {
         return x2;
      }
      if (y < (double)(y1 + r)) {
         double dy = (double)(y1 + r) - y;
         return (float)((double)(x2 - r) + Math.sqrt(Math.max(0.0, (double)r * (double)r - dy * dy)));
      }
      if (y > (double)(y2 - r)) {
         double dy = y - (double)(y2 - r);
         return (float)((double)(x2 - r) + Math.sqrt(Math.max(0.0, (double)r * (double)r - dy * dy)));
      }
      return x2;
   }

   /** Submits one rectangle through vanilla, including pose and scissor. */
   private static void fill(float x1, float y1, float x2, float y2, int color) {
      GuiGraphics g = context;
      if (g == null || (color >>> 24) == 0) {
         return;
      }
      if (x1 > x2) {
         float t = x1;
         x1 = x2;
         x2 = t;
      }
      if (y1 > y2) {
         float t = y1;
         y1 = y2;
         y2 = t;
      }
      int ix1 = Math.round(x1);
      int iy1 = Math.round(y1);
      int ix2 = Math.round(x2);
      int iy2 = Math.round(y2);
      if (ix2 > ix1 && iy2 > iy1) {
         g.fill(ix1, iy1, ix2, iy2, color);
      }
   }

   private static int rgba(float r, float g, float b, float a) {
      int ai = (int)Math.max(0.0F, Math.min(255.0F, a * 255.0F));
      int ri = (int)Math.max(0.0F, Math.min(255.0F, r * 255.0F));
      int gi = (int)Math.max(0.0F, Math.min(255.0F, g * 255.0F));
      int bi = (int)Math.max(0.0F, Math.min(255.0F, b * 255.0F));
      return (ai << 24) | (ri << 16) | (gi << 8) | bi;
   }
}
