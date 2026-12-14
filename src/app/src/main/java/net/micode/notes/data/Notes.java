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

package net.micode.notes.data;

import android.net.Uri;
/**
 * 小米便签数据契约类（数据层核心定义）。
 * <p>
 * 集中定义了 ContentProvider 的授权标识 {@link #AUTHORITY}、内容 URI（{@link #CONTENT_NOTE_URI}、
 * {@link #CONTENT_DATA_URI}）、节点类型常量、系统保留文件夹 ID、Intent 传参键名，以及
 * {@code note} 表和 {@code data} 表的字段规范（{@link NoteColumns}、{@link DataColumns}、
 * {@link TextNote}、{@link CallNote}）。
 */
public class Notes {
    /** ContentProvider 授权域名 */
    public static final String AUTHORITY = "micode_notes";
    /** 日志标签 */
    public static final String TAG = "Notes";
    /** 节点类型：普通便签 */
    public static final int TYPE_NOTE     = 0;
    /** 节点类型：用户文件夹 */
    public static final int TYPE_FOLDER   = 1;
    /** 节点类型：系统内置文件夹 */
    public static final int TYPE_SYSTEM   = 2;

    /**
     * 以下为系统内置文件夹的保留 ID（非正数，不允许用户删除）：
     * {@link Notes#ID_ROOT_FOLDER} 表示根默认文件夹；
     * {@link Notes#ID_TEMPARAY_FOLDER} 表示移动便签时使用的临时中转文件夹；
     * {@link Notes#ID_CALL_RECORD_FOLDER} 表示通话录音/通话便签专用文件夹；
     * {@link Notes#ID_TRASH_FOLER} 表示回收站文件夹。
     */
    public static final int ID_ROOT_FOLDER = 0;
    public static final int ID_TEMPARAY_FOLDER = -1;
    public static final int ID_CALL_RECORD_FOLDER = -2;
    public static final int ID_TRASH_FOLER = -3;

    /** Intent 传递提醒时间戳的键名 */
    public static final String INTENT_EXTRA_ALERT_DATE = "net.micode.notes.alert_date";
    /** Intent 传递背景颜色 ID 的键名 */
    public static final String INTENT_EXTRA_BACKGROUND_ID = "net.micode.notes.background_color_id";
    /** Intent 传递桌面微件 ID 的键名 */
    public static final String INTENT_EXTRA_WIDGET_ID = "net.micode.notes.widget_id";
    /** Intent 传递桌面微件类型的键名 */
    public static final String INTENT_EXTRA_WIDGET_TYPE = "net.micode.notes.widget_type";
    /** Intent 传递所属文件夹 ID 的键名 */
    public static final String INTENT_EXTRA_FOLDER_ID = "net.micode.notes.folder_id";
    /** Intent 传递通话日期的键名 */
    public static final String INTENT_EXTRA_CALL_DATE = "net.micode.notes.call_date";

    /** 微件类型：无效 */
    public static final int TYPE_WIDGET_INVALIDE      = -1;
    /** 微件类型：2x2 桌面小部件 */
    public static final int TYPE_WIDGET_2X            = 0;
    /** 微件类型：4x4 桌面小部件 */
    public static final int TYPE_WIDGET_4X            = 1;

    /**
     * 便签数据项的 MIME 类型常量集合。
     */
    public static class DataConstants {
        /** 普通文本/清单便签数据项 MIME 类型 */
        public static final String NOTE = TextNote.CONTENT_ITEM_TYPE;
        /** 通话便签数据项 MIME 类型 */
        public static final String CALL_NOTE = CallNote.CONTENT_ITEM_TYPE;
    }

    /**
     * Uri to query all notes and folders
     */
    public static final Uri CONTENT_NOTE_URI = Uri.parse("content://" + AUTHORITY + "/note");

    /**
     * Uri to query data
     */
    public static final Uri CONTENT_DATA_URI = Uri.parse("content://" + AUTHORITY + "/data");

    /**
     * {@code note} 表列定义接口，描述每条便签或文件夹记录的元数据字段。
     */
    public interface NoteColumns {
        /**
         * The unique ID for a row
         * <P> Type: INTEGER (long) </P>
         */
        public static final String ID = "_id";

        /**
         * The parent's id for note or folder
         * <P> Type: INTEGER (long) </P>
         */
        public static final String PARENT_ID = "parent_id";

        /**
         * Created data for note or folder
         * <P> Type: INTEGER (long) </P>
         */
        public static final String CREATED_DATE = "created_date";

        /**
         * Latest modified date
         * <P> Type: INTEGER (long) </P>
         */
        public static final String MODIFIED_DATE = "modified_date";


        /**
         * Alert date
         * <P> Type: INTEGER (long) </P>
         */
        public static final String ALERTED_DATE = "alert_date";

        /**
         * Folder's name or text content of note
         * <P> Type: TEXT </P>
         */
        public static final String SNIPPET = "snippet";

        /**
         * Note's widget id
         * <P> Type: INTEGER (long) </P>
         */
        public static final String WIDGET_ID = "widget_id";

        /**
         * Note's widget type
         * <P> Type: INTEGER (long) </P>
         */
        public static final String WIDGET_TYPE = "widget_type";

        /**
         * Note's background color's id
         * <P> Type: INTEGER (long) </P>
         */
        public static final String BG_COLOR_ID = "bg_color_id";

        /**
         * For text note, it doesn't has attachment, for multi-media
         * note, it has at least one attachment
         * <P> Type: INTEGER </P>
         */
        public static final String HAS_ATTACHMENT = "has_attachment";

        /**
         * Folder's count of notes
         * <P> Type: INTEGER (long) </P>
         */
        public static final String NOTES_COUNT = "notes_count";

        /**
         * The file type: folder or note
         * <P> Type: INTEGER </P>
         */
        public static final String TYPE = "type";

        /**
         * The last sync id
         * <P> Type: INTEGER (long) </P>
         */
        public static final String SYNC_ID = "sync_id";

        /**
         * Sign to indicate local modified or not
         * <P> Type: INTEGER </P>
         */
        public static final String LOCAL_MODIFIED = "local_modified";

        /**
         * Original parent id before moving into temporary folder
         * <P> Type : INTEGER </P>
         */
        public static final String ORIGIN_PARENT_ID = "origin_parent_id";

        /**
         * The gtask id
         * <P> Type : TEXT </P>
         */
        public static final String GTASK_ID = "gtask_id";

        /**
         * The version code
         * <P> Type : INTEGER (long) </P>
         */
        public static final String VERSION = "version";
    }

    /**
     * {@code data} 表列定义接口，采用类似通讯录的通用键值扩展结构存储便签正文及附加数据。
     */
    public interface DataColumns {
        /**
         * The unique ID for a row
         * <P> Type: INTEGER (long) </P>
         */
        public static final String ID = "_id";

        /**
         * The MIME type of the item represented by this row.
         * <P> Type: Text </P>
         */
        public static final String MIME_TYPE = "mime_type";

        /**
         * The reference id to note that this data belongs to
         * <P> Type: INTEGER (long) </P>
         */
        public static final String NOTE_ID = "note_id";

        /**
         * Created data for note or folder
         * <P> Type: INTEGER (long) </P>
         */
        public static final String CREATED_DATE = "created_date";

        /**
         * Latest modified date
         * <P> Type: INTEGER (long) </P>
         */
        public static final String MODIFIED_DATE = "modified_date";

        /**
         * Data's content
         * <P> Type: TEXT </P>
         */
        public static final String CONTENT = "content";


        /**
         * Generic data column, the meaning is {@link #MIMETYPE} specific, used for
         * integer data type
         * <P> Type: INTEGER </P>
         */
        public static final String DATA1 = "data1";

        /**
         * Generic data column, the meaning is {@link #MIMETYPE} specific, used for
         * integer data type
         * <P> Type: INTEGER </P>
         */
        public static final String DATA2 = "data2";

        /**
         * Generic data column, the meaning is {@link #MIMETYPE} specific, used for
         * TEXT data type
         * <P> Type: TEXT </P>
         */
        public static final String DATA3 = "data3";

        /**
         * Generic data column, the meaning is {@link #MIMETYPE} specific, used for
         * TEXT data type
         * <P> Type: TEXT </P>
         */
        public static final String DATA4 = "data4";

        /**
         * Generic data column, the meaning is {@link #MIMETYPE} specific, used for
         * TEXT data type
         * <P> Type: TEXT </P>
         */
        public static final String DATA5 = "data5";
    }

    /**
     * 文本便签数据项定义类，扩展自 {@link DataColumns}，支持普通文本与勾选清单两种模式。
     */
    public static final class TextNote implements DataColumns {
        /**
         * 清单模式标识列（映射到 {@link DataColumns#DATA1}）：
         * 1 表示清单模式（CheckList），0 表示普通文本模式。
         */
        public static final String MODE = DATA1;

        /** 清单模式枚举值 */
        public static final int MODE_CHECK_LIST = 1;

        /** 文本便签目录 MIME 类型 */
        public static final String CONTENT_TYPE = "vnd.android.cursor.dir/text_note";

        /** 单条文本便签 MIME 类型 */
        public static final String CONTENT_ITEM_TYPE = "vnd.android.cursor.item/text_note";

        /** 文本便签内容 URI */
        public static final Uri CONTENT_URI = Uri.parse("content://" + AUTHORITY + "/text_note");
    }

    /**
     * 通话便签数据项定义类，扩展自 {@link DataColumns}，记录关联的通话时间与电话号码。
     */
    public static final class CallNote implements DataColumns {
        /** 通话时间戳列（映射到 {@link DataColumns#DATA1}，INTEGER 类型） */
        public static final String CALL_DATE = DATA1;

        /** 关联电话号码列（映射到 {@link DataColumns#DATA3}，TEXT 类型） */
        public static final String PHONE_NUMBER = DATA3;

        /** 通话便签目录 MIME 类型 */
        public static final String CONTENT_TYPE = "vnd.android.cursor.dir/call_note";

        /** 单条通话便签 MIME 类型 */
        public static final String CONTENT_ITEM_TYPE = "vnd.android.cursor.item/call_note";

        /** 通话便签内容 URI */
        public static final Uri CONTENT_URI = Uri.parse("content://" + AUTHORITY + "/call_note");
    }
}
