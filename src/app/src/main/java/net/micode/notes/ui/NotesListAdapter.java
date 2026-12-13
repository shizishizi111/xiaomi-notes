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
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CursorAdapter;

import net.micode.notes.data.Notes;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;


/**
 * 便签主页列表适配器（UI 适配器层）。
 * <p>
 * 继承自 {@link CursorAdapter}，将数据库查询游标转换为 {@link NoteItemData} 并绑定到
 * {@link NotesListItem}；同时管理批量操作多选模式（{@link #mChoiceMode}）下的选中索引集合、
 * 全选/反选以及选中项关联微件信息汇总。
 */
public class NotesListAdapter extends CursorAdapter {
    /** 日志标签 */
    private static final String TAG = "NotesListAdapter";
    /** Android 上下文 */
    private Context mContext;
    /** 记录各列表位置勾选状态的映射表 */
    private HashMap<Integer, Boolean> mSelectedIndex;
    /** 当前列表中普通便签（不含文件夹）的总数，用于判断全选状态 */
    private int mNotesCount;
    /** 是否处于多选批量操作模式 */
    private boolean mChoiceMode;

    /**
     * 桌面微件属性载体（记录微件 ID 与类型）。
     */
    public static class AppWidgetAttribute {
        /** 桌面微件 ID */
        public int widgetId;
        /** 桌面微件尺寸类型 */
        public int widgetType;
    };

    /**
     * 构造方法，初始化空选集。
     *
     * @param context Android 上下文
     */
    public NotesListAdapter(Context context) {
        super(context, null);
        mSelectedIndex = new HashMap<Integer, Boolean>();
        mContext = context;
        mNotesCount = 0;
    }

    /**
     * 创建新的列表条目视图 {@link NotesListItem}。
     *
     * @param context Android 上下文
     * @param cursor  数据库游标
     * @param parent  父列表视图
     * @return 新创建的 {@link NotesListItem}
     */
    @Override
    public View newView(Context context, Cursor cursor, ViewGroup parent) {
        return new NotesListItem(context);
    }

    /**
     * 绑定游标当前行数据到列表条目视图。
     *
     * @param view    目标条目视图
     * @param context Android 上下文
     * @param cursor  已定位的数据游标
     */
    @Override
    public void bindView(View view, Context context, Cursor cursor) {
        if (view instanceof NotesListItem) {
            NoteItemData itemData = new NoteItemData(context, cursor);
            ((NotesListItem) view).bind(context, itemData, mChoiceMode,
                    isSelectedItem(cursor.getPosition()));
        }
    }

    /**
     * 设置指定列表位置的勾选状态并刷新视图。
     *
     * @param position 列表位置索引
     * @param checked  是否勾选
     */
    public void setCheckedItem(final int position, final boolean checked) {
        mSelectedIndex.put(position, checked);
        notifyDataSetChanged();
    }

    /**
     * 判断当前是否处于多选模式。
     *
     * @return {@code true} 表示多选模式开启
     */
    public boolean isInChoiceMode() {
        return mChoiceMode;
    }

    /**
     * 切换多选模式并清空既有选中记录。
     *
     * @param mode 目标模式开关
     */
    public void setChoiceMode(boolean mode) {
        mSelectedIndex.clear();
        mChoiceMode = mode;
    }

    /**
     * 全选或全不选当前列表中的所有普通便签项（自动跳过文件夹行）。
     *
     * @param checked {@code true} 为全选，{@code false} 为取消全选
     */
    public void selectAll(boolean checked) {
        Cursor cursor = getCursor();
        for (int i = 0; i < getCount(); i++) {
            if (cursor.moveToPosition(i)) {
                if (NoteItemData.getNoteType(cursor) == Notes.TYPE_NOTE) {
                    setCheckedItem(i, checked);
                }
            }
        }
    }

    /**
     * 收集所有被勾选便签的数据库主键 ID 集合。
     *
     * @return 选中的便签 ID 集合
     */
    public HashSet<Long> getSelectedItemIds() {
        HashSet<Long> itemSet = new HashSet<Long>();
        for (Integer position : mSelectedIndex.keySet()) {
            if (mSelectedIndex.get(position) == true) {
                Long id = getItemId(position);
                if (id == Notes.ID_ROOT_FOLDER) {
                    Log.d(TAG, "Wrong item id, should not happen");
                } else {
                    itemSet.add(id);
                }
            }
        }

        return itemSet;
    }

    /**
     * 收集所有已勾选便签所关联的桌面微件属性集合，以便在删除/移动后同步刷新桌面微件。
     *
     * @return 微件属性集合
     */
    public HashSet<AppWidgetAttribute> getSelectedWidget() {
        HashSet<AppWidgetAttribute> itemSet = new HashSet<AppWidgetAttribute>();
        for (Integer position : mSelectedIndex.keySet()) {
            if (mSelectedIndex.get(position) == true) {
                Cursor c = (Cursor) getItem(position);
                if (c != null) {
                    AppWidgetAttribute widget = new AppWidgetAttribute();
                    NoteItemData item = new NoteItemData(mContext, c);
                    widget.widgetId = item.getWidgetId();
                    widget.widgetType = item.getWidgetType();
                    itemSet.add(widget);
                    // 注意：游标由 CursorAdapter 统一托管，此处切勿提前 close
                } else {
                    Log.e(TAG, "Invalid cursor");
                    return null;
                }
            }
        }
        return itemSet;
    }

    /**
     * 统计当前已被勾选的便签条目数。
     *
     * @return 已选数量
     */
    public int getSelectedCount() {
        Collection<Boolean> values = mSelectedIndex.values();
        if (null == values) {
            return 0;
        }
        Iterator<Boolean> iter = values.iterator();
        int count = 0;
        while (iter.hasNext()) {
            if (true == iter.next()) {
                count++;
            }
        }
        return count;
    }

    /**
     * 判断当前是否已选中列表中的全部便签。
     *
     * @return {@code true} 表示全选
     */
    public boolean isAllSelected() {
        int checkedCount = getSelectedCount();
        return (checkedCount != 0 && checkedCount == mNotesCount);
    }

    /**
     * 查询指定位置是否处于选中状态。
     *
     * @param position 列表位置索引
     * @return {@code true} 表示已选中
     */
    public boolean isSelectedItem(final int position) {
        if (null == mSelectedIndex.get(position)) {
            return false;
        }
        return mSelectedIndex.get(position);
    }

    /**
     * 游标底层数据变化时重新统计普通便签数量。
     */
    @Override
    protected void onContentChanged() {
        super.onContentChanged();
        calcNotesCount();
    }

    /**
     * 替换游标时重新统计普通便签数量。
     *
     * @param cursor 新游标
     */
    @Override
    public void changeCursor(Cursor cursor) {
        super.changeCursor(cursor);
        calcNotesCount();
    }

    /**
     * 遍历游标统计当前列表中类型为 {@link Notes#TYPE_NOTE} 的便签总数。
     */
    private void calcNotesCount() {
        mNotesCount = 0;
        for (int i = 0; i < getCount(); i++) {
            Cursor c = (Cursor) getItem(i);
            if (c != null) {
                if (NoteItemData.getNoteType(c) == Notes.TYPE_NOTE) {
                    mNotesCount++;
                }
            } else {
                Log.e(TAG, "Invalid cursor");
                return;
            }
        }
    }
}
