package net.augustusnextgen.utils.input;

import org.lwjgl.glfw.GLFW;

/** Modern GLFW equivalent of Augustus' LWJGL2 mouse-button helper. */
public final class MouseInputUtil {
   private MouseInputUtil() {
   }

   public static boolean isButtonDown(int button) {
      long window = GLFW.glfwGetCurrentContext();
      return window != 0L && button >= 0 && button <= GLFW.GLFW_MOUSE_BUTTON_LAST
         && GLFW.glfwGetMouseButton(window, button) == GLFW.GLFW_PRESS;
   }
}
