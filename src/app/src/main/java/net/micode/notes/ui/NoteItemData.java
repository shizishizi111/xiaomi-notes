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

import android.content.Context;
import android.database.Cursor;
import android.text.TextUtils;

import net.micode.notes.data.Contact;
import net.micode.notes.data.Notes;
import net.micode.notes.data.Notes.NoteColumns;
import net.micode.notes.tool.DataUtils;


/**
 * 便签列表条目视图数据模型（UI 视图模型层）。
 * <p>
 * 负责从 {@link Cursor} 提取单行便签或文件夹的所有展示属性（ID、摘要、修改时间、背景色、
 * 提醒状态、通话记录联系人解析），并根据游标前后记录类型计算该条目的分组位置标记
 *（首条、末条、单条、紧跟文件夹后的首条/唯一条），供 {@link NotesListItem} 选取圆角或直角背景。
 */
public class NoteItemData {
    /** 便签列表查询使用的列投影 */
    static final String [] PROJECTION = new String [] {
        NoteColumns.ID,
        NoteColumns.ALERTED_DATE,
        NoteColumns.BG_COLOR_ID,
        NoteColumns.CREATED_DATE,
        NoteColumns.HAS_ATTACHMENT,
        NoteColumns.MODIFIED_DATE,
        NoteColumns.NOTES_COUNT,
        NoteColumns.PARENT_ID,
        NoteColumns.SNIPPET,
        NoteColumns.TYPE,
        NoteColumns.WIDGET_ID,
        NoteColumns.WIDGET_TYPE,
    };

    /** 各投影字段列索引常量 */
    private static final int ID_COLUMN                    = 0;
    private static final int ALERTED_DATE_COLUMN          = 1;
    private static final int BG_COLOR_ID_COLUMN           = 2;
    private static final int CREATED_DATE_COLUMN          = 3;
    private static final int HAS_ATTACHMENT_COLUMN        = 4;
    private static final int MODIFIED_DATE_COLUMN         = 5;
    private static final int NOTES_COUNT_COLUMN           = 6;
    private static final int PARENT_ID_COLUMN             = 7;
    private static final int SNIPPET_COLUMN               = 8;
    private static final int TYPE_COLUMN                  = 9;
    private static final int WIDGET_ID_COLUMN             = 10;
    private static final int WIDGET_TYPE_COLUMN           = 11;

    private long mId;
    private long mAlertDate;
    private int mBgColorId;
    private long mCreatedDate;
    private boolean mHasAttachment;
    private long mModifiedDate;
    private int mNotesCount;
    private long mParentId;
    private String mSnippet;
    private int mType;
    private int mWidgetId;
    private int mWidgetType;
    /** 通话便签关联的联系人名称或号码 */
    private String mName;
    /** 通话便签关联电话号码 */
    private String mPhoneNumber;

    /** 列表位置与圆角计算标志位 */
    private boolean mIsLastItem;
    private boolean mIsFirstItem;
    private boolean mIsOnlyOneItem;
    private boolean mIsOneNoteFollowingFolder;
    private boolean mIsMultiNotesFollowingFolder;

    /**
     * 构造方法：从当前游标位置读取属性并计算列表分组位置标志。
     *
     * @param context Android 上下文
     * @param cursor  已定位到目标行的游标
     */
    public NoteItemData(Context context, Cursor cursor) {
        mId = cursor.getLong(ID_COLUMN);
        mAlertDate = cursor.getLong(ALERTED_DATE_COLUMN);
        mBgColorId = cursor.getInt(BG_COLOR_ID_COLUMN);
        mCreatedDate = cursor.getLong(CREATED_DATE_COLUMN);
        mHasAttachment = (cursor.getInt(HAS_ATTACHMENT_COLUMN) > 0) ? true : false;
        mModifiedDate = cursor.getLong(MODIFIED_DATE_COLUMN);
        mNotesCount = cursor.getInt(NOTES_COUNT_COLUMN);
        mParentId = cursor.getLong(PARENT_ID_COLUMN);
        mSnippet = cursor.getString(SNIPPET_COLUMN);
        // 列表预览中剥离清单勾选标记字符
        mSnippet = mSnippet.replace(NoteEditActivity.TAG_CHECKED, "").replace(
                NoteEditActivity.TAG_UNCHECKED, "");
        mType = cursor.getInt(TYPE_COLUMN);
        mWidgetId = cursor.getInt(WIDGET_ID_COLUMN);
        mWidgetType = cursor.getInt(WIDGET_TYPE_COLUMN);

        /* 若位于通话记录文件夹内，则检索电话号码并匹配系统通讯录姓名 */
        mPhoneNumber = "";
        if (mParentId == Notes.ID_CALL_RECORD_FOLDER) {
            mPhoneNumber = DataUtils.getCallNumberByNoteId(context.getContentResolver(), mId);
            if (!TextUtils.isEmpty(mPhoneNumber)) {
                mName = Contact.getContact(context, mPhoneNumber);
                if (mName == null) {
                    mName = mPhoneNumber;
                }
            }
        }

        if (mName == null) {
            mName = "";
        }
        checkPostion(cursor);
    }

    /**
     * 检测当前条目在列表及文件夹分组中的相对位置，决定列表项背景圆角样式。
     *
     * @param cursor 数据库游标
     */
    private void checkPostion(Cursor cursor) {
        mIsLastItem = cursor.isLast() ? true : false;
        mIsFirstItem = cursor.isFirst() ? true : false;
        mIsOnlyOneItem = (cursor.getCount() == 1);
        mIsMultiNotesFollowingFolder = false;
        mIsOneNoteFollowingFolder = false;

        /* 若当前是紧跟在文件夹后的第一条便签，区分其后是否还有更多便签以选用顶部圆角或全圆角 */
        if (mType == Notes.TYPE_NOTE && !mIsFirstItem) {
            int position = cursor.getPosition();
            if (cursor.moveToPrevious()) {
                if (cursor.getInt(TYPE_COLUMN) == Notes.TYPE_FOLDER
                        || cursor.getInt(TYPE_COLUMN) == Notes.TYPE_SYSTEM) {
                    if (cursor.getCount() > (position + 1)) {
                        mIsMultiNotesFollowingFolder = true;
                    } else {
                        mIsOneNoteFollowingFolder = true;
                    }
                }
                if (!cursor.moveToNext()) {
                    throw new IllegalStateException("cursor move to previous but can't move back");
                }
            }
        }
    }

    /** 是否为文件夹后唯一一条便签 */
    public boolean isOneFollowingFolder() {
        return mIsOneNoteFollowingFolder;
    }

    /** 是否为文件夹后多条便签的首条 */
    public boolean isMultiFollowingFolder() {
        return mIsMultiNotesFollowingFolder;
    }

    /** 是否为列表最后一条 */
    public boolean isLast() {
        return mIsLastItem;
    }

    /** 获取通话联系人显示名称 */
    public String getCallName() {
        return mName;
    }

    /** 是否为列表第一条 */
    public boolean isFirst() {
        return mIsFirstItem;
    }

    /** 列表是否仅有一条记录 */
    public boolean isSingle() {
        return mIsOnlyOneItem;
    }

    /** 获取记录主键 ID */
    public long getId() {
        return mId;
    }

    /** 获取提醒时间戳 */
    public long getAlertDate() {
        return mAlertDate;
    }

    /** 获取创建时间戳 */
    public long getCreatedDate() {
        return mCreatedDate;
    }

    /** 是否包含附件 */
    public boolean hasAttachment() {
        return mHasAttachment;
    }

    /** 获取最后修改时间戳 */
    public long getModifiedDate() {
        return mModifiedDate;
    }

    /** 获取背景颜色索引 ID */
    public int getBgColorId() {
        return mBgColorId;
    }

    /** 获取父文件夹 ID */
    public long getParentId() {
        return mParentId;
    }

    /** 获取文件夹内便签总数 */
    public int getNotesCount() {
        return mNotesCount;
    }

    /** 获取所属文件夹 ID（同 {@link #getParentId()}） */
    public long getFolderId () {
        return mParentId;
    }

    /** 获取节点类型 */
    public int getType() {
        return mType;
    }

    /** 获取绑定桌面微件类型 */
    public int getWidgetType() {
        return mWidgetType;
    }

    /** 获取绑定桌面微件 ID */
    public int getWidgetId() {
        return mWidgetId;
    }

    /** 获取去除清单标签后的摘要文本 */
    public String getSnippet() {
        return mSnippet;
    }

    /** 是否设置了闹钟提醒 */
    public boolean hasAlert() {
        return (mAlertDate > 0);
    }

    /** 是否为通话记录便签 */
    public boolean isCallRecord() {
        return (mParentId == Notes.ID_CALL_RECORD_FOLDER && !TextUtils.isEmpty(mPhoneNumber));
    }

    /**
     * 静态辅助方法：直接从游标当前行读取节点类型。
     *
     * @param cursor 列表游标
     * @return 节点类型常量
     */
    public static int getNoteType(Cursor cursor) {
        return cursor.getInt(TYPE_COLUMN);
    }
}
