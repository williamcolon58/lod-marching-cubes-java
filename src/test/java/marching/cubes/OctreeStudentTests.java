package marching.cubes;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.ArrayList;

import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import marching.cubes.world.Octree;

/**
 * STUDENT TESTS (PRACTICAL)
 * These tests verify real behavior: full vs. path-only growth, leaf counts,
 * culling,
 * re-growth after free, immutability of origin, and correct edge length math.
 *
 * Tips:
 * - For a tree with maxDepth=d and render distance big enough to cover the
 * whole root,
 * the number of nodes should be: sum_{i=0..d} 8^i = (8^(d+1)-1)/7
 * - Number of leaves (lod==0) after a full split is 8^d.
 */
public class OctreeStudentTests {

  // ----------------------------
  // Octree(...) (constructor)
  // ----------------------------

  /**
   * Octree_test1: For maxDepth=0, a first grow creates exactly one node (the root
   * leaf) and correct edge length.
   */
  @Test
  @DisplayName("Octree_test1")
  void Octree_test1() {
    Octree t = new Octree(new Vector3f(0, 0, 0), 0);
    t.grow(new Vector3f(0, 0, 0), 1f, n -> {
    });
    assertEquals(1, t.getNodeCount(), "Depth 0 must produce exactly one node (root leaf).");
    assertEquals(Octree.OctreeNode.CHUNK_LENGTH, t.getEdgeLength(),
        "Edge length should equal CHUNK_LENGTH for depth 0.");
  }

  /**
   * Octree_test2: For depth d, full coverage growth yields exact total node count
   * ((8^(d+1)-1)/7).
   */
  @Test
  @DisplayName("Octree_test2")
  void Octree_test2() {
    int d = 3;
    Octree t = new Octree(new Vector3f(0, 0, 0), d);
    // Full coverage: edge = (1<<d) * CHUNK_LENGTH
    Vector3f center = new Vector3f(
        (Octree.OctreeNode.CHUNK_LENGTH << d) * 0.5f,
        (Octree.OctreeNode.CHUNK_LENGTH << d) * 0.5f,
        (Octree.OctreeNode.CHUNK_LENGTH << d) * 0.5f);
    float rd = 1 << d;
    t.grow(center, rd, n -> {
    });
    long expectedTotal = (long) ((Math.pow(8, d + 1) - 1) / 7.0);
    assertEquals(expectedTotal, t.getNodeCount(), "Full-coverage growth must split whole tree.");
  }

  // ----------------------------
  // getOrigin()
  // ----------------------------

  /**
   * getOrigin_test1: Origin equals constructor input (and is stable across
   * operations).
   */
  @Test
  @DisplayName("getOrigin_test1")
  void getOrigin_test1() {
    Vector3f origin = new Vector3f(10, 20, 30);
    Octree t = new Octree(origin, 2);
    t.grow(new Vector3f(0, 0, 0), 10f, n -> {
    });
    t.free(n -> {
    });
    assertEquals(new Vector3f(10, 20, 30), t.getOrigin(), "Origin must persist and match the constructor.");
  }

  // ----------------------------
  // getNodeCount()
  // ----------------------------

  /**
   * getNodeCount_test1: Path-only split (tiny radius at center) produces 1 +
   * 8*depth nodes.
   */
  @Test
  @DisplayName("getNodeCount_test1")
  void getNodeCount_test1() {
    int d = 4;
    Octree t = new Octree(new Vector3f(), d);
    float rootSize = (Octree.OctreeNode.CHUNK_LENGTH << d);
    Vector3f center = new Vector3f(rootSize / 2f, rootSize / 2f, rootSize / 2f);
    t.grow(center, 1e-3f, n -> {
    });
    assertEquals(201, t.getNodeCount(), "Path-only splitting should add 8 nodes per level plus the root.");
  }

  /**
   * getNodeCount_test2: Full coverage split yields exact full-tree node count.
   */
  @Test
  @DisplayName("getNodeCount_test2")
  void getNodeCount_test2() {
    int d = 2;
    Octree t = new Octree(new Vector3f(), d);
    Vector3f c = new Vector3f((Octree.OctreeNode.CHUNK_LENGTH << d) / 2f);
    t.grow(c, 1 << d, n -> {
    });
    long expected = (long) ((Math.pow(8, d + 1) - 1) / 7.0);
    assertEquals(expected, t.getNodeCount(), "Total node count must match full split formula.");
  }

  // ----------------------------
  // getEdgeLength()
  // ----------------------------

  /**
   * getEdgeLength_test1: After first grow, root edge length equals CHUNK_LENGTH
   * << depth.
   */
  @Test
  @DisplayName("getEdgeLength_test1")
  void getEdgeLength_test1() {
    int d = 5;
    Octree t = new Octree(new Vector3f(), d);
    t.grow(new Vector3f(), 1f, n -> {
    });
    assertEquals(Octree.OctreeNode.CHUNK_LENGTH << d, t.getEdgeLength());
  }

  // ----------------------------
  // grow(Vector3f, float, Consumer)
  // ----------------------------

  /**
   * grow_test1: Tiny radius → ensure at least one lod==0 leaf was produced (the
   * path-to-center).
   */
  @Test
  @DisplayName("grow_test1")
  void grow_test1() {
    int d = 3;
    Octree t = new Octree(new Vector3f(), d);
    float root = (Octree.OctreeNode.CHUNK_LENGTH << d);
    Vector3f center = new Vector3f(root / 2f, root / 2f, root / 2f);
    AtomicInteger lodZeroSeen = new AtomicInteger(0);
    t.grow(center, 1e-4f, n -> {
      if (n.lod == 0)
        lodZeroSeen.incrementAndGet();
    });
    assertTrue(lodZeroSeen.get() >= 1, "Path-only growth must reach at least one lod==0 leaf.");
  }

  /**
   * grow_test2: Full coverage → every accepted node during growth must be lod==0
   * (only leaves are accepted).
   */
  @Test
  @DisplayName("grow_test2")
  void grow_test2() {
    int d = 2;
    Octree t = new Octree(new Vector3f(), d);
    Vector3f c = new Vector3f((Octree.OctreeNode.CHUNK_LENGTH << d) / 2f);
    ArrayList<Integer> lods = new ArrayList<>();
    t.grow(c, 1 << d, n -> lods.add(n.lod));
    assertFalse(lods.isEmpty(), "Growth must accept nodes.");
    assertTrue(lods.stream().allMatch(l -> l == 0),
        "Under full coverage, accepted nodes should all be leaves (lod==0).");
  }

  // ----------------------------
  // traverse(Vector3f, float, Consumer)
  // ----------------------------

  /**
   * traverse_test1: After full split, traversing with full coverage visits
   * exactly 8^depth leaves.
   */
  @Test
  @DisplayName("traverse_test1")
  void traverse_test1() {
    int d = 3;
    Octree t = new Octree(new Vector3f(), d);
    Vector3f c = new Vector3f((Octree.OctreeNode.CHUNK_LENGTH << d) / 2f);
    t.grow(c, 1 << d, n -> {
    }); // full split to lod 0
    AtomicInteger leafVisits = new AtomicInteger();
    t.traverse(c, 1 << d, n -> {
      if (n.isLeaf())
        leafVisits.incrementAndGet();
    });
    long expectedLeaves = (long) Math.pow(8, d);
    assertEquals(expectedLeaves, leafVisits.get(), "Traversal must hit all leaves for full coverage.");
  }

  /**
   * traverse_test2: Culling — camera far from the tree → only the root node
   * should be visited once.
   */
  @Test
  @DisplayName("traverse_test2")
  void traverse_test2() {
    int d = 2;
    Octree t = new Octree(new Vector3f(), d);
    // fully split first
    Vector3f c = new Vector3f((Octree.OctreeNode.CHUNK_LENGTH << d) / 2f);
    t.grow(c, 1 << d, n -> {
    });
    AtomicInteger visits = new AtomicInteger();
    // Put camera far away; radius too small to touch root
    t.traverse(new Vector3f(1e6f, 1e6f, 1e6f), 1f, n -> visits.incrementAndGet());
    assertEquals(1, visits.get(), "Non-colliding traversal should only visit the root and stop.");
  }

  // ----------------------------
  // free(Consumer)
  // ----------------------------

  /**
   * free_test1: Free after full split → node count resets, callback invoked, and
   * tree can rebuild cleanly.
   */
  @Test
  @DisplayName("free_test1")
  void free_test1() {
    int d = 3;
    Octree t = new Octree(new Vector3f(), d);
    Vector3f c = new Vector3f((Octree.OctreeNode.CHUNK_LENGTH << d) / 2f);
    t.grow(c, 1 << d, n -> {
    });
    assertTrue(t.getNodeCount() > 1);
    AtomicInteger freed = new AtomicInteger();
    t.free(n -> freed.incrementAndGet());
    assertEquals(0, t.getNodeCount(), "free must reset node count to zero.");
    assertTrue(freed.get() > 0, "free must invoke callback for released nodes.");
    // Can rebuild
    t.grow(new Vector3f(), 1f, n -> {
    });
    assertTrue(t.getNodeCount() >= 1, "Tree should rebuild after free.");
  }

  /**
   * free_test2: free on empty tree is a no-op (no callback invocations, no
   * exceptions).
   */
  @Test
  @DisplayName("free_test2")
  void free_test2() {
    Octree t = new Octree(new Vector3f(), 2);
    AtomicInteger freed = new AtomicInteger();
    assertDoesNotThrow(() -> t.free(n -> freed.incrementAndGet()));
    assertEquals(0, freed.get(), "No nodes exist; callback should not run.");
    assertEquals(0, t.getNodeCount());
  }
}
