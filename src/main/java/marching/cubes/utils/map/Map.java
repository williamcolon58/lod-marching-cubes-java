package marching.cubes.utils.map;

import java.io.PrintStream;

import marching.cubes.utils.lists.List;

public interface Map<K, V> {
  public V get(K key);

  public void put(K key, V value);

  public V remove(K key);

  public boolean containsKey(K key);

  public List<K> getKeys();

  public List<V> getValues();

  public int size();

  public boolean isEmpty();

  public void clear();

  public void print(PrintStream out); /* For debugging purposes */
}