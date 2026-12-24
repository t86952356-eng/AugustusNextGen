package net.augustusnextgen.settings;

import java.awt.Color;
import net.augustusnextgen.modules.Module;

/**
 * Lean port of Augustus' ColorSetting for the NewGUI color picker:
 * primary RGBA storage with getRed/Green/Blue/Alpha + setPrimaryColor.
 * Rainbow/fade/client-color machinery (977 lines with sliders and shaders)
 * is deferred until a module actually needs it.
 */
public class ColorSetting extends Setting {

   private Color primaryColor;
   private Color defaultColor;

   public ColorSetting(Module module, String str, int color, SettingGroup group) {
      super(module, group, str);
      this.primaryColor = new Color(color, true);
      this.defaultColor = this.primaryColor;
   }

   public ColorSetting(Module module, String str, int color) {
      this(module, str, color, null);
   }

   public ColorSetting(Module module, String str, Color color, SettingGroup group) {
      super(module, group, str);
      this.primaryColor = color != null ? color : Color.WHITE;
      this.defaultColor = this.primaryColor;
   }

   public ColorSetting(Module module, String str, Color color) {
      this(module, str, color, null);
   }

   public int getRed() {
      return this.primaryColor.getRed();
   }

   public int getGreen() {
      return this.primaryColor.getGreen();
   }

   public int getBlue() {
      return this.primaryColor.getBlue();
   }

   public int getAlpha() {
      return this.primaryColor.getAlpha();
   }

   public Color getPrimaryColor() {
      return this.primaryColor;
   }

   public void setPrimaryColor(Color color) {
      if (color == null) {
         return;
      }
      this.primaryColor = color;
      this.notifyValueChanged();
   }

   public void setPrimaryColor(int argb) {
      this.setPrimaryColor(new Color(argb, true));
   }

   public void setPrimaryAlpha(int alpha) {
      this.primaryColor = new Color(this.primaryColor.getRed(), this.primaryColor.getGreen(), this.primaryColor.getBlue(), alpha);
      this.notifyValueChanged();
   }

   /** ARGB int of the primary color (what the NewGUI swatch draws). */
   public int getColorInt() {
      return this.primaryColor.getRGB();
   }

   public void setColorInt(int argb) {
      this.setPrimaryColor(new Color(argb, true));
   }

   @Override
   public void resetToDefault() {
      this.primaryColor = this.defaultColor;
      this.notifyValueChanged();
   }
}
