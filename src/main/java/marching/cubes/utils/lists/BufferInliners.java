package marching.cubes.utils.lists;

import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.List;

public final class BufferInliners {

  /**
   * Inlines a list of vector3 attribs into a float buffer
   * 
   * @param indexCount
   * @param vector3fs
   * @return FloatBuffer pointer
   */
  public static FloatBuffer inlineVector3fAttrib(int indexCount, List<Vector3f> vector3fs) {
    FloatBuffer buf = MemoryUtil.memAllocFloat(vector3fs.size() * 3);
    for (int i = 0; i < indexCount; i++) {
      Vector3f v = vector3fs.get(i);
      buf.put(v.x).put(v.y).put(v.z);
    }
    return (FloatBuffer) buf.flip();
  }

  /**
   * Inlines a list of vectors into a float buffer
   * 
   * @param vector3fs
   * @return FloatBuffer pointer
   */
  public static FloatBuffer inlineVector3f(List<Vector3f> vector3fs) {
    FloatBuffer buf = MemoryUtil.memAllocFloat(vector3fs.size() * 3);
    for (int i = 0; i < vector3fs.size(); i++) {
      Vector3f v = vector3fs.get(i);
      buf.put(v.x).put(v.y).put(v.z);
    }
    return (FloatBuffer) buf.flip();
  }

  /**
   * Inlines a list of scalar integers into a int buffer
   * 
   * @param integers
   * @return IntBuffer pointer
   */
  public static IntBuffer inlineScalari(List<Integer> integers) {
    IntBuffer buf = MemoryUtil.memAllocInt(integers.size());
    for (int i = 0; i < integers.size(); i++) {
      buf.put(integers.get(i));
    }
    return (IntBuffer) buf.flip();
  }
}
