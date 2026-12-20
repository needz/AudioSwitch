package local.audioswitch;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.Date;
import java.text.DateFormat;

public final class MainActivity extends Activity {
    private static final int ACCENT=0xff8fa8c8, FOCUS=0xff3b5b8a, SOFT=0xff9aa3b2, INK=0xffe6e9ef;
    private TextView heading, detail, note, current, fallback, timeline;
    private Button toggle, sync;
    private int dp(int n) { return Math.round(n*getResources().getDisplayMetrics().density); }
    private GradientDrawable shape(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color); bg.setCornerRadius(dp(radius)); return bg;
    }
    private LinearLayout group(int direction) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(direction); l.setGravity(Gravity.CENTER_VERTICAL); return l;
    }
    private TextView line(LinearLayout parent, String title, int size, int color, int top) {
        TextView t = new TextView(this);
        t.setText(title); t.setTextSize(size); t.setTextColor(color);
        t.setPadding(0,dp(top),0,0);
        if (size >= 22 || size <= 13) t.setTypeface(Typeface.create("sans-serif-medium",0));
        if (size <= 13) t.setLetterSpacing(0.10f);
        parent.addView(t); return t;
    }
    private void style(Button b, boolean focus) {
        b.setBackground(shape(focus ? FOCUS : 0xff232833, 28));
        b.setTextColor(INK);
    }
    private Button button(LinearLayout parent, String label) {
        Button b = new Button(this); b.setAllCaps(false); b.setText(label); b.setTextSize(16);
        b.setFocusable(true); b.setPadding(dp(20),0,dp(20),0);
        b.setOnFocusChangeListener((v,f) -> style(b,f)); style(b,false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2,dp(49));
        lp.rightMargin=dp(12); parent.addView(b,lp); return b;
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = group(0);
        root.setBackgroundColor(0xff111419);
        root.setPadding(dp(62),dp(26),dp(62),dp(26));
        LinearLayout left=group(1), right=group(1);
        root.addView(left,new LinearLayout.LayoutParams(0,-2,1.3f));
        right.setBackground(shape(0xff1b1f27,24));
        right.setPadding(dp(29),dp(32),dp(29),dp(32));
        root.addView(right,new LinearLayout.LayoutParams(0,-2,1f));
        line(left,"AUDIOSWITCH",14,ACCENT,0).setLetterSpacing(.18f);
        heading=line(left,"",38,INK,13);
        detail=line(left,"",17,SOFT,10);
        detail.setLineSpacing(dp(2),1);
        LinearLayout actions=group(0); actions.setPadding(0,dp(32),0,0);
        left.addView(actions);
        toggle=button(actions,"Pause"); sync=button(actions,"Sync now");
        note=line(left,"",14,SOFT,20);
        line(right,"TV AUDIO OUTPUT",12,ACCENT,0);
        current=line(right,"",26,INK,7);
        View divider=new View(this); divider.setBackgroundColor(0xff2a303c);
        LinearLayout.LayoutParams rule=new LinearLayout.LayoutParams(-1,dp(1));
        rule.setMargins(0,dp(22),0,dp(21)); right.addView(divider,rule);
        line(right,"WHEN CONNECTED",12,SOFT,0);
        line(right,"Any Bluetooth audio",20,INK,4);
        line(right,"WHEN DISCONNECTED",12,SOFT,19);
        fallback=line(right,"Previous TV output",20,INK,4);
        timeline=line(right,"",14,ACCENT,23);
        toggle.setOnClickListener(v -> { Router.enable(this,!Router.enabled(this)); refresh(); });
        sync.setOnClickListener(v -> { Router.sync(this,"Manual sync",() -> {}); refresh(); });
        setContentView(root); refresh(); toggle.requestFocus();
        if (state == null && !Router.prefs(this).getBoolean("started", false) && Router.allowed(this)) {
            Router.prefs(this).edit().putBoolean("started",true).apply();
            Router.sync(this,"First start",() -> {});
        }
    }
    private final Runnable tick = new Runnable() {
        public void run() { refresh(); current.postDelayed(this,1000); }
    };
    @Override protected void onResume() { super.onResume(); tick.run(); }
    @Override protected void onPause() { current.removeCallbacks(tick); super.onPause(); }
    private void refresh() {
        boolean ok=Router.allowed(this), on=Router.enabled(this);
        heading.setText(!ok ? "Setup needed" : on ? "Switching is on" : "Switching paused");
        detail.setText(!ok ? "Grant Nearby devices and secure settings\naccess with ADB to finish setup." :
            on ? "Audio follows any connected Bluetooth\naudio device. You can close this screen." :
                 "Your TV will keep its current output\nuntil you change it or resume switching.");
        toggle.setText(on ? "Pause" : "Resume");
        toggle.setEnabled(ok); sync.setVisibility(ok && on ? View.VISIBLE : View.GONE);
        note.setText("Runs on this TV  ·  No network access");
        current.setText(Router.label(Router.output(this)));
        SharedPreferences p=Router.prefs(this);
        int prev=p.getInt("prev",-1);
        fallback.setText(prev > 0 && !Policy.isBluetooth(prev) ? "Previous  ·  "+Router.label(prev) : "Previous TV output");
        long time=p.getLong("time",0);
        timeline.setText(time == 0 ? "Waiting for Bluetooth audio" :
            DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(time))+"  ·  "+p.getString("last",""));
    }
}
