package marching.cubes.engine;

import static org.lwjgl.glfw.GLFW.glfwGetTime;

public class Time {
  private static double last = glfwGetTime();
  private static float delta = 0f;

  public static void update() {
    double now = glfwGetTime();
    delta = (float) (now - last);
    last = now;
  }

  public static float deltaTime() {
    return delta;
  }
}
