package marching.cubes.engine;

import org.lwjgl.glfw.*;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;

import java.nio.IntBuffer;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.system.MemoryUtil.NULL;

public class Window {
  private long handle;
  private int width;
  private int height;
  private String title;

  private boolean shouldClose = false;

  public Window(int width, int height, String title) {
    this.width = width;
    this.height = height;
    this.title = title;
  }

  public void create() {
    GLFWErrorCallback.createPrint(System.err).set();
    if (!glfwInit())
      throw new IllegalStateException("Unable to initialize GLFW");

    glfwDefaultWindowHints();
    glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
    glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);
    glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
    glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
    glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
    glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GL_TRUE);

    handle = glfwCreateWindow(width, height, title, NULL, NULL);
    if (handle == NULL)
      throw new RuntimeException("Failed to create GLFW window");

    // Center window
    try (MemoryStack stack = MemoryStack.stackPush()) {
      GLFWVidMode vid = glfwGetVideoMode(glfwGetPrimaryMonitor());
      if (vid != null) {
        glfwSetWindowPos(handle, (vid.width() - width) / 2, (vid.height() - height) / 2);
      }
    }

    glfwMakeContextCurrent(handle);
    glfwSwapInterval(1);
    GL.createCapabilities();

    // Resize callback updates viewport
    glfwSetFramebufferSizeCallback(handle, (win, w, h) -> {
      width = Math.max(1, w);
      height = Math.max(1, h);
      glViewport(0, 0, width, height);
    });

    glfwShowWindow(handle);
  }

  public void pollEvents() {
    glfwPollEvents();
    shouldClose = glfwWindowShouldClose(handle);
  }

  public void swapBuffers() {
    glfwSwapBuffers(handle);
  }

  public void destroy() {
    glfwDestroyWindow(handle);
    glfwTerminate();
    glfwSetErrorCallback(null).free();
  }

  public long handle() {
    return handle;
  }

  public int width() {
    return width;
  }

  public int height() {
    return height;
  }

  public boolean shouldClose() {
    return shouldClose;
  }

  public void requestClose() {
    glfwSetWindowShouldClose(handle, true);
  }
}