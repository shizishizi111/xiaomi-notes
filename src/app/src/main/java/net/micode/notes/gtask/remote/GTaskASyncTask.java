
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

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.AsyncTask;
import android.os.Build;

import net.micode.notes.R;
import net.micode.notes.ui.NotesListActivity;
import net.micode.notes.ui.NotesPreferenceActivity;


/**
 * Google Tasks 异步同步后台任务类（远程同步服务层）。
 * <p>
 * 继承自 {@link AsyncTask}，在后台线程调用 {@link GTaskManager#sync(Context, GTaskASyncTask)} 执行同步，
 * 在主线程通过通知栏（兼容 Android O+ 通知渠道）与广播实时反馈同步进度与最终结果。
 */
public class GTaskASyncTask extends AsyncTask<Void, String, Integer> {

    /** 同步状态通知的固定通知 ID */
    private static int GTASK_SYNC_NOTIFICATION_ID = 5234235;

    /**
     * 同步完成回调接口，供宿主服务 {@link GTaskSyncService} 清理状态并停止自身。
     */
    public interface OnCompleteListener {
        /** 同步结束（成功、失败或取消）时触发 */
        void onComplete();
    }

    /** 服务或应用上下文 */
    private Context mContext;

    /** 系统通知管理器 */
    private NotificationManager mNotifiManager;

    /** 同步协调管理器 */
    private GTaskManager mTaskManager;

    /** 完成回调监听器 */
    private OnCompleteListener mOnCompleteListener;

    /**
     * 构造方法，初始化上下文、通知管理器及 {@link GTaskManager} 单例。
     *
     * @param context  Android 上下文
     * @param listener 同步完成回调监听器
     */
    public GTaskASyncTask(Context context, OnCompleteListener listener) {
        mContext = context;
        mOnCompleteListener = listener;
        mNotifiManager = (NotificationManager) mContext
                .getSystemService(Context.NOTIFICATION_SERVICE);
        mTaskManager = GTaskManager.getInstance();
    }

    /**
     * 请求取消正在进行的同步任务。
     */
    public void cancelSync() {
        mTaskManager.cancelSync();
    }

    /**
     * 对外暴露的进度发布方法，允许 {@link GTaskManager} 从后台线程推送提示消息。
     *
     * @param message 进度提示字符串
     */
    public void publishProgess(String message) {
        publishProgress(new String[] {
            message
        });
    }

    /** 同步通知渠道 ID（兼容 Android 8.0 及以上系统） */
    private static final String SYNC_CHANNEL_ID = "minotes_sync_channel";

    /**
     * 发送或更新状态栏同步通知（适配 Android 8.0+ NotificationChannel 与 Android 12+ PendingIntent 不可变标志）。
     *
     * @param tickerId 通知提示标题字符串资源 ID
     * @param content  通知正文描述
     */
    private void showNotification(int tickerId, String content) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    SYNC_CHANNEL_ID,
                    mContext.getString(R.string.app_name),
                    NotificationManager.IMPORTANCE_LOW);
            mNotifiManager.createNotificationChannel(channel);
        }
        PendingIntent pendingIntent;
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        if (tickerId != R.string.ticker_success) {
            pendingIntent = PendingIntent.getActivity(mContext, 0, new Intent(mContext,
                    NotesPreferenceActivity.class), flags);

        } else {
            pendingIntent = PendingIntent.getActivity(mContext, 0, new Intent(mContext,
                    NotesListActivity.class), flags);
        }
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(mContext, SYNC_CHANNEL_ID)
                : new Notification.Builder(mContext);
        Notification notification = builder
                .setSmallIcon(R.drawable.notification)
                .setTicker(mContext.getString(tickerId))
                .setContentTitle(mContext.getString(R.string.app_name))
                .setContentText(content)
                .setContentIntent(pendingIntent)
                .setWhen(System.currentTimeMillis())
                .setAutoCancel(true)
                .build();
        mNotifiManager.notify(GTASK_SYNC_NOTIFICATION_ID, notification);
    }

    /**
     * 后台线程入口：推送登录进度并调用 {@link GTaskManager#sync} 执行实际同步流程。
     *
     * @param unused 未使用参数
     * @return 同步结果状态码
     */
    @Override
    protected Integer doInBackground(Void... unused) {
        publishProgess(mContext.getString(R.string.sync_progress_login, NotesPreferenceActivity
                .getSyncAccountName(mContext)));
        return mTaskManager.sync(mContext, this);
    }

    /**
     * 进度更新回调：更新通知栏文本并向设置页发送同步进度广播。
     *
     * @param progress 进度消息数组
     */
    @Override
    protected void onProgressUpdate(String... progress) {
        showNotification(R.string.ticker_syncing, progress[0]);
        if (mContext instanceof GTaskSyncService) {
            ((GTaskSyncService) mContext).sendBroadcast(progress[0]);
        }
    }

    /**
     * 同步结束回调：根据返回状态码展示最终通知并异步触发 {@link OnCompleteListener}。
     *
     * @param result 同步结果状态码
     */
    @Override
    protected void onPostExecute(Integer result) {
        if (result == GTaskManager.STATE_SUCCESS) {
            showNotification(R.string.ticker_success, mContext.getString(
                    R.string.success_sync_account, mTaskManager.getSyncAccount()));
            NotesPreferenceActivity.setLastSyncTime(mContext, System.currentTimeMillis());
        } else if (result == GTaskManager.STATE_NETWORK_ERROR) {
            showNotification(R.string.ticker_fail, mContext.getString(R.string.error_sync_network));
        } else if (result == GTaskManager.STATE_INTERNAL_ERROR) {
            showNotification(R.string.ticker_fail, mContext.getString(R.string.error_sync_internal));
        } else if (result == GTaskManager.STATE_SYNC_CANCELLED) {
            showNotification(R.string.ticker_cancel, mContext
                    .getString(R.string.error_sync_cancelled));
        }
        if (mOnCompleteListener != null) {
            new Thread(new Runnable() {

                public void run() {
                    mOnCompleteListener.onComplete();
                }
            }).start();
        }
    }
}
