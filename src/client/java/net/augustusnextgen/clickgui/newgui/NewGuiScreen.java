package net.augustusnextgen.clickgui.newgui;

import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import net.augustusnextgen.ClientManagers;
import net.augustusnextgen.modules.Categorys;
import net.augustusnextgen.modules.Module;
import net.augustusnextgen.modules.render.NewGUI;
import net.augustusnextgen.render.RenderUtil;
import net.augustusnextgen.settings.Setting;
import net.augustusnextgen.utils.MouseWheelTracker;
import net.augustusnextgen.utils.input.KeyboardInputUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Main screen of the NewGUI. The panel (400x300, radius 12), the open/close
 * animation (scale + opacity, 300ms EASE_OUT_EXPO opening / 100ms linear
 * closing), the drag by the top 15px, the 200ms category crossfade with the
 * 400ms background flash and the sidebar all follow Rise's standard ClickGUI
 * (RiseClickGUI) pixel dimensions and timings.
 *
 * Rendering happens in standard scaled GUI coordinates (like Rise); the size
 * setting scales the whole panel around its center and mouse coordinates are
 * inverse-mapped, so hit testing always matches what is drawn.
 *
 * Extras on top of Rise: a search box at the top of the content column that
 * filters modules across all categories, and a "Theme" entry at the end of the
 * sidebar with ten two-color fade presets for the whole menu.
 */
public class NewGuiScreen extends Screen {

   public static final double PANEL_W = 400.0;
   public static final double PANEL_H = 300.0;
   public static final double ROUND = 12.0;
   public static final double ROW_GAP = 7.0;

   /** y of the search text below the 15px drag strip. */
   public static final double SEARCH_DY = 16.0;
   /** First row top, below search text + underline. */
   public static final double CONTENT_DY = 39.0;
   /** Visible height of the content column (CONTENT_DY .. PANEL_H - 7). */
   public static final double CONTENT_VISIBLE = PANEL_H - CONTENT_DY - 7.0;

   // ---- Theme presets (two-color fades, applied to the whole NewGUI) ----
   public static final int THEME_COUNT = 10;
   private static final String[] THEME_NAMES = {
      "Sunset", "Ocean", "Forest", "Lava", "Candy",
      "Aurora", "Mono", "Gold", "Cyber", "Rose"
   };
   private static final int[] THEME_A = {
      0xFFFF8A5C, 0xFF56C8FF, 0xFF66D98A, 0xFFFF7A45, 0xFFFF8FC3,
      0xFF64FFDA, 0xFFECEFF1, 0xFFFFC94D, 0xFF36E2FF, 0xFFFF7AA2
   };
   private static final int[] THEME_B = {
      0xFFFF4D6D, 0xFF3D5AFE, 0xFF00A884, 0xFFE53935, 0xFFB388FF,
      0xFF7C4DFF, 0xFF90A4AE, 0xFFFF9100, 0xFFB44BFF, 0xFFE91E63
   };

   private final NewGUI newGui;

   private double panelX = -1.0;
   private double panelY = -1.0;
   private boolean dragging;
   private double dragOffsetX;
   private double dragOffsetY;

   private final NewGuiAnim scaleAnim = new NewGuiAnim(NewGuiAnim.Easing.EASE_OUT_EXPO, 300L);
   private final NewGuiAnim opacityAnim = new NewGuiAnim(NewGuiAnim.Easing.EASE_OUT_EXPO, 300L);
   private boolean closing;

   private final NewGuiSidebar sidebar = new NewGuiSidebar();
   private final NewGuiScroll scroll = new NewGuiScroll();
   private final NewGuiTextBox searchBox = new NewGuiTextBox("Search modules...", 275.0F);
   private boolean themeMode;

   // Animated theme fade: the accent/theme colors lerp toward the selected
   // palette instead of snapping (user feedback: switching must be smooth).
   private boolean themeFadeInit;
   private long themeFadeMs;
   private float fadeAR;
   private float fadeAG;
   private float fadeAB;
   private float fadeBR;
   private float fadeBG;
   private float fadeBB;

   private final List allRows = new ArrayList();
   private List currentRows = new ArrayList();
   private List prevRows = new ArrayList();
   private Categorys currentCategory;
   private Categorys prevCategory;
   private long switchTimer;

   private boolean rowsBuilt;

   public NewGuiScreen(NewGUI newGui) {
      super(Component.literal("AugustusNextGen"));
      this.newGui = newGui;
   }

   // ------------------------------------------------------------------
   // lifecycle
   // ------------------------------------------------------------------

   @Override
   protected void init() {
      if (this.panelX < 0.0 || this.panelY < 0.0
         || this.panelX + PANEL_W > (double)this.width
         || this.panelY + PANEL_H > (double)this.height) {
         this.panelX = (double)this.width / 2.0 - PANEL_W / 2.0;
         this.panelY = (double)this.height / 2.0 - PANEL_H / 2.0;
      }

      this.closing = false;
      this.scaleAnim.setEasing(NewGuiAnim.Easing.EASE_OUT_EXPO);
      this.scaleAnim.setDuration(300L);
      this.scaleAnim.setValue(0.0);
      this.scaleAnim.animateTo(1.0);
      this.opacityAnim.setEasing(NewGuiAnim.Easing.EASE_OUT_EXPO);
      this.opacityAnim.setDuration(300L);
      this.opacityAnim.setValue(0.0);
      this.opacityAnim.animateTo(1.0);

      // Rise starts its switch timer 150ms in so the opening shows the flash
      this.switchTimer = System.currentTimeMillis() - 150L;

      this.buildRows();
      if (this.currentCategory == null) {
         for (Categorys category : Categorys.values()) {
            if (!category.hidden) {
               this.switchCategory(category);
               break;
            }
         }
      }

   }

   @Override
   public void removed() {
      this.dragging = false;
      this.releaseRows();
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
      // keep the game world visible behind the panel (matches the original)
   }

   private void buildRows() {
      if (this.rowsBuilt) {
         return;
      }
      this.rowsBuilt = true;
      this.allRows.clear();

      List modules = ClientManagers.moduleManager.getModules();
      List sorted = new ArrayList(modules);
      Collator collator = Collator.getInstance();
      sorted.sort((a, b) -> collator.compare(((Module)a).getModuleName(), ((Module)b).getModuleName()));

      for (Object object : sorted) {
         Module module = (Module)object;
         if (module.getCategorys() == null || module.getCategorys().hidden) {
            continue;
         }
         this.allRows.add(new NewGuiModuleRow(module));
      }
   }

   private void switchCategory(Categorys category) {
      if (category == null || category == this.currentCategory) {
         return;
      }
      this.prevCategory = this.currentCategory;
      this.prevRows = this.currentRows;
      this.currentCategory = category;
      this.currentRows = new ArrayList();
      for (Object object : this.allRows) {
         NewGuiModuleRow row = (NewGuiModuleRow)object;
         if (row.getModule().getCategorys() == category) {
            this.currentRows.add(row);
         }
      }
      this.sidebar.setSelected(category);
      this.switchTimer = System.currentTimeMillis();
      this.scroll.reset();
   }

   public void beginClosing() {
      if (this.closing) {
         return;
      }
      this.closing = true;
      this.dragging = false;
      this.scaleAnim.setEasing(NewGuiAnim.Easing.LINEAR);
      this.scaleAnim.setDuration(100L);
      this.scaleAnim.animateTo(0.0);
      this.opacityAnim.setEasing(NewGuiAnim.Easing.LINEAR);
      this.opacityAnim.setDuration(100L);
      this.opacityAnim.animateTo(0.0);
   }

   @Override
   public void tick() {
      if (this.closing && this.scaleAnim.getValue() <= 0.005) {
         this.minecraft.setScreen(null);
      }
   }

   // ------------------------------------------------------------------
   // transform helpers
   // ------------------------------------------------------------------

   private double totalScale() {
      double size = this.newGui.getSize().getValue();
      return this.scaleAnim.getValue() * size;
   }

   private double translateX() {
      return (this.panelX + PANEL_W / 2.0) * (1.0 - this.totalScale());
   }

   private double translateY() {
      return (this.panelY + PANEL_H / 2.0) * (1.0 - this.totalScale());
   }

   /** Maps a screen (GUI unit) mouse position into base panel coordinates. */
   private double[] toBase(double mouseX, double mouseY) {
      double s = this.totalScale();
      if (s <= 0.0) {
         return new double[]{mouseX, mouseY};
      }
      return new double[]{(mouseX - this.translateX()) / s, (mouseY - this.translateY()) / s};
   }

   private double contentX() {
      return this.panelX + NewGuiSidebar.WIDTH + 8.0;
   }

   private double contentTop() {
      return this.panelY + CONTENT_DY;
   }

   // ------------------------------------------------------------------
   // search / theme helpers
   // ------------------------------------------------------------------

   private String searchQuery() {
      return this.searchBox.getText().trim();
   }

   private boolean isSearching() {
      return !this.searchQuery().isEmpty();
   }

   private List filterRows(String query) {
      String q = query.toLowerCase();
      List result = new ArrayList();
      for (Object object : this.allRows) {
         NewGuiModuleRow row = (NewGuiModuleRow)object;
         if (row.getModule().getModuleName().toLowerCase().contains(q)) {
            result.add(row);
         }
      }
      return result;
   }

   private List visibleRows() {
      if (this.isSearching()) {
         return this.filterRows(this.searchQuery());
      }
      if (this.themeMode) {
         return null;
      }
      long switchElapsed = System.currentTimeMillis() - this.switchTimer;
      return switchElapsed < 200L && this.prevRows != null ? this.prevRows : this.currentRows;
   }

   public int currentThemeIndex() {
      return (int)this.newGui.getThemePreset().getValue();
   }

   // ------------------------------------------------------------------
   // rendering
   // ------------------------------------------------------------------

   @Override
   public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
      RenderUtil.beginFrame(graphics);
      double[] base = this.toBase((double)mouseX, (double)mouseY);
      double bx = base[0];
      double by = base[1];

      if (this.dragging) {
         this.panelX = bx + this.dragOffsetX;
         this.panelY = by + this.dragOffsetY;
      }

      double s = this.totalScale();
      double tx = this.translateX();
      double ty = this.translateY();
      int opacity = (int)(this.opacityAnim.getValue() * 255.0);

      // shared context
      NewGuiContext.mouseX = bx;
      NewGuiContext.mouseY = by;
      NewGuiContext.panelX = this.panelX;
      NewGuiContext.panelY = this.panelY;
      NewGuiContext.panelW = PANEL_W;
      NewGuiContext.panelH = PANEL_H;
      NewGuiContext.contentRight = this.panelX + PANEL_W - 4.0;
      NewGuiContext.inputEnabled = !this.closing;
      NewGuiContext.opacity = Math.max(0, Math.min(255, opacity));

      // accent: selected Theme preset overrides the client color; colors are
      // smoothed per frame so a preset switch fades in instead of snapping
      int themeIdx = this.currentThemeIndex();
      boolean hasTheme = themeIdx >= 0 && themeIdx < THEME_COUNT;
      int targetA = hasTheme ? THEME_A[themeIdx] : net.augustusnextgen.AugustusNextGen.CLIENT_COLOR;
      int targetB = hasTheme ? THEME_B[themeIdx] : targetA;
      long nowMs = System.currentTimeMillis();
      if (!this.themeFadeInit) {
         this.fadeAR = (float)((targetA >> 16) & 0xFF);
         this.fadeAG = (float)((targetA >> 8) & 0xFF);
         this.fadeAB = (float)(targetA & 0xFF);
         this.fadeBR = (float)((targetB >> 16) & 0xFF);
         this.fadeBG = (float)((targetB >> 8) & 0xFF);
         this.fadeBB = (float)(targetB & 0xFF);
         this.themeFadeInit = true;
         this.themeFadeMs = nowMs;
      }
      float dt = (float)Math.min(0.05, Math.max(0.0, (double)(nowMs - this.themeFadeMs) / 1000.0));
      this.themeFadeMs = nowMs;
      float fadeK = (float)(1.0 - Math.exp(-(double)dt * 9.0));
      this.fadeAR = this.fadeAR + ((float)((targetA >> 16) & 0xFF) - this.fadeAR) * fadeK;
      this.fadeAG = this.fadeAG + ((float)((targetA >> 8) & 0xFF) - this.fadeAG) * fadeK;
      this.fadeAB = this.fadeAB + ((float)(targetA & 0xFF) - this.fadeAB) * fadeK;
      this.fadeBR = this.fadeBR + ((float)((targetB >> 16) & 0xFF) - this.fadeBR) * fadeK;
      this.fadeBG = this.fadeBG + ((float)((targetB >> 8) & 0xFF) - this.fadeBG) * fadeK;
      this.fadeBB = this.fadeBB + ((float)(targetB & 0xFF) - this.fadeBB) * fadeK;
      NewGuiContext.accent = 0xFF000000 | ((int)this.fadeAR << 16) | ((int)this.fadeAG << 8) | (int)this.fadeAB;
      NewGuiContext.themeColor = 0xFF000000 | ((int)this.fadeBR << 16) | ((int)this.fadeBG << 8) | (int)this.fadeBB;

      this.scroll.update();

      graphics.pose().pushMatrix();
      graphics.pose().translate((float)tx, (float)ty);
      if (s != 1.0) {
         graphics.pose().scale((float)s, (float)s);
      }

      // ---- shadow / glow (shader free, GL4ES safe) ----
      float px = (float)this.panelX;
      float py = (float)this.panelY;
      if (this.newGui.getShadow().getValue() && opacity > 0) {
         NewGuiRender.dropShadow(px, py, (float)PANEL_W, (float)PANEL_H, (float)ROUND, 10, 6.0F, (int)(26.0 * this.opacityAnim.getValue()));
      }
      if (this.newGui.getGlow().getValue() && opacity > 0) {
         NewGuiRender.glow(px, py, (float)PANEL_W, (float)PANEL_H, (float)ROUND, NewGuiContext.themeColor, 8, 7.0F);
      }

      // ---- panel background ----
      RenderUtil.drawRoundedRect(
         px,
         py,
         (float)(this.panelX + PANEL_W),
         (float)(this.panelY + PANEL_H),
         (float)ROUND,
         1,
         NewGuiColors.BACKGROUND.rgbWithAlpha(Math.max(1, opacity))
      );

      // ---- clip everything to the panel ----
      // GuiGraphics.enableScissor transforms the rectangle by the CURRENT pose
      // (translate + scale applied above), so the clip must be given in the
      // same local panel coordinates as every draw call, NOT pre-transformed
      // screen coordinates (that would apply the pose twice).
      double scX = this.panelX + 1.0;
      double scY = this.panelY + 1.0;
      double scX2 = this.panelX + PANEL_W - 1.0;
      double scY2 = this.panelY + PANEL_H - 1.0;
      RenderUtil.scissorRect((float)scX, (float)scY, (float)scX2, (float)scY2);

      // ---- content (search results > theme picker > category crossfade) ----
      // Clipped below the search bar: rows scroll in a dedicated region and
      // can never render behind or through the search box (user feedback).
      List rowsToDraw = this.visibleRows();
      double clipTop = this.panelY + SEARCH_DY + 21.0 + 1.0;
      RenderUtil.scissorRect((float)scX, (float)clipTop, (float)scX2, (float)scY2);
      this.drawRows(rowsToDraw, bx, by, opacity);
      if (this.themeMode && !this.isSearching()) {
         this.drawThemePicker(this.contentX(), this.contentTop() + this.scroll.getScroll(), opacity);
      }
      // restore the full panel clip, then the search box stays on top
      RenderUtil.scissorRect((float)scX, (float)scY, (float)scX2, (float)scY2);
      this.drawSearchBox(opacity);

      // ---- flash overlay covering the switch ----
      long switchElapsed = System.currentTimeMillis() - this.switchTimer;
      if (switchElapsed <= 400L) {
         double inner;
         if (switchElapsed < 200L) {
            inner = 255.0 - (double)switchElapsed * (255.0 / 200.0);
         } else {
            inner = (double)(switchElapsed - 200L) * (255.0 / 200.0);
         }
         int k = 255 - (int)Math.max(0.0, Math.min(255.0, inner));
         if (k > 0) {
            RenderUtil.drawRoundedRect(
               px,
               py,
               (float)(this.panelX + PANEL_W),
               (float)(this.panelY + PANEL_H),
               (float)ROUND,
               1,
               NewGuiColors.BACKGROUND.rgbWithAlpha(NewGuiColors.scaleAlpha(k, Math.max(1, opacity)))
            );
         }
      }

      // ---- sidebar on top ----
      this.sidebar.render(this.panelX, this.panelY, PANEL_H, bx, by);

      RenderUtil.endScissor();
      graphics.pose().popMatrix();
      RenderUtil.endFrame();
   }

   private void drawSearchBox(int opacity) {
      double x = this.contentX();
      this.searchBox.setPosition(x, this.panelY + SEARCH_DY);
      this.searchBox.draw(Math.max(1, opacity));

      // thin accent underline: brighter while the box is focused
      java.awt.Color accent = new java.awt.Color(NewGuiContext.accent, true);
      float lineAlpha = (this.searchBox.isSelected() ? 0.85F : 0.40F) * ((float)opacity / 255.0F);
      RenderUtil.drawRect(
         (float)x,
         (float)(this.panelY + SEARCH_DY + 18.0),
         (float)(x + 283.0),
         (float)(this.panelY + SEARCH_DY + 19.0),
         (float)accent.getRed() / 255.0F,
         (float)accent.getGreen() / 255.0F,
         (float)accent.getBlue() / 255.0F,
         lineAlpha
      );
   }

   private void drawRows(List rows, double bx, double by, int opacity) {
      if (rows == null || rows.isEmpty()) {
         this.scroll.setContentExtent(0.0);
         return;
      }

      // Refresh conditional visibility first so groups like a mode's value
      // group (visibleWhen -> hasVisibleChildren) appear with the selected mode.
      for (Object object : rows) {
         Module module = ((NewGuiModuleRow)object).getModule();
         List settings = module.getSettings();
         if (settings == null) {
            continue;
         }
         for (Object setting : settings) {
            if (setting instanceof Setting) {
               ((Setting)setting).updateVisibility();
            }
         }
      }

      double rowsX = this.contentX();
      double y = this.contentTop() + this.scroll.getScroll();
      double total = 0.0;
      for (Object object : rows) {
         NewGuiModuleRow row = (NewGuiModuleRow)object;
         row.draw(rowsX, y, bx, by);
         y += row.getHeight() + ROW_GAP;
         total += row.getHeight() + ROW_GAP;
      }

      this.scroll.setContentExtent(-total + CONTENT_VISIBLE);
      this.scroll.drawIndicator(this.panelX + PANEL_W - 4.0, this.contentTop(), CONTENT_VISIBLE);
   }

   private void drawThemePicker(double x, double y, int opacity) {
      double cellW = (NewGuiModuleRow.WIDTH - 8.0) / 2.0;
      double cellH = 34.0;
      double gapX = 8.0;
      double gapY = 8.0;
      int selected = this.currentThemeIndex();

      for (int i = 0; i < THEME_COUNT; i++) {
         int col = i % 2;
         int rowI = i / 2;
         double cx = x + (double)col * (cellW + gapX);
         double cy = y + (double)rowI * (cellH + gapY);

         int ca = NewGuiColors.withAlpha(THEME_A[i], opacity);
         int cb = NewGuiColors.withAlpha(THEME_B[i], opacity);

         // rounded base + inset two-color vertical fade
         RenderUtil.drawRoundedRect((float)cx, (float)cy, (float)(cx + cellW), (float)(cy + cellH), 6.0F, 1, ca);
         NewGuiRender.gradientRect(
            (float)(cx + 2.0),
            (float)(cy + 2.0),
            (float)(cx + cellW - 2.0),
            (float)(cy + cellH - 2.0),
            ca,
            cb,
            true
         );

         // hover feedback
         if (NewGuiRender.hover(cx, cy, cellW, cellH, NewGuiContext.mouseX, NewGuiContext.mouseY)) {
            RenderUtil.drawRoundedRect(
               (float)cx,
               (float)cy,
               (float)(cx + cellW),
               (float)(cy + cellH),
               6.0F,
               1,
               NewGuiColors.withAlpha(java.awt.Color.BLACK.getRGB(), NewGuiColors.scaleAlpha(45, opacity))
            );
         }

         // name label
         this.drawThemeLabel(cx, cy, cellH, opacity, i);

         // selection outline in the active accent
         if (i == selected) {
            RenderUtil.drawRoundedRectOutline(
               (float)cx,
               (float)cy,
               (float)(cx + cellW),
               (float)(cy + cellH),
               6.0F,
               1,
               2,
               NewGuiContext.accent
            );
         }
      }

      this.scroll.setContentExtent(0.0);
   }

   private void drawThemeLabel(double cx, double cy, double cellH, int opacity, int i) {
      net.augustusnextgen.font.CustomFontUtil font = NewGuiFonts.font(16);
      double labelY = cy + cellH - 6.0 - (double)font.getFontHeight();
      font.drawString(
         THEME_NAMES[i],
         cx + 6.0,
         labelY,
         NewGuiColors.withAlpha(java.awt.Color.WHITE.getRGB(), NewGuiColors.scaleAlpha(235, opacity))
      );
   }

   private boolean clickThemePicker(double bx, double by) {
      double x = this.contentX();
      double y = this.contentTop() + this.scroll.getScroll();
      double cellW = (NewGuiModuleRow.WIDTH - 8.0) / 2.0;
      double cellH = 34.0;
      double gapX = 8.0;
      double gapY = 8.0;

      for (int i = 0; i < THEME_COUNT; i++) {
         int col = i % 2;
         int rowI = i / 2;
         double cx = x + (double)col * (cellW + gapX);
         double cy = y + (double)rowI * (cellH + gapY);
         if (NewGuiRender.hover(cx, cy, cellW, cellH, bx, by)) {
            this.newGui.getThemePreset().setValue(i);
            return true;
         }
      }
      return false;
   }

   // ------------------------------------------------------------------
   // input
   // ------------------------------------------------------------------

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (this.closing) {
         return true;
      }
      int mouseX = (int)event.x();
      int mouseY = (int)event.y();
      int mouseButton = event.button();

      double[] base = this.toBase((double)mouseX, (double)mouseY);
      double bx = base[0];
      double by = base[1];
      // Components use the shared context for hover tests. Update it from the
      // actual event instead of relying on the previous rendered frame.
      NewGuiContext.mouseX = bx;
      NewGuiContext.mouseY = by;

      boolean overPanel = NewGuiRender.hover(this.panelX, this.panelY, PANEL_W, PANEL_H, bx, by);

      // the search box wins over the drag strip it sits in; clicking anywhere
      // else (inside or outside the panel) defocuses it
      if (this.searchBox.click(bx, by)) {
         return true;
      }

      if (overPanel && NewGuiRender.hover(this.panelX, this.panelY, PANEL_W, 15.0, bx, by)) {
         this.dragging = true;
         this.dragOffsetX = this.panelX - bx;
         this.dragOffsetY = this.panelY - by;
         return true;
      }

      if (overPanel) {
         // sidebar: category switch or Theme entry
         if (this.sidebar.click(bx, by, mouseButton)) {
            this.searchBox.setText("");
            this.scroll.reset();
            if (this.sidebar.isThemeSelected()) {
               this.themeMode = true;
            } else {
               this.themeMode = false;
               this.switchCategory(this.sidebar.getSelected());
            }
            return true;
         }

         // theme picker (unless the search box is showing results)
         if (this.themeMode && !this.isSearching() && this.clickThemePicker(bx, by)) {
            return true;
         }

         // module rows: current category or search results
         List rows = this.visibleRows();
         if (rows != null) {
            for (Object object : rows) {
               NewGuiModuleRow row = (NewGuiModuleRow)object;
               if (row.click(bx, by, mouseButton)) {
                  return true;
               }
            }
         }
      } else {
         // clicks outside the panel still release any active drags
         this.releaseRows();
      }
      return true;
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent event) {
      this.dragging = false;
      this.releaseRows();
      return super.mouseReleased(event);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      if (this.closing) {
         return true;
      }
      if (scrollY != 0.0) {
         // one notch = 120, the unit the original LWJGL wheel produced
         MouseWheelTracker.getInstance().addDelta((int)Math.round(scrollY * 120.0));
      }
      return true;
   }

   private void releaseRows() {
      for (Object object : this.allRows) {
         ((NewGuiModuleRow)object).release();
      }
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      if (this.closing) {
         return true;
      }

      if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
         // Escape starts the close animation instead of vanishing instantly
         this.beginClosing();
         return true;
      }

      // components speak the legacy LWJGL2 key codes they were written for
      int legacyCode = KeyboardInputUtil.glfwToLegacy(event.key());

      // the search box consumes typing while it is focused
      if (this.searchBox.key('\0', legacyCode)) {
         return true;
      }

      List rows = this.visibleRows();
      if (rows != null) {
         for (Object object : rows) {
            ((NewGuiModuleRow)object).key('\0', legacyCode);
         }
      }
      return super.keyPressed(event);
   }

   @Override
   public boolean charTyped(CharacterEvent event) {
      if (this.closing) {
         return true;
      }
      char typedChar = (char)event.codepoint();
      if (this.searchBox.key(typedChar, 0)) {
         return true;
      }
      List rows = this.visibleRows();
      if (rows != null) {
         for (Object object : rows) {
            ((NewGuiModuleRow)object).key(typedChar, 0);
         }
      }
      return super.charTyped(event);
   }

   public boolean isClosing() {
      return this.closing;
   }

   public NewGUI getNewGuiModule() {
      return this.newGui;
   }
}
