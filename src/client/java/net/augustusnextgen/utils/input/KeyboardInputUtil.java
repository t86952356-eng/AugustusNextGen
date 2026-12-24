package net.augustusnextgen.utils.input;

import org.lwjgl.glfw.GLFW;

/**
 * Lean port of Augustus' KeyboardInputUtil.
 *
 * The ported NewGUI components were written against LWJGL2 key codes
 * (ESC=1, BACKSPACE=14, ENTER=28, LEFT=203, ...). NewGuiScreen translates
 * GLFW codes to that legacy space before dispatching to components, and
 * this utility converts legacy codes back to display names / live key
 * state through GLFW.
 */
public final class KeyboardInputUtil {

   private KeyboardInputUtil() {
   }

   /** Display name for a legacy LWJGL2 style key code (>=10000 = mouse). */
   public static String getKeyDisplayName(int legacyCode) {
      if (legacyCode >= 10000) {
         return "Mouse" + (legacyCode - 10000);
      }
      int glfw = legacyToGlfw(legacyCode);
      if (glfw == GLFW.GLFW_KEY_UNKNOWN) {
         return "KEY" + legacyCode;
      }
      String name = GLFW.glfwGetKeyName(glfw, 0);
      if (name != null && !name.isEmpty()) {
         return name.length() == 1 ? name.toUpperCase() : name;
      }
      switch (glfw) {
         case GLFW.GLFW_KEY_ESCAPE: return "ESC";
         case GLFW.GLFW_KEY_ENTER: return "ENTER";
         case GLFW.GLFW_KEY_TAB: return "TAB";
         case GLFW.GLFW_KEY_BACKSPACE: return "BKSP";
         case GLFW.GLFW_KEY_DELETE: return "DEL";
         case GLFW.GLFW_KEY_INSERT: return "INS";
         case GLFW.GLFW_KEY_HOME: return "HOME";
         case GLFW.GLFW_KEY_END: return "END";
         case GLFW.GLFW_KEY_PAGE_UP: return "PGUP";
         case GLFW.GLFW_KEY_PAGE_DOWN: return "PGDN";
         case GLFW.GLFW_KEY_LEFT: return "LEFT";
         case GLFW.GLFW_KEY_RIGHT: return "RIGHT";
         case GLFW.GLFW_KEY_UP: return "UP";
         case GLFW.GLFW_KEY_DOWN: return "DOWN";
         case GLFW.GLFW_KEY_LEFT_SHIFT: return "LSHIFT";
         case GLFW.GLFW_KEY_RIGHT_SHIFT: return "RSHIFT";
         case GLFW.GLFW_KEY_LEFT_CONTROL: return "LCTRL";
         case GLFW.GLFW_KEY_RIGHT_CONTROL: return "RCTRL";
         case GLFW.GLFW_KEY_LEFT_ALT: return "LALT";
         case GLFW.GLFW_KEY_RIGHT_ALT: return "RALT";
         case GLFW.GLFW_KEY_CAPS_LOCK: return "CAPS";
         case GLFW.GLFW_KEY_SPACE: return "SPACE";
         case GLFW.GLFW_KEY_F1: return "F1";
         case GLFW.GLFW_KEY_F2: return "F2";
         case GLFW.GLFW_KEY_F3: return "F3";
         case GLFW.GLFW_KEY_F4: return "F4";
         case GLFW.GLFW_KEY_F5: return "F5";
         case GLFW.GLFW_KEY_F6: return "F6";
         case GLFW.GLFW_KEY_F7: return "F7";
         case GLFW.GLFW_KEY_F8: return "F8";
         case GLFW.GLFW_KEY_F9: return "F9";
         case GLFW.GLFW_KEY_F10: return "F10";
         case GLFW.GLFW_KEY_F11: return "F11";
         case GLFW.GLFW_KEY_F12: return "F12";
         default: return "KEY" + legacyCode;
      }
   }

   public static boolean isValidKeyCode(int code) {
      return code > 0 && code < 10000;
   }

   /** Is the legacy key currently held? */
   public static boolean isKeyDown(int legacyCode) {
      if (!isValidKeyCode(legacyCode)) {
         return false;
      }
      long window = GLFW.glfwGetCurrentContext();
      if (window == 0L) {
         return false;
      }
      int glfw = legacyToGlfw(legacyCode);
      return glfw != GLFW.GLFW_KEY_UNKNOWN && GLFW.glfwGetKey(window, glfw) == GLFW.GLFW_PRESS;
   }

   public static boolean isCtrlDown() {
      return isKeyDown(29) || isKeyDown(157) || isKeyDown(341) || isKeyDown(345);
   }

   // ------------------------------------------------------------------
   // legacy LWJGL2 code <-> GLFW translation
   // ------------------------------------------------------------------

   /** Translates a GLFW key code into the legacy LWJGL2 space used by the components. */
   public static int glfwToLegacy(int glfw) {
      switch (glfw) {
         case GLFW.GLFW_KEY_ESCAPE: return 1;
         case GLFW.GLFW_KEY_BACKSPACE: return 14;
         case GLFW.GLFW_KEY_TAB: return 15;
         case GLFW.GLFW_KEY_ENTER: return 28;
         case GLFW.GLFW_KEY_SPACE: return 57;
         case GLFW.GLFW_KEY_DELETE: return 211;
         case GLFW.GLFW_KEY_HOME: return 199;
         case GLFW.GLFW_KEY_UP: return 200;
         case GLFW.GLFW_KEY_LEFT: return 203;
         case GLFW.GLFW_KEY_END: return 207;
         case GLFW.GLFW_KEY_DOWN: return 208;
         case GLFW.GLFW_KEY_RIGHT: return 205;
         case GLFW.GLFW_KEY_PAGE_UP: return 201;
         case GLFW.GLFW_KEY_PAGE_DOWN: return 209;
         case GLFW.GLFW_KEY_INSERT: return 210;
         case GLFW.GLFW_KEY_CAPS_LOCK: return 58;
         case GLFW.GLFW_KEY_LEFT_SHIFT: return 42;
         case GLFW.GLFW_KEY_RIGHT_SHIFT: return 54;
         case GLFW.GLFW_KEY_LEFT_CONTROL: return 29;
         case GLFW.GLFW_KEY_RIGHT_CONTROL: return 157;
         case GLFW.GLFW_KEY_LEFT_ALT: return 56;
         case GLFW.GLFW_KEY_RIGHT_ALT: return 184;
         case GLFW.GLFW_KEY_F1: return 59;
         case GLFW.GLFW_KEY_F2: return 60;
         case GLFW.GLFW_KEY_F3: return 61;
         case GLFW.GLFW_KEY_F4: return 62;
         case GLFW.GLFW_KEY_F5: return 63;
         case GLFW.GLFW_KEY_F6: return 64;
         case GLFW.GLFW_KEY_F7: return 65;
         case GLFW.GLFW_KEY_F8: return 66;
         case GLFW.GLFW_KEY_F9: return 67;
         case GLFW.GLFW_KEY_F10: return 68;
         case GLFW.GLFW_KEY_F11: return 87;
         case GLFW.GLFW_KEY_F12: return 88;
         default: break;
      }
      // printable keys: legacy codes were PC scancodes; find the GLFW key
      // whose scancode matches (letters/digits/punctuation).
      if (glfw >= GLFW.GLFW_KEY_SPACE && glfw <= GLFW.GLFW_KEY_LAST) {
         int scancode = GLFW.glfwGetKeyScancode(glfw);
         if (scancode > 0) {
            return scancode;
         }
         // fall back: letters are contiguous in both spaces (A=30..)
         if (glfw >= GLFW.GLFW_KEY_A && glfw <= GLFW.GLFW_KEY_Z) {
            return 30 + (glfw - GLFW.GLFW_KEY_A) - (glfw >= GLFW.GLFW_KEY_A && glfw <= GLFW.GLFW_KEY_D ? 0 : 0);
         }
      }
      return glfw;
   }

   /** Translates a legacy LWJGL2 code back to GLFW (inverse of glfwToLegacy). */
   public static int legacyToGlfw(int legacy) {
      switch (legacy) {
         case 1: return GLFW.GLFW_KEY_ESCAPE;
         case 14: return GLFW.GLFW_KEY_BACKSPACE;
         case 15: return GLFW.GLFW_KEY_TAB;
         case 28: return GLFW.GLFW_KEY_ENTER;
         case 57: return GLFW.GLFW_KEY_SPACE;
         case 211: return GLFW.GLFW_KEY_DELETE;
         case 199: return GLFW.GLFW_KEY_HOME;
         case 200: return GLFW.GLFW_KEY_UP;
         case 203: return GLFW.GLFW_KEY_LEFT;
         case 207: return GLFW.GLFW_KEY_END;
         case 208: return GLFW.GLFW_KEY_DOWN;
         case 205: return GLFW.GLFW_KEY_RIGHT;
         case 201: return GLFW.GLFW_KEY_PAGE_UP;
         case 209: return GLFW.GLFW_KEY_PAGE_DOWN;
         case 210: return GLFW.GLFW_KEY_INSERT;
         case 58: return GLFW.GLFW_KEY_CAPS_LOCK;
         case 42: return GLFW.GLFW_KEY_LEFT_SHIFT;
         case 54: return GLFW.GLFW_KEY_RIGHT_SHIFT;
         case 29: return GLFW.GLFW_KEY_LEFT_CONTROL;
         case 157: return GLFW.GLFW_KEY_RIGHT_CONTROL;
         case 56: return GLFW.GLFW_KEY_LEFT_ALT;
         case 184: return GLFW.GLFW_KEY_RIGHT_ALT;
         case 59: return GLFW.GLFW_KEY_F1;
         case 60: return GLFW.GLFW_KEY_F2;
         case 61: return GLFW.GLFW_KEY_F3;
         case 62: return GLFW.GLFW_KEY_F4;
         case 63: return GLFW.GLFW_KEY_F5;
         case 64: return GLFW.GLFW_KEY_F6;
         case 65: return GLFW.GLFW_KEY_F7;
         case 66: return GLFW.GLFW_KEY_F8;
         case 67: return GLFW.GLFW_KEY_F9;
         case 68: return GLFW.GLFW_KEY_F10;
         case 87: return GLFW.GLFW_KEY_F11;
         case 88: return GLFW.GLFW_KEY_F12;
         default: break;
      }
      if (legacy > 0 && legacy < 256) {
         // scancode -> GLFW key (cached scan)
         for (int key = GLFW.GLFW_KEY_SPACE; key <= GLFW.GLFW_KEY_LAST; key++) {
            if (GLFW.glfwGetKeyScancode(key) == legacy) {
               return key;
            }
         }
      }
      return GLFW.GLFW_KEY_UNKNOWN;
   }
}
