package marching.cubes.utils.maths;

public class PerlinNoise {
  public static float noise3D(float xp, float yp, float zp, float scale) {
    float x = xp * scale;
    float y = yp * scale;
    float z = zp * scale;

    float AB = noise2D(x, y);
    float BC = noise2D(y, z);
    float AC = noise2D(x, z);

    float BA = noise2D(y, x);
    float CB = noise2D(z, y);
    float CA = noise2D(z, x);

    float ABC = AB + BC + AC + BA + CB + CA;
    return ABC / 6.0f;
  }

  public static float noise2D(float x, float y) {
    if (x < 0)
      x = -x;
    if (y < 0)
      y = -y;

    int X = fastFloor(x) & 255;
    int Y = fastFloor(y) & 255;

    x -= fastFloor(x);
    y -= fastFloor(y);

    float u = fade(x);
    float v = fade(y);

    int A = (PERM[X] + Y) & 255;
    int B = (PERM[X + 1] + Y) & 255;

    float g00 = grad(PERM[A], x, y);
    float g10 = grad(PERM[B], x - 1, y);
    float g01 = grad(PERM[A + 1], x, y - 1);
    float g11 = grad(PERM[B + 1], x - 1, y - 1);

    float lerpX1 = lerp(u, g00, g10);
    float lerpX2 = lerp(u, g01, g11);
    return lerp(v, lerpX1, lerpX2);
  }

  private static int fastFloor(float t) {
    int i = (int) t;
    return t < i ? i - 1 : i;
  }

  private static float grad(int hash, float x, float y) {
    float gx = ((hash & 1) == 0) ? x : -x;
    float gy = ((hash & 2) == 0) ? y : -y;
    return gx + gy;
  }

  private static float lerp(float t, float a, float b) {
    return a + t * (b - a);
  }

  private static float fade(float t) {
    return t * t * t * (t * (t * 6f - 15f) + 10f);
  }

  private static final int[] PERM = {
      151, 160, 137, 91, 90, 15,
      131, 13, 201, 95, 96, 53, 194, 233, 7, 225, 140, 36, 103, 30, 69, 142, 8, 99, 37, 240, 21, 10, 23,
      190, 6, 148, 247, 120, 234, 75, 0, 26, 197, 62, 94, 252, 219, 203, 117, 35, 11, 32, 57, 177, 33,
      88, 237, 149, 56, 87, 174, 20, 125, 136, 171, 168, 68, 175, 74, 165, 71, 134, 139, 48, 27, 166,
      77, 146, 158, 231, 83, 111, 229, 122, 60, 211, 133, 230, 220, 105, 92, 41, 55, 46, 245, 40, 244,
      102, 143, 54, 65, 25, 63, 161, 1, 216, 80, 73, 209, 76, 132, 187, 208, 89, 18, 169, 200, 196,
      135, 130, 116, 188, 159, 86, 164, 100, 109, 198, 173, 186, 3, 64, 52, 217, 226, 250, 124, 123,
      5, 202, 38, 147, 118, 126, 255, 82, 85, 212, 207, 206, 59, 227, 47, 16, 58, 17, 182, 189, 28, 42,
      223, 183, 170, 213, 119, 248, 152, 2, 44, 154, 163, 70, 221, 153, 101, 155, 167, 43, 172, 9,
      129, 22, 39, 253, 19, 98, 108, 110, 79, 113, 224, 232, 178, 185, 112, 104, 218, 246, 97, 228,
      251, 34, 242, 193, 238, 210, 144, 12, 191, 179, 162, 241, 81, 51, 145, 235, 249, 14, 239, 107,
      49, 192, 214, 31, 181, 199, 106, 157, 184, 84, 204, 176, 115, 121, 50, 45, 127, 4, 150, 254,
      138, 236, 205, 93, 222, 114, 67, 29, 24, 72, 243, 141, 128, 195, 78, 66, 215, 61, 156, 180,
      151
  };
}
