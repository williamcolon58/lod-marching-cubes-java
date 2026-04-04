package marching.cubes.world;

import java.nio.FloatBuffer;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;

import marching.cubes.utils.maths.PerlinNoise;

public class FlatDensity {
  private int length;
  private FloatBuffer buffer;

  public FlatDensity(Vector3f origin, int cubeLength, float scale) {
    this.length = cubeLength + 1;
    this.buffer = MemoryUtil.memAllocFloat(length * length * length);
    this.fillVolume(origin, length, scale);

    // try {
    // saveZSlicesTiledPNG("density_z_all.png");
    // saveMiddleSlicePNG("density_z_mid.png", Axis.Z);
    // } catch (IOException e) {
    // System.err.println("Failed to write density preview PNGs: " +
    // e.getMessage());
    // }
  }

  public int length() {
    return length;
  }

  public FloatBuffer buffer() {
    return buffer;
  }

  public void free() {
    MemoryUtil.memFree(buffer);
  }

  private void fillVolume(Vector3f origin, int cubeLength, float scale) {
    final float blockWorld = (float) (cubeLength);
    final float offX = origin.x * blockWorld;
    final float offY = origin.y * blockWorld;
    final float offZ = origin.z * blockWorld;

    final float noiseScale = 1.0f / scale;

    final int L = this.length;

    final float cx = offX + (L - 1) * 0.5f;
    final float cy = offY + (L - 1) * 0.5f;
    final float cz = offZ + (L - 1) * 0.5f;

    // Radius as a fraction of the block size (tweak 0.35f as you like)
    final float radius = (L - 1) * 0.45f;

    for (int z = 0; z < L; z++) {
      for (int y = 0; y < L; y++) {
        for (int x = 0; x < L; x++) {
          final float dx = x + offX;
          final float dy = y + offY;
          final float dz = z + offZ;

          // float d = PerlinNoise.noise3D(dx, dy, dz, noiseScale);
          float d = 1.0f + PerlinNoise.noise2D(dx / 35f, dz / 35f) - dy / 15f
              + PerlinNoise.noise3D(dx, dy, dz, noiseScale) - 0.5f;

          // Signed distance: negative inside, positive outside
          // float sx = dx - cx;
          // float sy = dy - cy;
          // float sz = dz - cz;
          // float d = (float) Math.sqrt(sx * sx + sy * sy + sz * sz) - radius;

          buffer.put(x + y * L + z * L * L, d);
        }
      }
    }
  }

  public enum Axis {
    X, Y, Z
  }

  private float sample(int x, int y, int z) {
    final int L = this.length;
    return buffer.get(x + y * L + z * L * L);
  }

  private float[] globalMinMax() {
    final int L = this.length;
    final int N = L * L * L;
    float min = Float.POSITIVE_INFINITY, max = Float.NEGATIVE_INFINITY;
    for (int i = 0; i < N; i++) {
      float v = buffer.get(i);
      if (v < min)
        min = v;
      if (v > max)
        max = v;
    }
    if (min == max) {
      min = 0f;
      max = 1f;
    }
    return new float[] { min, max };
  }

  private static int toGray(float v, float min, float max) {
    float t = (v - min) / (max - min);
    if (t < 0f)
      t = 0f;
    else if (t > 1f)
      t = 1f;
    return (int) (t * 255f + 0.5f);
  }

  /**
   * Saves all Z slices tiled in a grid (ceil(sqrt(L)) x ceil(sqrt(L))) to a PNG.
   */
  private void saveZSlicesTiledPNG(String outFile) throws IOException {
    final int L = this.length;
    final int tiles = (int) Math.ceil(Math.sqrt(L));
    final int W = tiles * L, H = tiles * L;

    BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_BYTE_GRAY);
    float[] mm = globalMinMax();
    float min = mm[0], max = mm[1];

    for (int z = 0; z < L; z++) {
      int tileX = (z % tiles) * L;
      int tileY = (z / tiles) * L;
      for (int y = 0; y < L; y++) {
        for (int x = 0; x < L; x++) {
          int gray = toGray(sample(x, y, z), min, max);
          int rgb = (gray << 16) | (gray << 8) | gray;
          img.setRGB(tileX + x, tileY + (L - 1 - y), rgb); // flip Y for nicer orientation
        }
      }
    }
    ImageIO.write(img, "png", new File(outFile));
  }

  /** Saves the middle slice along a given axis to a PNG (handy quick look). */
  private void saveMiddleSlicePNG(String outFile, Axis axis) throws IOException {
    final int L = this.length;
    final int idx = L / 2;
    BufferedImage img = new BufferedImage(L, L, BufferedImage.TYPE_BYTE_GRAY);
    float[] mm = globalMinMax();
    float min = mm[0], max = mm[1];

    switch (axis) {
      case Z -> {
        int z = idx;
        for (int y = 0; y < L; y++)
          for (int x = 0; x < L; x++) {
            int gray = toGray(sample(x, y, z), min, max);
            int rgb = (gray << 16) | (gray << 8) | gray;
            img.setRGB(x, (L - 1 - y), rgb);
          }
      }
      case Y -> {
        int y = idx;
        for (int z = 0; z < L; z++)
          for (int x = 0; x < L; x++) {
            int gray = toGray(sample(x, y, z), min, max);
            int rgb = (gray << 16) | (gray << 8) | gray;
            img.setRGB(x, (L - 1 - z), rgb);
          }
      }
      case X -> {
        int x = idx;
        for (int z = 0; z < L; z++)
          for (int y = 0; y < L; y++) {
            int gray = toGray(sample(x, y, z), min, max);
            int rgb = (gray << 16) | (gray << 8) | gray;
            img.setRGB(y, (L - 1 - z), rgb);
          }
      }
    }
    ImageIO.write(img, "png", new File(outFile));
  }

}
