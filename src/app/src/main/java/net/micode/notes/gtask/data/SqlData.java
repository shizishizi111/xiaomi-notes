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

package net.micode.notes.gtask.data;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.util.Log;

import net.micode.notes.data.Notes;
import net.micode.notes.data.Notes.DataColumns;
import net.micode.notes.data.Notes.DataConstants;
import net.micode.notes.data.Notes.NoteColumns;
import net.micode.notes.data.NotesDatabaseHelper.TABLE;
import net.micode.notes.gtask.exception.ActionFailureException;

import org.json.JSONException;
import org.json.JSONObject;


/**
 * 同步专用 {@code data} 表行映射实体（同步数据层）。
 * <p>
 * 负责在同步过程中完成单条便签扩展数据（文本/通话属性）在 SQLite 游标与 JSON 对象之间的相互转换，
 * 追踪字段差分变化，并支持带版本号乐观锁校验的原子提交。
 */
public class SqlData {
    /** 日志标签 */
    private static final String TAG = SqlData.class.getSimpleName();

    /** 无效行 ID 占位值 */
    private static final int INVALID_ID = -99999;

    /** 查询 {@code data} 表同步字段的列投影 */
    public static final String[] PROJECTION_DATA = new String[] {
            DataColumns.ID, DataColumns.MIME_TYPE, DataColumns.CONTENT, DataColumns.DATA1,
            DataColumns.DATA3
    };

    /** 投影列索引：数据行 ID */
    public static final int DATA_ID_COLUMN = 0;

    /** 投影列索引：MIME 类型 */
    public static final int DATA_MIME_TYPE_COLUMN = 1;

    /** 投影列索引：正文内容 */
    public static final int DATA_CONTENT_COLUMN = 2;

    /** 投影列索引：整型附加列 DATA1（如清单模式/通话日期） */
    public static final int DATA_CONTENT_DATA_1_COLUMN = 3;

    /** 投影列索引：文本附加列 DATA3（如电话号码） */
    public static final int DATA_CONTENT_DATA_3_COLUMN = 4;

    /** ContentResolver 引用 */
    private ContentResolver mContentResolver;

    /** 是否为待新建的记录 */
    private boolean mIsCreate;

    /** 数据行主键 ID */
    private long mDataId;

    /** MIME 类型 */
    private String mDataMimeType;

    /** 文本正文内容 */
    private String mDataContent;

    /** 扩展整型字段 DATA1 */
    private long mDataContentData1;

    /** 扩展文本字段 DATA3 */
    private String mDataContentData3;

    /** 记录本次发生变化的列值差分集合 */
    private ContentValues mDiffDataValues;

    /**
     * 构造方法：创建一个待插入数据库的新 {@link SqlData} 实例。
     *
     * @param context Android 上下文
     */
    public SqlData(Context context) {
        mContentResolver = context.getContentResolver();
        mIsCreate = true;
        mDataId = INVALID_ID;
        mDataMimeType = DataConstants.NOTE;
        mDataContent = "";
        mDataContentData1 = 0;
        mDataContentData3 = "";
        mDiffDataValues = new ContentValues();
    }

    /**
     * 构造方法：从已有数据库游标当前行加载 {@link SqlData}。
     *
     * @param context Android 上下文
     * @param c       已定位到目标行的游标
     */
    public SqlData(Context context, Cursor c) {
        mContentResolver = context.getContentResolver();
        mIsCreate = false;
        loadFromCursor(c);
        mDiffDataValues = new ContentValues();
    }

    /**
     * 从数据库游标读取各列字段值到内存成员。
     *
     * @param c 数据库游标
     */
    private void loadFromCursor(Cursor c) {
        mDataId = c.getLong(DATA_ID_COLUMN);
        mDataMimeType = c.getString(DATA_MIME_TYPE_COLUMN);
        mDataContent = c.getString(DATA_CONTENT_COLUMN);
        mDataContentData1 = c.getLong(DATA_CONTENT_DATA_1_COLUMN);
        mDataContentData3 = c.getString(DATA_CONTENT_DATA_3_COLUMN);
    }

    /**
     * 使用远端 JSON 同步数据更新内存属性，并将存在差异的字段写入 {@link #mDiffDataValues}。
     *
     * @param js 包含单条 data 字段的 JSON 对象
     * @throws JSONException JSON 解析异常
     */
    public void setContent(JSONObject js) throws JSONException {
        /* 逐字段比对新旧值，仅将有变化的列加入增量更新集合 */
        long dataId = js.has(DataColumns.ID) ? js.getLong(DataColumns.ID) : INVALID_ID;
        if (mIsCreate || mDataId != dataId) {
            mDiffDataValues.put(DataColumns.ID, dataId);
        }
        mDataId = dataId;

        String dataMimeType = js.has(DataColumns.MIME_TYPE) ? js.getString(DataColumns.MIME_TYPE)
                : DataConstants.NOTE;
        if (mIsCreate || !mDataMimeType.equals(dataMimeType)) {
            mDiffDataValues.put(DataColumns.MIME_TYPE, dataMimeType);
        }
        mDataMimeType = dataMimeType;

        String dataContent = js.has(DataColumns.CONTENT) ? js.getString(DataColumns.CONTENT) : "";
        if (mIsCreate || !mDataContent.equals(dataContent)) {
            mDiffDataValues.put(DataColumns.CONTENT, dataContent);
        }
        mDataContent = dataContent;

        long dataContentData1 = js.has(DataColumns.DATA1) ? js.getLong(DataColumns.DATA1) : 0;
        if (mIsCreate || mDataContentData1 != dataContentData1) {
            mDiffDataValues.put(DataColumns.DATA1, dataContentData1);
        }
        mDataContentData1 = dataContentData1;

        String dataContentData3 = js.has(DataColumns.DATA3) ? js.getString(DataColumns.DATA3) : "";
        if (mIsCreate || !mDataContentData3.equals(dataContentData3)) {
            mDiffDataValues.put(DataColumns.DATA3, dataContentData3);
        }
        mDataContentData3 = dataContentData3;
    }

    /**
     * 将当前内存中的数据项序列化为 JSON 对象，用于封装远程同步元数据。
     *
     * @return JSON 对象；若记录尚未落库则返回 {@code null}
     * @throws JSONException JSON 构建异常
     */
    public JSONObject getContent() throws JSONException {
        if (mIsCreate) {
            Log.e(TAG, "it seems that we haven't created this in database yet");
            return null;
        }
        JSONObject js = new JSONObject();
        js.put(DataColumns.ID, mDataId);
        js.put(DataColumns.MIME_TYPE, mDataMimeType);
        js.put(DataColumns.CONTENT, mDataContent);
        js.put(DataColumns.DATA1, mDataContentData1);
        js.put(DataColumns.DATA3, mDataContentData3);
        return js;
    }

    /**
     * 将差分变更提交到本地 SQLite 数据库（支持可选的版本号乐观锁校验，防止同步期间覆盖用户编辑）。
     *
     * @param noteId          所属便签 ID
     * @param validateVersion 是否启用主表版本号一致性校验
     * @param version         期望的主表版本号
     */
    public void commit(long noteId, boolean validateVersion, long version) {

        if (mIsCreate) {
            // 避免携带无效占位 ID 插入，交由 SQLite 自增主键生成
            if (mDataId == INVALID_ID && mDiffDataValues.containsKey(DataColumns.ID)) {
                mDiffDataValues.remove(DataColumns.ID);
            }

            mDiffDataValues.put(DataColumns.NOTE_ID, noteId);
            Uri uri = mContentResolver.insert(Notes.CONTENT_DATA_URI, mDiffDataValues);
            try {
                mDataId = Long.valueOf(uri.getPathSegments().get(1));
            } catch (NumberFormatException e) {
                Log.e(TAG, "Get note id error :" + e.toString());
                throw new ActionFailureException("create note failed");
            }
        } else {
            if (mDiffDataValues.size() > 0) {
                int result = 0;
                if (!validateVersion) {
                    result = mContentResolver.update(ContentUris.withAppendedId(
                            Notes.CONTENT_DATA_URI, mDataId), mDiffDataValues, null, null);
                } else {
                    // 通过子查询校验主表 version 未被并发修改后再更新
                    result = mContentResolver.update(ContentUris.withAppendedId(
                            Notes.CONTENT_DATA_URI, mDataId), mDiffDataValues,
                            " ? in (SELECT " + NoteColumns.ID + " FROM " + TABLE.NOTE
                                    + " WHERE " + NoteColumns.VERSION + "=?)", new String[] {
                                    String.valueOf(noteId), String.valueOf(version)
                            });
                }
                if (result == 0) {
                    Log.w(TAG, "there is no update. maybe user updates note when syncing");
                }
            }
        }

        mDiffDataValues.clear();
        mIsCreate = false;
    }

    /**
     * 获取当前数据行主键 ID。
     *
     * @return 数据行 ID
     */
    public long getId() {
        return mDataId;
    }
}
