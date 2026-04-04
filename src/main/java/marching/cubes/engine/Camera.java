package marching.cubes.engine;

import org.joml.Matrix4f;
import org.joml.Vector3f;

public class Camera {
  private final Vector3f position = new Vector3f(0f, 0f, 3f);
  private float yaw = -90f; // looking towards -Z
  private float pitch = 0f;

  private float fov = 60f;
  private float near = 0.1f;
  private float far = 100f;

  private float aspectRatio = 1.0f;

  public float getAspectRatio() {
    return aspectRatio;
  }

  public void setAspectRatio(float aspectRatio) {
    this.aspectRatio = aspectRatio;
  }

  public Vector3f position() {
    return position;
  }

  public float yaw() {
    return yaw;
  }

  public float pitch() {
    return pitch;
  }

  public void addYaw(float d) {
    yaw += d;
  }

  public void addPitch(float d) {
    pitch = Math.max(-89f, Math.min(89f, pitch + d));
  }

  public Matrix4f view() {
    Vector3f front = forward();
    Vector3f target = new Vector3f(position).add(front);
    Vector3f up = new Vector3f(0f, 1f, 0f);
    return new Matrix4f().lookAt(position, target, up);
  }

  public Matrix4f projection(float aspect) {
    return new Matrix4f().perspective((float) Math.toRadians(fov), aspect, near, far);
  }

  public Vector3f forward() {
    float cosPitch = (float) Math.cos(Math.toRadians(pitch));
    float sinPitch = (float) Math.sin(Math.toRadians(pitch));
    float cosYaw = (float) Math.cos(Math.toRadians(yaw));
    float sinYaw = (float) Math.sin(Math.toRadians(yaw));
    return new Vector3f(cosYaw * cosPitch, sinPitch, sinYaw * cosPitch).normalize();
  }

  public Vector3f right() {
    Vector3f f = forward();
    return f.cross(new Vector3f(0f, 1f, 0f), new Vector3f()).normalize();
  }

  public Vector3f up() {
    Vector3f r = right();
    Vector3f f = forward();
    return r.cross(f, new Vector3f()).normalize();
  }
}