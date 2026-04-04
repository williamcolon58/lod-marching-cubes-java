package marching.cubes;

import marching.cubes.engine.Time;
import marching.cubes.engine.Window;
import marching.cubes.engine.Renderer;
import marching.cubes.engine.Input;
import marching.cubes.engine.Camera;
import org.lwjgl.Version;

public class Main {
	public static void main(String[] args) {
		System.out.println("Hello LWJGL " + Version.getVersion() + "!");

		Window window = new Window(1280, 720, "P3");
		window.create();

		Input input = new Input(window);
		Camera camera = new Camera();
		Renderer renderer = new Renderer(window, input, camera);
		renderer.init();

		// Main loop
		while (!window.shouldClose()) {
			Time.update();
			float dt = Time.deltaTime();

			input.update();
			renderer.update(dt);
			renderer.render();

			window.swapBuffers();
			window.pollEvents();
		}

		renderer.destroy();
		window.destroy();
	}
}