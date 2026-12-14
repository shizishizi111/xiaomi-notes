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

package net.micode.notes.gtask.remote;

import android.app.Activity;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.IBinder;

/**
 * Google Tasks 后台同步服务类（Android Service 组件）。
 * <p>
 * 负责托管 {@link GTaskASyncTask} 的生命周期，响应启动同步与取消同步指令，
 * 在内存紧张时主动取消同步，并通过广播 {@link #GTASK_SERVICE_BROADCAST_NAME}
 * 向界面层实时通知同步状态与进度文本。
 */
public class GTaskSyncService extends Service {
    /** Intent Extra 键名：同步控制动作类型 */
    public final static String ACTION_STRING_NAME = "sync_action_type";

    /** 动作类型：开始同步 */
    public final static int ACTION_START_SYNC = 0;

    /** 动作类型：取消同步 */
    public final static int ACTION_CANCEL_SYNC = 1;

    /** 动作类型：无效指令 */
    public final static int ACTION_INVALID = 2;

    /** 同步进度广播 Action 名称 */
    public final static String GTASK_SERVICE_BROADCAST_NAME = "net.micode.notes.gtask.remote.gtask_sync_service";

    /** 广播 Extra 键名：当前是否正在同步 */
    public final static String GTASK_SERVICE_BROADCAST_IS_SYNCING = "isSyncing";

    /** 广播 Extra 键名：同步进度描述文本 */
    public final static String GTASK_SERVICE_BROADCAST_PROGRESS_MSG = "progressMsg";

    /** 当前运行中的异步同步任务实例 */
    private static GTaskASyncTask mSyncTask = null;

    /** 最近一次同步进度文本缓存 */
    private static String mSyncProgress = "";

    /**
     * 若当前无进行中的同步任务，则创建 {@link GTaskASyncTask} 并启动执行。
     */
    private void startSync() {
        if (mSyncTask == null) {
            mSyncTask = new GTaskASyncTask(this, new GTaskASyncTask.OnCompleteListener() {
                public void onComplete() {
                    mSyncTask = null;
                    sendBroadcast("");
                    stopSelf(); // 同步结束后自动销毁服务释放资源
                }
            });
            sendBroadcast("");
            mSyncTask.execute();
        }
    }

    /**
     * 请求取消正在运行的异步同步任务。
     */
    private void cancelSync() {
        if (mSyncTask != null) {
            mSyncTask.cancelSync();
        }
    }

    /**
     * 服务创建回调，重置任务引用。
     */
    @Override
    public void onCreate() {
        mSyncTask = null;
    }

    /**
     * 处理启动指令，根据 {@link #ACTION_STRING_NAME} 分发启动或取消同步操作。
     *
     * @param intent  启动 Intent
     * @param flags   启动标志
     * @param startId 启动请求 ID
     * @return 服务重启策略标志
     */
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Bundle bundle = intent.getExtras();
        if (bundle != null && bundle.containsKey(ACTION_STRING_NAME)) {
            switch (bundle.getInt(ACTION_STRING_NAME, ACTION_INVALID)) {
                case ACTION_START_SYNC:
                    startSync();
                    break;
                case ACTION_CANCEL_SYNC:
                    cancelSync();
                    break;
                default:
                    break;
            }
            return START_STICKY;
        }
        return super.onStartCommand(intent, flags, startId);
    }

    /**
     * 系统内存不足回调：主动取消当前同步任务以避免后台资源耗尽。
     */
    @Override
    public void onLowMemory() {
        if (mSyncTask != null) {
            mSyncTask.cancelSync();
        }
    }

    /**
     * 不提供跨进程 Binder 绑定，直接返回 {@code null}。
     *
     * @param intent 绑定 Intent
     * @return 始终返回 {@code null}
     */
    public IBinder onBind(Intent intent) {
        return null;
    }

    /**
     * 发送同步状态与进度广播，供界面刷新进度文字。
     *
     * @param msg 最新进度描述信息
     */
    public void sendBroadcast(String msg) {
        mSyncProgress = msg;
        Intent intent = new Intent(GTASK_SERVICE_BROADCAST_NAME);
        intent.putExtra(GTASK_SERVICE_BROADCAST_IS_SYNCING, mSyncTask != null);
        intent.putExtra(GTASK_SERVICE_BROADCAST_PROGRESS_MSG, msg);
        sendBroadcast(intent);
    }

    /**
     * 静态便捷方法：绑定宿主 Activity 上下文并启动同步服务。
     *
     * @param activity 触发同步的 Activity
     */
    public static void startSync(Activity activity) {
        GTaskManager.getInstance().setActivityContext(activity);
        Intent intent = new Intent(activity, GTaskSyncService.class);
        intent.putExtra(GTaskSyncService.ACTION_STRING_NAME, GTaskSyncService.ACTION_START_SYNC);
        activity.startService(intent);
    }

    /**
     * 静态便捷方法：向正在运行的服务发送取消同步指令。
     *
     * @param context Android 上下文
     */
    public static void cancelSync(Context context) {
        Intent intent = new Intent(context, GTaskSyncService.class);
        intent.putExtra(GTaskSyncService.ACTION_STRING_NAME, GTaskSyncService.ACTION_CANCEL_SYNC);
        context.startService(intent);
    }

    /**
     * 判断当前是否正在执行同步。
     *
     * @return {@code true} 表示正在同步
     */
    public static boolean isSyncing() {
        return mSyncTask != null;
    }

    /**
     * 获取当前缓存的同步进度消息。
     *
     * @return 进度文本
     */
    public static String getProgressString() {
        return mSyncProgress;
    }
}
