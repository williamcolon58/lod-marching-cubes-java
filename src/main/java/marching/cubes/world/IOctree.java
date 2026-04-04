package marching.cubes.world;

import java.util.function.Consumer;

import org.joml.Vector3f;

import marching.cubes.world.Octree.OctreeNode;

/**
 * @author Alfredo
 * 
 */
public sealed interface IOctree permits Octree {

  /**
   * 
   * @return
   */
  int getEdgeLength();

  /**
   * 
   * @return
   */
  Vector3f getOrigin();

  /**
   * 
   * @return
   */
  int getNodeCount();

  /**
   * 
   * @param action
   */
  void free(Consumer<OctreeNode> action);

  /**
   * 
   * @param camPos
   * @param renderDistance
   * @param action
   */
  void traverse(Vector3f camPos, float renderDistance, Consumer<OctreeNode> action);

  /**
   * 
   * @param camPos
   * @param renderDistance
   * @param action
   */
  void grow(Vector3f camPos, float renderDistance, Consumer<OctreeNode> action);
}
