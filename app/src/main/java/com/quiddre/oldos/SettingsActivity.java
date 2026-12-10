package com.quiddre.oldos;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 家人设置：求助电话、显示方式、桌面应用、密码、保存 */
public class SettingsActivity extends Activity {

    private Prefs prefs;
    private LinearLayout content;
    private EditText etEm1;
    private EditText etEm2;
    private Switch swLabel;
    private Switch swSpeak;
    private TextView tvPickNote;

    private List<AppInfo> allApps = new ArrayList<AppInfo>();
    private final Set<String> selected = new LinkedHashSet<String>();
    private int maxSlots;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);

        boolean verified = getIntent().getBooleanExtra("verified", false) || !prefs.isSetupDone();
        if (!verified) {
            askPinAndFinish();
            return;
        }

        setContentView(R.layout.activity_settings);
        content = (LinearLayout) findViewById(R.id.content);
        maxSlots = columnsForScreen() * 3;

        allApps = AppRepo.loadAll(this);
        selected.addAll(prefs.getApps());

        buildEmergencyCard();
        buildDisplayCard();
        buildAppCard();
        buildPasswordCard();
        buildSaveCard();

        findViewById(R.id.btn_close).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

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

    // ---------- 求助电话 ----------

    private void buildEmergencyCard() {
        LinearLayout card = newCard("求助电话");
        etEm1 = addField(card, "第一", prefs.getEm1());
        etEm2 = addField(card, "第二", prefs.getEm2());
        addNote(card, "点红色求助按钮，5 秒后打第一个号码，同时发短信");
        content.addView(card);
    }

    // ---------- 显示方式 ----------

    private void buildDisplayCard() {
        LinearLayout card = newCard("显示方式");
        swLabel = addSwitchRow(card, "图标下面显示名字", prefs.showLabel());
        swSpeak = addSwitchRow(card, "点开应用时念出名字", prefs.speakOnTap());
        content.addView(card);
    }

    // ---------- 桌面应用 ----------

    private void buildAppCard() {
        LinearLayout card = newCard("桌面放哪些应用");
        tvPickNote = new TextView(this);
        tvPickNote.setTextColor(Color.parseColor("#93A2B1"));
        tvPickNote.setTextSize(11f);
        tvPickNote.setPadding(0, dp(2), 0, dp(6));
        card.addView(tvPickNote);

        for (final AppInfo a : allApps) {
            View row = LayoutInflater.from(this).inflate(R.layout.item_app_check, card, false);
            ((ImageView) row.findViewById(R.id.iv_icon)).setImageDrawable(a.icon);
            ((TextView) row.findViewById(R.id.tv_label)).setText(a.label);
            final CheckBox cb = (CheckBox) row.findViewById(R.id.cb);
            cb.setChecked(selected.contains(a.pkg));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (selected.contains(a.pkg)) {
                        if (selected.size() <= 4) {
                            toast("至少留 4 个");
                            return;
                        }
                        selected.remove(a.pkg);
                        cb.setChecked(false);
                    } else {
                        if (selected.size() >= maxSlots) {
                            toast("最多只能放 " + maxSlots + " 个");
                            return;
                        }
                        selected.add(a.pkg);
                        cb.setChecked(true);
                    }
                    updatePickNote();
                }
            });
            card.addView(row);
        }
        updatePickNote();
        content.addView(card);
    }

    private void updatePickNote() {
        if (tvPickNote != null) {
            tvPickNote.setText("已选 " + selected.size() + " 个，最多 " + maxSlots + " 个，按勾选顺序排");
        }
    }

    // ---------- 密码 ----------

    private void buildPasswordCard() {
        LinearLayout card = newCard("设置密码");
        addNote(card, "默认 1234，建议改成只有家里人知道的四位数字");

        Button btn = new Button(this);
        btn.setText("修改密码");
        btn.setTextSize(14f);
        btn.setAllCaps(false);
        btn.setTextColor(Color.parseColor("#16222E"));
        btn.setBackgroundResource(R.drawable.bg_field);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        lp.topMargin = dp(6);
        btn.setLayoutParams(lp);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                changePin();
            }
        });
        card.addView(btn);
        content.addView(card);
    }

    // ---------- 保存 ----------

    private void buildSaveCard() {
        LinearLayout card = newCard("保存");
        addNote(card, "改完点这里，桌面立刻按新设置生效");

        Button save = new Button(this);
        save.setText("保存设置");
        save.setTextSize(15f);
        save.setAllCaps(false);
        save.setTextColor(Color.WHITE);
        save.setBackgroundResource(R.drawable.bg_btn_green);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50));
        lp.topMargin = dp(6);
        save.setLayoutParams(lp);
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });
        card.addView(save);

        TextView home = new TextView(this);
        home.setText("设为默认桌面");
        home.setTextColor(Color.parseColor("#2E9E5B"));
        home.setTextSize(13f);
        home.setGravity(Gravity.CENTER);
        home.setPadding(0, dp(14), 0, dp(2));
        home.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openHomePicker();
            }
        });
        card.addView(home);
        content.addView(card);
    }

    // ---------- 组件工具 ----------

    private LinearLayout newCard(String title) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        card.setLayoutParams(lp);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(13.5f);
        t.setTextColor(Color.parseColor("#16222E"));
        t.setGravity(Gravity.START);
        t.setPadding(0, 0, 0, dp(8));
        card.addView(t);
        return card;
    }

    private EditText addField(LinearLayout parent, String label, String value) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setBackgroundResource(R.drawable.bg_field);
        box.setPadding(dp(12), dp(9), dp(12), dp(9));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.bottomMargin = dp(9);
        box.setLayoutParams(blp);

        TextView tag = new TextView(this);
        tag.setText(label);
        tag.setTextColor(Color.parseColor("#7C8B9A"));
        tag.setTextSize(12f);
        tag.setPadding(0, 0, dp(10), 0);
        box.addView(tag);

        EditText et = new EditText(this);
        et.setText(value);
        et.setTextSize(15f);
        et.setTextColor(Color.parseColor("#16222E"));
        et.setBackground(null);
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_PHONE);
        et.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        et.setLayoutParams(elp);
        box.addView(et);

        parent.addView(box);
        return et;
    }

    private Switch addSwitchRow(LinearLayout parent, String text, boolean checked) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));

        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13.5f);
        tv.setTextColor(Color.parseColor("#22303D"));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tv.setLayoutParams(tlp);
        row.addView(tv);

        Switch sw = new Switch(this);
        sw.setChecked(checked);
        row.addView(sw);

        parent.addView(row);
        return sw;
    }

    private void addNote(LinearLayout card, String text) {
        TextView note = new TextView(this);
        note.setText(text);
        note.setTextColor(Color.parseColor("#93A2B1"));
        note.setTextSize(11f);
        note.setLineSpacing(dp(3), 1f);
        note.setPadding(0, dp(2), 0, dp(4));
        card.addView(note);
    }

    // ---------- 动作 ----------

    private void changePin() {
        final EditText et = new EditText(this);
        et.setHint("新密码，4 到 8 位数字");
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        new AlertDialog.Builder(this)
                .setTitle("修改密码")
                .setView(et)
                .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        String p = et.getText().toString().trim();
                        if (p.length() < 4 || p.length() > 8) {
                            toast("密码要 4 到 8 位");
                            return;
                        }
                        prefs.setPin(p);
                        toast("密码已改");
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void save() {
        List<String> list = new ArrayList<String>(selected);
        prefs.setApps(list);
        prefs.setEmergency(etEm1.getText().toString(), etEm2.getText().toString());
        prefs.setShowLabel(swLabel.isChecked());
        prefs.setSpeakOnTap(swSpeak.isChecked());
        prefs.setSetupDone(true);
        toast("已保存");
        finish();
    }

    private void openHomePicker() {
        try {
            startActivity(new Intent(android.provider.Settings.ACTION_HOME_SETTINGS));
        } catch (Exception e) {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_HOME);
            try {
                startActivity(Intent.createChooser(i, "选择默认桌面"));
            } catch (Exception ignored) {
            }
        }
    }

    private void askPinAndFinish() {
        final EditText et = new EditText(this);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        et.setHint("密码");
        new AlertDialog.Builder(this)
                .setTitle("请输入密码")
                .setView(et)
                .setCancelable(false)
                .setPositiveButton("进入", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        if (et.getText().toString().trim().equals(prefs.getPin())) {
                            Intent i = new Intent(SettingsActivity.this, SettingsActivity.class);
                            i.putExtra("verified", true);
                            startActivity(i);
                        }
                        finish();
                    }
                })
                .setNegativeButton("退出", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        finish();
                    }
                })
                .show();
    }

    private void toast(String txt) {
        Toast.makeText(this, txt, Toast.LENGTH_SHORT).show();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}