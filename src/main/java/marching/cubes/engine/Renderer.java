package marching.cubes.engine;

import marching.cubes.world.WorldGenerator;
import org.joml.Vector2f;
import org.joml.Vector3f;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;

public class Renderer {
  private final Window window;
  private final Input input;
  private final Camera camera;

  private long time;
  private int frames;

  // Controls
  private float moveSpeed = 4.0f; // units/sec
  private float mouseSensitivity = 0.12f; // deg/pixel

  private WorldGenerator generator;

  public Renderer(Window window, Input input, Camera camera) {
    this.window = window;
    this.input = input;
    this.camera = camera;
    this.generator = new WorldGenerator(camera);
  }

  public void init() {
    glEnable(GL_DEPTH_TEST);
    glClearColor(0.15f, 0.18f, 0.2f, 1.0f);

    generator.init();
  }

  public void update(float dt) {
    camera.setAspectRatio((float) window.width() / (float) window.height());

    // Camera controls only when mouse is captured
    if (input.isCaptured()) {
      Vector2f diff = input.mouseDiff();
      camera.addYaw(diff.x * mouseSensitivity);
      camera.addPitch(-diff.y * mouseSensitivity);
    }

    // Movement
    float speed = moveSpeed * dt;

    var forward = camera.forward();
    var right = camera.right();
    var up = new Vector3f(0, 1, 0);

    if (input.key(GLFW_KEY_W))
      camera.position().fma(speed, forward);
    if (input.key(GLFW_KEY_S))
      camera.position().fma(-speed, forward);
    if (input.key(GLFW_KEY_A))
      camera.position().fma(-speed, right);
    if (input.key(GLFW_KEY_D))
      camera.position().fma(speed, right);
    if (input.key(GLFW_KEY_SPACE))
      camera.position().fma(speed, up); // up with Space
    if (input.key(GLFW_KEY_LEFT_SHIFT))
      camera.position().fma(-speed, up); // down with Shift
  }

  public void render() {
    // Clear screen before rendering on top
    glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

    frames++;
    if (System.currentTimeMillis() > time + 1000) {
      System.out.println("FPS: " + frames);
      frames = 0;
      time = System.currentTimeMillis();
    }

    // Render world
    generator.render();
  }

  public void destroy() {
    generator.free();
  }
}