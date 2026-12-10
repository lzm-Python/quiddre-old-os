package com.quiddre.oldos;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * 全部配置都放在一个 SharedPreferences 里，没有数据库，方便备份和迁移。
 */
public class Prefs {

    private static final String NAME = "elderhome";
    private static final String K_PIN = "pin";
    private static final String K_SETUP = "setup_done";
    private static final String K_APPS = "apps";
    private static final String K_EM1 = "em1";
    private static final String K_EM2 = "em2";
    private static final String K_LABEL = "show_label";
    private static final String K_SPEAK = "speak_on_tap";
    private static final String K_TIP = "tip_shown";

    private final SharedPreferences sp;

    public Prefs(Context c) {
        sp = c.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public String getPin() {
        return sp.getString(K_PIN, "1234");
    }

    public void setPin(String pin) {
        sp.edit().putString(K_PIN, pin).apply();
    }

    public boolean isSetupDone() {
        return sp.getBoolean(K_SETUP, false);
    }

    public void setSetupDone(boolean v) {
        sp.edit().putBoolean(K_SETUP, v).apply();
    }

    public boolean isTipShown() {
        return sp.getBoolean(K_TIP, false);
    }

    public void setTipShown(boolean v) {
        sp.edit().putBoolean(K_TIP, v).apply();
    }

    public List<String> getApps() {
        List<String> out = new ArrayList<String>();
        String raw = sp.getString(K_APPS, "");
        if (raw.length() == 0) {
            return out;
        }
        for (String s : raw.split("\n")) {
            if (s != null && s.length() > 0 && !out.contains(s)) {
                out.add(s);
            }
        }
        return out;
    }

    public void setApps(List<String> pkgs) {
        StringBuilder sb = new StringBuilder();
        for (String p : pkgs) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(p);
        }
        sp.edit().putString(K_APPS, sb.toString()).apply();
    }

    public String getEm1() {
        return sp.getString(K_EM1, "");
    }

    public String getEm2() {
        return sp.getString(K_EM2, "");
    }

    public void setEmergency(String a, String b) {
        sp.edit().putString(K_EM1, a == null ? "" : a.trim())
                .putString(K_EM2, b == null ? "" : b.trim()).apply();
    }

    public boolean showLabel() {
        return sp.getBoolean(K_LABEL, false);
    }

    public void setShowLabel(boolean v) {
        sp.edit().putBoolean(K_LABEL, v).apply();
    }

    public boolean speakOnTap() {
        return sp.getBoolean(K_SPEAK, false);
    }

    public void setSpeakOnTap(boolean v) {
        sp.edit().putBoolean(K_SPEAK, v).apply();
    }
}