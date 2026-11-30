package com.abdo.tazkartialert;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small helpers for the dark theme. */
class Ui {
    static final int BG = Color.parseColor("#0B1210"), CARD = Color.parseColor("#141F1A"), LINE = Color.parseColor("#1F3329"),
        GREEN = Color.parseColor("#2EE08A"), TEXT = Color.parseColor("#E8F3EE"), MUTED = Color.parseColor("#8AA89A"),
        FIELD = Color.parseColor("#0B1210"), FIELD_LINE = Color.parseColor("#2A4538"), ON_GREEN = Color.parseColor("#05261A"),
        OK_BG = Color.parseColor("#12452C"), WARN = Color.parseColor("#FFCC4D"), WARN_BG = Color.parseColor("#4A3A0F"),
        BAD = Color.parseColor("#FF8A80"), BAD_BG = Color.parseColor("#4A1D1D"), GHOST = Color.parseColor("#18261F");

    static int dp(Context c, float v) { return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f); }

    static GradientDrawable box(Context c, int fill, int stroke, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        if (stroke != 0) g.setStroke(dp(c, 1), stroke);
        return g;
    }

    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.START);
        return t;
    }

    static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(box(c, CARD, LINE, 16));
        l.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(c, 10);
        l.setLayoutParams(lp);
        return l;
    }

    /** Button with a press animation (scale 0.97). */
    static TextView button(Context c, String s, boolean primary) {
        final TextView b = text(c, s, 15, primary ? ON_GREEN : TEXT, true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(primary ? box(c, GREEN, 0, 12) : box(c, GHOST, FIELD_LINE, 12));
        b.setPadding(dp(c, 8), dp(c, 12), dp(c, 8), dp(c, 12));
        b.setClickable(true);
        b.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                int a = e.getAction();
                if (a == MotionEvent.ACTION_DOWN) v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(80).start();
                else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) v.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                return false;
            }
        });
        return b;
    }

    static void chip(Context c, TextView t, String s, int fg, int bg) {
        t.setText(s);
        t.setTextColor(fg);
        t.setTextSize(12);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setBackground(box(c, bg, 0, 12));
        t.setPadding(dp(c, 12), dp(c, 3), dp(c, 12), dp(c, 3));
    }

    static void fadeIn(View v, long delay) {
        v.setAlpha(0f);
        v.setTranslationY(dp(v.getContext(), 14));
        v.animate().alpha(1f).translationY(0).setStartDelay(delay).setDuration(260).setInterpolator(new DecelerateInterpolator()).start();
    }

    static void shake(View v) {
        ObjectAnimator a = ObjectAnimator.ofFloat(v, "translationX", 0, 18, -18, 12, -12, 6, -6, 0);
        a.setDuration(380);
        a.start();
    }

    static void pop(View v) {
        v.setScaleX(0.9f);
        v.setScaleY(0.9f);
        v.animate().scaleX(1f).scaleY(1f).setDuration(220).start();
    }
}
