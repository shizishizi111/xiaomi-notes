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

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * 便签提醒闹钟广播接收器（独立进程 {@code :remote}）。
 * <p>
 * 接收由 {@link android.app.AlarmManager} 触发的定时广播，并将目标组件重定向为
 * {@link AlarmAlertActivity} 以弹出提醒窗口。
 */
public class AlarmReceiver extends BroadcastReceiver {
    /**
     * 接收到闹钟广播后启动提醒弹窗 Activity。
     *
     * @param context 广播上下文
     * @param intent  携带便签数据 URI 的闹钟 Intent
     */
    @Override
    public void onReceive(Context context, Intent intent) {
        intent.setClass(context, AlarmAlertActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); // 从非 Activity 上下文启动必须附加 NEW_TASK 标志
        context.startActivity(intent);
    }
}
