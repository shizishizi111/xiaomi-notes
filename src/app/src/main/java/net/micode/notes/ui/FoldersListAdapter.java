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
import android.view.View;
import android.view.ViewGroup;
import android.widget.CursorAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;

import net.micode.notes.R;
import net.micode.notes.data.Notes;
import net.micode.notes.data.Notes.NoteColumns;


/**
 * 目标文件夹选择列表适配器（UI 适配器层）。
 * <p>
 * 继承自 {@link CursorAdapter}，在用户批量移动或单条移动便签时弹出文件夹选择弹窗，
 * 负责将数据库中的文件夹游标绑定到 {@link FolderListItem} 视图，并对根默认文件夹显示友好名称。
 */
public class FoldersListAdapter extends CursorAdapter {
    /** 查询目标文件夹列表所需的列投影 */
    public static final String [] PROJECTION = {
        NoteColumns.ID,
        NoteColumns.SNIPPET
    };

    /** 投影列索引：文件夹 ID */
    public static final int ID_COLUMN   = 0;
    /** 投影列索引：文件夹名称 */
    public static final int NAME_COLUMN = 1;

    /**
     * 构造方法。
     *
     * @param context Android 上下文
     * @param c       文件夹数据库游标
     */
    public FoldersListAdapter(Context context, Cursor c) {
        super(context, c);
    }

    /**
     * 创建新的文件夹列表行视图。
     *
     * @param context Android 上下文
     * @param cursor  数据库游标
     * @param parent  父视图容器
     * @return 新建的 {@link FolderListItem}
     */
    @Override
    public View newView(Context context, Cursor cursor, ViewGroup parent) {
        return new FolderListItem(context);
    }

    /**
     * 将游标当前行的文件夹名称绑定到行视图（根文件夹映射为“上级文件夹”文本）。
     *
     * @param view    目标行视图
     * @param context Android 上下文
     * @param cursor  当前行游标
     */
    @Override
    public void bindView(View view, Context context, Cursor cursor) {
        if (view instanceof FolderListItem) {
            String folderName = (cursor.getLong(ID_COLUMN) == Notes.ID_ROOT_FOLDER) ? context
                    .getString(R.string.menu_move_parent_folder) : cursor.getString(NAME_COLUMN);
            ((FolderListItem) view).bind(folderName);
        }
    }

    /**
     * 获取指定位置项对应的展示文件夹名称。
     *
     * @param context  Android 上下文
     * @param position 列表项索引
     * @return 文件夹显示名称
     */
    public String getFolderName(Context context, int position) {
        Cursor cursor = (Cursor) getItem(position);
        return (cursor.getLong(ID_COLUMN) == Notes.ID_ROOT_FOLDER) ? context
                .getString(R.string.menu_move_parent_folder) : cursor.getString(NAME_COLUMN);
    }

    /**
     * 单行文件夹视图容器，加载 {@code folder_list_item.xml} 布局。
     */
    private class FolderListItem extends LinearLayout {
        /** 文件夹名称文本控件 */
        private TextView mName;

        /**
         * 构造方法，加载布局并绑定名称控件。
         *
         * @param context Android 上下文
         */
        public FolderListItem(Context context) {
            super(context);
            inflate(context, R.layout.folder_list_item, this);
            mName = (TextView) findViewById(R.id.tv_folder_name);
        }

        /**
         * 设置显示的文件夹名称。
         *
         * @param name 名称文本
         */
        public void bind(String name) {
            mName.setText(name);
        }
    }

}
