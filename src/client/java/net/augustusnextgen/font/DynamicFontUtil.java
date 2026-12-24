package net.augustusnextgen.font;

/**
 * Size-switchable font like Augustus' DynamicFontUtil: components may call
 * setFontSize to swap the effective size (the NewGuiFonts cache uses this).
 */
public class DynamicFontUtil extends CustomFontUtil {

   public DynamicFontUtil(float size) {
      super(size);
   }

   public DynamicFontUtil(float size, boolean useConsolas) {
      super(size, useConsolas);
   }

   /** Sets a new pixel size; no-op when unchanged (mirrors the original). */
   public void setFontSize(float newSize) {
      if (newSize <= 0.0F || newSize == this.size) {
         return;
      }
      this.size = newSize;
      this.scale = newSize / ClientFonts.BASE_SIZE;
   }
}
