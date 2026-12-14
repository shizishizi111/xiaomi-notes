/*
 * Copyright (c) 2010-2011, The MiCode Open Source Community (www.micode.net)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package net.micode.notes.ui;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import net.micode.notes.R;

/**
 * 便签提醒闹钟广播接收器（独立进程 {@code :remote}）。
 * <p>
 * 接收由 {@link android.app.AlarmManager} 触发的定时广播，通过高优先级通知渠道（兼容 Android 8+
 * 后台限制与 Android 12+ {@code FLAG_IMMUTABLE}）及页面跳转引导至 {@link AlarmAlertActivity}。
 */
public class AlarmReceiver extends BroadcastReceiver {
    private static final String TAG = "AlarmReceiver";
    private static final String ALARM_CHANNEL_ID = "minotes_alarm_channel";
    private static final int ALARM_NOTIFICATION_ID = 5234240;

    /**
     * 接收到闹钟广播后发送提醒通知并尝试拉起提醒弹窗 Activity。
     *
     * @param context 广播上下文
     * @param intent  携带便签数据 URI 的闹钟 Intent
     */
    @Override
    public void onReceive(Context context, Intent intent) {
        Intent alertIntent = new Intent(intent);
        alertIntent.setClass(context, AlarmAlertActivity.class);
        alertIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); // 从非 Activity 上下文启动必须附加 NEW_TASK 标志

        postAlarmNotification(context, alertIntent);
        try {
            context.startActivity(alertIntent);
        } catch (RuntimeException e) {
            Log.w(TAG, "Background activity launch blocked; fallback to notification", e);
        }
    }

    /**
     * 发送高优先级提醒通知，确保高版本 Android 后台拦截直接弹窗时用户仍可点击进入。
     *
     * @param context     广播上下文
     * @param alertIntent 跳转至提醒页面的 Intent
     */
    private void postAlarmNotification(Context context, Intent alertIntent) {
        NotificationManager manager = (NotificationManager) context
                .getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    ALARM_CHANNEL_ID,
                    context.getString(R.string.app_name),
                    NotificationManager.IMPORTANCE_HIGH);
            manager.createNotificationChannel(channel);
        }
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                ALARM_NOTIFICATION_ID,
                alertIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(context, ALARM_CHANNEL_ID)
                : new Notification.Builder(context);
        Notification notification = builder
                .setSmallIcon(R.drawable.notification)
                .setContentTitle(context.getString(R.string.app_name))
                .setContentText(context.getString(R.string.set_remind_time_message))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build();
        try {
            manager.notify(ALARM_NOTIFICATION_ID, notification);
        } catch (SecurityException e) {
            Log.w(TAG, "Notification permission not granted", e);
        }
    }
}
