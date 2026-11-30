package com.abdo.tazkartialert;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private EditText teamBox;
    private EditText intervalBox;
    private TextView status;
    private TextView licStatus;
    private EditText codeBox;

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        SharedPreferences sp = getSharedPreferences("cfg", Context.MODE_PRIVATE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(24));

        TextView title = new TextView(this);
        title.setText("صافرة");
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView note = new TextView(this);
        note.setText("Watches Tazkarti's public match list (no login) and rings when a match for your team appears or changes. It does not book tickets. It cannot know the sale time before Tazkarti publishes any data.");
        note.setPadding(0, dp(8), 0, dp(16));
        root.addView(note);

        TextView l1 = new TextView(this);
        l1.setText("Team (English or Arabic, part of the name is fine). Empty = all teams");
        root.addView(l1);
        teamBox = new EditText(this);
        teamBox.setText(sp.getString("team", "Ahly"));
        teamBox.setSingleLine(true);
        root.addView(teamBox);

        LinearLayout presets = new LinearLayout(this);
        presets.setOrientation(LinearLayout.HORIZONTAL);
        presets.addView(preset("Al Ahly", "Ahly"));
        presets.addView(preset("Zamalek", "Zamalek"));
        presets.addView(preset("All", ""));
        root.addView(presets);

        TextView l2 = new TextView(this);
        l2.setText("Check every (seconds, minimum 120)");
        l2.setPadding(0, dp(12), 0, 0);
        root.addView(l2);
        intervalBox = new EditText(this);
        intervalBox.setInputType(InputType.TYPE_CLASS_NUMBER);
        intervalBox.setText(String.valueOf(sp.getInt("interval", 180)));
        root.addView(intervalBox);

        Button start = new Button(this);
        start.setText("Start watching");
        start.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startWatch(); }
        });
        root.addView(start);

        Button stop = new Button(this);
        stop.setText("Stop");
        stop.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                getSharedPreferences("cfg", Context.MODE_PRIVATE).edit().putBoolean("on", false).apply();
                stopService(new Intent(MainActivity.this, WatchService.class));
                refresh();
            }
        });
        root.addView(stop);

        Button test = new Button(this);
        test.setText("Test alert sound");
        test.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { WatchService.notifyAlert(MainActivity.this, "Test alert", "This is how a ticket alert will look and sound."); }
        });
        root.addView(test);

        TextView lt = new TextView(this);
        lt.setText("\nالاشتراك / Activation");
        lt.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(lt);
        licStatus = new TextView(this);
        root.addView(licStatus);
        codeBox = new EditText(this);
        codeBox.setHint("XXXX-XXXX-XXXX");
        codeBox.setSingleLine(true);
        codeBox.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        root.addView(codeBox);
        Button act = new Button(this);
        act.setText("تفعيل الكود");
        act.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                final String raw = codeBox.getText().toString();
                licStatus.setText("جاري التحقق...");
                new Thread(new Runnable() { public void run() {
                    final String err = License.activate(MainActivity.this, raw);
                    runOnUiThread(new Runnable() { public void run() {
                        if (err != null) { licStatus.setText(err); } else { codeBox.setText(""); refresh(); }
                    } });
                } }).start();
            }
        });
        root.addView(act);

        status = new TextView(this);
        status.setPadding(0, dp(16), 0, 0);
        root.addView(status);

        TextView tip = new TextView(this);
        tip.setText("\nTip: allow notifications, and set battery to Unrestricted for this app, otherwise some phones stop it in the background.");
        root.addView(tip);

        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        setContentView(sv);
    }

    private Button preset(String label, final String value) {
        Button x = new Button(this);
        x.setText(label);
        x.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { teamBox.setText(value); }
        });
        return x;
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
        licStatus.setText(License.statusText(this));
        SharedPreferences sp = getSharedPreferences("cfg", Context.MODE_PRIVATE);
        status.setText(sp.getBoolean("on", false) ? "Status: watching \"" + sp.getString("team", "") + "\"\n" + sp.getString("last", "") : "Status: stopped");
    }

    @Override
    protected void onResume() { super.onResume(); refresh(); }
}
