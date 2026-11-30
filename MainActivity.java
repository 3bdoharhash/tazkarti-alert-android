package com.abdo.tazkartialert;

import android.Manifest;
import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private EditText teamBox, intervalBox, codeBox;
    private TextView status, licMsg, chip, dot;
    private View bar, barFill;
    private TextView[] teamChips = new TextView[3];
    private final String[] teamVals = {"Ahly", "Zamalek", ""};
    private int lastState = -1;

    private int dp(float v) { return Ui.dp(this, v); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);
        SharedPreferences sp = getSharedPreferences("cfg", Context.MODE_PRIVATE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(18), dp(16), dp(24));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        // header
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        try { Drawable d = getPackageManager().getApplicationIcon(getPackageName()); logo.setImageDrawable(d); } catch (Exception e) { }
        top.addView(logo, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout tt = new LinearLayout(this);
        tt.setOrientation(LinearLayout.VERTICAL);
        tt.setPadding(dp(12), 0, dp(12), 0);
        tt.addView(Ui.text(this, "صافرة", 26, Ui.TEXT, true));
        tt.addView(Ui.text(this, "تنبيه تذاكر الأهلي والزمالك", 12, Ui.MUTED, false));
        top.addView(tt);
        root.addView(top);

        WhistleView hero = new WhistleView(this, 0);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, dp(150));
        hp.topMargin = dp(12);
        root.addView(hero, hp);

        // subscription card
        LinearLayout c1 = Ui.card(this);
        LinearLayout r1 = new LinearLayout(this);
        r1.setGravity(Gravity.CENTER_VERTICAL);
        r1.addView(Ui.text(this, "حالة الاشتراك", 16, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        chip = new TextView(this);
        r1.addView(chip);
        c1.addView(r1);
        licMsg = Ui.text(this, "", 14, Color.parseColor("#CFE3D9"), false);
        licMsg.setPadding(0, dp(8), 0, dp(6));
        c1.addView(licMsg);
        bar = new View(this);
        bar.setBackground(Ui.box(this, Color.parseColor("#22352B"), 0, 4));
        FrameBar fb = new FrameBar(this);
        barFill = fb.fill;
        c1.addView(fb, new LinearLayout.LayoutParams(-1, dp(8)));
        codeBox = new EditText(this);
        codeBox.setHint("XXXX-XXXX-XXXX");
        codeBox.setHintTextColor(Color.parseColor("#6F8C7E"));
        codeBox.setTextColor(Ui.TEXT);
        codeBox.setSingleLine(true);
        codeBox.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        codeBox.setTextDirection(View.TEXT_DIRECTION_LTR);
        codeBox.setGravity(Gravity.CENTER);
        codeBox.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        codeBox.setBackground(Ui.box(this, Ui.FIELD, Ui.FIELD_LINE, 12));
        codeBox.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.topMargin = dp(10);
        c1.addView(codeBox, cp);
        TextView act = Ui.button(this, "تفعيل الكود", true);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, -2);
        ap.topMargin = dp(8);
        c1.addView(act, ap);
        act.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { activate(); }
        });
        root.addView(c1);

        // team card
        LinearLayout c2 = Ui.card(this);
        c2.addView(Ui.text(this, "الفريق", 16, Ui.TEXT, true));
        LinearLayout chips = new LinearLayout(this);
        String[] labels = {"الأهلي", "الزمالك", "الكل"};
        teamBox = new EditText(this);
        String cur = sp.getString("team", "Ahly");
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView t = Ui.text(this, labels[i], 14, Ui.TEXT, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(9), 0, dp(9));
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { teamBox.setText(teamVals[idx]); paintTeams(); Ui.pop(v); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMargins(dp(3), dp(10), dp(3), dp(6));
            chips.addView(t, lp);
            teamChips[i] = t;
        }
        c2.addView(chips);
        teamBox.setText(cur);
        teamBox.setHint("اسم فريق تاني (عربي أو إنجليزي)");
        teamBox.setHintTextColor(Color.parseColor("#6F8C7E"));
        teamBox.setTextColor(Ui.TEXT);
        teamBox.setSingleLine(true);
        teamBox.setBackground(Ui.box(this, Ui.FIELD, Ui.FIELD_LINE, 12));
        teamBox.setPadding(dp(12), dp(8), dp(12), dp(8));
        c2.addView(teamBox, new LinearLayout.LayoutParams(-1, -2));
        TextView l2 = Ui.text(this, "الفحص كل كام ثانية (الحد الأدنى 120)", 12, Ui.MUTED, false);
        l2.setPadding(0, dp(10), 0, dp(4));
        c2.addView(l2);
        intervalBox = new EditText(this);
        intervalBox.setInputType(InputType.TYPE_CLASS_NUMBER);
        intervalBox.setText(String.valueOf(sp.getInt("interval", 180)));
        intervalBox.setTextColor(Ui.TEXT);
        intervalBox.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        intervalBox.setBackground(Ui.box(this, Ui.FIELD, Ui.FIELD_LINE, 12));
        intervalBox.setPadding(dp(12), dp(8), dp(12), dp(8));
        c2.addView(intervalBox, new LinearLayout.LayoutParams(-1, -2));
        root.addView(c2);
        teamBox.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) { }
            public void onTextChanged(CharSequence s, int a, int b2, int c) { paintTeams(); }
            public void afterTextChanged(android.text.Editable s) { }
        });

        // buttons
        LinearLayout row = new LinearLayout(this);
        TextView start = Ui.button(this, "▶ ابدأ المراقبة", true);
        TextView stop = Ui.button(this, "■ إيقاف", false);
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, -2, 1);
        l1.setMargins(0, dp(10), dp(4), 0);
        LinearLayout.LayoutParams l3 = new LinearLayout.LayoutParams(0, -2, 1);
        l3.setMargins(dp(4), dp(10), 0, 0);
        row.addView(start, l1);
        row.addView(stop, l3);
        root.addView(row);
        start.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { startWatch(); } });
        stop.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                getSharedPreferences("cfg", Context.MODE_PRIVATE).edit().putBoolean("on", false).apply();
                stopService(new Intent(MainActivity.this, WatchService.class));
                refresh();
            }
        });
        TextView test = Ui.button(this, "جرّب صوت التنبيه", false);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2);
        tp.topMargin = dp(8);
        root.addView(test, tp);
        test.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { WatchService.notifyAlert(MainActivity.this, "صافرة: تنبيه تجريبي", "كده هيبان ويرن تنبيه التذاكر."); }
        });

        LinearLayout sl = new LinearLayout(this);
        sl.setGravity(Gravity.CENTER_VERTICAL);
        sl.setPadding(0, dp(14), 0, 0);
        dot = new TextView(this);
        dot.setBackground(Ui.box(this, Ui.GREEN, 0, 5));
        sl.addView(dot, new LinearLayout.LayoutParams(dp(10), dp(10)));
        status = Ui.text(this, "", 12, Ui.MUTED, false);
        status.setPadding(dp(8), 0, 0, 0);
        sl.addView(status);
        root.addView(sl);
        TextView tip = Ui.text(this, "\nنصيحة: اسمح بالإشعارات واضبط البطارية على «بدون قيود» للتطبيق ده، وإلا بعض الموبايلات بتوقفه في الخلفية.", 12, Ui.MUTED, false);
        root.addView(tip);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Ui.BG);
        sv.setFillViewport(true);
        sv.addView(root);
        setContentView(sv);

        // entrance: cards fade/slide in one after another
        Ui.fadeIn(hero, 0);
        Ui.fadeIn(c1, 70);
        Ui.fadeIn(c2, 140);
        Ui.fadeIn(row, 210);
        paintTeams();
    }

    /** Small progress bar: green fill inside a dark track. */
    private static class FrameBar extends android.widget.FrameLayout {
        final View fill;
        FrameBar(Context c) {
            super(c);
            setBackground(Ui.box(c, Color.parseColor("#22352B"), 0, 4));
            fill = new View(c);
            fill.setBackground(Ui.box(c, Ui.GREEN, 0, 4));
            addView(fill, new LayoutParams(0, -1));
        }
        void setPercent(int pct) {
            final int target = getWidth() * pct / 100;
            final android.view.ViewGroup.LayoutParams lp = fill.getLayoutParams();
            ValueAnimator a = ValueAnimator.ofInt(lp.width, target);
            a.setDuration(500);
            a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                public void onAnimationUpdate(ValueAnimator v) { lp.width = (Integer) v.getAnimatedValue(); fill.setLayoutParams(lp); }
            });
            a.start();
        }
    }

    private void paintTeams() {
        String cur = teamBox.getText().toString().trim();
        for (int i = 0; i < 3; i++) {
            boolean on = cur.equalsIgnoreCase(teamVals[i]);
            teamChips[i].setBackground(on ? Ui.box(this, Ui.OK_BG, Ui.GREEN, 12) : Ui.box(this, Ui.FIELD, Ui.FIELD_LINE, 12));
            teamChips[i].setTextColor(on ? Ui.GREEN : Ui.TEXT);
            teamChips[i].setTypeface(on ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        }
    }

    private void activate() {
        final String raw = codeBox.getText().toString();
        licMsg.setText("جاري التحقق...");
        new Thread(new Runnable() {
            public void run() {
                final String err = License.activate(MainActivity.this, raw);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (err != null) { licMsg.setText(err); Ui.shake(codeBox); }
                        else { codeBox.setText(""); refresh(); Ui.pop(licMsg); licMsg.setText("✓ " + licMsg.getText()); }
                    }
                });
            }
        }).start();
    }

    private void startWatch() {
        int iv = 180;
        try { iv = Integer.parseInt(intervalBox.getText().toString().trim()); } catch (Exception e) { }
        if (iv < 120) iv = 120;
        getSharedPreferences("cfg", Context.MODE_PRIVATE).edit()
            .putString("team", teamBox.getText().toString().trim())
            .putInt("interval", iv).putBoolean("on", true)
            .remove("snapshot").apply();
        Intent i = new Intent(this, WatchService.class);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
        refresh();
    }

    private void refresh() {
        SharedPreferences sp = getSharedPreferences("cfg", Context.MODE_PRIVATE);
        boolean on = sp.getBoolean("on", false);
        status.setText(on ? "شغّال على \"" + sp.getString("team", "") + "\" · " + sp.getString("last", "") : "متوقف");
        dot.setBackground(Ui.box(this, on ? Ui.GREEN : Color.parseColor("#55665E"), 0, 5));
        int st = License.state(this);
        licMsg.setText(License.statusText(this));
        String name; int fg, bg;
        if (st == 2) { name = "مفعّل"; fg = Ui.GREEN; bg = Ui.OK_BG; }
        else if (st == 0) { name = "تجربة"; fg = Ui.WARN; bg = Ui.WARN_BG; }
        else { name = st == 3 ? "غير أصلي" : "محتاج كود"; fg = Ui.BAD; bg = Ui.BAD_BG; }
        if (lastState != st) {
            if (lastState >= 0) { // cross-fade the chip colour
                final TextView ch = chip; final String nm = name; final int f2 = fg, b2 = bg;
                ValueAnimator va = ValueAnimator.ofObject(new ArgbEvaluator(), Ui.CARD, b2);
                va.setDuration(300);
                va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    public void onAnimationUpdate(ValueAnimator a) { Ui.chip(MainActivity.this, ch, nm, f2, (Integer) a.getAnimatedValue()); }
                });
                va.start();
            } else Ui.chip(this, chip, name, fg, bg);
            lastState = st;
        }
        FrameBar fbar = (FrameBar) ((LinearLayout) licMsg.getParent()).getChildAt(2);
        fbar.setVisibility(st == 2 ? View.VISIBLE : View.GONE);
        if (st == 2) { final FrameBar fb2 = fbar; final int pct = License.daysLeftPercent(this); fb2.post(new Runnable() { public void run() { fb2.setPercent(pct); } }); }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
        new Thread(new Runnable() { public void run() {
            License.sync(MainActivity.this);
            runOnUiThread(new Runnable() { public void run() { refresh(); } });
        } }).start();
    }
}
