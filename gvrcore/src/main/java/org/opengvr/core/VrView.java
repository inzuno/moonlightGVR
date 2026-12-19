package org.opengvr.core;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.util.DisplayMetrics;
import android.view.WindowManager;

/** Vue plein écran qui affiche une VrScene en stéréo pour le Gear VR. */
public class VrView extends GLSurfaceView {
    private final HeadTracker tracker;
    private final StereoRenderer renderer;

    public VrView(Context context, VrScene scene, VrSettings settings) {
        super(context);
        tracker = new HeadTracker(context);
        DisplayMetrics dm = new DisplayMetrics();
        WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        wm.getDefaultDisplay().getRealMetrics(dm);
        tracker.setDisplayRotation(wm.getDefaultDisplay().getRotation());

        setEGLContextClientVersion(2);
        setEGLConfigChooser(8, 8, 8, 8, 16, 0);
        setPreserveEGLContextOnPause(true);
        renderer = new StereoRenderer(tracker, scene, settings, dm.xdpi, dm.ydpi);
        setRenderer(renderer);
        setRenderMode(RENDERMODE_CONTINUOUSLY);
        setKeepScreenOn(true);
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

    public HeadTracker getTracker() {
        return tracker;
    }

    public StereoRenderer getRenderer() {
        return renderer;
    }

    /** À appeler quand l'orientation de l'écran a pu changer. */
    public void refreshRotation() {
        WindowManager wm = (WindowManager) getContext().getSystemService(Context.WINDOW_SERVICE);
        tracker.setDisplayRotation(wm.getDefaultDisplay().getRotation());
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshRotation();
        tracker.start();
    }

    @Override
    public void onPause() {
        tracker.stop();
        super.onPause();
    }
}
