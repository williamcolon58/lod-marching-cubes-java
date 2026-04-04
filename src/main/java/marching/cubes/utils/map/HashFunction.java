package marching.cubes.utils.map;

@FunctionalInterface
public interface HashFunction<K> {
  int hashCode(K key);
}
