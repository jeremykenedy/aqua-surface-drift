package com.jeremykenedy.aquasurfacedrift;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.FrameLayout;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Random;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

final class AquaSurfaceSceneView extends FrameLayout {
  private final GLSurfaceView surface;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private final SharedPreferences prefs;
  private final AquaSurfaceOptions options;
  private final View clockView;
  private final ClockOverlay clock;
  private final float depth, height, reflection, caustics;
  private final int frameDelay;
  private volatile long startedAt;
  private boolean running;
  private final Runnable frame =
      new Runnable() {
        @Override
        public void run() {
          if (!running) return;
          surface.requestRender();
          if (clockView != null) clockView.invalidate();
          handler.postDelayed(this, frameDelay);
        }
      };

  AquaSurfaceSceneView(Context context) {
    super(context);
    prefs = PreferenceManager.getDefaultSharedPreferences(context);
    options =
        AquaSurfaceOptions.resolve(
            prefs.getString("water", "ocean"),
            prefs.getString("time", "day"),
            prefs.getString("ripples", "natural"),
            prefs.getString("speed", "natural"),
            prefs.getString("shimmer", "soft"),
            prefs.getString("view", "wide"),
            prefs.getBoolean("randomize_all", false),
            new Random());
    depth =
        choice(
            "depth",
            "medium",
            new String[] {"shallow", "medium", "deep"},
            new float[] {0, .42f, 1});
    height =
        choice(
            "wave_height",
            "natural",
            new String[] {"low", "natural", "high"},
            new float[] {.48f, 1, 1.75f});
    reflection =
        choice(
            "reflection",
            "natural",
            new String[] {"soft", "natural", "mirror"},
            new float[] {.45f, 1, 1.6f});
    caustics =
        choice(
            "caustics",
            "natural",
            new String[] {"off", "natural", "bright"},
            new float[] {0, 1, 1.75f});
    String quality = prefs.getString("quality", "balanced");
    frameDelay = "smooth".equals(quality) ? 16 : 33;
    surface = new GLSurfaceView(context);
    surface.setEGLContextClientVersion(2);
    surface.setEGLConfigChooser(8, 8, 8, 0, 0, 0);
    surface.setPreserveEGLContextOnPause(true);
    surface.setRenderer(new WaterRenderer());
    surface.setRenderMode(GLSurfaceView.RENDERMODE_WHEN_DIRTY);
    addView(surface, new LayoutParams(-1, -1));
    clock = new ClockOverlay(context);
    if (prefs.getBoolean("show_clock", false)) {
      clockView =
          new View(context) {
            @Override
            protected void onDraw(Canvas canvas) {
              clock.draw(canvas, getWidth(), getHeight(), elapsed());
            }
          };
      addView(clockView, new LayoutParams(-1, -1));
    } else clockView = null;
  }

  private float choice(String key, String fallback, String[] values, float[] numbers) {
    String value = prefs.getString(key, fallback);
    if (prefs.getBoolean("randomize_all", false))
      return numbers[new Random().nextInt(numbers.length)];
    for (int i = 0; i < values.length; i++) if (values[i].equals(value)) return numbers[i];
    for (int i = 0; i < values.length; i++) if (values[i].equals(fallback)) return numbers[i];
    return numbers[0];
  }

  @Override
  protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
    super.onSizeChanged(width, height, oldWidth, oldHeight);
    if (width <= 0 || height <= 0) return;
    int target = "detail".equals(prefs.getString("quality", "balanced")) ? 1080 : 720;
    int renderHeight = Math.min(height, target);
    surface
        .getHolder()
        .setFixedSize(Math.round(width * (renderHeight / (float) height)), renderHeight);
  }

  void start() {
    if (running) return;
    startedAt = SystemClock.uptimeMillis();
    running = true;
    surface.onResume();
    handler.post(frame);
  }

  void stop() {
    if (!running) return;
    running = false;
    handler.removeCallbacks(frame);
    surface.onPause();
  }

  private float elapsed() {
    return (SystemClock.uptimeMillis() - startedAt) / 1000f;
  }

  private final class WaterRenderer implements GLSurfaceView.Renderer {
    private final FloatBuffer vertices =
        ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer();
    private int program, position;
    private float aspect;

    WaterRenderer() {
      vertices.put(new float[] {-1, -1, 1, -1, -1, 1, 1, 1}).position(0);
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
      String fragment;
      try (InputStream in = getResources().openRawResource(R.raw.water)) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] block = new byte[4096];
        int count;
        while ((count = in.read(block)) != -1) bytes.write(block, 0, count);
        fragment = bytes.toString("UTF-8");
      } catch (java.io.IOException error) {
        throw new IllegalStateException("Cannot load water shader", error);
      }
      program = GLES20.glCreateProgram();
      int vertex =
          compile(
              GLES20.GL_VERTEX_SHADER,
              "attribute vec2 aPosition;varying vec2 vUv;void main(){vUv=aPosition*.5+.5;gl_Position=vec4(aPosition,0.,1.);}");
      int pixel = compile(GLES20.GL_FRAGMENT_SHADER, fragment);
      GLES20.glAttachShader(program, vertex);
      GLES20.glAttachShader(program, pixel);
      GLES20.glLinkProgram(program);
      int[] status = new int[1];
      GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0);
      if (status[0] == 0) throw new IllegalStateException(GLES20.glGetProgramInfoLog(program));
      GLES20.glDeleteShader(vertex);
      GLES20.glDeleteShader(pixel);
      position = GLES20.glGetAttribLocation(program, "aPosition");
      GLES20.glDisable(GLES20.GL_DEPTH_TEST);
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
      GLES20.glViewport(0, 0, width, height);
      aspect = width / (float) Math.max(1, height);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
      GLES20.glUseProgram(program);
      vertices.position(0);
      GLES20.glEnableVertexAttribArray(position);
      GLES20.glVertexAttribPointer(position, 2, GLES20.GL_FLOAT, false, 0, vertices);
      uniform("uTime", elapsed() * (options.speed == 0 ? .48f : options.speed == 2 ? 1.72f : 1));
      uniform("uAspect", aspect);
      uniform("uWater", options.water);
      uniform("uLight", options.time);
      uniform("uRipples", options.ripples);
      uniform("uShimmer", options.shimmer == 0 ? 0 : options.shimmer == 2 ? 1.3f : .65f);
      uniform("uClose", options.view == 0 ? 1 : 0);
      uniform("uDepth", depth);
      uniform("uHeight", height);
      uniform("uReflection", reflection);
      uniform("uCaustics", caustics);
      GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
      GLES20.glDisableVertexAttribArray(position);
    }

    private void uniform(String key, float value) {
      GLES20.glUniform1f(GLES20.glGetUniformLocation(program, key), value);
    }
  }

  private static int compile(int type, String text) {
    int shader = GLES20.glCreateShader(type);
    GLES20.glShaderSource(shader, text);
    GLES20.glCompileShader(shader);
    int[] result = new int[1];
    GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, result, 0);
    if (result[0] == 0) throw new IllegalStateException(GLES20.glGetShaderInfoLog(shader));
    return shader;
  }
}
