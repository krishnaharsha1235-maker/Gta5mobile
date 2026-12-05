package com.playgta5.app;

import android.app.Activity;
import android.app.UiModeManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Random;

public class MainActivity extends Activity {

    // ---- Change these two lines to point at a different site ----
    private static final String START_URL = "https://playgta5.com";
    private static final String HOST = "playgta5.com";
    // -------------------------------------------------------------

    private FrameLayout root;
    private WebView web;
    private CursorView cursor;
    private SplashView splash;
    private boolean isTv;
    private boolean cursorMode;
    private boolean pressed;
    private long downTime;

    private View customView;
    private WebChromeClient.CustomViewCallback customCb;
    private long lastBack;

    // ------------------------------------------------------------------ setup
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        UiModeManager um = (UiModeManager) getSystemService(Context.UI_MODE_SERVICE);
        isTv = (um != null && um.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION)
                || !getPackageManager().hasSystemFeature("android.hardware.touchscreen");
        cursorMode = isTv;

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        setContentView(root);

        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        web.setFocusable(true);
        web.setFocusableInTouchMode(true);
        root.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        configureWebView();

        splash = new SplashView(this);
        root.addView(splash, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        if (isTv) {
            cursor = new CursorView(this);
            root.addView(cursor, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            Toast.makeText(this, "Remote: arrows move the cursor, OK clicks, MENU toggles cursor/keys",
                    Toast.LENGTH_LONG).show();
        }

        if (savedInstanceState != null) {
            web.restoreState(savedInstanceState);
        } else {
            web.loadUrl(START_URL);
        }
        web.requestFocus();
    }

    private void configureWebView() {
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        s.setUseWideViewPort(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setAllowFileAccess(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        // Look like a normal Chrome instead of an embedded WebView
        s.setUserAgentString(s.getUserAgentString().replace("; wv", ""));

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                if (!req.isForMainFrame()) return false;
                Uri u = req.getUrl();
                String scheme = u.getScheme();
                String host = u.getHost();
                if ("about".equals(scheme) || "data".equals(scheme) || "blob".equals(scheme)) return false;
                if (host != null && (host.equals(HOST) || host.endsWith("." + HOST))) return false;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, u));
                } catch (Exception ignored) { }
                return true;
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                if (splash != null) splash.markReady();
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                if (req.isForMainFrame()) {
                    if (splash != null) splash.markReady();
                    String html = "<html><body style='background:#000;color:#fff;font-family:sans-serif;"
                            + "display:flex;align-items:center;justify-content:center;height:100vh;"
                            + "margin:0;text-align:center'><div><h2>Can't reach the game</h2>"
                            + "<p>Check your internet connection.</p>"
                            + "<a href='" + START_URL + "' style='color:#4af;font-size:1.4em'>Retry</a>"
                            + "</div></body></html>";
                    v.loadDataWithBaseURL(null, html, "text/html", "utf-8", null);
                }
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View view, CustomViewCallback cb) {
                if (customView != null) { cb.onCustomViewHidden(); return; }
                customView = view;
                customCb = cb;
                web.setVisibility(View.GONE);
                root.addView(view, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                if (cursor != null) cursor.bringToFront();
            }

            @Override
            public void onHideCustomView() {
                hideCustomView();
            }

            @Override
            public void onProgressChanged(WebView v, int newProgress) {
                if (splash != null) splash.setProgress(newProgress);
            }

            @Override
            public Bitmap getDefaultVideoPoster() {
                return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
            }
        });
    }

    private void hideCustomView() {
        if (customView == null) return;
        root.removeView(customView);
        customView = null;
        web.setVisibility(View.VISIBLE);
        if (customCb != null) customCb.onCustomViewHidden();
        customCb = null;
        web.requestFocus();
    }

    // -------------------------------------------------------------- fullscreen
    @SuppressWarnings("deprecation")
    private void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemUi();
    }

    @Override protected void onResume() { super.onResume(); web.onResume(); hideSystemUi(); }
    @Override protected void onPause() { web.onPause(); super.onPause(); }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onDestroy() {
        root.removeAllViews();
        web.destroy();
        super.onDestroy();
    }

    // -------------------------------------------------------------------- back
    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (customView != null) {
            hideCustomView();
            return;
        }
        if (web.canGoBack()) {
            web.goBack();
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (now - lastBack < 2000) {
            finish();
        } else {
            lastBack = now;
            Toast.makeText(this, "Press back again to exit", Toast.LENGTH_SHORT).show();
        }
    }

    // ------------------------------------------------- TV remote mouse cursor
    private boolean fromGamepad(KeyEvent e) {
        return (e.getSource() & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (cursor == null) return super.dispatchKeyEvent(e);

        int code = e.getKeyCode();
        int action = e.getAction();

        // MENU toggles between "cursor" and "send keys to the page"
        if (code == KeyEvent.KEYCODE_MENU) {
            if (action == KeyEvent.ACTION_UP) {
                cursorMode = !cursorMode;
                cursor.setVisibility(cursorMode ? View.VISIBLE : View.INVISIBLE);
                Toast.makeText(this, cursorMode ? "Cursor mode" : "Keys mode", Toast.LENGTH_SHORT).show();
            }
            return true;
        }

        if (!cursorMode || fromGamepad(e)) return super.dispatchKeyEvent(e);

        switch (code) {
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (action == KeyEvent.ACTION_DOWN) {
                    float step = (10f + Math.min(e.getRepeatCount(), 25) * 3f) * getResources().getDisplayMetrics().density;
                    float dx = 0, dy = 0;
                    if (code == KeyEvent.KEYCODE_DPAD_LEFT) dx = -step;
                    if (code == KeyEvent.KEYCODE_DPAD_RIGHT) dx = step;
                    if (code == KeyEvent.KEYCODE_DPAD_UP) dy = -step;
                    if (code == KeyEvent.KEYCODE_DPAD_DOWN) dy = step;
                    moveCursor(dx, dy);
                }
                return true;

            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if (action == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
                    pressed = true;
                    downTime = SystemClock.uptimeMillis();
                    sendTouch(MotionEvent.ACTION_DOWN);
                } else if (action == KeyEvent.ACTION_UP && pressed) {
                    pressed = false;
                    sendTouch(MotionEvent.ACTION_UP);
                }
                return true;
        }
        return super.dispatchKeyEvent(e);
    }

    private void moveCursor(float dx, float dy) {
        float w = root.getWidth(), h = root.getHeight();
        float nx = Math.max(0, Math.min(w - 1, cursor.x + dx));
        float ny = Math.max(0, Math.min(h - 1, cursor.y + dy));

        // Pushing against the top/bottom edge scrolls the page
        if (!pressed && customView == null) {
            if (dy < 0 && cursor.y <= 1) web.scrollBy(0, (int) dy);
            if (dy > 0 && cursor.y >= h - 2) web.scrollBy(0, (int) dy);
        }

        cursor.x = nx;
        cursor.y = ny;
        cursor.invalidate();
        if (pressed) sendTouch(MotionEvent.ACTION_MOVE);
    }

    private void sendTouch(int action) {
        View target = customView != null ? customView : web;
        MotionEvent ev = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, cursor.x, cursor.y, 0);
        ev.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        target.dispatchTouchEvent(ev);
        ev.recycle();
    }

    // ------------------------------------------------ opening splash animation
    // Original artwork drawn in code: sunset sky, parallax city skyline, palms,
    // cinematic letterbox bars, animated title and a loading bar tied to page progress.
    private static class SplashView extends View {
        private static final String TITLE = "PLAYGTA5";   // change to any title you like
        private static final long MIN_MS = 3500;          // minimum time the splash stays up

        private final long start = SystemClock.uptimeMillis();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final float dp;
        private float[][] far, mid, near;
        private float tileW;
        private LinearGradient sky;
        private RadialGradient sun;
        private float target, shown;
        private boolean ready, fading, done;

        SplashView(Context c) {
            super(c);
            dp = c.getResources().getDisplayMetrics().density;
            setClickable(false);
            setFocusable(false);
        }

        void setProgress(int pct) { target = Math.max(target, pct / 100f); }
        void markReady() { ready = true; }

        private static float clamp(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }
        private static float ease(float x) { x = clamp(x); float k = 1f - x; return 1f - k * k * k; }

        private float[][] gen(Random r, float totalW, float minW, float maxW, float minH, float maxH) {
            ArrayList<float[]> list = new ArrayList<float[]>();
            float x = 0;
            while (x < totalW) {
                float w = minW + r.nextFloat() * (maxW - minW);
                if (x + w > totalW) w = totalW - x;
                float h = minH + r.nextFloat() * (maxH - minH);
                list.add(new float[]{x, w, h});
                x += w;
            }
            return list.toArray(new float[0][]);
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            tileW = w * 1.2f;
            far = gen(new Random(11), tileW, 14 * dp, 34 * dp, h * 0.08f, h * 0.22f);
            mid = gen(new Random(22), tileW, 18 * dp, 44 * dp, h * 0.10f, h * 0.28f);
            near = gen(new Random(33), tileW, 26 * dp, 60 * dp, h * 0.12f, h * 0.34f);
            sky = new LinearGradient(0, 0, 0, h * 0.66f,
                    new int[]{0xFF140A33, 0xFF5B1F6B, 0xFFD2457A, 0xFFFF9A3C},
                    new float[]{0f, 0.45f, 0.78f, 1f}, Shader.TileMode.CLAMP);
            float sr = h * 0.17f;
            sun = new RadialGradient(w * 0.5f, h * 0.50f, sr * 2.2f,
                    new int[]{0xFFFFF1B8, 0xFFFFC857, 0x66FF7A3C, 0x00FF7A3C},
                    new float[]{0f, 0.45f, 0.62f, 1f}, Shader.TileMode.CLAMP);
        }

        private void drawLayer(Canvas c, float[][] b, float speed, float baseY, int color,
                               boolean lights, float t, int seed) {
            float W = getWidth(), H = getHeight();
            float shift = (t * speed * dp) % tileW;
            for (int copy = 0; copy < 2; copy++) {
                float off = copy * tileW - shift;
                for (int i = 0; i < b.length; i++) {
                    float left = b[i][0] + off;
                    float w = b[i][1];
                    if (left > W || left + w < 0) continue;
                    float top = baseY - b[i][2];
                    p.setColor(color);
                    c.drawRect(left, top, left + w, H, p);
                    if (lights) {
                        p.setColor(0xCCFFD27A);
                        int rows = (int) (b[i][2] / (9 * dp));
                        int cols = (int) (w / (7 * dp));
                        for (int rr = 1; rr < rows; rr++) {
                            for (int cc = 0; cc < cols; cc++) {
                                int hsh = (i * 73856093) ^ (rr * 19349663) ^ (cc * 83492791) ^ seed;
                                if ((hsh & 7) == 0) {
                                    float wx = left + 3 * dp + cc * 7 * dp;
                                    float wy = top + rr * 9 * dp;
                                    c.drawRect(wx, wy, wx + 3 * dp, wy + 4 * dp, p);
                                }
                            }
                        }
                    }
                }
            }
        }

        private void drawPalm(Canvas c, float bx, float ph, float lean, float t, float phase) {
            float H = getHeight();
            float tx = bx + lean;
            float ty = H - ph;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xFF05030C);
            p.setStrokeWidth(6 * dp);
            path.reset();
            path.moveTo(bx, H);
            path.quadTo(bx + lean * 0.1f, H - ph * 0.55f, tx, ty);
            c.drawPath(path, p);
            p.setStrokeWidth(3 * dp);
            float len = ph * 0.55f;
            for (int k = 0; k < 8; k++) {
                float a = (float) Math.toRadians(-175 + k * 22.5f);
                a += (float) Math.sin(t * 1.3f + phase + k) * 0.035f;
                float ex = tx + (float) Math.cos(a) * len;
                float ey = ty + (float) Math.sin(a) * len * 0.55f + len * 0.30f;
                float cx = tx + (float) Math.cos(a) * len * 0.5f;
                float cy = ty + (float) Math.sin(a) * len * 0.5f - len * 0.22f;
                path.reset();
                path.moveTo(tx, ty);
                path.quadTo(cx, cy, ex, ey);
                c.drawPath(path, p);
            }
            p.setStyle(Paint.Style.FILL);
        }

        @Override
        protected void onDraw(Canvas c) {
            if (done) return;
            float W = getWidth(), H = getHeight();
            long now = SystemClock.uptimeMillis();
            float t = (now - start) / 1000f;

            // progress: creep forward on its own, jump to the real value when known
            float goal = ready ? 1f : Math.max(target * 0.95f, Math.min(0.85f, t / 5f));
            shown += (goal - shown) * 0.06f;

            if (!fading && ((ready && now - start >= MIN_MS && shown > 0.97f) || now - start > 15000)) {
                fading = true;
                animate().alpha(0f).setDuration(600).withEndAction(new Runnable() {
                    @Override public void run() {
                        done = true;
                        ViewGroup parent = (ViewGroup) getParent();
                        if (parent != null) parent.removeView(SplashView.this);
                    }
                }).start();
            }

            // ---- scene (slow push-in) ----
            c.save();
            float zoom = 1f + Math.min(t, 8f) * 0.012f;
            c.scale(zoom, zoom, W / 2f, H * 0.62f);

            p.setShader(sky);
            c.drawRect(-W * 0.1f, -H * 0.1f, W * 1.1f, H * 0.70f, p);
            p.setShader(sun);
            c.drawCircle(W * 0.5f, H * 0.50f, H * 0.17f * 2.2f, p);
            p.setShader(null);

            drawLayer(c, far, 6f, H * 0.66f, 0xFF3A1A57, false, t, 1);
            drawLayer(c, mid, 14f, H * 0.73f, 0xFF1E0E38, true, t, 2);
            drawLayer(c, near, 30f, H * 0.82f, 0xFF0A0516, true, t, 3);
            drawPalm(c, W * 0.07f, H * 0.62f, W * 0.05f, t, 0f);
            drawPalm(c, W * 0.94f, H * 0.52f, -W * 0.04f, t, 2f);
            c.restore();

            // ---- letterbox bars that open like a film ----
            float barH = H * (0.10f + 0.40f * (1f - ease(t / 1.2f)));
            p.setColor(Color.BLACK);
            c.drawRect(0, 0, W, barH, p);
            c.drawRect(0, H - barH, W, H, p);

            // ---- title ----
            float ta = ease((t - 0.9f) / 1.1f);
            if (ta > 0f) {
                p.setTextAlign(Paint.Align.CENTER);
                p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
                p.setTextSize(H * 0.13f);
                p.setLetterSpacing(0.40f - 0.28f * ta);
                p.setShadowLayer(14 * dp, 0, 4 * dp, Color.argb((int) (170 * ta), 0, 0, 0));
                p.setColor(Color.argb((int) (255 * ta), 255, 255, 255));
                c.drawText(TITLE, W / 2f, H * 0.40f, p);
                p.clearShadowLayer();
                p.setLetterSpacing(0f);

                float la = ease((t - 1.6f) / 1.0f);
                p.setColor(Color.argb((int) (255 * la), 255, 179, 71));
                float half = W * 0.16f * la;
                c.drawRect(W / 2f - half, H * 0.40f + 14 * dp, W / 2f + half, H * 0.40f + 17 * dp, p);
            }

            // ---- loading bar (inside the bottom bar) ----
            float ba = ease((t - 1.4f) / 0.8f);
            if (ba > 0f) {
                float bw = W * 0.36f, bx = (W - bw) / 2f, by = H - barH / 2f;
                p.setTextAlign(Paint.Align.CENTER);
                p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                p.setTextSize(11 * dp);
                p.setLetterSpacing(0.3f);
                p.setColor(Color.argb((int) (200 * ba), 255, 255, 255));
                c.drawText("LOADING", W / 2f, by - 10 * dp, p);
                p.setLetterSpacing(0f);
                p.setColor(Color.argb((int) (60 * ba), 255, 255, 255));
                c.drawRect(bx, by, bx + bw, by + 3 * dp, p);
                p.setColor(Color.argb((int) (255 * ba), 255, 179, 71));
                c.drawRect(bx, by, bx + bw * clamp(shown), by + 3 * dp, p);
            }

            postInvalidateOnAnimation();
        }
    }

    private static class CursorView extends View {
        float x = -1, y = -1;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float r;

        CursorView(Context c) {
            super(c);
            float d = c.getResources().getDisplayMetrics().density;
            r = 9 * d;
            fill.setColor(Color.WHITE);
            ring.setColor(Color.BLACK);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(2.5f * d);
            setFocusable(false);
            setClickable(false);
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            if (x < 0) { x = w / 2f; y = h / 2f; }
        }

        @Override
        protected void onDraw(Canvas c) {
            c.drawCircle(x, y, r, fill);
            c.drawCircle(x, y, r, ring);
        }
    }
}
