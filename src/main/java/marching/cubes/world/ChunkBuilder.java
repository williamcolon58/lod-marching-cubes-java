package marching.cubes.world;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3f;

import marching.cubes.utils.lists.BufferInliners;
import marching.cubes.utils.map.StaticMap;
import marching.cubes.world.Octree.OctreeNode;

/**
 * @author Alfredo
 * 
 */
public class ChunkBuilder {

  public List<Integer> indices;
  public List<Vector3f> normals;
  public List<Vector3f> positions;

  private int indexCounter;

  public ChunkBuilder() {
    this.indices = new ArrayList<Integer>();
    this.normals = new ArrayList<Vector3f>();
    this.positions = new ArrayList<Vector3f>();
  }

  public void reset() {
    indices.clear();
    normals.clear();
    positions.clear();

    indexCounter = 0;
  }

  public void build(FlatDensity density, OctreeNode node) {

    final int stride = 1 << node.lod;
    final int voxelsPerAxis = OctreeNode.CHUNK_LENGTH;

    for (int z = 0; z < voxelsPerAxis; z++) {
      for (int y = 0; y < voxelsPerAxis; y++) {
        for (int x = 0; x < voxelsPerAxis; x++) {

          // Position within a node chunk node
          final int sx = (int) node.position.x + x * stride;
          final int sy = (int) node.position.y + y * stride;
          final int sz = (int) node.position.z + z * stride;

          // Get the voxel density points from its world position
          float[] voxel = getVoxel(density, sx, sy, sz, stride);

          // Create and store triangle graph
          createTriangles(voxel, sx, sy, sz, stride);
        }
      }
    }
  }

  public ChunkMesh flush() {

    // Inline the built chunk mesh
    ChunkMesh mesh = new ChunkMesh(
        indices.size(),
        BufferInliners.inlineScalari(indices),
        BufferInliners.inlineVector3fAttrib(indexCounter, positions),
        BufferInliners.inlineVector3fAttrib(indexCounter, normals));

    // Clear the current build state for next chunk build
    this.reset();
    return mesh;
  }

  private float[] getVoxel(FlatDensity density, int x, int y, int z, int stride) {

    final int p = density.length();
    final int p2 = p * p;

    // Corner sample coordinates
    final int x0 = x;
    final int y0 = y;
    final int z0 = z;
    final int x1 = x + stride;
    final int y1 = y + stride;
    final int z1 = z + stride;

    // Bounds safety in case you’re right at the edge.
    // You can clamp or assert; clamping avoids OOB when meshing last ring.
    final int X0 = Math.min(x0, p - 1), X1 = Math.min(x1, p - 1);
    final int Y0 = Math.min(y0, p - 1), Y1 = Math.min(y1, p - 1);
    final int Z0 = Math.min(z0, p - 1), Z1 = Math.min(z1, p - 1);

    int idx000 = X0 + Y0 * p + Z0 * p2; // (x ,y ,z )
    int idx001 = X0 + Y0 * p + Z1 * p2; // (x ,y ,z+stride)
    int idx101 = X1 + Y0 * p + Z1 * p2; // (x+stride,y ,z+stride)
    int idx100 = X1 + Y0 * p + Z0 * p2; // (x+stride,y ,z )

    int idx010 = X0 + Y1 * p + Z0 * p2; // (x ,y+stride,z )
    int idx011 = X0 + Y1 * p + Z1 * p2; // (x ,y+stride,z+stride)
    int idx111 = X1 + Y1 * p + Z1 * p2; // (x+stride,y+stride,z+stride)
    int idx110 = X1 + Y1 * p + Z0 * p2; // (x+stride,y+stride,z )

    float[] v = new float[8];
    v[0] = density.buffer().get(idx000);
    v[1] = density.buffer().get(idx001);
    v[2] = density.buffer().get(idx101);
    v[3] = density.buffer().get(idx100);

    v[4] = density.buffer().get(idx010);
    v[5] = density.buffer().get(idx011);
    v[6] = density.buffer().get(idx111);
    v[7] = density.buffer().get(idx110);
    return v;
  }

  private void createTriangles(float[] voxel, int x, int y, int z, int step) {
    float surface = 0.1f;
    boolean interpolate = true;

    int[] voxelTriangleIndices = getTriangleIndices(surface, voxel);

    for (int i = 0; voxelTriangleIndices[i] != -1; i += 3) {

      int a0 = StaticMap.STATIC_INDEX_A_EDGE[voxelTriangleIndices[i]];
      int b0 = StaticMap.STATIC_INDEX_B_EDGE[voxelTriangleIndices[i]];

      int a1 = StaticMap.STATIC_INDEX_A_EDGE[voxelTriangleIndices[i + 1]];
      int b1 = StaticMap.STATIC_INDEX_B_EDGE[voxelTriangleIndices[i + 1]];

      int a2 = StaticMap.STATIC_INDEX_A_EDGE[voxelTriangleIndices[i + 2]];
      int b2 = StaticMap.STATIC_INDEX_B_EDGE[voxelTriangleIndices[i + 2]];

      float avrg1 = interpolate ? interpolate(surface, voxel[b0], voxel[a0]) : 0.5f;
      float avrg2 = interpolate ? interpolate(surface, voxel[b1], voxel[a1]) : 0.5f;
      float avrg3 = interpolate ? interpolate(surface, voxel[b2], voxel[a2]) : 0.5f;

      Vector3f point1 = positionOf(a0, b0, avrg1, x, y, z, step);
      Vector3f point2 = positionOf(a1, b1, avrg2, x, y, z, step);
      Vector3f point3 = positionOf(a2, b2, avrg3, x, y, z, step);

      Vector3f normal = surfaceNormal(point1, point2, point3);

      addVertex(point1, normal);
      addVertex(point2, normal);
      addVertex(point3, normal);
    }
  }

  private static float interpolate(float factor, float high, float low) {
    return (factor - low) / (high - low);
  }

  private Vector3f surfaceNormal(Vector3f point1, Vector3f point2, Vector3f point3) {
    Vector3f p1 = new Vector3f(point2).sub(point1);
    Vector3f p2 = new Vector3f(point3).sub(point1);
    return p1.cross(p2);
  }

  private void addVertex(Vector3f point, Vector3f normal) {
    if (!positions.contains(point)) {
      // If the point doesn't exist, add it
      positions.add(point);
      normals.add(normal);
      indices.add(indexCounter++);
    } else {
      // If the vertex already exist, add both normals to get a smooth surface
      int i = positions.indexOf(point);
      Vector3f combinedNormal = new Vector3f(normals.get(i)).add(normal);
      normals.set(i, combinedNormal.normalize());
      indices.add(i);
    }
  }

  private Vector3f positionOf(int a, int b, float avrg, int x, int y, int z, float step) {
    float vx = distInterpolation(StaticMap.CORNERS[a][0], StaticMap.CORNERS[b][0], avrg) * step + x;
    float vy = distInterpolation(StaticMap.CORNERS[a][1], StaticMap.CORNERS[b][1], avrg) * step + y;
    float vz = distInterpolation(StaticMap.CORNERS[a][2], StaticMap.CORNERS[b][2], avrg) * step + z;
    return new Vector3f(vx, vy, vz);
  }

  private static float distInterpolation(float point1, float point2, float avrg) {
    return point1 + (point2 - point1) * avrg;
  }

  private int[] getTriangleIndices(float surface, float[] voxelDensityPoints) {
    int cubeIndex = 0;
    for (int i = 0; i < 8; i++)
      if (voxelDensityPoints[i] <= surface)
        cubeIndex |= 1 << i;
    return StaticMap.STATIC_VOXEL_INDEX_MAP[cubeIndex];
  }
}
