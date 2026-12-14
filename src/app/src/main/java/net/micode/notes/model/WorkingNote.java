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

package net.micode.notes.model;

import android.appwidget.AppWidgetManager;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.text.TextUtils;
import android.util.Log;

import net.micode.notes.data.Notes;
import net.micode.notes.data.Notes.CallNote;
import net.micode.notes.data.Notes.DataColumns;
import net.micode.notes.data.Notes.DataConstants;
import net.micode.notes.data.Notes.NoteColumns;
import net.micode.notes.data.Notes.TextNote;
import net.micode.notes.tool.ResourceParser.NoteBgResources;


/**
 * 正在编辑中的便签工作对象（模型层核心聚合类）。
 * <p>
 * 面向编辑页 {@link net.micode.notes.ui.NoteEditActivity} 屏蔽底层 {@link Note} 与数据库游标的细节，
 * 管理便签正文、清单模式、背景色、闹钟提醒、桌面微件绑定及文件夹归属等状态，并通过
 * {@link NoteSettingChangedListener} 向视图层回调状态变更事件。
 */
public class WorkingNote {
    /** 底层增量持久化实体 */
    private Note mNote;
    /** 便签主键 ID（新建未保存前为 0） */
    private long mNoteId;
    /** 便签正文文本 */
    private String mContent;
    /** 编辑模式：0 为普通文本模式，{@link TextNote#MODE_CHECK_LIST} 为清单模式 */
    private int mMode;

    /** 提醒时间戳（毫秒，0 表示未设置提醒） */
    private long mAlertDate;

    /** 最后修改时间戳（毫秒） */
    private long mModifiedDate;

    /** 背景颜色索引 ID */
    private int mBgColorId;

    /** 绑定的桌面微件 ID */
    private int mWidgetId;

    /** 绑定的桌面微件类型 */
    private int mWidgetType;

    /** 所属文件夹 ID */
    private long mFolderId;

    /** Android 上下文 */
    private Context mContext;

    /** 日志标签 */
    private static final String TAG = "WorkingNote";

    /** 标记该便签是否在编辑期被删除，用于阻止销毁时回写 */
    private boolean mIsDeleted;

    /** 便签设置变更监听器（由 UI 层注册） */
    private NoteSettingChangedListener mNoteSettingStatusListener;

    public static final String[] DATA_PROJECTION = new String[] {
            DataColumns.ID,
            DataColumns.CONTENT,
            DataColumns.MIME_TYPE,
            DataColumns.DATA1,
            DataColumns.DATA2,
            DataColumns.DATA3,
            DataColumns.DATA4,
    };

    public static final String[] NOTE_PROJECTION = new String[] {
            NoteColumns.PARENT_ID,
            NoteColumns.ALERTED_DATE,
            NoteColumns.BG_COLOR_ID,
            NoteColumns.WIDGET_ID,
            NoteColumns.WIDGET_TYPE,
            NoteColumns.MODIFIED_DATE
    };

    private static final int DATA_ID_COLUMN = 0;

    private static final int DATA_CONTENT_COLUMN = 1;

    private static final int DATA_MIME_TYPE_COLUMN = 2;

    private static final int DATA_MODE_COLUMN = 3;

    private static final int NOTE_PARENT_ID_COLUMN = 0;

    private static final int NOTE_ALERTED_DATE_COLUMN = 1;

    private static final int NOTE_BG_COLOR_ID_COLUMN = 2;

    private static final int NOTE_WIDGET_ID_COLUMN = 3;

    private static final int NOTE_WIDGET_TYPE_COLUMN = 4;

    private static final int NOTE_MODIFIED_DATE_COLUMN = 5;

    /**
     * 私有构造方法：创建一条尚未落库的新便签工作对象。
     *
     * @param context  Android 上下文
     * @param folderId 所属目标文件夹 ID
     */
    private WorkingNote(Context context, long folderId) {
        mContext = context;
        mAlertDate = 0;
        mModifiedDate = System.currentTimeMillis();
        mFolderId = folderId;
        mNote = new Note();
        mNoteId = 0;
        mIsDeleted = false;
        mMode = 0;
        mWidgetType = Notes.TYPE_WIDGET_INVALIDE;
    }

    /**
     * 私有构造方法：从数据库加载已存在的便签记录。
     *
     * @param context  Android 上下文
     * @param noteId   目标便签主键 ID
     * @param folderId 所属文件夹 ID
     */
    private WorkingNote(Context context, long noteId, long folderId) {
        mContext = context;
        mNoteId = noteId;
        mFolderId = folderId;
        mIsDeleted = false;
        mNote = new Note();
        loadNote();
    }

    /**
     * 从 {@code note} 主表加载便签元信息，随后调用 {@link #loadNoteData()} 加载正文。
     */
    private void loadNote() {
        Cursor cursor = mContext.getContentResolver().query(
                ContentUris.withAppendedId(Notes.CONTENT_NOTE_URI, mNoteId), NOTE_PROJECTION, null,
                null, null);

        if (cursor != null) {
            if (cursor.moveToFirst()) {
                mFolderId = cursor.getLong(NOTE_PARENT_ID_COLUMN);
                mBgColorId = cursor.getInt(NOTE_BG_COLOR_ID_COLUMN);
                mWidgetId = cursor.getInt(NOTE_WIDGET_ID_COLUMN);
                mWidgetType = cursor.getInt(NOTE_WIDGET_TYPE_COLUMN);
                mAlertDate = cursor.getLong(NOTE_ALERTED_DATE_COLUMN);
                mModifiedDate = cursor.getLong(NOTE_MODIFIED_DATE_COLUMN);
            }
            cursor.close();
        } else {
            Log.e(TAG, "No note with id:" + mNoteId);
            throw new IllegalArgumentException("Unable to find note with id " + mNoteId);
        }
        loadNoteData();
    }

    /**
     * 从 {@code data} 表加载该便签的文本正文、清单模式以及通话记录数据行 ID。
     */
    private void loadNoteData() {
        Cursor cursor = mContext.getContentResolver().query(Notes.CONTENT_DATA_URI, DATA_PROJECTION,
                DataColumns.NOTE_ID + "=?", new String[] {
                    String.valueOf(mNoteId)
                }, null);

        if (cursor != null) {
            if (cursor.moveToFirst()) {
                do {
                    String type = cursor.getString(DATA_MIME_TYPE_COLUMN);
                    if (DataConstants.NOTE.equals(type)) {
                        mContent = cursor.getString(DATA_CONTENT_COLUMN);
                        mMode = cursor.getInt(DATA_MODE_COLUMN);
                        mNote.setTextDataId(cursor.getLong(DATA_ID_COLUMN));
                    } else if (DataConstants.CALL_NOTE.equals(type)) {
                        mNote.setCallDataId(cursor.getLong(DATA_ID_COLUMN));
                    } else {
                        Log.d(TAG, "Wrong note type with type:" + type);
                    }
                } while (cursor.moveToNext());
            }
            cursor.close();
        } else {
            Log.e(TAG, "No data with id:" + mNoteId);
            throw new IllegalArgumentException("Unable to find note's data with id " + mNoteId);
        }
    }

    /**
     * 静态工厂方法：创建一个空的新便签工作对象并初始化背景与微件绑定信息。
     *
     * @param context          Android 上下文
     * @param folderId         目标文件夹 ID
     * @param widgetId         微件 ID
     * @param widgetType       微件类型
     * @param defaultBgColorId 默认背景颜色 ID
     * @return 新建的 {@link WorkingNote} 实例
     */
    public static WorkingNote createEmptyNote(Context context, long folderId, int widgetId,
            int widgetType, int defaultBgColorId) {
        WorkingNote note = new WorkingNote(context, folderId);
        note.setBgColorId(defaultBgColorId);
        note.setWidgetId(widgetId);
        note.setWidgetType(widgetType);
        return note;
    }

    /**
     * 静态工厂方法：根据 ID 从本地数据库加载已有便签。
     *
     * @param context Android 上下文
     * @param id      便签主键 ID
     * @return 加载完成的 {@link WorkingNote} 实例
     */
    public static WorkingNote load(Context context, long id) {
        return new WorkingNote(context, id, 0);
    }

    /**
     * 线程安全地保存当前便签；若为首次保存空便签则先分配主键 ID，并按需通知桌面微件刷新。
     *
     * @return 若实际执行了保存则返回 {@code true}，若无需保存或失败则返回 {@code false}
     */
    public synchronized boolean saveNote() {
        if (isWorthSaving()) {
            if (!existInDatabase()) {
                if ((mNoteId = Note.getNewNoteId(mContext, mFolderId)) == 0) {
                    Log.e(TAG, "Create new note fail with id:" + mNoteId);
                    return false;
                }
            }

            mNote.syncNote(mContext, mNoteId); // 提交所有增量修改

            /* 若当前便签关联了桌面微件，通知监听器触发微件内容更新 */
            if (mWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
                    && mWidgetType != Notes.TYPE_WIDGET_INVALIDE
                    && mNoteSettingStatusListener != null) {
                mNoteSettingStatusListener.onWidgetChanged();
            }
            return true;
        } else {
            return false;
        }
    }

    /**
     * 判断当前便签是否已在数据库中分配主键。
     *
     * @return {@code true} 表示已持久化过
     */
    public boolean existInDatabase() {
        return mNoteId > 0;
    }

    /**
     * 判断当前便签是否值得保存（已删除、新建且内容为空、或已有记录无任何改动时均不保存）。
     *
     * @return 是否需要写入数据库
     */
    private boolean isWorthSaving() {
        if (mIsDeleted || (!existInDatabase() && TextUtils.isEmpty(mContent))
                || (existInDatabase() && !mNote.isLocalModified())) {
            return false;
        } else {
            return true;
        }
    }

    /**
     * 注册设置状态变更回调监听器。
     *
     * @param l 监听器实例
     */
    public void setOnSettingStatusChangedListener(NoteSettingChangedListener l) {
        mNoteSettingStatusListener = l;
    }

    /**
     * 更新提醒时间并通知监听器注册或取消系统闹钟。
     *
     * @param date 提醒时间戳（毫秒）
     * @param set  {@code true} 表示开启提醒，{@code false} 表示取消提醒
     */
    public void setAlertDate(long date, boolean set) {
        if (date != mAlertDate) {
            mAlertDate = date;
            mNote.setNoteValue(NoteColumns.ALERTED_DATE, String.valueOf(mAlertDate));
        }
        if (mNoteSettingStatusListener != null) {
            mNoteSettingStatusListener.onClockAlertChanged(date, set);
        }
    }

    /**
     * 标记当前便签为已删除状态，若关联了桌面微件则触发刷新。
     *
     * @param mark 删除标记
     */
    public void markDeleted(boolean mark) {
        mIsDeleted = mark;
        if (mWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
                && mWidgetType != Notes.TYPE_WIDGET_INVALIDE && mNoteSettingStatusListener != null) {
                mNoteSettingStatusListener.onWidgetChanged();
        }
    }

    /**
     * 修改便签背景颜色并通知 UI 立即重绘。
     *
     * @param id 目标背景颜色索引
     */
    public void setBgColorId(int id) {
        if (id != mBgColorId) {
            mBgColorId = id;
            if (mNoteSettingStatusListener != null) {
                mNoteSettingStatusListener.onBackgroundColorChanged();
            }
            mNote.setNoteValue(NoteColumns.BG_COLOR_ID, String.valueOf(id));
        }
    }

    /**
     * 切换普通文本模式与清单模式，并通知编辑界面切换控件布局。
     *
     * @param mode 目标模式值
     */
    public void setCheckListMode(int mode) {
        if (mMode != mode) {
            if (mNoteSettingStatusListener != null) {
                mNoteSettingStatusListener.onCheckListModeChanged(mMode, mode);
            }
            mMode = mode;
            mNote.setTextData(TextNote.MODE, String.valueOf(mMode));
        }
    }

    /**
     * 设置关联桌面微件类型。
     *
     * @param type 微件类型常量
     */
    public void setWidgetType(int type) {
        if (type != mWidgetType) {
            mWidgetType = type;
            mNote.setNoteValue(NoteColumns.WIDGET_TYPE, String.valueOf(mWidgetType));
        }
    }

    /**
     * 设置关联桌面微件 ID。
     *
     * @param id 微件 ID
     */
    public void setWidgetId(int id) {
        if (id != mWidgetId) {
            mWidgetId = id;
            mNote.setNoteValue(NoteColumns.WIDGET_ID, String.valueOf(mWidgetId));
        }
    }

    /**
     * 更新内存中的正文内容并同步标记增量更新。
     *
     * @param text 新的正文文本
     */
    public void setWorkingText(String text) {
        if (!TextUtils.equals(mContent, text)) {
            mContent = text;
            mNote.setTextData(DataColumns.CONTENT, mContent);
        }
    }

    /**
     * 将当前便签转换为通话记录便签，写入电话号码与通话时间并归入通话记录文件夹。
     *
     * @param phoneNumber 对方电话号码
     * @param callDate    通话时间戳
     */
    public void convertToCallNote(String phoneNumber, long callDate) {
        mNote.setCallData(CallNote.CALL_DATE, String.valueOf(callDate));
        mNote.setCallData(CallNote.PHONE_NUMBER, phoneNumber);
        mNote.setNoteValue(NoteColumns.PARENT_ID, String.valueOf(Notes.ID_CALL_RECORD_FOLDER));
    }

    /**
     * 判断当前便签是否设置了有效提醒。
     *
     * @return {@code true} 表示已设置提醒时间
     */
    public boolean hasClockAlert() {
        return (mAlertDate > 0 ? true : false);
    }

    /**
     * 获取当前便签正文。
     *
     * @return 正文字符串
     */
    public String getContent() {
        return mContent;
    }

    /**
     * 获取当前便签提醒时间戳。
     *
     * @return 毫秒时间戳
     */
    public long getAlertDate() {
        return mAlertDate;
    }

    /**
     * 获取最后修改时间戳。
     *
     * @return 毫秒时间戳
     */
    public long getModifiedDate() {
        return mModifiedDate;
    }

    /**
     * 获取编辑区背景 Drawable 资源 ID。
     *
     * @return 背景资源 ID
     */
    public int getBgColorResId() {
        return NoteBgResources.getNoteBgResource(mBgColorId);
    }

    /**
     * 获取背景颜色索引 ID。
     *
     * @return 颜色 ID
     */
    public int getBgColorId() {
        return mBgColorId;
    }

    /**
     * 获取编辑页顶部标题栏背景资源 ID。
     *
     * @return 标题栏背景资源 ID
     */
    public int getTitleBgResId() {
        return NoteBgResources.getNoteTitleBgResource(mBgColorId);
    }

    /**
     * 获取当前清单模式状态值。
     *
     * @return 模式值（0 或 {@link TextNote#MODE_CHECK_LIST}）
     */
    public int getCheckListMode() {
        return mMode;
    }

    /**
     * 获取便签数据库主键 ID。
     *
     * @return 便签 ID
     */
    public long getNoteId() {
        return mNoteId;
    }

    /**
     * 获取所属文件夹 ID。
     *
     * @return 文件夹 ID
     */
    public long getFolderId() {
        return mFolderId;
    }

    /**
     * 获取关联桌面微件 ID。
     *
     * @return 微件 ID
     */
    public int getWidgetId() {
        return mWidgetId;
    }

    /**
     * 获取关联桌面微件类型。
     *
     * @return 微件类型
     */
    public int getWidgetType() {
        return mWidgetType;
    }

    /**
     * 便签属性与状态变更回调接口，由编辑界面实现以响应数据变化。
     */
    public interface NoteSettingChangedListener {
        /**
         * Called when the background color of current note has just changed
         */
        void onBackgroundColorChanged();

        /**
         * Called when user set clock
         */
        void onClockAlertChanged(long date, boolean set);

        /**
         * Call when user create note from widget
         */
        void onWidgetChanged();

        /**
         * Call when switch between check list mode and normal mode
         * @param oldMode is previous mode before change
         * @param newMode is new mode
         */
        void onCheckListModeChanged(int oldMode, int newMode);
    }
}
