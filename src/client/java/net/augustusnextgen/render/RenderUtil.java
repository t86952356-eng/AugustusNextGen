package net.augustusnextgen.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;

/**
 * Lean render helper for the ported NewGUI on 1.21.11.
 *
 * Everything is submitted through the vanilla GUI render-state pipeline
 * (GuiRenderState.submitGuiElement) exactly like GuiGraphics.fill does, so
 * custom geometry (rounded rects, outlines, gradients) blends and sorts
 * correctly with vanilla draws and works on GL4ES/Android.
 *
 * The GuiGraphics used by the current frame must be published via
 * beginFrame()/endFrame() by the screen before components draw.
 */
public final class RenderUtil {

   /** Current frame's GuiGraphics; components no-op when null. */
   private static GuiGraphics context;

   private static Field guiRenderStateField;
   private static Field scissorStackField;
   private static Method scissorPeekMethod;
   private static boolean reflectionFailed;

   private RenderUtil() {
   }

   public static void beginFrame(GuiGraphics graphics) {
      context = graphics;
   }

   public static void endFrame() {
      context = null;
   }

   public static GuiGraphics getContext() {
      return context;
   }

   // ------------------------------------------------------------------
   // clipping (maps to GuiGraphics scissor stack so submitted elements
   // receive the correct scissorArea automatically)
   // ------------------------------------------------------------------
   private static boolean clipActive;

   public static void scissorRect(float x, float y, float x2, float y2) {
      GuiGraphics g = context;
      if (g == null) {
         return;
      }
      int ix1 = (int)Math.floor((double)x);
      int iy1 = (int)Math.floor((double)y);
      int ix2 = (int)Math.ceil((double)x2);
      int iy2 = (int)Math.ceil((double)y2);
      if (clipActive) {
         // replace the current clip: pop then push keeps stack depth at 1
         g.disableScissor();
      }
      g.enableScissor(ix1, iy1, ix2, iy2);
      clipActive = true;
   }

   /** Ends clipping started by scissorRect (matches old GL_SCISSOR(false)). */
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
      int color = rgba(r, g, b, a);
      quad(x, y, x2, y2, color);
   }

   /** ARGB int rect. */
   public static void drawRect(float x, float y, float x2, float y2, int color) {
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
      quad(x, y, x2, y2, color);
   }

   // ------------------------------------------------------------------
   // rounded rectangles
   // ------------------------------------------------------------------

   /** Filled rounded rect, all corners. The smoothness argument is ignored (kept for API compatibility). */
   public static void drawRoundedRect(float x1, float y1, float x2, float y2, float radius, int smoothness, int color) {
      drawRoundedRect(x1, y1, x2, y2, radius, smoothness, true, true, true, true, color);
   }

   /** Filled rounded rect with per-corner enable flags (tl, tr, br, bl). */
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
      }
      if (y1 > y2) {
         float t = y1;
         y1 = y2;
         y2 = t;
      }
      if (x2 - x1 <= 0.0F || y2 - y1 <= 0.0F) {
         return;
      }
      float r = Math.min(radius, Math.min((x2 - x1) / 2.0F, (y2 - y1) / 2.0F));
      if (r <= 0.5F && tl && tr && br && bl) {
         quad(x1, y1, x2, y2, color);
         return;
      }
      if (!tl && !tr && !br && !bl) {
         quad(x1, y1, x2, y2, color);
         return;
      }

      int seg = segmentsFor(r);
      float cx = (x1 + x2) / 2.0F;
      float cy = (y1 + y2) / 2.0F;
      float[] px = new float[4 * (seg + 1) + 4];
      float[] py = new float[px.length];
      int n = 0;

      // corner arcs + straight edges are implicit between consecutive points
      n = cornerArc(px, py, n, x1 + (tl ? r : 0.0F), y1 + (tl ? r : 0.0F), tl ? r : 0.0F, 180.0F, 270.0F, tl, seg, x1, y1, true, true);
      n = cornerArc(px, py, n, x2 - (tr ? r : 0.0F), y1 + (tr ? r : 0.0F), tr ? r : 0.0F, 270.0F, 360.0F, tr, seg, x2, y1, false, true);
      n = cornerArc(px, py, n, x2 - (br ? r : 0.0F), y2 - (br ? r : 0.0F), br ? r : 0.0F, 0.0F, 90.0F, br, seg, x2, y2, false, false);
      n = cornerArc(px, py, n, x1 + (bl ? r : 0.0F), y2 - (bl ? r : 0.0F), bl ? r : 0.0F, 90.0F, 180.0F, bl, seg, x1, y2, true, false);

      // fan from center: (center, p_i, p_i+1) as degenerate quads
      float[] xs = new float[(n) * 4];
      float[] ys = new float[(n) * 4];
      int[] cols = new int[(n) * 4];
      int k = 0;
      for (int i = 0; i < n; i++) {
         int j = (i + 1) % n;
         xs[k] = cx;
         ys[k] = cy;
         cols[k] = color;
         k++;
         xs[k] = px[i];
         ys[k] = py[i];
         cols[k] = color;
         k++;
         xs[k] = px[j];
         ys[k] = py[j];
         cols[k] = color;
         k++;
         xs[k] = px[j];
         ys[k] = py[j];
         cols[k] = color;
         k++;
      }
      submit(xs, ys, cols);
   }

   /**
    * Rounded outline. lineWidth is the stroke thickness in GUI units.
    * The smoothness argument is ignored (kept for API compatibility).
    */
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
      float w = (float)Math.max(1, lineWidth);
      if (x2 - x1 <= w || y2 - y1 <= w) {
         return;
      }
      float r = Math.min(radius, Math.min((x2 - x1) / 2.0F, (y2 - y1) / 2.0F));
      float rIn = Math.max(0.0F, r - w);

      int seg = segmentsFor(r);
      float[] ox = new float[4 * (seg + 1) + 8];
      float[] oy = new float[ox.length];
      float[] ix = new float[ox.length];
      float[] iy = new float[ox.length];

      int no = 0;
      no = outlineRing(ox, oy, no, x1, y1, x2, y2, r, seg, true);
      int ni = 0;
      ni = outlineRing(ix, iy, ni, x1 + w, y1 + w, x2 - w, y2 - w, rIn, seg, false);
      int n = Math.min(no, ni);

      float[] xs = new float[n * 4];
      float[] ys = new float[n * 4];
      int[] cols = new int[n * 4];
      int k = 0;
      for (int i = 0; i < n; i++) {
         int j = (i + 1) % n;
         xs[k] = ox[i];
         ys[k] = oy[i];
         cols[k] = color;
         k++;
         xs[k] = ox[j];
         ys[k] = oy[j];
         cols[k] = color;
         k++;
         xs[k] = ix[j];
         ys[k] = iy[j];
         cols[k] = color;
         k++;
         xs[k] = ix[i];
         ys[k] = iy[i];
         cols[k] = color;
         k++;
      }
      submit(xs, ys, cols);
   }

   // ------------------------------------------------------------------
   // geometry helpers
   // ------------------------------------------------------------------

   private static int segmentsFor(float radius) {
      if (radius <= 1.0F) {
         return 4;
      }
      return Math.max(6, Math.min(18, (int)(radius * 1.5F)));
   }

   /** Appends one corner to a polygon; adds the sharp corner point when the corner is disabled. */
   private static int cornerArc(
      float[] px,
      float[] py,
      int n,
      float ccx,
      float ccy,
      float r,
      float a0,
      float a1,
      boolean enabled,
      int seg,
      float cornerX,
      float cornerY,
      boolean left,
      boolean top
   ) {
      if (!enabled || r <= 0.0F) {
         px[n] = cornerX;
         py[n] = cornerY;
         return n + 1;
      }
      for (int i = 0; i <= seg; i++) {
         double a = Math.toRadians(a0 + (a1 - a0) * ((double)i / (double)seg));
         px[n] = (float)(ccx + Math.cos(a) * (double)r);
         py[n] = (float)(ccy + Math.sin(a) * (double)r);
         n++;
      }
      return n;
   }

   /** Polygon (outer rect with rounded corners, clockwise) for the outline ring. */
   private static int outlineRing(float[] px, float[] py, int n, float x1, float y1, float x2, float y2, float r, int seg, boolean sharpFallback) {
      if (r <= 0.5F) {
         px[n] = x1;
         py[n] = y1;
         n++;
         px[n] = x2;
         py[n] = y1;
         n++;
         px[n] = x2;
         py[n] = y2;
         n++;
         px[n] = x1;
         py[n] = y2;
         return n + 1;
      }
      int s = Math.max(3, seg);
      // top-left -> top-right -> bottom-right -> bottom-left
      for (int i = 0; i <= s; i++) {
         double a = Math.toRadians(180.0 + -90.0 * ((double)i / (double)s));
         px[n] = (float)((x1 + r) + Math.cos(a) * (double)r);
         py[n] = (float)((y1 + r) + Math.sin(a) * (double)r);
         n++;
      }
      for (int i = 0; i <= s; i++) {
         double a = Math.toRadians(270.0 + -90.0 * ((double)i / (double)s));
         px[n] = (float)((x2 - r) + Math.cos(a) * (double)r);
         py[n] = (float)((y1 + r) + Math.sin(a) * (double)r);
         n++;
      }
      for (int i = 0; i <= s; i++) {
         double a = Math.toRadians(0.0 + -90.0 * ((double)i / (double)s));
         px[n] = (float)((x2 - r) + Math.cos(a) * (double)r);
         py[n] = (float)((y2 - r) + Math.sin(a) * (double)r);
         n++;
      }
      for (int i = 0; i <= s; i++) {
         double a = Math.toRadians(90.0 + -90.0 * ((double)i / (double)s));
         px[n] = (float)((x1 + r) + Math.cos(a) * (double)r);
         py[n] = (float)((y2 - r) + Math.sin(a) * (double)r);
         n++;
      }
      return n;
   }

   private static void quad(float x1, float y1, float x2, float y2, int color) {
      float[] xs = {x1, x1, x2, x2};
      float[] ys = {y1, y2, y2, y1};
      int[] cols = {color, color, color, color};
      submit(xs, ys, cols);
   }

   private static int rgba(float r, float g, float b, float a) {
      int ai = (int)Math.max(0.0F, Math.min(255.0F, a * 255.0F));
      int ri = (int)Math.max(0.0F, Math.min(255.0F, r * 255.0F));
      int gi = (int)Math.max(0.0F, Math.min(255.0F, g * 255.0F));
      int bi = (int)Math.max(0.0F, Math.min(255.0F, b * 255.0F));
      return (ai << 24) | (ri << 16) | (gi << 8) | bi;
   }

   // ------------------------------------------------------------------
   // submission into the vanilla GUI pipeline
   // ------------------------------------------------------------------

   private static void submit(float[] xs, float[] ys, int[] cols) {
      GuiGraphics g = context;
      if (g == null || xs.length < 4) {
         return;
      }
      try {
         GuiRenderState state = renderStateOf(g);
         if (state == null) {
            return;
         }
         state.submitGuiElement(new MeshElement(g, xs, ys, cols, currentScissor(g)));
      } catch (Throwable t) {
         if (!reflectionFailed) {
            reflectionFailed = true;
            t.printStackTrace();
         }
      }
   }

   private static GuiRenderState renderStateOf(GuiGraphics g) throws Exception {
      if (guiRenderStateField == null) {
         guiRenderStateField = GuiGraphics.class.getDeclaredField("guiRenderState");
         guiRenderStateField.setAccessible(true);
      }
      return (GuiRenderState)guiRenderStateField.get(g);
   }

   private static ScreenRectangle currentScissor(GuiGraphics g) {
      try {
         if (scissorStackField == null) {
            scissorStackField = GuiGraphics.class.getDeclaredField("scissorStack");
            scissorStackField.setAccessible(true);
         }
         Object stack = scissorStackField.get(g);
         if (scissorPeekMethod == null) {
            scissorPeekMethod = stack.getClass().getMethod("peek");
            scissorPeekMethod.setAccessible(true);
         }
         return (ScreenRectangle)scissorPeekMethod.invoke(stack);
      } catch (Throwable t) {
         return new ScreenRectangle(0, 0, Integer.MAX_VALUE / 2, Integer.MAX_VALUE / 2);
      }
   }

   /**
    * One submitted chunk of quad geometry: a snapshot of the current pose
    * plus per-vertex positions/colors, exactly mirroring how
    * ColoredRectangleRenderState feeds GuiGraphics.fill.
    */
   private static final class MeshElement implements GuiElementRenderState {

      private final RenderPipeline pipeline = RenderPipelines.GUI;
      private final TextureSetup textureSetup = TextureSetup.noTexture();
      private final Matrix3x2f pose;
      private final float[] xs;
      private final float[] ys;
      private final int[] cols;
      private final ScreenRectangle scissor;
      private final ScreenRectangle bounds;

      private MeshElement(GuiGraphics g, float[] xs, float[] ys, int[] cols, ScreenRectangle scissor) {
         Matrix3x2fStack stack = g.pose();
         this.pose = new Matrix3x2f(stack);
         this.xs = xs;
         this.ys = ys;
         this.cols = cols;
         this.scissor = scissor;
         float minX = Float.MAX_VALUE;
         float minY = Float.MAX_VALUE;
         float maxX = -Float.MAX_VALUE;
         float maxY = -Float.MAX_VALUE;
         org.joml.Vector2f tmp = new org.joml.Vector2f();
         for (int i = 0; i < xs.length; i++) {
            tmp.set(xs[i], ys[i]);
            this.pose.transformPosition(tmp);
            minX = Math.min(minX, tmp.x);
            minY = Math.min(minY, tmp.y);
            maxX = Math.max(maxX, tmp.x);
            maxY = Math.max(maxY, tmp.y);
         }
         int bx = (int)Math.floor((double)minX);
         int by = (int)Math.floor((double)minY);
         int bw = Math.max(1, (int)Math.ceil((double)maxX) - bx);
         int bh = Math.max(1, (int)Math.ceil((double)maxY) - by);
         this.bounds = new ScreenRectangle(bx, by, bw, bh);
      }

      @Override
      public void buildVertices(VertexConsumer consumer) {
         for (int i = 0; i < this.xs.length; i++) {
            consumer.addVertexWith2DPose(this.pose, this.xs[i], this.ys[i]).setColor(this.cols[i]);
         }
      }

      @Override
      public RenderPipeline pipeline() {
         return this.pipeline;
      }

      @Override
      public TextureSetup textureSetup() {
         return this.textureSetup;
      }

      @Override
      public ScreenRectangle scissorArea() {
         return this.scissor;
      }

      @Override
      public ScreenRectangle bounds() {
         return this.bounds;
      }
   }
}
