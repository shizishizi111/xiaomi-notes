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
import android.text.format.DateUtils;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import net.micode.notes.R;
import net.micode.notes.data.Notes;
import net.micode.notes.feature.security.NoteLockStore;
import net.micode.notes.tool.DataUtils;
import net.micode.notes.tool.ResourceParser.NoteItemBgResources;


/**
 * 便签主页列表单行自定义视图（UI 视图组件）。
 * <p>
 * 继承自 {@link LinearLayout}，加载 {@code note_item.xml}，根据传入的 {@link NoteItemData} 类型
 *（通话记录文件夹、通话记录子项、普通文件夹或普通便签）渲染图标、标题、联系人、相对修改时间
 * 及多选复选框，并按列表位置动态选择圆角/直角皮肤背景。
 */
public class NotesListItem extends LinearLayout {
    /** 提醒闹钟或通话文件夹图标 */
    private ImageView mAlert;
    /** 便签摘要或文件夹名称文本 */
    private TextView mTitle;
    /** 相对修改时间文本 */
    private TextView mTime;
    /** 通话便签联系人姓名文本 */
    private TextView mCallName;
    /** 当前行绑定的数据模型 */
    private NoteItemData mItemData;
    /** 多选模式复选框 */
    private CheckBox mCheckBox;

    /**
     * 构造方法：加载列表条目布局并缓存子控件引用。
     *
     * @param context Android 上下文
     */
    public NotesListItem(Context context) {
        super(context);
        inflate(context, R.layout.note_item, this);
        mAlert = (ImageView) findViewById(R.id.iv_alert_icon);
        mTitle = (TextView) findViewById(R.id.tv_title);
        mTime = (TextView) findViewById(R.id.tv_time);
        mCallName = (TextView) findViewById(R.id.tv_name);
        mCheckBox = (CheckBox) findViewById(android.R.id.checkbox);
    }

    /**
     * 将 {@link NoteItemData} 数据绑定到条目 UI 控件，区分文件夹、通话便签与普通便签的显示布局。
     *
     * @param context    Android 上下文
     * @param data       条目视图数据模型
     * @param choiceMode 是否处于批量选择模式
     * @param checked    当前行是否被勾选
     */
    public void bind(Context context, NoteItemData data, boolean choiceMode, boolean checked) {
        // 仅普通便签在多选模式下显示勾选框
        if (choiceMode && data.getType() == Notes.TYPE_NOTE) {
            mCheckBox.setVisibility(View.VISIBLE);
            mCheckBox.setChecked(checked);
        } else {
            mCheckBox.setVisibility(View.GONE);
        }

        mItemData = data;
        /* 按条目类别分支渲染标题、图标与辅助字段 */
        if (data.getId() == Notes.ID_CALL_RECORD_FOLDER) {
            mCallName.setVisibility(View.GONE);
            mAlert.setVisibility(View.VISIBLE);
            mTitle.setTextAppearance(context, R.style.TextAppearancePrimaryItem);
            mTitle.setText(context.getString(R.string.call_record_folder_name)
                    + context.getString(R.string.format_folder_files_count, data.getNotesCount()));
            mAlert.setImageResource(R.drawable.call_record);
        } else if (data.getParentId() == Notes.ID_CALL_RECORD_FOLDER) {
            mCallName.setVisibility(View.VISIBLE);
            mCallName.setText(data.getCallName());
            mTitle.setTextAppearance(context,R.style.TextAppearanceSecondaryItem);
            mTitle.setText(DataUtils.getFormattedSnippet(data.getSnippet()));
            if (data.hasAlert()) {
                mAlert.setImageResource(R.drawable.clock);
                mAlert.setVisibility(View.VISIBLE);
            } else {
                mAlert.setVisibility(View.GONE);
            }
        } else {
            mCallName.setVisibility(View.GONE);
            mTitle.setTextAppearance(context, R.style.TextAppearancePrimaryItem);

            if (data.getType() == Notes.TYPE_FOLDER) {
                mTitle.setText(data.getSnippet()
                        + context.getString(R.string.format_folder_files_count,
                                data.getNotesCount()));
                mAlert.setVisibility(View.GONE);
            } else {
                if (NoteLockStore.isNoteLocked(context, data.getId())) {
                    mTitle.setText("[已锁定便签，点击验证 PIN 查看]");
                } else {
                    mTitle.setText(DataUtils.getFormattedSnippet(data.getSnippet()));
                }
                if (data.hasAlert()) {
                    mAlert.setImageResource(R.drawable.clock);
                    mAlert.setVisibility(View.VISIBLE);
                } else {
                    mAlert.setVisibility(View.GONE);
                }
            }
        }
        mTime.setText(DateUtils.getRelativeTimeSpanString(data.getModifiedDate()));

        setBackground(data);
    }

    /**
     * 根据条目类型（文件夹/便签）与在分组中的相对位置设置对应的列表背景资源。
     *
     * @param data 条目视图数据模型
     */
    private void setBackground(NoteItemData data) {
        int id = data.getBgColorId();
        if (data.getType() == Notes.TYPE_NOTE) {
            if (data.isSingle() || data.isOneFollowingFolder()) {
                setBackgroundResource(NoteItemBgResources.getNoteBgSingleRes(id));
            } else if (data.isLast()) {
                setBackgroundResource(NoteItemBgResources.getNoteBgLastRes(id));
            } else if (data.isFirst() || data.isMultiFollowingFolder()) {
                setBackgroundResource(NoteItemBgResources.getNoteBgFirstRes(id));
            } else {
                setBackgroundResource(NoteItemBgResources.getNoteBgNormalRes(id));
            }
        } else {
            setBackgroundResource(NoteItemBgResources.getFolderBgRes());
        }
    }

    /**
     * 获取当前视图绑定的条目数据模型。
     *
     * @return {@link NoteItemData} 实例
     */
    public NoteItemData getItemData() {
        return mItemData;
    }
}
