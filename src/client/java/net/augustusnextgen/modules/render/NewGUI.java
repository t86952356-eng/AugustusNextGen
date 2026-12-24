package net.augustusnextgen.modules.render;

import java.awt.Color;
import net.augustusnextgen.clickgui.newgui.NewGuiScreen;
import net.augustusnextgen.modules.Categorys;
import net.augustusnextgen.modules.Module;
import net.augustusnextgen.settings.BooleanValue;
import net.augustusnextgen.settings.DoubleValue;
import net.minecraft.client.Minecraft;

/**
 * NewGUI module: opens the Rise style ClickGUI extracted from the Rise
 * client (see net.augustusnextgen.clickgui.newgui). While the module is
 * enabled the screen stays open; closing the screen (Escape) toggles the
 * module off on the next tick (Module.onTick is dispatched by the Fabric
 * client tick hook).
 *
 * Settings:
 *  - Size:   scales the whole panel (0.70 - 1.40)
 *  - Shadow: soft drop shadow behind the panel (shader free, GL4ES safe)
 *  - Glow:   accent colored glow behind the panel (shader free, GL4ES safe)
 */
public class NewGUI extends Module {

   public final DoubleValue size;
   public final BooleanValue shadow;
   public final BooleanValue glow;
   /** Hidden preset index for the Theme category (-1 = client color, 0-9 = presets). */
   public final DoubleValue themePreset;
   private NewGuiScreen screen;

   public NewGUI() {
      super("NewGUI", "NewGUI", Color.BLACK, Categorys.RENDER);
      this.size = new DoubleValue(this, "Size", 1.0, 0.7, 1.4, 2);
      this.shadow = new BooleanValue(this, "Shadow", true);
      this.glow = new BooleanValue(this, "Glow", false);
      this.themePreset = new DoubleValue(this, "Theme", -1.0, -1.0, 9.0, 0).visibleWhen(() -> false);
      this.setToggleSoundEnabled(false);
   }

   public NewGuiScreen getScreen() {
      if (this.screen == null) {
         this.screen = new NewGuiScreen(this);
      }
      return this.screen;
   }

   public DoubleValue getSize() {
      return this.size;
   }

   public BooleanValue getShadow() {
      return this.shadow;
   }

   public BooleanValue getGlow() {
      return this.glow;
   }

   public DoubleValue getThemePreset() {
      return this.themePreset;
   }

   @Override
   public void onEnable() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.screen instanceof NewGuiScreen) {
         return;
      }
      if (mc.level != null) {
         mc.setScreen(null);
         mc.setScreen(this.getScreen());
      }
   }

   @Override
   public void onDisable() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.screen instanceof NewGuiScreen) {
         ((NewGuiScreen)mc.screen).beginClosing();
      }
   }

   @Override
   public void onTick() {
      Minecraft mc = Minecraft.getInstance();
      if (!(mc.screen instanceof NewGuiScreen) && this.isToggled()) {
         this.toggle();
      }
   }
}
