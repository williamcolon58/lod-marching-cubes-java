package marching.cubes.world;

import static org.lwjgl.opengl.GL11.GL_FLOAT;
import static org.lwjgl.opengl.GL11.GL_TRIANGLES;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_INT;
import static org.lwjgl.opengl.GL11.glDrawElements;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

/**
 * @author Alfredo
 * 
 */
public class ChunkModel {
  private final int vao; // Verted Array Object
  private int vboPositions; // Vertex Buffer Object
  private int vboNormals; // Vertex Buffer Object
  private int ibo; // Index Buffer Object

  private int indexCount;

  public ChunkModel(ChunkMesh mesh) {
    this.vao = glGenVertexArrays();
    glBindVertexArray(vao);

    upload(mesh);

    glBindVertexArray(0);
  }

  public final void upload(ChunkMesh mesh) {
    // Destroy old buffers if re-uploading
    if (vboPositions != 0)
      glDeleteBuffers(vboPositions);
    if (vboNormals != 0)
      glDeleteBuffers(vboNormals);
    if (ibo != 0)
      glDeleteBuffers(ibo);

    // Generate positions buffer on GPU
    vboPositions = glGenBuffers();
    glBindBuffer(GL_ARRAY_BUFFER, vboPositions);
    glBufferData(GL_ARRAY_BUFFER, mesh.getPositions(), GL_STATIC_DRAW);
    glEnableVertexAttribArray(0);
    glVertexAttribPointer(0, 3, GL_FLOAT, false, 3 * Float.BYTES, 0L);

    // Generate normals buffer on GPU
    vboNormals = glGenBuffers();
    glBindBuffer(GL_ARRAY_BUFFER, vboNormals);
    glBufferData(GL_ARRAY_BUFFER, mesh.getNormals(), GL_STATIC_DRAW);
    glEnableVertexAttribArray(1);
    glVertexAttribPointer(1, 3, GL_FLOAT, false, 3 * Float.BYTES, 0L);

    // Generate indices buffer on GPU
    ibo = glGenBuffers();
    glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ibo);
    glBufferData(GL_ELEMENT_ARRAY_BUFFER, mesh.getIndices(), GL_STATIC_DRAW);

    // Set the index count for reference
    this.indexCount = mesh.getIndexCount();

    // Unbind array buffer to avoid accidental state leaks
    glBindBuffer(GL_ARRAY_BUFFER, 0);
  }

  public void draw() {
    if (indexCount <= 0) {
      return; // Skip drawing no content
    }

    glBindVertexArray(vao);
    glDrawElements(GL_TRIANGLES, indexCount, GL_UNSIGNED_INT, 0L);
    glBindVertexArray(0);
  }

  public void free() {
    if (vboPositions != 0)
      glDeleteBuffers(vboPositions);
    if (vboNormals != 0)
      glDeleteBuffers(vboNormals);
    if (ibo != 0)
      glDeleteBuffers(ibo);
    glDeleteVertexArrays(vao);
  }
}
