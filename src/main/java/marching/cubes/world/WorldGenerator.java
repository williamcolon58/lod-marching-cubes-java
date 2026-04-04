package marching.cubes.world;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

import static org.lwjgl.opengl.GL11.GL_CULL_FACE;
import static org.lwjgl.opengl.GL11.GL_DEPTH_TEST;
import static org.lwjgl.opengl.GL11.glDisable;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL20.*;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import marching.cubes.engine.Camera;
import marching.cubes.shaders.Shader;
import marching.cubes.shaders.ShaderProgram;
import marching.cubes.world.Octree.OctreeNode;

/**
 * @author Alfredo
 * 
 */
public class WorldGenerator {
  private final int lods = 2; // chunks
  private final float renderDistance = 1; // chunks

  private Camera camera;
  private ShaderProgram program;

  private ChunkBuilder builder;
  private List<Octree> forest;

  private Thread thread;
  private volatile boolean running = true;

  private static class NodeMeshPair {
    public ChunkMesh mesh;
    public OctreeNode node;

    public NodeMeshPair(ChunkMesh mesh, OctreeNode node) {
      this.mesh = mesh;
      this.node = node;
    }
  }

  private ConcurrentLinkedQueue<NodeMeshPair> pendingMeshes = new ConcurrentLinkedQueue<>();

  public WorldGenerator(Camera camera) {
    this.camera = camera;
    this.builder = new ChunkBuilder();
    this.thread = new Thread(this::update, "WorldGenerator-UpdateThread");
  }

  public void init() {
    String vertSrc = """
          #version 330 core

          layout (location=0) in vec3 aPos;
          layout (location=1) in vec3 aNorm;

          uniform mat4 uModel;
          uniform mat4 uView;
          uniform mat4 uProj;
          out vec3 vPos;
          out vec3 vNorm;

          void main(){
            vPos = aPos;
            vNorm = aNorm;
            gl_Position = uProj * uView * uModel * vec4(aPos,1.0);
          }
        """;

    String fragSrc = """
          #version 330 core

          uniform vec3 lod;

          in vec3 vPos;
          in vec3 vNorm;
          out vec4 FragColor;

          void main() {
            float nDotl = max(dot(vNorm,vec3(0.0, 1.0, 0.0) * 1.0), 0.0);
            vec3 totalDiffuse = nDotl * vec3(1.0);
            totalDiffuse = max(totalDiffuse, 0.2);
            // FragColor = vec4(vPos, 1.0) * vec4(totalDiffuse, 1.0);
            FragColor = vec4(normalize(vNorm) * 0.5 + 0.5, 1.0);
          }
        """;

    program = new ShaderProgram(
        Shader.compile(GL_VERTEX_SHADER, vertSrc),
        Shader.compile(GL_FRAGMENT_SHADER, fragSrc));

    // Setup the forest priority queue
    this.forest = new ArrayList<>();

    // Start asynchrounous update
    this.thread.start();
  }

  private FlatDensity density = new FlatDensity(new Vector3f(0), OctreeNode.CHUNK_LENGTH << lods, 5f);
  private Octree octree = new Octree(new Vector3f(0, 0, 0), lods);

  public void update() {

    while (running) {
      // Create density volume per octree

      // Build octree nodes

      // Update tree
      octree.grow(camera.position(), renderDistance, node -> {

        // Skip if a model already exists or a mesh is already pending
        if (node.model != null || node.pending.get()) {
          return;
        }

        // Build mesh from density block
        builder.build(density, node);

        // Flush into mesh
        ChunkMesh mesh = builder.flush();

        // Add mesh-node to queue
        pendingMeshes.add(new NodeMeshPair(mesh, node));

        // Set node to "pending" to prevent it from recreating while in queue
        node.pending.set(true);
      });
      // octree.printState();

      // Just add one
      if (this.forest.isEmpty()) {
        this.forest.add(octree);
      }
    }
  }

  public void render() {
    glEnable(GL_DEPTH_TEST);
    glDisable(GL_CULL_FACE);
    program.use();

    Matrix4f model = new Matrix4f();
    Matrix4f view = camera.view();
    Matrix4f proj = camera.projection(camera.getAspectRatio());

    program.setMat4("uModel", model);
    program.setMat4("uView", view);
    program.setMat4("uProj", proj);

    int MAX_UPLOADS_PER_FRAME = 3;
    int uploaded = 0;

    NodeMeshPair pair;
    while (uploaded < MAX_UPLOADS_PER_FRAME && ((pair = pendingMeshes.poll()) != null)) {
      OctreeNode node = pair.node;
      ChunkMesh mesh = pair.mesh;

      // This operation *must* happen on the main (OpenGL) thread.
      // Synchronize on the node to ensure exclusive access to node.model during
      // creation/replacement.
      synchronized (node) {
        // Create OpenGL Chunk Model from the mesh
        // The ChunkModel now "owns" the mesh data. The Mesh object itself can be freed.
        // Free the temporary Mesh object's CPU-side buffers
        node.model = new ChunkModel(mesh);
        mesh.free();

        // Set pendin back to false to indicate the node is released from queue
        node.pending.set(false);
      }

      uploaded++;
      System.out.println("Finished polling");
    }

    // Draw all chunk models
    for (Octree octree : forest) {
      octree.traverse(camera.position(), renderDistance, node -> {
        if (node.model == null) {
          return;
        }
        // Render each chunk-node
        node.model.draw();
      });
    }
  }

  public void free() {
    running = false;
    try {
      // Join thread to free all resources
      this.thread.join();
    } catch (InterruptedException e) {
      e.printStackTrace();
    } finally {
      density.free();
    }

    // Ensure we free all meshes that are still in queue
    NodeMeshPair pair;
    while ((pair = pendingMeshes.poll()) != null) {
      pair.mesh.free();
    }

    // Free all nodes from octree
    for (Octree octree : forest)
      octree.free(node -> {
        if (node.model == null)
          return;
        node.model.free();
        node.model = null;
      });

    if (program != null)
      program.free();
  }
}
