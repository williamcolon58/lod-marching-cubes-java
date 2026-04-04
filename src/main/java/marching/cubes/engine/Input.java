package marching.cubes.engine;

import marching.cubes.engine.Window;
import org.lwjgl.glfw.GLFWCursorPosCallbackI;
import org.lwjgl.glfw.GLFWKeyCallbackI;
import org.lwjgl.glfw.GLFWMouseButtonCallbackI;

import static org.lwjgl.glfw.GLFW.*;

import org.joml.Vector2f;

public class Input {
  private final Window window;

  private final boolean[] keys = new boolean[512];
  private final boolean[] buttons = new boolean[16];

  private Vector2f pos = new Vector2f(0.f);
  private Vector2f last = new Vector2f(0.f);
  private Vector2f diff = new Vector2f(0.f);

  private boolean firstCapture = true;
  private boolean captured = false; // fly-cam mode

  public Input(Window window) {
    this.window = window;
    long h = window.handle();

    glfwSetKeyCallback(h, keyCallback);
    glfwSetMouseButtonCallback(h, mouseCallback);
    glfwSetCursorPosCallback(h, cursorCallback);
  }

  private final GLFWKeyCallbackI keyCallback = (win, key, sc, action, mods) -> {
    if (key >= 0 && key < keys.length) {
      if (action == GLFW_PRESS)
        keys[key] = true;
      else if (action == GLFW_RELEASE)
        keys[key] = false;
    }
    // Toggle capture
    if (key == GLFW_KEY_ESCAPE && action == GLFW_PRESS)
      releaseMouse();
  };

  private final GLFWMouseButtonCallbackI mouseCallback = (win, button, action, mods) -> {
    if (button >= 0 && button < buttons.length) {
      if (action == GLFW_PRESS)
        buttons[button] = true;
      else if (action == GLFW_RELEASE)
        buttons[button] = false;
    }
    if (button == GLFW_MOUSE_BUTTON_LEFT && action == GLFW_PRESS && !captured)
      captureMouse();
  };

  private final GLFWCursorPosCallbackI cursorCallback = (win, xpos, ypos) -> {
    pos.set(xpos, ypos);
  };

  public void update() {
    // Reset deltas if not captured
    if (!captured) {
      diff.set(0.0f);
      firstCapture = true;
    }
  }

  public boolean key(int key) {
    return keys[key];
  }

  public boolean mouse(int button) {
    return buttons[button];
  }

  public Vector2f mouseDiff() {
    if (!captured) {
      return diff.set(0.0f);
    }

    if (firstCapture) {
      last.set(pos);
      firstCapture = false;
    }

    float dx = pos.x - last.x;
    float dy = pos.y - last.y;
    last.x = pos.x;
    last.y = pos.y;
    return diff.set(dx, dy);
  }

  public boolean isCaptured() {
    return captured;
  }

  public void captureMouse() {
    captured = true;
    long h = window.handle();
    glfwSetInputMode(h, GLFW_CURSOR, GLFW_CURSOR_DISABLED);
  }

  public void releaseMouse() {
    captured = false;
    long h = window.handle();
    glfwSetInputMode(h, GLFW_CURSOR, GLFW_CURSOR_NORMAL);
  }
}
