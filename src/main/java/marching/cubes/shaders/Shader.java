package marching.cubes.shaders;

import static org.lwjgl.opengl.GL20.*;

public class Shader {
  private final int id;

  private Shader(int id) {
    this.id = id;
  }

  public static Shader compile(int type, String source) {
    int shader = glCreateShader(type);
    glShaderSource(shader, source);
    glCompileShader(shader);
    int status = glGetShaderi(shader, GL_COMPILE_STATUS);
    if (status == 0) {
      String log = glGetShaderInfoLog(shader);
      throw new RuntimeException("Shader compile error:\n" + log);
    }
    return new Shader(shader);
  }

  public int id() {
    return id;
  }

  public void free() {
    glDeleteShader(id);
  }
}
