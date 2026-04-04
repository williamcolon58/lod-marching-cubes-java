package marching.cubes.world;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import org.joml.Vector3f;

/**
 * Esto es la implementación del octree utilizado para gestionar los chunks en el mundo 3D.
 * Esta estructura permite subdividir el espacio en nodos pequeños optimizando la carga y renderizado
 * de los chunks basados en la posición de la cámara.
 * Para cada nodo se pueden tener 8 hijos, representando subdivisiones del espacio.
 * <p> Esta clase tiene toda la logica estructural del octree, incluyendo la creación,
 * subdivisión, contadores, utilidades de recorrido y colisiones con el AABB de la cámara.
 * Su logica de crecimiento, recorrido y liberación está diseñada en los
 * métodos {@code grow}, {@code traverse} y {@code free}.
 * @authors William Colón & Juan Ruiz
 */

public non-sealed class Octree implements IOctree {
  /** Posición del origen Octree en coordenadas del mundo
  */
  private Vector3f elOrigen;

  /** La profundidad máxima de niveles LOD permitida.
  */
  private int prof_maxima;

  /** La longitud total del borde en el nodo de la raíz.
  */
  private int borde_longitud;

  /** Conteo total de nodos en el octree.
  */
  private int conteo_nodos;

  /** Nodo raíz del octree.
  */
  private OctreeNode root;

  /**
   * Nodo del Octree que define un bloque cúbico en el espacio 3D.
   * Cada nodo puede tener hasta 8 hijos, representando subdivisiones del espacio.
   */
  public static class OctreeNode {

    /** Longitud fija de un chunk base de voxels.
    */
    public static final int CHUNK_LENGTH = 16; 

    /** Nivel de detalle (LOD) del nodo.
     */
    public int lod;

    /** Tamaño del borde del borde cúbico del nodo en unidades del mundo.
    */
    public int size;

    /** Posición del nodo en el espacio 3D.
     */
    public Vector3f position;

    /** Hijos del nodo, si existen.
     */
    public volatile OctreeNode[] children;

    /** Modelo de chunk asociado al nodo para renderizado.
     */
    public volatile ChunkModel model;

    /** Es una bandera utillizada para evitar colisiones en generación asíncrona.
    */
    public AtomicBoolean pending = new AtomicBoolean(false);


    /**
     * Determina si el nodo es una hoja (sin hijos).
     * 
     * @return {@code true} si el nodo es una hoja, {@code false} en caso contrario.
     */
    public boolean isLeaf() {
      return children == null;
    }

    /**
     * Verifica si el nodo colisiona con un AABB centrado en una posición dada.
     *
     * @param center centro del AABB.
     * @param edge   longitud del borde del AABB.
     * @return {@code true} si hay alguna colisión, {@code false} en caso contrario.
     */

    public boolean collides(Vector3f center, float edge) {
      float half_Edge = edge / 2f;
      float half_Size = size / 2f;

      float cx = position.x + half_Size;
      float cy = position.y + half_Size;
      float cz = position.z + half_Size;

      return Math.abs(center.x - cx) <= (half_Edge + half_Size)
          && Math.abs(center.y - cy) <= (half_Edge + half_Size)
          && Math.abs(center.z - cz) <= (half_Edge + half_Size);
    }
  }

  /**
   * Constructor del Octree con u norigen y profundidad máxima LOD.
   * @param elOrigen vector de posición del origen del octree en el mundo.
   * @param prof_maxima profundidad máxima de niveles LOD permitida.
   */
  public Octree(Vector3f elOrigen, int prof_maxima) {
    this.elOrigen = new Vector3f(elOrigen);
    this.prof_maxima = prof_maxima;
    this.borde_longitud = OctreeNode.CHUNK_LENGTH << prof_maxima;
    this.conteo_nodos = 0;
    this.root = null;
  }

  @Override
  public int getEdgeLength() {
    return borde_longitud;
  }

  @Override
  public Vector3f getOrigin() {
    return new Vector3f(elOrigen);
  }

  @Override
  public int getNodeCount() {
    return conteo_nodos;
  }

  /**
   * Subdivide un nodo en 8 hijos.
   * Este método no evalúa condiciones de subdivisión, simplemente
   * crea los hijos y construye la estructura interna del árbol.
   * 
   * @param node nodo para subdividir.
   */
  private void subdivide(OctreeNode node) {
    if (node.children != null) {
      return;
    }
    int size_hijo = node.size / 2;
    int lod_hijo = node.lod - 1;
    node.children = new OctreeNode[8];
    for (int i = 0; i < 8; i++) {
      OctreeNode elHijo = new OctreeNode();
      elHijo.lod = lod_hijo;
      elHijo.size = size_hijo;
      float enX = ((i & 1) != 0) ? size_hijo : 0;
      float enY = ((i & 2) != 0) ? size_hijo : 0;
      float enZ = ((i & 4) != 0) ? size_hijo : 0;
      elHijo.position = new Vector3f(
          node.position.x + enX,
          node.position.y + enY,
          node.position.z + enZ);
      elHijo.children = null;
      elHijo.model = null;
      node.children[i] = elHijo;
    }
    conteo_nodos += 8;
  }
  
  /**
   * Cuenta recursivamente el número total de nodos descendientes
   * de un nodo dado.
   * 
   * @param node nodo inicial para contar.
   * @return cantidad total de nodos en el subárbol.
   */
  private int countNodes(OctreeNode node) {
    if (node == null) {
      return 0;
    }
    if (node.children == null) {
      return 1;
    }
    int elTotal = 1;
    for (OctreeNode elHijo : node.children) {
      elTotal += countNodes(elHijo);
    }
    return elTotal;
  }

  /** 
   * Obtiene el conteo total de nodos en el octree.
   * 
   * @return cantidad total de nodos en el octree.
   */
  public int getTotalNodeCount() {
    return countNodes(root);
  }

  /**
   * Obtiene el nodo raíz del octree.
   * 
   * @return nodo raíz del octree.
   */
  protected OctreeNode getRoot() {
    return root;
  }

  /**
   * Crea la raíz del octree si todavía no existe.
   */
  private void ensure_Root() {
    if (root == null) {
      root = new OctreeNode();
      root.lod = prof_maxima;
      root.size = borde_longitud;
      root.position = new Vector3f(elOrigen);
      root.children = null;
      root.model = null;
      conteo_nodos = 1;
    }
  }

  /**
   * Recorre todos los nodos del octree aplicando una acción
   * a cada uno.
   * 
   * @param node nodo inicial para el recorrido.
   * @param accion acción a aplicar a cada nodo.
   */
  protected void forEachNode(OctreeNode node, Consumer<OctreeNode> accion) {
    if (node == null) {
      return;
    }
    accion.accept(node);
    if (node.children != null) {
      for (OctreeNode child : node.children) {
        forEachNode(child, accion);
      }
    }
  }

  /**
   * Imprime el estado actual del octree, mostrando
   * el conteo de nodos por nivel LOD.
   */
  public void printState() {
    int[] niveles = new int[prof_maxima + 1];
    forEachNode(root, node -> {
      niveles[prof_maxima - node.lod]++;
    });
    System.out.println("Octree State:");
    for (int i = 0; i < niveles.length; i++) {
      System.out.println(" LOD " + i + " -> " + niveles[i] + " nodes");
    }
  }

  /**
   * Determina si un nodo colisiona con el AABB centrado en la cámara.
   * El parámetro {@code aabbEdge} se interpreta en unidades de chunks y se
   * convierte a unidades de mundo.
   *
   * @param node     nodo a verificar.
   * @param posCam   posición de la cámara.
   * @param aabbEdge longitud de la arista del AABB en chunks.
   * @return {@code true} si el nodo colisiona con el AABB, {@code false} en caso contrario.
   */
  protected boolean intersectsCamera(OctreeNode node, Vector3f posCam, float aabbEdge) {
    float borde_mundo = aabbEdge * OctreeNode.CHUNK_LENGTH;
    return node.collides(posCam, borde_mundo);
  }

  /**
   * Libera todos los nodos del octree y reinicia la estructura a un estado vacío.
   *
   * @param action función utilizada para liberar los recursos asociados a cada nodo.
   */
  @Override
  public void free(Consumer<OctreeNode> action) {
    if (root == null) {
      return;
    }
    freeNode(root, action);
    root = null;
    conteo_nodos = 0;
  }

  /**
   * Libera los recursos asociados a un nodo y todos sus descendientes.
   *
   * @param node   nodo actual a liberar.
   * @param action función utilizada para procesar cada nodo liberado.
   */
  private void freeNode(OctreeNode node, Consumer<OctreeNode> action) {
    if (node == null) {
      return;
    }
    if (action != null) {
      action.accept(node);
    }
    if (node.children != null) {
      for (OctreeNode hijo : node.children) {
        freeNode(hijo, action);
      }
      node.children = null;
    }
    node.model = null;
  }

  /**
   * Recorre el octree para determinar qué nodos deben procesarse según la región activa.
   *
   * @param posCam   posición de la cámara.
   * @param aabbEdge tamaño del AABB utilizado para determinar colisiones.
   * @param action   función aplicada a los nodos aceptados.
   */
  @Override
  public void traverse(Vector3f posCam, float aabbEdge, Consumer<OctreeNode> action) {
    if (root == null) {
      return;
    }
    traverseNode(root, posCam, aabbEdge, action);
  }

  /**
   * Lógica recursiva del recorrido. Bajo cobertura completa se visitan todas las hojas,
   * y cuando la cámara está lejos solo se visita la raíz una vez.
   *
   * @param node     nodo actual en el recorrido.
   * @param posCam   posición de la cámara.
   * @param aabbEdge tamaño del AABB utilizado para colisión.
   * @param action   función aplicada a los nodos aceptados.
   */
  private void traverseNode(OctreeNode node, Vector3f posCam, float aabbEdge, Consumer<OctreeNode> action) {
    boolean colision = intersectsCamera(node, posCam, aabbEdge);
    if (!colision) {
      if (action != null) {
          action.accept(node);
      }
      return;
  }

  if (node.children != null) {
      for (OctreeNode hijo : node.children) {
          traverseNode(hijo, posCam, aabbEdge, action);
      }
      return;
  }

  if (action != null) {
      action.accept(node);
  }
  }

  /**
   * Expande el octree alrededor de la cámara generando subdivisiones cuando sean necesarias.
   *
   * @param posCam   posición de la cámara.
   * @param aabbEdge tamaño del AABB utilizado para detectar proximidad.
   * @param action   función aplicada a nodos aceptados durante la expansión.
   */
  @Override
  public void grow(Vector3f posCam, float aabbEdge, Consumer<OctreeNode> action) {
    ensure_Root();
    growNode(root, posCam, aabbEdge, action);
  }

  /**
   * Lógica recursiva para subdividir o aceptar nodos según su relación con el AABB.
   * Bajo cobertura completa solo se aceptan nodos hoja.
   *
   * @param node     nodo actual.
   * @param posCam   posición de la cámara.
   * @param aabbEdge tamaño del AABB.
   * @param action   función aplicada a nodos aceptados.
   */
  private void growNode(OctreeNode node, Vector3f posCam, float aabbEdge, Consumer<OctreeNode> action) {
    if (node == null) {
      return;
    }

    boolean colision = intersectsCamera(node, posCam, aabbEdge);

    if (!colision) {
      if (action != null) {
          action.accept(node);
      }
      return;
  }

    if (node.lod == 0 || node.size <= OctreeNode.CHUNK_LENGTH) {
      if (action != null) {
        action.accept(node);
      }
      return;
    }

    if (node.children == null) {
      subdivide(node);
    }

    for (OctreeNode hijo : node.children) {
      growNode(hijo, posCam, aabbEdge, action);
    }
  }
}
