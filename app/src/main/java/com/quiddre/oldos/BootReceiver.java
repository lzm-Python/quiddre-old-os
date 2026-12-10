package com.quiddre.oldos;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 开机后把桌面顶起来，Android 8 上有效；新系统由系统自己拉起默认桌面 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            Intent i = new Intent(context, HomeActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(i);
        } catch (Exception ignored) {
            // 新系统限制后台启动界面，忽略即可，默认桌面会被系统自己拉起
        }
    }
}