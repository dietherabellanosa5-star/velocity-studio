package com.velocity.remoteassistant;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    private static final int REQUEST_CODE = 4102;
    private TextView connection, permission, detail;

    private final Shizuku.OnRequestPermissionResultListener permissionListener =
        (requestCode, grantResult) -> {
            if (requestCode == REQUEST_CODE) {
                refreshStatus();
                Toast.makeText(this, grantResult == PackageManager.PERMISSION_GRANTED
                    ? "Shizuku permission granted" : "Shizuku permission denied",
                    Toast.LENGTH_SHORT).show();
            }
        };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(12, 14, 18));
        getWindow().setNavigationBarColor(Color.rgb(12, 14, 18));
        Shizuku.addRequestPermissionResultListener(permissionListener);
        buildInterface();
        refreshStatus();
    }

    private void buildInterface() {
        int bg = Color.rgb(12, 14, 18), panel = Color.rgb(25, 28, 34);
        int white = Color.rgb(245, 246, 248), muted = Color.rgb(155, 163, 175);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(bg);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(28), dp(22), dp(28));
        scroll.addView(root);
        setContentView(scroll);

        TextView brand = text("VELOCITY  /  SYSTEMS", 12, muted, true);
        root.addView(brand);
        TextView title = text("Remote Assistant", 28, white, true);
        LinearLayout.LayoutParams titleParams = params(-1, -2);
        titleParams.topMargin = dp(12);
        root.addView(title, titleParams);
        TextView subtitle = text("Device management and approved automation", 14, muted, false);
        root.addView(subtitle);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setBackgroundColor(panel);
        LinearLayout.LayoutParams cardParams = params(-1, -2);
        cardParams.topMargin = dp(28);
        root.addView(card, cardParams);

        card.addView(text("SHIZUKU CONNECTION", 11, muted, true));
        connection = text("Checking service…", 20, white, true);
        LinearLayout.LayoutParams cp = params(-1, -2); cp.topMargin = dp(10);
        card.addView(connection, cp);
        permission = text("Permission: not checked", 14, muted, false);
        LinearLayout.LayoutParams pp = params(-1, -2); pp.topMargin = dp(8);
        card.addView(permission, pp);
        detail = text("Shizuku must be started and authorized by you.", 13, muted, false);
        LinearLayout.LayoutParams dp = params(-1, -2); dp.topMargin = dp(10);
        card.addView(detail, dp);

        Button refresh = button("Refresh connection");
        card.addView(refresh, buttonParams());
        refresh.setOnClickListener(v -> refreshStatus());

        Button authorize = button("Request Shizuku permission");
        LinearLayout.LayoutParams ap = buttonParams(); ap.topMargin = dp(10);
        card.addView(authorize, ap);
        authorize.setOnClickListener(v -> requestShizukuPermission());

        TextView section = text("TOOLS", 11, muted, true);
        LinearLayout.LayoutParams sp = params(-1, -2); sp.topMargin = dp(28);
        root.addView(section, sp);
        addTool(root, "Device overview", "Connection and permission status only");
        addTool(root, "Approved file operations", "Planned — requires explicit confirmation");
        addTool(root, "Build monitor", "Planned — GitHub integration not connected");
        addTool(root, "Activity log", "Local action history");

        TextView footer = text("SECURE BY DESIGN  •  NO HIDDEN ACCESS", 10, muted, true);
        LinearLayout.LayoutParams fp = params(-1, -2); fp.topMargin = dp(28);
        root.addView(footer, fp);
    }

    private void addTool(LinearLayout root, String heading, String sub) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setPadding(dp(16), dp(14), dp(16), dp(14));
        item.setBackgroundColor(Color.rgb(25, 28, 34));
        LinearLayout.LayoutParams p = params(-1, -2); p.topMargin = dp(9);
        root.addView(item, p);
        item.addView(text(heading, 15, Color.WHITE, true));
        TextView note = text(sub, 12, Color.rgb(155, 163, 175), false);
        LinearLayout.LayoutParams np = params(-1, -2); np.topMargin = dp(5);
        item.addView(note, np);
    }

    private void refreshStatus() {
        boolean running = Shizuku.pingBinder();
        connection.setText(running ? "Service connected" : "Service not running");
        connection.setTextColor(running ? Color.rgb(116, 208, 151) : Color.rgb(245, 176, 82));
        if (!running) {
            permission.setText("Permission: unavailable");
            detail.setText("Open Shizuku, start its service, then return here.");
        } else {
            int result = Shizuku.checkSelfPermission();
            permission.setText(result == android.content.pm.PackageManager.PERMISSION_GRANTED
                ? "Permission: granted" : "Permission: not granted");
            detail.setText(result == android.content.pm.PackageManager.PERMISSION_GRANTED
                ? "Shizuku access is authorized. Privileged tools are not enabled in this initial build."
                : "Request permission below. Android will show the authorization prompt.");
        }
    }

    private void requestShizukuPermission() {
        if (!Shizuku.pingBinder()) {
            Toast.makeText(this, "Start Shizuku first", Toast.LENGTH_LONG).show();
            return;
        }
        if (Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            refreshStatus();
            return;
        }
        Shizuku.requestPermission(REQUEST_CODE);
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(170, 38, 48)));
        return b;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private LinearLayout.LayoutParams params(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }
    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams p = params(-1, -2); p.topMargin = dp(14); return p;
    }
    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener);
        super.onDestroy();
    }
}
