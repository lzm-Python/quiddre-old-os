package com.quiddre.oldos;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.telephony.SmsManager;
import android.telephony.TelephonyManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Quiddre Old OS 桌面。
 * 一屏 12 个大格子，底部打电话和求助，长按时间进家人设置。
 */
public class HomeActivity extends Activity {

    private static final int REQ_PERM = 100;
    private static final int SOS_SECONDS = 5;

    private Prefs prefs;
    private TtsHelper tts;

    private TextView tvSbTime;
    private TextView tvClock;
    private TextView tvDate;
    private TextView tvBattery;
    private TextView tvCarrier;
    private ProgressBar pbBattery;
    private GridView grid;

    private LinearLayout sosLayer;
    private LinearLayout sosDoneLayer;
    private LinearLayout pinLayer;
    private TextView tvSosNum;
    private TextView tvSosWho;
    private TextView tvPinWarn;
    private View dot1;
    private View dot2;
    private View dot3;
    private View dot4;

    private LinearLayout toastBar;
    private TextView tvToast;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<AppInfo> shown = new ArrayList<AppInfo>();
    private GridAdapter adapter;

    private BroadcastReceiver batteryRx;
    private int sosLeft;
    private String pinInput = "";

    private final Runnable tickClock = new Runnable() {
        @Override
        public void run() {
            updateClock();
            handler.postDelayed(this, 15000);
        }
    };

    private final Runnable tickSos = new Runnable() {
        @Override
        public void run() {
            if (sosLayer.getVisibility() != View.VISIBLE) {
                return;
            }
            sosLeft--;
            if (sosLeft <= 0) {
                showSosDone();
                handler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        doEmergency();
                    }
                }, 700);
                return;
            }
            tvSosNum.setText(String.valueOf(sosLeft));
            handler.postDelayed(this, 1000);
        }
    };

    private final Runnable hideToast = new Runnable() {
        @Override
        public void run() {
            toastBar.setVisibility(View.GONE);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        tts = new TtsHelper(this);

        setContentView(R.layout.activity_home);
        bindViews();
        setupGrid();
        setupButtons();
        setupPinPad();
        askPermissionsIfNeeded();
        maybeShowFirstRunTip();
    }

    private void bindViews() {
        tvSbTime = (TextView) findViewById(R.id.tv_sb_time);
        tvClock = (TextView) findViewById(R.id.tv_clock);
        tvDate = (TextView) findViewById(R.id.tv_date);
        tvBattery = (TextView) findViewById(R.id.tv_battery);
        tvCarrier = (TextView) findViewById(R.id.tv_carrier);
        pbBattery = (ProgressBar) findViewById(R.id.pb_battery);
        grid = (GridView) findViewById(R.id.grid);

        sosLayer = (LinearLayout) findViewById(R.id.sos_layer);
        sosDoneLayer = (LinearLayout) findViewById(R.id.sos_done_layer);
        pinLayer = (LinearLayout) findViewById(R.id.pin_layer);
        tvSosNum = (TextView) findViewById(R.id.tv_sos_num);
        tvSosWho = (TextView) findViewById(R.id.tv_sos_who);
        tvPinWarn = (TextView) findViewById(R.id.tv_pin_warn);
        dot1 = findViewById(R.id.dot1);
        dot2 = findViewById(R.id.dot2);
        dot3 = findViewById(R.id.dot3);
        dot4 = findViewById(R.id.dot4);

        toastBar = (LinearLayout) findViewById(R.id.toast_bar);
        tvToast = (TextView) findViewById(R.id.tv_toast);

        try {
            TelephonyManager tm = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
            String op = tm == null ? "" : tm.getNetworkOperatorName();
            tvCarrier.setText(op == null ? "" : op);
        } catch (Exception ignored) {
        }
    }

    // ---------- 桌面格子 ----------

    private int columnsForScreen() {
        float widthDp = getResources().getDisplayMetrics().widthPixels
                / getResources().getDisplayMetrics().density;
        if (widthDp >= 560f) {
            return 5;
        }
        if (widthDp >= 390f) {
            return 4;
        }
        return 3;
    }

    private int slotCount() {
        return columnsForScreen() * 3;
    }

    private void setupGrid() {
        grid.setNumColumns(columnsForScreen());
        adapter = new GridAdapter();
        grid.setAdapter(adapter);
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < shown.size()) {
                    launchApp(shown.get(position));
                }
            }
        });
        grid.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < shown.size()) {
                    AppInfo a = shown.get(position);
                    tts.speak(a.label);
                    showToast("语音：" + a.label);
                }
                return true;
            }
        });
        reloadApps();
    }

    private void reloadApps() {
        List<AppInfo> all = AppRepo.loadAll(this);
        List<String> selected = prefs.getApps();
        if (selected.isEmpty()) {
            selected = AppRepo.suggest(this, all, slotCount());
            prefs.setApps(selected);
        }
        shown.clear();
        for (String pkg : selected) {
            AppInfo a = AppRepo.find(all, pkg);
            if (a != null) {
                shown.add(a);
            }
        }
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void launchApp(AppInfo a) {
        if (prefs.speakOnTap()) {
            tts.speak(a.label);
            showToast("语音：" + a.label);
        }
        Intent i = new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_LAUNCHER);
        i.setComponent(a.component);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            startActivity(i);
        } catch (Exception e) {
            showToast("这个应用打不开");
        }
    }

    private class GridAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return shown.size();
        }

        @Override
        public Object getItem(int position) {
            return shown.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View v = convertView;
            if (v == null) {
                v = LayoutInflater.from(HomeActivity.this).inflate(R.layout.item_app, parent, false);
            }
            AppInfo a = shown.get(position);
            ImageView iv = (ImageView) v.findViewById(R.id.iv_icon);
            TextView tv = (TextView) v.findViewById(R.id.tv_label);
            iv.setImageDrawable(a.icon);
            if (prefs.showLabel()) {
                tv.setVisibility(View.VISIBLE);
                tv.setText(a.label);
            } else {
                tv.setVisibility(View.GONE);
            }
            return v;
        }
    }

    // ---------- 底部按钮 ----------

    private void setupButtons() {
        findViewById(R.id.btn_call).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showToast("打开拨号盘");
                try {
                    startActivity(new Intent(Intent.ACTION_DIAL));
                } catch (Exception e) {
                    showToast("拨号盘打不开");
                }
            }
        });

        findViewById(R.id.btn_sos).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startSos();
            }
        });

        findViewById(R.id.btn_sos_cancel).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cancelSos();
            }
        });

        findViewById(R.id.btn_sos_hangup).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sosDoneLayer.setVisibility(View.GONE);
            }
        });

        findViewById(R.id.clock_area).setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                openPin();
                return true;
            }
        });
        findViewById(R.id.battery_area).setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                openPin();
                return true;
            }
        });
    }

    // ---------- 求助 ----------

    private void startSos() {
        String num = prefs.getEm1().length() > 0 ? prefs.getEm1() : prefs.getEm2();
        if (num.length() == 0) {
            showToast("还没有设置家人号码");
            return;
        }
        sosLeft = SOS_SECONDS;
        tvSosNum.setText(String.valueOf(sosLeft));
        tvSosWho.setText("第一个号码 · " + num);
        sosDoneLayer.setVisibility(View.GONE);
        sosLayer.setVisibility(View.VISIBLE);
        handler.removeCallbacks(tickSos);
        handler.postDelayed(tickSos, 1000);
    }

    private void cancelSos() {
        handler.removeCallbacks(tickSos);
        sosLayer.setVisibility(View.GONE);
    }

    private void showSosDone() {
        sosLayer.setVisibility(View.GONE);
        sosDoneLayer.setVisibility(View.VISIBLE);
    }

    private void doEmergency() {
        String num = prefs.getEm1().length() > 0 ? prefs.getEm1() : prefs.getEm2();
        String clean = num.replaceAll("[^0-9+]", "");
        if (clean.length() == 0) {
            sosDoneLayer.setVisibility(View.GONE);
            return;
        }
        sendEmergencySms(clean);
        try {
            if (checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + clean)));
            } else {
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + clean)));
            }
        } catch (Exception e) {
            showToast("电话拨不出去");
        }
    }

    private void sendEmergencySms(String num) {
        if (checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        try {
            SimpleDateFormat f = new SimpleDateFormat("MM月dd日 HH:mm", Locale.CHINA);
            String msg = "求助：" + f.format(new Date()) + "，请马上给我打电话。";
            SmsManager.getDefault().sendTextMessage(num, null, msg, null, null);
        } catch (Exception ignored) {
        }
    }

    // ---------- 密码 ----------

    private void setupPinPad() {
        LinearLayout pad = (LinearLayout) findViewById(R.id.pin_pad);
        pad.removeAllViews();
        String[][] rows = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"清空", "0", "进入"}};
        for (String[] row : rows) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (String label : row) {
                Button b = new Button(this);
                b.setText(label);
                b.setTextSize(label.length() > 1 ? 13f : 18f);
                b.setTextColor(Color.parseColor("#16222E"));
                b.setBackgroundResource(R.drawable.bg_key);
                b.setAllCaps(false);
                b.setPadding(0, 0, 0, 0);
                b.setMinHeight(0);
                b.setMinWidth(0);
                if ("进入".equals(label)) {
                    b.setBackgroundResource(R.drawable.bg_btn_green);
                    b.setTextColor(Color.WHITE);
                } else if ("清空".equals(label)) {
                    b.setTextColor(Color.parseColor("#7C8B9A"));
                }
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(46), 1f);
                lp.setMargins(dp(4), dp(4), dp(4), dp(4));
                b.setLayoutParams(lp);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        onKeyPressed(((Button) v).getText().toString());
                    }
                });
                line.addView(b);
            }
            pad.addView(line);
        }
    }

    private void onKeyPressed(String key) {
        if ("清空".equals(key)) {
            pinInput = "";
            paintDots();
            return;
        }
        if ("进入".equals(key)) {
            checkPin();
            return;
        }
        if (pinInput.length() >= 4) {
            return;
        }
        pinInput = pinInput + key;
        paintDots();
        if (pinInput.length() == 4) {
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    checkPin();
                }
            }, 140);
        }
    }

    private void openPin() {
        pinInput = "";
        paintDots();
        tvPinWarn.setText("");
        pinLayer.setVisibility(View.VISIBLE);
    }

    private void paintDots() {
        View[] dots = {dot1, dot2, dot3, dot4};
        for (int i = 0; i < dots.length; i++) {
            dots[i].setBackgroundResource(i < pinInput.length() ? R.drawable.bg_dot_on : R.drawable.bg_dot);
        }
    }

    private void checkPin() {
        if (pinInput.equals(prefs.getPin())) {
            pinInput = "";
            paintDots();
            pinLayer.setVisibility(View.GONE);
            Intent i = new Intent(this, SettingsActivity.class);
            i.putExtra("verified", true);
            startActivity(i);
            return;
        }
        tvPinWarn.setText("密码不对，再试一次");
        pinInput = "";
        paintDots();
    }

    // ---------- 提示 ----------

    private void showToast(String txt) {
        tvToast.setText(txt);
        toastBar.setVisibility(View.VISIBLE);
        handler.removeCallbacks(hideToast);
        handler.postDelayed(hideToast, 1600);
    }

    private void maybeShowFirstRunTip() {
        if (prefs.isTipShown()) {
            return;
        }
        prefs.setTipShown(true);
        new AlertDialog.Builder(this)
                .setTitle("给家里人用的桌面")
                .setMessage("长按左上角的时间进家人设置，默认密码 1234。"
                        + "在设置里挑老人要用的应用、填求助电话。")
                .setPositiveButton("知道了", null)
                .show();
    }

    private void askPermissionsIfNeeded() {
        List<String> need = new ArrayList<String>();
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            need.add(Manifest.permission.CALL_PHONE);
        }
        if (checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            need.add(Manifest.permission.SEND_SMS);
        }
        if (!need.isEmpty()) {
            requestPermissions(need.toArray(new String[0]), REQ_PERM);
        }
    }

    // ---------- 生命周期 ----------

    @Override
    protected void onResume() {
        super.onResume();
        applyFullscreen();
        updateClock();
        handler.removeCallbacks(tickClock);
        handler.post(tickClock);

        sosLayer.setVisibility(View.GONE);
        sosDoneLayer.setVisibility(View.GONE);
        pinLayer.setVisibility(View.GONE);

        batteryRx = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                updateBattery(intent);
            }
        };
        registerReceiver(batteryRx, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        reloadApps();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tickClock);
        handler.removeCallbacks(tickSos);
        if (batteryRx != null) {
            try {
                unregisterReceiver(batteryRx);
            } catch (Exception ignored) {
            }
            batteryRx = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (tts != null) {
            tts.shutdown();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            applyFullscreen();
        }
    }

    @Override
    public void onBackPressed() {
        if (pinLayer.getVisibility() == View.VISIBLE) {
            pinLayer.setVisibility(View.GONE);
            pinInput = "";
            paintDots();
            return;
        }
        if (sosLayer.getVisibility() == View.VISIBLE) {
            cancelSos();
            return;
        }
        if (sosDoneLayer.getVisibility() == View.VISIBLE) {
            sosDoneLayer.setVisibility(View.GONE);
            return;
        }
        // 桌面上按返回不退出
    }

    private void applyFullscreen() {
        View d = getWindow().getDecorView();
        d.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_FULLSCREEN);
    }

    private void updateClock() {
        Date now = new Date();
        String hm = new SimpleDateFormat("HH:mm", Locale.CHINA).format(now);
        tvClock.setText(hm);
        tvSbTime.setText(hm);
        String w = new SimpleDateFormat("EEEE", Locale.CHINA).format(now);
        String md = new SimpleDateFormat("M月d日", Locale.CHINA).format(now);
        tvDate.setText(md + " " + w);
    }

    private void updateBattery(Intent intent) {
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        if (level < 0 || scale <= 0) {
            return;
        }
        int pct = level * 100 / scale;
        tvBattery.setText(pct + "%");
        pbBattery.setProgress(pct);
        tvBattery.setTextColor(pct <= 20 ? Color.parseColor("#D93B3B")
                : Color.parseColor("#5C6B7A"));
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}