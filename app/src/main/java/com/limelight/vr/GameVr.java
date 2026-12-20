package com.limelight.vr;

import android.app.Activity;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.SurfaceTexture;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.limelight.LimeLog;
import com.limelight.nvstream.NvConnection;
import com.limelight.nvstream.input.KeyboardPacket;
import com.limelight.nvstream.input.MouseButtonPacket;

import org.opengvr.core.CinemaScene;
import org.opengvr.core.ControllerEvents;
import org.opengvr.core.ControllerState;
import org.opengvr.core.GearVrController;
import org.opengvr.core.VrSettings;
import org.opengvr.core.VrView;

/**
 * Mode Gear VR de Moonlight : le flux vidéo est affiché sur un écran de cinéma virtuel
 * en stéréo, et la manette Gear VR sert de souris (pointeur laser ou pavé tactile).
 *
 * Commandes de la manette :
 *  - viser l'écran : déplace la souris (mode pointeur) ;
 *  - glisser sur le pavé : molette (mode pointeur) ou déplacement de la souris (mode pavé) ;
 *  - gâchette : clic gauche ; clic du pavé : clic droit ;
 *  - Retour : Échap ; Retour long : quitter le stream ;
 *  - Home : recentrer ; volume : volume du téléphone.
 */
public class GameVr implements CinemaScene.Callbacks, GearVrController.Listener, ControllerEvents.Handler,
        org.opengvr.core.ui.VrKeyboard.Listener, org.opengvr.core.ui.SettingsPanel.Listener {
    public interface Host {
        /** La surface vidéo VR est prête : à transmettre au décodeur et démarrer la connexion. */
        void onVrSurfaceReady(SurfaceHolder holder, int width, int height);

        /** Quitter le stream. */
        void onVrExitRequested();
    }

    private final Activity activity;
    private final Host host;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final VrSettings settings;
    private final CinemaScene scene;
    private final VrView vrView;
    private final GearVrController controller;
    private final ControllerEvents events = new ControllerEvents(this);
    private final org.opengvr.core.HeadsetPad headsetPad = new org.opengvr.core.HeadsetPad(
            new org.opengvr.core.HeadsetPad.Listener() {
                @Override
                public void onHeadsetTap() {
                    if (!pressPanel()) {
                        clickAtPointer();
                    }
                }

                @Override
                public void onHeadsetLongTouch() {
                    ui.post(GameVr.this::recenter);
                }

                @Override
                public void onHeadsetScroll(float dx, float dy) {
                    // Glisser haut/bas sur le pavé du casque : molette (sens naturel)
                    NvConnection c = conn;
                    if (c == null || !streaming) {
                        return;
                    }
                    headsetScroll += -dy * 6 * 120;
                    int s = (int) headsetScroll;
                    if (Math.abs(s) >= 30) {
                        headsetScroll -= s;
                        c.sendMouseHighResScroll((short) s);
                    }
                }
            });
    private final AudioManager audio;
    private final VrSurfaceHolder holder = new VrSurfaceHolder();

    // Barre sous l'écran, clavier virtuel et réglages
    private final org.opengvr.core.ui.ToolbarPanel toolbar = new org.opengvr.core.ui.ToolbarPanel();
    private final org.opengvr.core.ui.VrKeyboard keyboard = new org.opengvr.core.ui.VrKeyboard(this);
    private org.opengvr.core.ui.SettingsPanel settingsPanel;
    private volatile boolean triggerOnPanel, padOnPanel;
    private float headsetScroll;

    private volatile NvConnection conn;
    private volatile boolean streaming;
    private final int streamWidth, streamHeight;
    private boolean surfaceDelivered;

    // Souris
    private volatile boolean pointerOnScreen;
    private volatile float pointerU, pointerV;
    private int lastMouseX = -1, lastMouseY = -1;
    private float scrollAccum, hScrollAccum;
    private float trackX, trackY;

    /** MoonlightGVR : le stream est toujours affiché en VR (application distincte de Moonlight). */
    public static boolean isEnabled(Context context) {
        return true;
    }

    public GameVr(Activity activity, Host host, View streamView, int streamWidth, int streamHeight) {
        this.activity = activity;
        this.host = host;
        this.streamWidth = streamWidth;
        this.streamHeight = streamHeight;
        this.audio = (AudioManager) activity.getSystemService(Context.AUDIO_SERVICE);

        settings = VrSettings.load(activity);
        org.opengvr.core.VrPermissions.check(activity);
        controller = new GearVrController(activity);
        controller.applySettings(settings);
        controller.setListener(this);
        scene = new CinemaScene(settings, controller, this);
        scene.setVideoSize(streamWidth, streamHeight);
        // Fond « réalité augmentée » possible (caméra arrière)
        scene.setPassthrough(new org.opengvr.core.PassthroughLayer(activity));
        vrView = new VrView(activity, scene, settings);

        settingsPanel = new org.opengvr.core.ui.SettingsPanel(settings, this);
        settingsPanel.setLenses(org.opengvr.core.CameraLenses.available(activity));
        keyboard.setVisible(false);
        settingsPanel.setVisible(false);
        scene.addPanel(toolbar);
        scene.addPanel(keyboard);
        scene.addPanel(settingsPanel);
        layoutPanels();

        // La vue VR remplace la StreamView, qui reste dans la hiérarchie mais masquée
        ViewGroup parent = (ViewGroup) streamView.getParent();
        parent.addView(vrView, parent.indexOfChild(streamView) + 1,
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        streamView.setVisibility(View.GONE);
        vrView.requestFocus();
    }

    public int getRequestedOrientation() {
        return settings.reverseLandscape ? ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
                : ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;
    }

    public View getView() {
        return vrView;
    }

    public SurfaceHolder getHolder() {
        return holder;
    }

    public void setConnection(NvConnection conn) {
        this.conn = conn;
    }

    public void setStreaming(boolean streaming) {
        this.streaming = streaming;
    }

    public void onResume() {
        vrView.onResume();
        controller.connect();
    }

    public void onPause() {
        controller.disconnect();
        vrView.onPause();
    }

    public void onDestroy() {
        controller.disconnect();
        scene.release();
    }

    // --- Panneaux (barre, clavier, réglages) ---

    /** Place la barre juste sous l'écran, le clavier et les réglages devant l'utilisateur. */
    private void layoutPanels() {
        float h = scene.screenHeight();
        toolbar.setPlacement(1.0f, settings.screenDistance - 0.02f, -h / 2 - 0.15f);
        keyboard.setPlacement(1.6f, 1.5f, -0.6f);
        settingsPanel.setPlacement(1.1f, 1.45f, -0.1f);
    }

    /** Gâchette, clic du pavé ou tape sur le casque quand le pointeur vise un panneau. */
    private boolean pressPanel() {
        org.opengvr.core.ui.UiPanel p = scene.getPointerPanel();
        int b = scene.getPointerButton();
        if (p == null) {
            return false;
        }
        if (b == org.opengvr.core.ui.UiPanel.NONE) {
            return true;   // panneau visé hors bouton : on ne clique pas sur le PC
        }
        if (p == toolbar) {
            if (b == org.opengvr.core.ui.ToolbarPanel.ID_KEYBOARD) {
                keyboard.setVisible(!keyboard.isVisible());
                settingsPanel.setVisible(false);
            } else if (b == org.opengvr.core.ui.ToolbarPanel.ID_SETTINGS) {
                settingsPanel.setVisible(!settingsPanel.isVisible());
                keyboard.setVisible(false);
            } else if (b == org.opengvr.core.ui.ToolbarPanel.ID_QUIT) {
                ui.post(host::onVrExitRequested);
            }
        } else if (p == keyboard) {
            keyboard.press(b);
        } else if (p == settingsPanel) {
            settingsPanel.press(b);
        }
        return true;
    }

    @Override
    public void onKeyboardText(String text) {
        NvConnection c = conn;
        if (c != null && streaming) {
            c.sendUtf8Text(text);
        }
    }

    @Override
    public void onKeyboardVirtualKey(int vk) {
        key((short) vk, true);
        key((short) vk, false);
    }

    @Override
    public void onKeyboardClose() {
        keyboard.setVisible(false);
    }

    @Override
    public void onSettingsChanged(VrSettings s) {
        s.save(activity);
        controller.applySettings(s);
        scene.setSettings(s);
        layoutPanels();
    }

    @Override
    public void onSettingsRecenter() {
        ui.post(this::recenter);
    }

    @Override
    public void onSettingsQuit() {
        ui.post(host::onVrExitRequested);
    }

    @Override
    public void onSettingsClose() {
        settingsPanel.setVisible(false);
    }

    // --- Surface vidéo ---

    @Override
    public void onVideoSurfaceReady(Surface surface, SurfaceTexture texture) {
        holder.surface = surface;
        ui.post(() -> {
            if (!surfaceDelivered) {
                surfaceDelivered = true;
                host.onVrSurfaceReady(holder, streamWidth, streamHeight);
            }
        });
    }

    // --- Pointeur ---

    @Override
    public void onPointer(boolean onScreen, float u, float v) {
        headsetPad.poll();
        pointerOnScreen = onScreen;
        pointerU = u;
        pointerV = v;
        NvConnection c = conn;
        // Avec la manette : pointeur laser (mode pointeur). Sans manette : le curseur suit le regard.
        boolean controllerOn = controller.getState().connected;
        if (c == null || !streaming || !onScreen
                || (controllerOn && !VrSettings.CTRL_MODE_POINTER.equals(settings.controllerMode))) {
            return;
        }
        int x = Math.round(u * streamWidth), y = Math.round(v * streamHeight);
        if (x != lastMouseX || y != lastMouseY) {
            lastMouseX = x;
            lastMouseY = y;
            c.sendMousePosition((short) x, (short) y, (short) streamWidth, (short) streamHeight);
        }
    }

    // --- Manette Gear VR ---

    @Override
    public void onControllerState(ControllerState state) {
        events.feed(state);
    }

    @Override
    public void onControllerStatus(GearVrController.Status status, String message) {
        LimeLog.info("Manette Gear VR : " + status + (message != null ? " " + message : ""));
        if (status == GearVrController.Status.CONNECTED) {
            controller.recenter();
        }
    }

    private void mouseButton(byte button, boolean down) {
        NvConnection c = conn;
        if (c == null || !streaming) {
            return;
        }
        if (down) {
            c.sendMouseButtonDown(button);
        } else {
            c.sendMouseButtonUp(button);
        }
    }

    private void key(short vk, boolean down) {
        NvConnection c = conn;
        if (c == null || !streaming) {
            return;
        }
        c.sendKeyboardInput(vk, down ? KeyboardPacket.KEY_DOWN : KeyboardPacket.KEY_UP, (byte) 0, (byte) 0);
    }

    @Override
    public void onButtonDown(int button) {
        switch (button) {
            case GearVrController.BTN_TRIGGER:
                triggerOnPanel = pressPanel();
                if (!triggerOnPanel) {
                    mouseButton(MouseButtonPacket.BUTTON_LEFT, true);
                }
                break;
            case GearVrController.BTN_TOUCHPAD:
                padOnPanel = pressPanel();
                if (padOnPanel) {
                    break;
                }
                mouseButton(VrSettings.CTRL_MODE_TRACKPAD.equals(settings.controllerMode)
                        ? MouseButtonPacket.BUTTON_LEFT : MouseButtonPacket.BUTTON_RIGHT, true);
                break;
            case GearVrController.BTN_VOL_UP:
                ui.post(() -> audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI));
                break;
            case GearVrController.BTN_VOL_DOWN:
                ui.post(() -> audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI));
                break;
            default:
                break;
        }
    }

    @Override
    public void onButtonUp(int button, boolean longPress) {
        switch (button) {
            case GearVrController.BTN_TRIGGER:
                if (!triggerOnPanel) {
                    mouseButton(MouseButtonPacket.BUTTON_LEFT, false);
                }
                triggerOnPanel = false;
                break;
            case GearVrController.BTN_TOUCHPAD:
                if (padOnPanel) {
                    padOnPanel = false;
                    break;
                }
                mouseButton(VrSettings.CTRL_MODE_TRACKPAD.equals(settings.controllerMode)
                        ? MouseButtonPacket.BUTTON_LEFT : MouseButtonPacket.BUTTON_RIGHT, false);
                break;
            case GearVrController.BTN_BACK:
                if (!longPress) {
                    if (keyboard.isVisible() || settingsPanel.isVisible()) {
                        keyboard.setVisible(false);   // Retour ferme d'abord le panneau ouvert
                        settingsPanel.setVisible(false);
                    } else {
                        key((short) 0x1B, true); // VK_ESCAPE
                        key((short) 0x1B, false);
                    }
                }
                break;
            case GearVrController.BTN_HOME:
                recenter();
                break;
            default:
                break;
        }
    }

    @Override
    public void onLongPress(int button) {
        if (button == GearVrController.BTN_BACK) {
            ui.post(host::onVrExitRequested);
        }
    }

    @Override
    public void onTouchStart(float x, float y) {
        scrollAccum = hScrollAccum = 0;
        trackX = trackY = 0;
    }

    @Override
    public void onTouchMove(float dx, float dy) {
        NvConnection c = conn;
        if (c == null || !streaming) {
            return;
        }
        if (VrSettings.CTRL_MODE_TRACKPAD.equals(settings.controllerMode)) {
            // Pavé tactile façon ordinateur portable : un glissement sur toute la largeur
            // parcourt environ 60 % de l'écran du PC.
            trackX += dx * streamWidth * 0.3f;
            trackY += dy * streamHeight * 0.3f;
            int mx = (int) trackX, my = (int) trackY;
            if (mx != 0 || my != 0) {
                trackX -= mx;
                trackY -= my;
                c.sendMouseMove((short) mx, (short) my);
            }
        } else {
            // Molette : un glissement sur toute la hauteur ~ 6 crans
            scrollAccum += -dy * 6 * 120;
            hScrollAccum += dx * 6 * 120;
            int s = (int) scrollAccum, h = (int) hScrollAccum;
            if (Math.abs(s) >= 30) {
                scrollAccum -= s;
                c.sendMouseHighResScroll((short) s);
            }
            if (Math.abs(h) >= 30) {
                hScrollAccum -= h;
                c.sendMouseHighResHScroll((short) h);
            }
        }
    }

    /** Clic gauche à l'endroit visé (manette, ou regard sans manette). */
    private void clickAtPointer() {
        NvConnection c = conn;
        if (c == null || !streaming) {
            return;
        }
        if (pointerOnScreen) {
            c.sendMousePosition((short) (pointerU * streamWidth), (short) (pointerV * streamHeight),
                    (short) streamWidth, (short) streamHeight);
        }
        c.sendMouseButtonDown(MouseButtonPacket.BUTTON_LEFT);
        c.sendMouseButtonUp(MouseButtonPacket.BUTTON_LEFT);
    }

    /**
     * Intercepte le pavé du casque (vu comme une souris) pour qu'il ne déplace pas
     * la souris du PC. @return vrai si consommé
     */
    public boolean handleMotionEvent(android.view.MotionEvent event) {
        boolean used = headsetPad.onMotionEvent(event);
        if (used && event.getActionMasked() != android.view.MotionEvent.ACTION_MOVE) {
            LimeLog.info("Gear VR : pavé du casque " + android.view.MotionEvent.actionToString(event.getAction()));
        }
        return used;
    }

    /** Message affiché dans la scène VR (connexion, erreurs...). */
    public void showMessage(String title, String text, long durationMs) {
        scene.showOverlay(org.opengvr.core.OverlayText.render(title, text), durationMs);
    }

    public void recenter() {
        vrView.getTracker().recenter();
        controller.recenter();
    }

    // --- Pavé et boutons du casque ---

    /** Vrai si l'événement vient du casque Gear VR (pavé tactile latéral, bouton retour). */
    private static boolean isHeadsetDevice(InputDevice d) {
        if (d == null) {
            return false;
        }
        String n = d.getName() == null ? "" : d.getName().toLowerCase();
        return n.contains("gear vr") || n.contains("gearvr") || n.contains("hmt")
                || (n.contains("samsung") && n.contains("vr"));
    }

    /**
     * Intercepte les touches du casque avant qu'elles ne soient envoyées au PC.
     * @return vrai si l'événement a été consommé
     */
    public boolean handleKeyEvent(KeyEvent event) {
        boolean headset = isHeadsetDevice(event.getDevice());
        int code = event.getKeyCode();
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;

        if (code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN) {
            return false;
        }
        if (!headset && code != KeyEvent.KEYCODE_BACK) {
            return false;
        }
        switch (code) {
            case KeyEvent.KEYCODE_BACK:
                if (!down) {
                    LimeLog.info("Gear VR : Retour (casque=" + headset + ")");
                    if (event.isLongPress() || (event.getEventTime() - event.getDownTime()) > 700) {
                        host.onVrExitRequested();
                    } else if (keyboard.isVisible() || settingsPanel.isVisible()) {
                        // Retour ferme d'abord le panneau ouvert
                        keyboard.setVisible(false);
                        settingsPanel.setVisible(false);
                    } else {
                        key((short) 0x1B, true);
                        key((short) 0x1B, false);
                    }
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                // Tape sur le pavé du casque : clic gauche à l'endroit visé
                if (pointerOnScreen && conn != null && streaming && down) {
                    conn.sendMousePosition((short) (pointerU * streamWidth), (short) (pointerV * streamHeight),
                            (short) streamWidth, (short) streamHeight);
                }
                mouseButton(MouseButtonPacket.BUTTON_LEFT, down);
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (down && conn != null && streaming) {
                    conn.sendMouseHighResScroll((short) (code == KeyEvent.KEYCODE_DPAD_UP ? 120 : -120));
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_FORWARD:   // bouton Home du casque
                if (down) {
                    recenter();
                }
                return true;
            default:
                return headset;
        }
    }

    /** SurfaceHolder minimal pour transmettre la Surface VR au décodeur de Moonlight. */
    static class VrSurfaceHolder implements SurfaceHolder {
        volatile Surface surface;

        @Override public void addCallback(Callback callback) {}
        @Override public void removeCallback(Callback callback) {}
        @Override public boolean isCreating() { return false; }
        @Override public void setType(int type) {}
        @Override public void setFixedSize(int width, int height) {}
        @Override public void setSizeFromLayout() {}
        @Override public void setFormat(int format) {}
        @Override public void setKeepScreenOn(boolean screenOn) {}
        @Override public Canvas lockCanvas() { return null; }
        @Override public Canvas lockCanvas(Rect dirty) { return null; }
        @Override public void unlockCanvasAndPost(Canvas canvas) {}
        @Override public Rect getSurfaceFrame() { return new Rect(); }
        @Override public Surface getSurface() { return surface; }
    }
}
