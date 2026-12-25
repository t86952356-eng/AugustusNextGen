package net.augustusnextgen.clickgui.newgui;

import net.augustusnextgen.font.CustomFontUtil;
import net.augustusnextgen.font.DynamicFontUtil;

/**
 * Font access for the NewGUI using Minecraft's built-in font.
 *
 * Every call returns a NEW wrapper for the requested size. Components often
 * keep two references with different sizes (font20 and font15, font32 and
 * font16, ...); sharing one mutable instance would silently resize both of
 * them, so no instance is cached here.
 */
public final class NewGuiFonts {

   private NewGuiFonts() {
   }

   public static CustomFontUtil font(int size) {
      return new DynamicFontUtil(size);
   }

   public static float width(int size, String text) {
      return font(size).getStringWidth(text);
   }
}
