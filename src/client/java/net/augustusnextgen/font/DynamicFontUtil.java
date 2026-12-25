package net.augustusnextgen.font;

/**
 * Size-switchable vanilla-font wrapper used by the NewGUI component cache.
 */
public class DynamicFontUtil extends CustomFontUtil {

   public DynamicFontUtil(float size) {
      super(size);
   }

   public DynamicFontUtil(float size, boolean useConsolas) {
      super(size, useConsolas);
   }

   /** Sets a new requested size; no-op when unchanged or invalid. */
   public void setFontSize(float newSize) {
      if (newSize <= 0.0F || newSize == this.size) {
         return;
      }
      this.size = newSize;
      this.scale = newSize / VANILLA_FONT_HEIGHT;
   }
}
