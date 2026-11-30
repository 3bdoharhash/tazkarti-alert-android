package com.abdo.tazkartialert;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Full-screen alert page opened from the notification. */
public class AlertActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color_BG());
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(Ui.dp(this, 24), Ui.dp(this, 40), Ui.dp(this, 24), Ui.dp(this, 32));
        WhistleView w = new WhistleView(this, 1);
        root.addView(w, new LinearLayout.LayoutParams(-1, 0, 1.3f));
        TextView t = Ui.text(this, "تنبيه!", 32, Ui.GREEN, true);
        t.setGravity(Gravity.CENTER);
        root.addView(t, new LinearLayout.LayoutParams(-1, -2));
        String msg = getIntent().getStringExtra("text");
        TextView m = Ui.text(this, msg == null ? "في تحديث على مباراة" : msg, 16, Ui.TEXT, false);
        m.setGravity(Gravity.CENTER);
        m.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 24));
        root.addView(m, new LinearLayout.LayoutParams(-1, -2));
        TextView open = Ui.button(this, "افتح تذكرتي", true);
        root.addView(open, new LinearLayout.LayoutParams(-1, -2));
        TextView close = Ui.button(this, "إغلاق", false);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
        cl.topMargin = Ui.dp(this, 8);
        root.addView(close, cl);
        open.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://tazkarti.com"))); finish(); }
        });
        close.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
        setContentView(root);
        Ui.fadeIn(m, 150);
        Ui.fadeIn(open, 300);
        Ui.fadeIn(close, 380);
    }

    private static int Color_BG() { return 0xFF07130D; }
}
