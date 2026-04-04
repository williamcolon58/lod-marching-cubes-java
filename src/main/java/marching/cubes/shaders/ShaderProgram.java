package marching.cubes.shaders;

import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryStack;

import java.nio.FloatBuffer;

import static org.lwjgl.opengl.GL20.*;

public class ShaderProgram {
  private final int program;

  public ShaderProgram(Shader vert, Shader frag) {
    program = glCreateProgram();
    glAttachShader(program, vert.id());
    glAttachShader(program, frag.id());
    glLinkProgram(program);
    if (glGetProgrami(program, GL_LINK_STATUS) == 0) {
      String log = glGetProgramInfoLog(program);
      throw new RuntimeException("Program link error:\n" + log);
    }
    // shaders can be deleted after linking
    vert.free();
    frag.free();
  }

  public void use() {
    glUseProgram(program);
  }

  public int id() {
    return program;
  }

  public void free() {
    glDeleteProgram(program);
  }

  private int location(String name) {
    return glGetUniformLocation(program, name);
  }

  public void setMat4(String name, Matrix4f mat) {
    try (MemoryStack stack = MemoryStack.stackPush()) {
      FloatBuffer fb = stack.mallocFloat(16);
      mat.get(fb);
      glUniformMatrix4fv(location(name), false, fb);
    }
  }

  public void setVec3(String name, Vector3f vec) {
    glUniform3f(location(name), vec.x, vec.y, vec.z);
  }
}