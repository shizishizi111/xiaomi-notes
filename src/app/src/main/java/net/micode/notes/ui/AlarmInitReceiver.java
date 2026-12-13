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

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.util.Log;

import net.micode.notes.data.Notes;
import net.micode.notes.data.Notes.NoteColumns;


/**
 * 开机广播接收器（用于恢复便签定时提醒）。
 * <p>
 * 监听系统 {@code BOOT_COMPLETED} 广播，在设备重启后从本地数据库查询所有尚未触发的未来提醒便签，
 * 并逐一通过 {@link AlarmManager} 重新注册到系统闹钟服务中。
 */
public class AlarmInitReceiver extends BroadcastReceiver {
    /** 日志标签 */
    private static final String TAG = "AlarmInitReceiver";

    /** 查询未过期提醒记录的列投影 */
    private static final String [] PROJECTION = new String [] {
        NoteColumns.ID,
        NoteColumns.ALERTED_DATE
    };

    /** 投影列索引：便签 ID */
    private static final int COLUMN_ID                = 0;
    /** 投影列索引：提醒时间戳 */
    private static final int COLUMN_ALERTED_DATE      = 1;

    /**
     * 接收到开机完成广播后查询数据库并重建所有有效提醒闹钟。
     *
     * @param context 广播上下文
     * @param intent  接收到的广播 Intent
     */
    @Override
    public void onReceive(Context context, Intent intent) {
        long currentDate = System.currentTimeMillis();
        // 仅筛选提醒时间晚于当前时刻的普通便签
        Cursor c = context.getContentResolver().query(Notes.CONTENT_NOTE_URI,
                PROJECTION,
                NoteColumns.ALERTED_DATE + ">? AND " + NoteColumns.TYPE + "=" + Notes.TYPE_NOTE,
                new String[] { String.valueOf(currentDate) },
                null);

        if (c != null) {
            if (c.moveToFirst()) {
                do {
                    long alertDate = c.getLong(COLUMN_ALERTED_DATE);
                    Intent sender = new Intent(context, AlarmReceiver.class);
                    sender.setData(ContentUris.withAppendedId(Notes.CONTENT_NOTE_URI, c.getLong(COLUMN_ID)));
                    PendingIntent pendingIntent = PendingIntent.getBroadcast(context, 0, sender,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                    AlarmManager alermManager = (AlarmManager) context
                            .getSystemService(Context.ALARM_SERVICE);
                    if (alermManager != null) {
                        try {
                            alermManager.set(AlarmManager.RTC_WAKEUP, alertDate, pendingIntent);
                        } catch (SecurityException e) {
                            Log.w(TAG, "Failed to reschedule alarm due to missing permission", e);
                        }
                    }
                } while (c.moveToNext());
            }
            c.close();
        }
    }
}
