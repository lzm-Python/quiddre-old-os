package com.quiddre.oldos;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 扫描手机上所有可启动的应用 */
public class AppRepo {

    /** 默认推荐顺序：老人最常用的几个，按包名前缀兜住不同厂商的改版 */
    private static final String[] PREFERRED = {
            "com.tencent.mm",
            "com.android.dialer",
            "com.samsung.android.dialer",
            "com.google.android.dialer",
            "com.android.mms",
            "com.samsung.android.messaging",
            "com.google.android.apps.messaging",
            "com.android.camera",
            "com.samsung.android.camera",
            "com.sec.android.app.camera",
            "com.android.gallery3d",
            "com.sec.android.gallery3d",
            "com.google.android.apps.photos",
            "com.android.contacts",
            "com.samsung.android.contacts",
            "com.android.deskclock",
            "com.sec.android.app.clockpackage"
    };

    /** 这些不放进自动推荐，避免老人自己点进去把设置改乱 */
    private static final String[] NEVER_AUTO = {
            "com.android.settings",
            "com.quiddre.oldos"
    };

    public static List<AppInfo> loadAll(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN, null);
        main.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> ris;
        try {
            ris = pm.queryIntentActivities(main, 0);
        } catch (Exception e) {
            ris = new ArrayList<ResolveInfo>();
        }

        Map<String, AppInfo> byPkg = new LinkedHashMap<String, AppInfo>();
        String self = ctx.getPackageName();
        for (ResolveInfo ri : ris) {
            ActivityInfo ai = ri.activityInfo;
            if (ai == null || ai.packageName == null || ai.name == null) {
                continue;
            }
            if (self.equals(ai.packageName)) {
                continue;
            }
            if (byPkg.containsKey(ai.packageName)) {
                continue;
            }
            String label;
            try {
                label = String.valueOf(ai.loadLabel(pm));
            } catch (Exception e) {
                label = ai.packageName;
            }
            AppInfo info = new AppInfo(label, ai.packageName,
                    new ComponentName(ai.packageName, ai.name), ai.loadIcon(pm));
            byPkg.put(ai.packageName, info);
        }

        List<AppInfo> out = new ArrayList<AppInfo>(byPkg.values());
        final Collator collator = Collator.getInstance(Locale.CHINA);
        Collections.sort(out, new Comparator<AppInfo>() {
            @Override
            public int compare(AppInfo a, AppInfo b) {
                int c = collator.compare(a.label, b.label);
                return c != 0 ? c : a.pkg.compareTo(b.pkg);
            }
        });
        return out;
    }

    /** 首次运行时自动铺一屏，覆盖最常见的几个应用，不够的按字母序补齐 */
    public static List<String> suggest(Context ctx, List<AppInfo> all, int slots) {
        List<String> out = new ArrayList<String>();
        for (String prefix : PREFERRED) {
            if (out.size() >= slots) {
                break;
            }
            for (AppInfo a : all) {
                if (out.size() >= slots) {
                    break;
                }
                if (out.contains(a.pkg)) {
                    continue;
                }
                if (a.pkg.equals(prefix) || a.pkg.startsWith(prefix)) {
                    out.add(a.pkg);
                }
            }
        }
        for (AppInfo a : all) {
            if (out.size() >= slots) {
                break;
            }
            if (out.contains(a.pkg) || isNeverAuto(a.pkg)) {
                continue;
            }
            out.add(a.pkg);
        }
        return out;
    }

    public static boolean isNeverAuto(String pkg) {
        for (String n : NEVER_AUTO) {
            if (pkg.equals(n)) {
                return true;
            }
        }
        return false;
    }

    public static AppInfo find(List<AppInfo> all, String pkg) {
        for (AppInfo a : all) {
            if (a.pkg.equals(pkg)) {
                return a;
            }
        }
        return null;
    }
}