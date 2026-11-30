package com.abdo.tazkartialert;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.graphics.Outline;

/**
 * Pitch illustration with a pulsing whistle. mode 0 = header (soft pulse), 1 = alert screen (big rings, shake).
 * The animation runs only while the view is on screen.
 */
class WhistleView extends View {
    private final int mode;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF r = new RectF();
    private float t = 0f;      // 0..1 loop
    private float shake = 0f;  // degrees
    private ValueAnimator loop;
    private long startedAt;

    WhistleView(Context c, int mode) {
        super(c);
        this.mode = mode;
        if (mode == 0) {
            final float rad = Ui.dp(c, 18);
            setOutlineProvider(new ViewOutlineProvider() {
                public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), rad); }
            });
            setClipToOutline(true);
        }
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); start(); }
    @Override protected void onDetachedFromWindow() { stop(); super.onDetachedFromWindow(); }
    @Override protected void onWindowVisibilityChanged(int v) {
        super.onWindowVisibilityChanged(v);
        if (v == VISIBLE) start(); else stop();
    }

    private void start() {
        if (loop != null) return;
        startedAt = System.currentTimeMillis();
        loop = ValueAnimator.ofFloat(0f, 1f);
        loop.setDuration(mode == 0 ? 1800 : 1500);
        loop.setRepeatCount(ValueAnimator.INFINITE);
        loop.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) {
                t = (Float) a.getAnimatedValue();
                long el = System.currentTimeMillis() - startedAt;
                if (mode == 1) {
                    shake = el < 1200 ? (float) Math.sin(el / 30.0) * 7f * (1f - el / 1200f) : 0f;
                    if (el > 10000) { stop(); invalidate(); return; } // stop the ring loop after 10 s
                }
                invalidate();
            }
        });
        loop.start();
    }

    private void stop() {
        if (loop != null) { loop.cancel(); loop = null; }
    }

    private void whistle(Canvas c, float cx, float cy, float s) {
        c.save();
        c.translate(cx, cy);
        c.rotate(shake);
        c.scale(s, s);
        p.setStyle(Paint.Style.FILL);
        p.setColor(Ui.GREEN);
        r.set(-12, -4, 6, 6);
        c.drawRoundRect(r, 3, 3, p);                // body
        c.drawCircle(6, 4, 10, p);                  // chamber
        r.set(-18, -8, -8, -3);
        c.drawRoundRect(r, 2, 2, p);                // mouthpiece
        p.setColor(Ui.BG);
        c.drawCircle(8, 6, 3.2f, p);                // hole
        c.restore();
    }

    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (mode == 0) {
            p.setShader(new LinearGradient(0, 0, 0, h, 0xFF0F3D27, Ui.BG, Shader.TileMode.CLAMP));
            p.setStyle(Paint.Style.FILL);
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);
            // pitch lines
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Ui.dp(getContext(), 1.5f));
            p.setColor(0xB31F6F4A);
            float m = w * 0.08f, top = h * 0.5f, bot = h * 0.93f;
            r.set(m, top, w - m, bot);
            c.drawRoundRect(r, 8, 8, p);
            c.drawLine(w / 2f, top, w / 2f, bot, p);
            c.drawCircle(w / 2f, (top + bot) / 2f, (bot - top) * 0.25f, p);
            r.set(m, top + (bot - top) * 0.25f, m + w * 0.09f, bot - (bot - top) * 0.25f);
            c.drawRect(r, p);
            r.set(w - m - w * 0.09f, top + (bot - top) * 0.25f, w - m, bot - (bot - top) * 0.25f);
            c.drawRect(r, p);
            // pulse rings + whistle
            float cx = w / 2f, cy = h * 0.32f;
            float base = h * 0.17f;
            float pulse = 1f + 0.06f * (float) Math.sin(t * 6.2832);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x2E16A05F);
            c.drawCircle(cx, cy, base * 1.35f * pulse, p);
            p.setColor(0xFF0D2A1D);
            c.drawCircle(cx, cy, base, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Ui.dp(getContext(), 2.5f));
            p.setColor(Ui.GREEN);
            c.drawCircle(cx, cy, base, p);
            whistle(c, cx, cy, base / 26f * 1.05f);
            // small sound arcs
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0xCC2EE08A);
            for (int i = 0; i < 2; i++) {
                float o = base * (1.35f + i * 0.35f) + base * 0.08f * (float) Math.sin(t * 6.2832 + i);
                r.set(cx - o, cy - o, cx + o, cy + o);
                c.drawArc(r, -35, 70, false, p);
                c.drawArc(r, 145, 70, false, p);
            }
            p.setStrokeCap(Paint.Cap.BUTT);
        } else {
            float cx = w / 2f, cy = h / 2f, base = Math.min(w, h) * 0.2f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Ui.dp(getContext(), 3));
            for (int i = 0; i < 2; i++) {
                float q = (t + i * 0.5f) % 1f;
                float rad = base * (1f + q * 1.8f);
                p.setColor(((int) ((1f - q) * 200) << 24) | 0x002EE08A);
                c.drawCircle(cx, cy, rad, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF0D2A1D);
            c.drawCircle(cx, cy, base, p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(Ui.GREEN);
            c.drawCircle(cx, cy, base, p);
            whistle(c, cx, cy, base / 26f * 1.05f);
        }
    }
}
