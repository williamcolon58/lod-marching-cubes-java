package marching.cubes.world;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import org.lwjgl.system.MemoryUtil;

/**
 * @author Alfredo
 * 
 */
public class ChunkMesh {
  private FloatBuffer positions;
  private FloatBuffer normals;
  private IntBuffer indices;

  private int indexCount;

  public ChunkMesh(int indexCount, IntBuffer indices, FloatBuffer positions, FloatBuffer normals) {
    this.positions = positions;
    this.normals = normals;
    this.indices = indices;
    this.indexCount = indexCount;
  }

  public FloatBuffer getPositions() {
    return positions;
  }

  public FloatBuffer getNormals() {
    return normals;
  }

  public IntBuffer getIndices() {
    return indices;
  }

  public int getIndexCount() {
    return indexCount;
  }

  public void free() {
    MemoryUtil.memFree(positions);
    MemoryUtil.memFree(normals);
    MemoryUtil.memFree(indices);
    indexCount = 0;
  }
}
