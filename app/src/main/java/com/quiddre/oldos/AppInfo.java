package com.quiddre.oldos;

import android.content.ComponentName;
import android.graphics.drawable.Drawable;

/** 桌面上的一个格子 */
public class AppInfo {

    public final String label;
    public final String pkg;
    public final ComponentName component;
    public final Drawable icon;

    public AppInfo(String label, String pkg, ComponentName component, Drawable icon) {
        this.label = label;
        this.pkg = pkg;
        this.component = component;
        this.icon = icon;
    }
}