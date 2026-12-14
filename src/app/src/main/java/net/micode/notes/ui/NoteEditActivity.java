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

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.app.ProgressDialog;
import android.app.SearchManager;
import android.appwidget.AppWidgetManager;
import android.content.ContentUris;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.text.Editable;
import android.text.InputType;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.format.DateUtils;
import android.text.style.BackgroundColorSpan;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.CompoundButton.OnCheckedChangeListener;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import net.micode.notes.R;
import net.micode.notes.ai.AiActionType;
import net.micode.notes.ai.AiNoteService;
import net.micode.notes.ai.LlmConfig;
import net.micode.notes.ai.LlmConfigStore;
import net.micode.notes.data.Notes;
import net.micode.notes.data.Notes.TextNote;
import net.micode.notes.feature.export.MarkdownExporter;
import net.micode.notes.feature.search.NoteTextStats;
import net.micode.notes.feature.security.NoteLockStore;
import net.micode.notes.feature.security.PinHashHelper;
import net.micode.notes.feature.tag.NoteTagManager;
import net.micode.notes.model.WorkingNote;
import net.micode.notes.model.WorkingNote.NoteSettingChangedListener;
import net.micode.notes.tool.DataUtils;
import net.micode.notes.tool.ResourceParser;
import net.micode.notes.tool.ResourceParser.TextAppearanceResources;
import net.micode.notes.ui.DateTimePickerDialog.OnDateTimeSetListener;
import net.micode.notes.ui.NoteEditText.OnTextViewChangeListener;
import net.micode.notes.widget.NoteWidgetProvider_2x;
import net.micode.notes.widget.NoteWidgetProvider_4x;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


/**
 * 便签编辑主界面（UI 层核心 Activity）。
 * <p>
 * 负责单条便签（普通文本便签、清单 CheckList 便签以及通话记录便签）的新建、加载、编辑、保存与删除，
 * 并集成背景颜色面板切换、4 档字体大小调整、定时提醒闹钟配置、桌面快捷方式创建、文本分享、
 * 搜索关键词高亮以及桌面微件同步更新等功能。
 */
public class NoteEditActivity extends Activity implements OnClickListener,
        NoteSettingChangedListener, OnTextViewChangeListener {
    /**
     * 编辑页顶部标题栏控件持有者（显示修改时间、提醒图标与颜色切换按钮）。
     */
    private class HeadViewHolder {
        /** 最后修改时间文本 */
        public TextView tvModified;

        /** 提醒闹钟小图标 */
        public ImageView ivAlertIcon;

        /** 提醒日期倒计时/过期提示文本 */
        public TextView tvAlertDate;

        /** 背景颜色选择器弹出按钮 */
        public ImageView ibSetBgColor;
    }

    /** 颜色选择面板按钮 ID 到颜色索引的映射表 */
    private static final Map<Integer, Integer> sBgSelectorBtnsMap = new HashMap<Integer, Integer>();
    static {
        sBgSelectorBtnsMap.put(R.id.iv_bg_yellow, ResourceParser.YELLOW);
        sBgSelectorBtnsMap.put(R.id.iv_bg_red, ResourceParser.RED);
        sBgSelectorBtnsMap.put(R.id.iv_bg_blue, ResourceParser.BLUE);
        sBgSelectorBtnsMap.put(R.id.iv_bg_green, ResourceParser.GREEN);
        sBgSelectorBtnsMap.put(R.id.iv_bg_white, ResourceParser.WHITE);
    }

    /** 颜色索引到选中对勾图标 View ID 的映射表 */
    private static final Map<Integer, Integer> sBgSelectorSelectionMap = new HashMap<Integer, Integer>();
    static {
        sBgSelectorSelectionMap.put(ResourceParser.YELLOW, R.id.iv_bg_yellow_select);
        sBgSelectorSelectionMap.put(ResourceParser.RED, R.id.iv_bg_red_select);
        sBgSelectorSelectionMap.put(ResourceParser.BLUE, R.id.iv_bg_blue_select);
        sBgSelectorSelectionMap.put(ResourceParser.GREEN, R.id.iv_bg_green_select);
        sBgSelectorSelectionMap.put(ResourceParser.WHITE, R.id.iv_bg_white_select);
    }

    /** 字号选择面板按钮 ID 到字号索引的映射表 */
    private static final Map<Integer, Integer> sFontSizeBtnsMap = new HashMap<Integer, Integer>();
    static {
        sFontSizeBtnsMap.put(R.id.ll_font_large, ResourceParser.TEXT_LARGE);
        sFontSizeBtnsMap.put(R.id.ll_font_small, ResourceParser.TEXT_SMALL);
        sFontSizeBtnsMap.put(R.id.ll_font_normal, ResourceParser.TEXT_MEDIUM);
        sFontSizeBtnsMap.put(R.id.ll_font_super, ResourceParser.TEXT_SUPER);
    }

    /** 字号索引到选中标记图标 View ID 的映射表 */
    private static final Map<Integer, Integer> sFontSelectorSelectionMap = new HashMap<Integer, Integer>();
    static {
        sFontSelectorSelectionMap.put(ResourceParser.TEXT_LARGE, R.id.iv_large_select);
        sFontSelectorSelectionMap.put(ResourceParser.TEXT_SMALL, R.id.iv_small_select);
        sFontSelectorSelectionMap.put(ResourceParser.TEXT_MEDIUM, R.id.iv_medium_select);
        sFontSelectorSelectionMap.put(ResourceParser.TEXT_SUPER, R.id.iv_super_select);
    }

    /** 日志标签 */
    private static final String TAG = "NoteEditActivity";

    /** 顶部标题栏控件持有者 */
    private HeadViewHolder mNoteHeaderHolder;

    /** 顶部标题栏容器视图 */
    private View mHeadViewPanel;

    /** 背景颜色选择面板 */
    private View mNoteBgColorSelector;

    /** 字体大小选择面板 */
    private View mFontSizeSelector;

    /** 普通文本模式下的主编辑框 */
    private EditText mNoteEditor;

    /** 正文滚动外层容器 */
    private View mNoteEditorPanel;

    /** 当前正在编辑的便签领域工作对象 */
    private WorkingNote mWorkingNote;

    /** 默认 SharedPreferences 实例 */
    private SharedPreferences mSharedPrefs;
    /** 当前字号索引 */
    private int mFontSizeId;

    /** 字号偏好存储键 */
    private static final String PREFERENCE_FONT_SIZE = "pref_font_size";

    /** 发送到桌面快捷方式标题最大长度 */
    private static final int SHORTCUT_ICON_TITLE_MAX_LEN = 10;

    /** 清单模式“已完成”前缀符号（√） */
    public static final String TAG_CHECKED = String.valueOf('\u221A');
    /** 清单模式“未完成”前缀符号（□） */
    public static final String TAG_UNCHECKED = String.valueOf('\u25A1');

    /** 清单模式下的动态行容器 */
    private LinearLayout mEditTextList;

    /** 来自全局搜索的查询词，用于正文关键词高亮 */
    private String mUserQuery;
    /** 搜索高亮正则匹配器 */
    private Pattern mPattern;
    /** 顶部字数与阅读时长实时统计视图 */
    private TextView mNoteStatsView;

    /**
     * Activity 创建入口：加载编辑界面布局并初始化便签状态与视图控件。
     *
     * @param savedInstanceState 状态恢复包
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.setContentView(R.layout.note_edit);
        WindowInsetsHelper.applySystemBarInsets(this);

        if (savedInstanceState == null && !initActivityState(getIntent())) {
            finish();
            return;
        }
        initResources();
    }

    /**
     * Current activity may be killed when the memory is low. Once it is killed, for another time
     * user load this activity, we should restore the former state
     */
    @Override
    protected void onRestoreInstanceState(Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        if (savedInstanceState != null && savedInstanceState.containsKey(Intent.EXTRA_UID)) {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.putExtra(Intent.EXTRA_UID, savedInstanceState.getLong(Intent.EXTRA_UID));
            if (!initActivityState(intent)) {
                finish();
                return;
            }
            Log.d(TAG, "Restoring from killed activity");
        }
    }

    /**
     * 根据启动 Intent 的 Action（查看现有便签 / 新建或通话便签）初始化 {@link WorkingNote}。
     *
     * @param intent 启动或新传入的 Intent
     * @return 初始化成功返回 {@code true}，无效数据或缺失 ID 时关闭界面并返回 {@code false}
     */
    private boolean initActivityState(Intent intent) {
        /**
         * If the user specified the {@link Intent#ACTION_VIEW} but not provided with id,
         * then jump to the NotesListActivity
         */
        mWorkingNote = null;
        if (TextUtils.equals(Intent.ACTION_VIEW, intent.getAction())) {
            long noteId = intent.getLongExtra(Intent.EXTRA_UID, 0);
            mUserQuery = "";

            /**
             * Starting from the searched result
             */
            if (intent.hasExtra(SearchManager.EXTRA_DATA_KEY)) {
                noteId = Long.parseLong(intent.getStringExtra(SearchManager.EXTRA_DATA_KEY));
                mUserQuery = intent.getStringExtra(SearchManager.USER_QUERY);
            }

            if (!DataUtils.visibleInNoteDatabase(getContentResolver(), noteId, Notes.TYPE_NOTE)) {
                Intent jump = new Intent(this, NotesListActivity.class);
                startActivity(jump);
                showToast(R.string.error_note_not_exist);
                finish();
                return false;
            } else {
                mWorkingNote = WorkingNote.load(this, noteId);
                if (mWorkingNote == null) {
                    Log.e(TAG, "load note failed with note id" + noteId);
                    finish();
                    return false;
                }
            }
            getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
                            | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        } else if(TextUtils.equals(Intent.ACTION_INSERT_OR_EDIT, intent.getAction())) {
            // New note
            long folderId = intent.getLongExtra(Notes.INTENT_EXTRA_FOLDER_ID, 0);
            int widgetId = intent.getIntExtra(Notes.INTENT_EXTRA_WIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID);
            int widgetType = intent.getIntExtra(Notes.INTENT_EXTRA_WIDGET_TYPE,
                    Notes.TYPE_WIDGET_INVALIDE);
            int bgResId = intent.getIntExtra(Notes.INTENT_EXTRA_BACKGROUND_ID,
                    ResourceParser.getDefaultBgId(this));

            // Parse call-record note
            String phoneNumber = intent.getStringExtra(Intent.EXTRA_PHONE_NUMBER);
            long callDate = intent.getLongExtra(Notes.INTENT_EXTRA_CALL_DATE, 0);
            if (callDate != 0 && phoneNumber != null) {
                if (TextUtils.isEmpty(phoneNumber)) {
                    Log.w(TAG, "The call record number is null");
                }
                long noteId = 0;
                if ((noteId = DataUtils.getNoteIdByPhoneNumberAndCallDate(getContentResolver(),
                        phoneNumber, callDate)) > 0) {
                    mWorkingNote = WorkingNote.load(this, noteId);
                    if (mWorkingNote == null) {
                        Log.e(TAG, "load call note failed with note id" + noteId);
                        finish();
                        return false;
                    }
                } else {
                    mWorkingNote = WorkingNote.createEmptyNote(this, folderId, widgetId,
                            widgetType, bgResId);
                    mWorkingNote.convertToCallNote(phoneNumber, callDate);
                }
            } else {
                mWorkingNote = WorkingNote.createEmptyNote(this, folderId, widgetId, widgetType,
                        bgResId);
            }

            getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                            | WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        } else {
            Log.e(TAG, "Intent not specified action, should not support");
            finish();
            return false;
        }
        mWorkingNote.setOnSettingStatusChangedListener(this);
        return true;
    }

    /**
     * 界面恢复时根据当前工作便签刷新编辑界面内容、颜色皮肤、字号与提醒头栏。
     */
    @Override
    protected void onResume() {
        super.onResume();
        initNoteScreen();
    }

    /**
     * 按当前 {@link WorkingNote} 的模式、背景色、修改时间与提醒状态初始化全部编辑界面控件。
     */
    private void initNoteScreen() {
        mNoteEditor.setTextAppearance(this, TextAppearanceResources
                .getTexAppearanceResource(mFontSizeId));
        if (mWorkingNote.getCheckListMode() == TextNote.MODE_CHECK_LIST) {
            switchToListMode(mWorkingNote.getContent());
        } else {
            mNoteEditor.setText(getHighlightQueryResult(mWorkingNote.getContent(), mUserQuery));
            mNoteEditor.setSelection(mNoteEditor.getText().length());
        }
        for (Integer id : sBgSelectorSelectionMap.keySet()) {
            findViewById(sBgSelectorSelectionMap.get(id)).setVisibility(View.GONE);
        }
        mHeadViewPanel.setBackgroundResource(mWorkingNote.getTitleBgResId());
        mNoteEditorPanel.setBackgroundResource(mWorkingNote.getBgColorResId());

        mNoteHeaderHolder.tvModified.setText(DateUtils.formatDateTime(this,
                mWorkingNote.getModifiedDate(), DateUtils.FORMAT_SHOW_DATE
                        | DateUtils.FORMAT_NUMERIC_DATE | DateUtils.FORMAT_SHOW_TIME
                        | DateUtils.FORMAT_SHOW_YEAR));

        /**
         * TODO: Add the menu for setting alert. Currently disable it because the DateTimePicker
         * is not ready
         */
        showAlertHeader();
        updateNoteStats(mWorkingNote.getContent());
    }

    /**
     * 计算并刷新顶部的字数、行数、清单进度与预计阅读时长统计栏。
     *
     * @param content 当前便签正文
     */
    private void updateNoteStats(String content) {
        if (mNoteStatsView != null) {
            mNoteStatsView.setText(NoteTextStats.analyze(content).formatSummary());
        }
    }

    /**
     * 根据当前便签是否设置闹钟及其是否已过期，更新顶部提醒图标与倒计时提示。
     */
    private void showAlertHeader() {
        if (mWorkingNote.hasClockAlert()) {
            long time = System.currentTimeMillis();
            if (time > mWorkingNote.getAlertDate()) {
                mNoteHeaderHolder.tvAlertDate.setText(R.string.note_alert_expired);
            } else {
                mNoteHeaderHolder.tvAlertDate.setText(DateUtils.getRelativeTimeSpanString(
                        mWorkingNote.getAlertDate(), time, DateUtils.MINUTE_IN_MILLIS));
            }
            mNoteHeaderHolder.tvAlertDate.setVisibility(View.VISIBLE);
            mNoteHeaderHolder.ivAlertIcon.setVisibility(View.VISIBLE);
        } else {
            mNoteHeaderHolder.tvAlertDate.setVisibility(View.GONE);
            mNoteHeaderHolder.ivAlertIcon.setVisibility(View.GONE);
        };
    }

    /**
     * 复用 {@code singleTop} 实例收到新 Intent 时重新加载目标便签状态。
     *
     * @param intent 新传入的 Intent
     */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        initActivityState(intent);
    }

    /**
     * 异常销毁前保存状态：若新建便签尚未入库则先触发保存，并将便签 ID 写入 {@code outState}。
     *
     * @param outState 状态保存包
     */
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        /**
         * For new note without note id, we should firstly save it to
         * generate a id. If the editing note is not worth saving, there
         * is no id which is equivalent to create new note
         */
        if (!mWorkingNote.existInDatabase()) {
            saveNote();
        }
        outState.putLong(Intent.EXTRA_UID, mWorkingNote.getNoteId());
        Log.d(TAG, "Save working note id: " + mWorkingNote.getNoteId() + " onSaveInstanceState");
    }

    /**
     * 拦截触摸分发事件：当颜色面板或字号面板展开且用户点击面板外部区域时，自动收起浮层面板。
     *
     * @param ev 触摸事件
     * @return 是否已消费事件
     */
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (mNoteBgColorSelector.getVisibility() == View.VISIBLE
                && !inRangeOfView(mNoteBgColorSelector, ev)) {
            mNoteBgColorSelector.setVisibility(View.GONE);
            return true;
        }

        if (mFontSizeSelector.getVisibility() == View.VISIBLE
                && !inRangeOfView(mFontSizeSelector, ev)) {
            mFontSizeSelector.setVisibility(View.GONE);
            return true;
        }
        return super.dispatchTouchEvent(ev);
    }

    /**
     * 判断触摸点屏幕坐标是否落在指定视图的矩形边界内。
     *
     * @param view 目标视图
     * @param ev   触摸事件
     * @return 落在视图内返回 {@code true}
     */
    private boolean inRangeOfView(View view, MotionEvent ev) {
        int []location = new int[2];
        view.getLocationOnScreen(location);
        int x = location[0];
        int y = location[1];
        if (ev.getX() < x
                || ev.getX() > (x + view.getWidth())
                || ev.getY() < y
                || ev.getY() > (y + view.getHeight())) {
                    return false;
                }
        return true;
    }

    /**
     * 绑定界面所有子控件、注册颜色/字号按钮点击事件并读取持久化字号偏好。
     */
    private void initResources() {
        mHeadViewPanel = findViewById(R.id.note_title);
        mNoteHeaderHolder = new HeadViewHolder();
        mNoteHeaderHolder.tvModified = (TextView) findViewById(R.id.tv_modified_date);
        mNoteHeaderHolder.ivAlertIcon = (ImageView) findViewById(R.id.iv_alert_icon);
        mNoteHeaderHolder.tvAlertDate = (TextView) findViewById(R.id.tv_alert_date);
        mNoteHeaderHolder.ibSetBgColor = (ImageView) findViewById(R.id.btn_set_bg_color);
        mNoteHeaderHolder.ibSetBgColor.setOnClickListener(this);
        mNoteEditor = (EditText) findViewById(R.id.note_edit_view);
        mNoteEditorPanel = findViewById(R.id.sv_note_edit);
        mNoteBgColorSelector = findViewById(R.id.note_bg_color_selector);
        for (int id : sBgSelectorBtnsMap.keySet()) {
            ImageView iv = (ImageView) findViewById(id);
            iv.setOnClickListener(this);
        }

        mFontSizeSelector = findViewById(R.id.font_size_selector);
        for (int id : sFontSizeBtnsMap.keySet()) {
            View view = findViewById(id);
            view.setOnClickListener(this);
        };
        mSharedPrefs = PreferenceManager.getDefaultSharedPreferences(this);
        mFontSizeId = mSharedPrefs.getInt(PREFERENCE_FONT_SIZE, ResourceParser.BG_DEFAULT_FONT_SIZE);
        /**
         * HACKME: Fix bug of store the resource id in shared preference.
         * The id may larger than the length of resources, in this case,
         * return the {@link ResourceParser#BG_DEFAULT_FONT_SIZE}
         */
        if(mFontSizeId >= TextAppearanceResources.getResourcesSize()) {
            mFontSizeId = ResourceParser.BG_DEFAULT_FONT_SIZE;
        }
        mEditTextList = (LinearLayout) findViewById(R.id.note_edit_list);
        mNoteStatsView = (TextView) findViewById(R.id.tv_note_stats);
        mNoteEditor.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateNoteStats(s == null ? "" : s.toString());
            }

            public void afterTextChanged(Editable s) {
            }
        });
    }

    /**
     * 界面暂停时自动持久化当前正在编辑的便签并收起设置浮层。
     */
    @Override
    protected void onPause() {
        super.onPause();
        if(saveNote()) {
            Log.d(TAG, "Note data was saved with length:" + mWorkingNote.getContent().length());
        }
        clearSettingState();
    }

    /**
     * 若当前便签绑定了桌面微件（2x2 或 4x4），发送系统广播通知对应 {@code AppWidgetProvider} 刷新。
     */
    private void updateWidget() {
        Intent intent = new Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        if (mWorkingNote.getWidgetType() == Notes.TYPE_WIDGET_2X) {
            intent.setClass(this, NoteWidgetProvider_2x.class);
        } else if (mWorkingNote.getWidgetType() == Notes.TYPE_WIDGET_4X) {
            intent.setClass(this, NoteWidgetProvider_4x.class);
        } else {
            Log.e(TAG, "Unspported widget type");
            return;
        }

        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, new int[] {
            mWorkingNote.getWidgetId()
        });

        sendBroadcast(intent);
        setResult(RESULT_OK, intent);
    }

    /**
     * 处理顶部换肤按钮、颜色色块按钮以及字号选项按钮的点击事件。
     *
     * @param v 被点击视图
     */
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btn_set_bg_color) {
            mNoteBgColorSelector.setVisibility(View.VISIBLE);
            findViewById(sBgSelectorSelectionMap.get(mWorkingNote.getBgColorId())).setVisibility(
                    View.VISIBLE);
        } else if (sBgSelectorBtnsMap.containsKey(id)) {
            findViewById(sBgSelectorSelectionMap.get(mWorkingNote.getBgColorId())).setVisibility(
                    View.GONE);
            mWorkingNote.setBgColorId(sBgSelectorBtnsMap.get(id));
            mNoteBgColorSelector.setVisibility(View.GONE);
        } else if (sFontSizeBtnsMap.containsKey(id)) {
            findViewById(sFontSelectorSelectionMap.get(mFontSizeId)).setVisibility(View.GONE);
            mFontSizeId = sFontSizeBtnsMap.get(id);
            mSharedPrefs.edit().putInt(PREFERENCE_FONT_SIZE, mFontSizeId).commit();
            findViewById(sFontSelectorSelectionMap.get(mFontSizeId)).setVisibility(View.VISIBLE);
            if (mWorkingNote.getCheckListMode() == TextNote.MODE_CHECK_LIST) {
                getWorkingText();
                switchToListMode(mWorkingNote.getContent());
            } else {
                mNoteEditor.setTextAppearance(this,
                        TextAppearanceResources.getTexAppearanceResource(mFontSizeId));
            }
            mFontSizeSelector.setVisibility(View.GONE);
        }
    }

    /**
     * 返回键处理：优先收起展开的颜色/字号面板，否则保存便签后退出。
     */
    @Override
    public void onBackPressed() {
        if(clearSettingState()) {
            return;
        }

        saveNote();
        super.onBackPressed();
    }

    /**
     * 检查并关闭当前正在显示的浮层设置面板（背景色或字号选择面板）。
     *
     * @return 若关闭了任一面板返回 {@code true}，否则返回 {@code false}
     */
    private boolean clearSettingState() {
        if (mNoteBgColorSelector.getVisibility() == View.VISIBLE) {
            mNoteBgColorSelector.setVisibility(View.GONE);
            return true;
        } else if (mFontSizeSelector.getVisibility() == View.VISIBLE) {
            mFontSizeSelector.setVisibility(View.GONE);
            return true;
        }
        return false;
    }

    /**
     * 背景色变更回调：更新选中打勾状态与编辑区/标题栏背景图。
     */
    public void onBackgroundColorChanged() {
        findViewById(sBgSelectorSelectionMap.get(mWorkingNote.getBgColorId())).setVisibility(
                View.VISIBLE);
        mNoteEditorPanel.setBackgroundResource(mWorkingNote.getBgColorResId());
        mHeadViewPanel.setBackgroundResource(mWorkingNote.getTitleBgResId());
    }

    /**
     * 每次打开选项菜单前动态刷新菜单项（区分普通便签与通话便签、动态切换清单/普通模式及提醒按钮可见性）。
     *
     * @param menu 菜单实例
     * @return 始终返回 {@code true}
     */
    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        if (isFinishing()) {
            return true;
        }
        clearSettingState();
        menu.clear();
        if (mWorkingNote.getFolderId() == Notes.ID_CALL_RECORD_FOLDER) {
            getMenuInflater().inflate(R.menu.call_note_edit, menu);
        } else {
            getMenuInflater().inflate(R.menu.note_edit, menu);
        }
        if (mWorkingNote.getCheckListMode() == TextNote.MODE_CHECK_LIST) {
            menu.findItem(R.id.menu_list_mode).setTitle(R.string.menu_normal_mode);
        } else {
            menu.findItem(R.id.menu_list_mode).setTitle(R.string.menu_list_mode);
        }
        if (mWorkingNote.hasClockAlert()) {
            menu.findItem(R.id.menu_alert).setVisible(false);
        } else {
            menu.findItem(R.id.menu_delete_remind).setVisible(false);
        }
        MenuItem lockItem = menu.findItem(R.id.menu_toggle_lock);
        if (lockItem != null) {
            boolean locked = NoteLockStore.isNoteLocked(this, mWorkingNote.getNoteId());
            lockItem.setTitle(locked ? R.string.menu_unlock_note : R.string.menu_lock_note);
        }
        return true;
    }

    /**
     * 处理选项菜单点击事件（新建、删除、字体大小、清单切换、分享、发送桌面、设置/取消提醒）。
     *
     * @param item 被选中的菜单项
     * @return 始终返回 {@code true}
     */
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_new_note) {
            createNewNote();
        } else if (id == R.id.menu_delete) {
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle(getString(R.string.alert_title_delete));
            builder.setIcon(android.R.drawable.ic_dialog_alert);
            builder.setMessage(getString(R.string.alert_message_delete_note));
            builder.setPositiveButton(android.R.string.ok,
                    new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int which) {
                            deleteCurrentNote();
                            finish();
                        }
                    });
            builder.setNegativeButton(android.R.string.cancel, null);
            builder.show();
        } else if (id == R.id.menu_font_size) {
            mFontSizeSelector.setVisibility(View.VISIBLE);
            findViewById(sFontSelectorSelectionMap.get(mFontSizeId)).setVisibility(View.VISIBLE);
        } else if (id == R.id.menu_list_mode) {
            mWorkingNote.setCheckListMode(mWorkingNote.getCheckListMode() == 0 ?
                    TextNote.MODE_CHECK_LIST : 0);
        } else if (id == R.id.menu_share) {
            getWorkingText();
            sendTo(this, mWorkingNote.getContent());
        } else if (id == R.id.menu_send_to_desktop) {
            sendToDesktop();
        } else if (id == R.id.menu_alert) {
            setReminder();
        } else if (id == R.id.menu_delete_remind) {
            mWorkingNote.setAlertDate(0, false);
        } else if (id == R.id.menu_ai_assistant) {
            showAiAssistantMenu();
        } else if (id == R.id.menu_export_md) {
            exportCurrentNoteToMarkdown();
        } else if (id == R.id.menu_manage_tags) {
            showManageTagsDialog();
        } else if (id == R.id.menu_toggle_lock) {
            handleToggleLockNote();
        }
        return true;
    }

    /**
     * 弹出标签管理对话框：展示已有标签（点击可移除）并支持输入新增自定义标签。
     */
    private void showManageTagsDialog() {
        getWorkingText();
        final String currentContent = mWorkingNote.getContent() == null ? "" : mWorkingNote.getContent();
        final List<String> tags = NoteTagManager.extractTags(currentContent);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad, pad, pad);

        final TextView tvExisting = new TextView(this);
        tvExisting.setText(tags.isEmpty() ? "当前暂无标签" : "已有标签: " + joinTags(tags));
        layout.addView(tvExisting);

        final EditText etNewTag = new EditText(this);
        etNewTag.setHint("输入新标签（如 工作 或 #学习）");
        etNewTag.setSingleLine(true);
        layout.addView(etNewTag);

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(R.string.menu_manage_tags)
                .setView(layout)
                .setPositiveButton("添加标签", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int which) {
                        String normalized = NoteTagManager.normalizeTag(etNewTag.getText().toString());
                        if (normalized.isEmpty()) {
                            Toast.makeText(NoteEditActivity.this, "请输入有效标签名",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        String updated = NoteTagManager.appendTags(
                                currentContent, java.util.Collections.singletonList(normalized));
                        applyTagContent(updated);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null);

        if (!tags.isEmpty()) {
            builder.setNeutralButton("移除首个标签", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int which) {
                    String updated = NoteTagManager.removeTag(currentContent, tags.get(0));
                    applyTagContent(updated);
                }
            });
        }
        builder.show();
    }

    private void applyTagContent(String updated) {
        mWorkingNote.setWorkingText(updated);
        if (mWorkingNote.getCheckListMode() == TextNote.MODE_CHECK_LIST) {
            switchToListMode(updated);
        } else {
            mNoteEditor.setText(updated);
            mNoteEditor.setSelection(mNoteEditor.getText().length());
        }
        updateNoteStats(updated);
        saveNote();
    }

    /**
     * 切换当前便签的隐私锁定状态；若尚未配置全局 PIN，则引导设置 4-6 位数字 PIN。
     */
    private void handleToggleLockNote() {
        if (!mWorkingNote.existInDatabase()) {
            saveNote();
        }
        final long noteId = mWorkingNote.getNoteId();
        if (noteId <= 0) {
            Toast.makeText(this, "请先输入内容保存后再锁定", Toast.LENGTH_SHORT).show();
            return;
        }
        if (NoteLockStore.isNoteLocked(this, noteId)) {
            NoteLockStore.unlockNote(this, noteId);
            setResult(RESULT_OK);
            Toast.makeText(this, "已解除便签锁定", Toast.LENGTH_SHORT).show();
            return;
        }
        if (NoteLockStore.hasPinConfigured(this)) {
            NoteLockStore.lockNote(this, noteId);
            setResult(RESULT_OK);
            Toast.makeText(this, "便签已加密锁定", Toast.LENGTH_SHORT).show();
            return;
        }
        showSetPinAndLockDialog(noteId);
    }

    private void showSetPinAndLockDialog(final long noteId) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad, pad, pad);

        final EditText etPin = new EditText(this);
        etPin.setHint("设置 4-6 位数字 PIN 码");
        etPin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        etPin.setSingleLine(true);

        final EditText etConfirm = new EditText(this);
        etConfirm.setHint("再次输入确认 PIN 码");
        etConfirm.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        etConfirm.setSingleLine(true);

        layout.addView(etPin);
        layout.addView(etConfirm);

        new AlertDialog.Builder(this)
                .setTitle("设置隐私锁 PIN 码")
                .setView(layout)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int which) {
                        String pin = etPin.getText().toString().trim();
                        String confirm = etConfirm.getText().toString().trim();
                        if (!PinHashHelper.isValidPin(pin)) {
                            Toast.makeText(NoteEditActivity.this, "PIN 必须为 4 到 6 位数字",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        if (!pin.equals(confirm)) {
                            Toast.makeText(NoteEditActivity.this, "两次输入的 PIN 不一致",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        NoteLockStore.setPin(NoteEditActivity.this, pin);
                        NoteLockStore.lockNote(NoteEditActivity.this, noteId);
                        setResult(RESULT_OK);
                        Toast.makeText(NoteEditActivity.this, "PIN 已保存并锁定当前便签",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /**
     * 将当前便签导出为标准 Markdown (.md) 文件并提示用户查看或分享。
     */
    private void exportCurrentNoteToMarkdown() {
        getWorkingText();
        final String content = mWorkingNote.getContent();
        if (TextUtils.isEmpty(content == null ? "" : content.trim())) {
            Toast.makeText(this, "空白便签无法导出 Markdown", Toast.LENGTH_SHORT).show();
            return;
        }
        MarkdownExporter exporter = new MarkdownExporter();
        MarkdownExporter.NoteRecord record = new MarkdownExporter.NoteRecord(
                mWorkingNote.getNoteId(),
                content,
                mWorkingNote.getModifiedDate(),
                mWorkingNote.getCheckListMode() == TextNote.MODE_CHECK_LIST);
        final String markdown = exporter.formatSingleNote(record);
        String fileName = exporter.buildSafeFileName(record);

        File exportDir = getExternalFilesDir("exports");
        if (exportDir == null) {
            exportDir = new File(getFilesDir(), "exports");
        }
        if (!exportDir.exists() && !exportDir.mkdirs()) {
            Toast.makeText(this, "创建导出目录失败", Toast.LENGTH_SHORT).show();
            return;
        }
        File outFile = new File(exportDir, fileName);
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            fos.write(markdown.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            Toast.makeText(this, "导出失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Markdown 导出成功")
                .setMessage("文件已保存至：\n" + outFile.getAbsolutePath())
                .setPositiveButton(android.R.string.ok, null)
                .setNeutralButton("分享内容", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int which) {
                        sendTo(NoteEditActivity.this, markdown);
                    }
                })
                .show();
    }

    /**
     * 弹出 AI 智能便签助手操作菜单（一键摘要、文本润色、提取待办、推荐标签）。
     */
    private void showAiAssistantMenu() {
        final LlmConfig config = LlmConfigStore.load(this);
        if (!config.isConfigured()) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.menu_ai_assistant)
                    .setMessage("尚未配置大模型 API Key，是否前往设置页填写？")
                    .setPositiveButton("去设置", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int which) {
                            startActivity(new Intent(NoteEditActivity.this,
                                    NotesPreferenceActivity.class));
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
            return;
        }

        getWorkingText();
        final String content = mWorkingNote.getContent();
        if (TextUtils.isEmpty(content == null ? "" : content.trim())) {
            Toast.makeText(this, "请先输入便签内容后再使用 AI 助手", Toast.LENGTH_SHORT).show();
            return;
        }

        final AiActionType[] actions = AiActionType.values();
        String[] labels = new String[actions.length];
        for (int i = 0; i < actions.length; i++) {
            labels[i] = actions[i].getDisplayName();
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.menu_ai_assistant)
                .setItems(labels, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int which) {
                        runAiAction(config, actions[which], content);
                    }
                })
                .show();
    }

    private void runAiAction(final LlmConfig config, final AiActionType action,
            final String content) {
        final ProgressDialog progress = ProgressDialog.show(
                this,
                action.getDisplayName(),
                "正在调用大模型分析中，请稍候...",
                true,
                false);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        final Handler mainHandler = new Handler(Looper.getMainLooper());
        executor.execute(new Runnable() {
            public void run() {
                try {
                    final AiNoteService.AiResult result =
                            new AiNoteService().execute(config, action, content);
                    mainHandler.post(new Runnable() {
                        public void run() {
                            if (progress.isShowing()) {
                                progress.dismiss();
                            }
                            if (!isFinishing()) {
                                showAiResultDialog(result);
                            }
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        public void run() {
                            if (progress.isShowing()) {
                                progress.dismiss();
                            }
                            if (!isFinishing()) {
                                new AlertDialog.Builder(NoteEditActivity.this)
                                        .setTitle("AI 请求失败")
                                        .setMessage(e.getMessage())
                                        .setPositiveButton(android.R.string.ok, null)
                                        .show();
                            }
                        }
                    });
                }
            }
        });
        executor.shutdown();
    }

    private void showAiResultDialog(final AiNoteService.AiResult result) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(result.getAction().getDisplayName() + "结果")
                .setMessage(result.getRawText())
                .setNegativeButton(android.R.string.cancel, null);

        if (result.getAction() == AiActionType.EXTRACT_TODO && !result.getTodoItems().isEmpty()) {
            builder.setPositiveButton("转为清单项", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int which) {
                    applyTodoItems(result.getTodoItems());
                }
            });
        } else if (result.getAction() == AiActionType.SUGGEST_TAGS && !result.getTags().isEmpty()) {
            builder.setPositiveButton("应用标签", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int which) {
                    getWorkingText();
                    String updated = NoteTagManager.appendTags(
                            mWorkingNote.getContent(), result.getTags());
                    applyTagContent(updated);
                }
            });
        } else {
            builder.setPositiveButton("追加到末尾", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int which) {
                    applyTextUpdate(result.getRawText(), true);
                }
            });
            builder.setNeutralButton("替换正文", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int which) {
                    applyTextUpdate(result.getRawText(), false);
                }
            });
        }
        builder.show();
    }

    private void applyTextUpdate(String text, boolean append) {
        getWorkingText();
        String base = mWorkingNote.getContent() == null ? "" : mWorkingNote.getContent();
        String updated = append
                ? (base.trim().isEmpty() ? text : base.trim() + "\n\n" + text)
                : text;
        mWorkingNote.setWorkingText(updated);
        if (mWorkingNote.getCheckListMode() == TextNote.MODE_CHECK_LIST) {
            switchToListMode(updated);
        } else {
            mNoteEditor.setText(updated);
            mNoteEditor.setSelection(mNoteEditor.getText().length());
        }
        updateNoteStats(updated);
        saveNote();
    }

    private void applyTodoItems(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (String item : items) {
            sb.append(TAG_UNCHECKED).append(" ").append(item).append("\n");
        }
        String merged = sb.toString().trim();
        mWorkingNote.setWorkingText(merged);
        mWorkingNote.setCheckListMode(TextNote.MODE_CHECK_LIST);
        switchToListMode(merged);
        updateNoteStats(merged);
        saveNote();
    }

    private String joinTags(List<String> tags) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < tags.size(); i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(tags.get(i));
        }
        return sb.toString();
    }

    /**
     * 弹出日期时间选择对话框设置便签定时提醒。
     */
    private void setReminder() {
        DateTimePickerDialog d = new DateTimePickerDialog(this, System.currentTimeMillis());
        d.setOnDateTimeSetListener(new OnDateTimeSetListener() {
            public void OnDateTimeSet(AlertDialog dialog, long date) {
                mWorkingNote.setAlertDate(date	, true);
            }
        });
        d.show();
    }

    /**
     * Share note to apps that support {@link Intent#ACTION_SEND} action
     * and {@text/plain} type
     */
    private void sendTo(Context context, String info) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.putExtra(Intent.EXTRA_TEXT, info);
        intent.setType("text/plain");
        context.startActivity(intent);
    }

    /**
     * 先保存当前便签，再关闭当前页并打开一个同文件夹下的全新空白编辑页。
     */
    private void createNewNote() {
        // Firstly, save current editing notes
        saveNote();

        // For safety, start a new NoteEditActivity
        finish();
        Intent intent = new Intent(this, NoteEditActivity.class);
        intent.setAction(Intent.ACTION_INSERT_OR_EDIT);
        intent.putExtra(Notes.INTENT_EXTRA_FOLDER_ID, mWorkingNote.getFolderId());
        startActivity(intent);
    }

    /**
     * 删除当前便签：若开启同步则先移入回收站等待同步清理，否则直接物理删除并标记删除态。
     */
    private void deleteCurrentNote() {
        if (mWorkingNote.existInDatabase()) {
            HashSet<Long> ids = new HashSet<Long>();
            long id = mWorkingNote.getNoteId();
            if (id != Notes.ID_ROOT_FOLDER) {
                ids.add(id);
            } else {
                Log.d(TAG, "Wrong note id, should not happen");
            }
            if (!isSyncMode()) {
                if (!DataUtils.batchDeleteNotes(getContentResolver(), ids)) {
                    Log.e(TAG, "Delete Note error");
                }
            } else {
                if (!DataUtils.batchMoveToFolder(getContentResolver(), ids, Notes.ID_TRASH_FOLER)) {
                    Log.e(TAG, "Move notes to trash folder error, should not happens");
                }
            }
        }
        mWorkingNote.markDeleted(true);
    }

    /**
     * 判断当前是否已绑定同步 Google 账号。
     *
     * @return {@code true} 表示处于云同步模式
     */
    private boolean isSyncMode() {
        return NotesPreferenceActivity.getSyncAccountName(this).trim().length() > 0;
    }

    /**
     * 提醒时间变更回调：向系统 {@link AlarmManager} 注册或取消该便签的唤醒广播闹钟。
     *
     * @param date 提醒时间戳（毫秒）
     * @param set  {@code true} 为设置闹钟，{@code false} 为取消闹钟
     */
    public void onClockAlertChanged(long date, boolean set) {
        /**
         * User could set clock to an unsaved note, so before setting the
         * alert clock, we should save the note first
         */
        if (!mWorkingNote.existInDatabase()) {
            saveNote();
        }
        if (mWorkingNote.getNoteId() > 0) {
            Intent intent = new Intent(this, AlarmReceiver.class);
            intent.setData(ContentUris.withAppendedId(Notes.CONTENT_NOTE_URI, mWorkingNote.getNoteId()));
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    this,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            AlarmManager alarmManager = ((AlarmManager) getSystemService(ALARM_SERVICE));
            showAlertHeader();
            if (alarmManager != null) {
                try {
                    if (!set) {
                        alarmManager.cancel(pendingIntent);
                    } else {
                        alarmManager.set(AlarmManager.RTC_WAKEUP, date, pendingIntent);
                    }
                } catch (SecurityException e) {
                    Log.w(TAG, "Alarm scheduling permission denied", e);
                }
            }
        } else {
            /**
             * There is the condition that user has input nothing (the note is
             * not worthy saving), we have no note id, remind the user that he
             * should input something
             */
            Log.e(TAG, "Clock alert setting error");
            showToast(R.string.error_note_empty_for_clock);
        }
    }

    /** 桌面微件变更回调 */
    public void onWidgetChanged() {
        updateWidget();
    }

    /**
     * 清单行删除回调：移除当前行并将残留文本追加合并至上一行末尾，同时更新后续行索引。
     *
     * @param index 被删除行索引
     * @param text  被删除行的文本内容
     */
    public void onEditTextDelete(int index, String text) {
        int childCount = mEditTextList.getChildCount();
        if (childCount == 1) {
            return;
        }

        for (int i = index + 1; i < childCount; i++) {
            ((NoteEditText) mEditTextList.getChildAt(i).findViewById(R.id.et_edit_text))
                    .setIndex(i - 1);
        }

        mEditTextList.removeViewAt(index);
        NoteEditText edit = null;
        if(index == 0) {
            edit = (NoteEditText) mEditTextList.getChildAt(0).findViewById(
                    R.id.et_edit_text);
        } else {
            edit = (NoteEditText) mEditTextList.getChildAt(index - 1).findViewById(
                    R.id.et_edit_text);
        }
        int length = edit.length();
        edit.append(text);
        edit.requestFocus();
        edit.setSelection(length);
    }

    /**
     * 清单行回车新增回调：在指定位置插入新的清单输入框并重排后续项索引。
     *
     * @param index 新行插入位置
     * @param text  带入新行的初始文本
     */
    public void onEditTextEnter(int index, String text) {
        /**
         * Should not happen, check for debug
         */
        if(index > mEditTextList.getChildCount()) {
            Log.e(TAG, "Index out of mEditTextList boundrary, should not happen");
        }

        View view = getListItem(text, index);
        mEditTextList.addView(view, index);
        NoteEditText edit = (NoteEditText) view.findViewById(R.id.et_edit_text);
        edit.requestFocus();
        edit.setSelection(0);
        for (int i = index + 1; i < mEditTextList.getChildCount(); i++) {
            ((NoteEditText) mEditTextList.getChildAt(i).findViewById(R.id.et_edit_text))
                    .setIndex(i);
        }
    }

    /**
     * 将便签正文按换行符拆分为逐行 {@code note_edit_list_item} 控件并切换为清单模式视图。
     *
     * @param text 完整便签正文
     */
    private void switchToListMode(String text) {
        mEditTextList.removeAllViews();
        String[] items = text.split("\n");
        int index = 0;
        for (String item : items) {
            if(!TextUtils.isEmpty(item)) {
                mEditTextList.addView(getListItem(item, index));
                index++;
            }
        }
        mEditTextList.addView(getListItem("", index));
        mEditTextList.getChildAt(index).findViewById(R.id.et_edit_text).requestFocus();

        mNoteEditor.setVisibility(View.GONE);
        mEditTextList.setVisibility(View.VISIBLE);
    }

    /**
     * 若存在搜索关键词 {@code userQuery}，对正文中所有匹配片段施加背景高亮样式。
     *
     * @param fullText  待渲染文本
     * @param userQuery 搜索关键词
     * @return 带高亮 Span 的文本对象
     */
    private Spannable getHighlightQueryResult(String fullText, String userQuery) {
        SpannableString spannable = new SpannableString(fullText == null ? "" : fullText);
        if (!TextUtils.isEmpty(userQuery)) {
            mPattern = Pattern.compile(userQuery);
            Matcher m = mPattern.matcher(fullText);
            int start = 0;
            while (m.find(start)) {
                spannable.setSpan(
                        new BackgroundColorSpan(this.getResources().getColor(
                                R.color.user_query_highlight)), m.start(), m.end(),
                        Spannable.SPAN_INCLUSIVE_EXCLUSIVE);
                start = m.end();
            }
        }
        return spannable;
    }

    /**
     * 构造单行清单视图：根据前缀 {@link #TAG_CHECKED}/{@link #TAG_UNCHECKED} 设置勾选框与删除线样式。
     *
     * @param item  单行原始文本
     * @param index 行索引
     * @return 填充完毕的行视图
     */
    private View getListItem(String item, int index) {
        View view = LayoutInflater.from(this).inflate(R.layout.note_edit_list_item, null);
        final NoteEditText edit = (NoteEditText) view.findViewById(R.id.et_edit_text);
        edit.setTextAppearance(this, TextAppearanceResources.getTexAppearanceResource(mFontSizeId));
        CheckBox cb = ((CheckBox) view.findViewById(R.id.cb_edit_item));
        cb.setOnCheckedChangeListener(new OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    edit.setPaintFlags(edit.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                } else {
                    edit.setPaintFlags(Paint.ANTI_ALIAS_FLAG | Paint.DEV_KERN_TEXT_FLAG);
                }
            }
        });

        if (item.startsWith(TAG_CHECKED)) {
            cb.setChecked(true);
            edit.setPaintFlags(edit.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            item = item.substring(TAG_CHECKED.length(), item.length()).trim();
        } else if (item.startsWith(TAG_UNCHECKED)) {
            cb.setChecked(false);
            edit.setPaintFlags(Paint.ANTI_ALIAS_FLAG | Paint.DEV_KERN_TEXT_FLAG);
            item = item.substring(TAG_UNCHECKED.length(), item.length()).trim();
        }

        edit.setOnTextViewChangeListener(this);
        edit.setIndex(index);
        edit.setText(getHighlightQueryResult(item, mUserQuery));
        return view;
    }

    /**
     * 清单行焦点或内容变化回调：控制对应行左侧复选框的显示与隐藏。
     *
     * @param index   行索引
     * @param hasText 是否有文本或当前聚焦
     */
    public void onTextChange(int index, boolean hasText) {
        if (index >= mEditTextList.getChildCount()) {
            Log.e(TAG, "Wrong index, should not happen");
            return;
        }
        if(hasText) {
            mEditTextList.getChildAt(index).findViewById(R.id.cb_edit_item).setVisibility(View.VISIBLE);
        } else {
            mEditTextList.getChildAt(index).findViewById(R.id.cb_edit_item).setVisibility(View.GONE);
        }
    }

    /**
     * 清单/普通文本模式切换回调：在清单控件列表与单一文本框之间相互转换并同步文本内容。
     *
     * @param oldMode 原模式
     * @param newMode 新模式
     */
    public void onCheckListModeChanged(int oldMode, int newMode) {
        if (newMode == TextNote.MODE_CHECK_LIST) {
            switchToListMode(mNoteEditor.getText().toString());
        } else {
            if (!getWorkingText()) {
                mWorkingNote.setWorkingText(mWorkingNote.getContent().replace(TAG_UNCHECKED + " ",
                        ""));
            }
            mNoteEditor.setText(getHighlightQueryResult(mWorkingNote.getContent(), mUserQuery));
            mEditTextList.setVisibility(View.GONE);
            mNoteEditor.setVisibility(View.VISIBLE);
        }
    }

    /**
     * 从当前活跃视图（清单行列表或单文本框）收集最新正文文本并写回 {@link WorkingNote}。
     *
     * @return 清单模式下是否存在已勾选条目
     */
    private boolean getWorkingText() {
        boolean hasChecked = false;
        if (mWorkingNote.getCheckListMode() == TextNote.MODE_CHECK_LIST) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < mEditTextList.getChildCount(); i++) {
                View view = mEditTextList.getChildAt(i);
                NoteEditText edit = (NoteEditText) view.findViewById(R.id.et_edit_text);
                if (!TextUtils.isEmpty(edit.getText())) {
                    if (((CheckBox) view.findViewById(R.id.cb_edit_item)).isChecked()) {
                        sb.append(TAG_CHECKED).append(" ").append(edit.getText()).append("\n");
                        hasChecked = true;
                    } else {
                        sb.append(TAG_UNCHECKED).append(" ").append(edit.getText()).append("\n");
                    }
                }
            }
            mWorkingNote.setWorkingText(sb.toString());
        } else {
            mWorkingNote.setWorkingText(mNoteEditor.getText().toString());
        }
        return hasChecked;
    }

    /**
     * 收集最新文本并持久化当前便签，保存成功时设置 {@code RESULT_OK} 通知列表刷新。
     *
     * @return 实际保存了更改返回 {@code true}
     */
    private boolean saveNote() {
        getWorkingText();
        boolean saved = mWorkingNote.saveNote();
        if (saved) {
            /**
             * There are two modes from List view to edit view, open one note,
             * create/edit a node. Opening node requires to the original
             * position in the list when back from edit view, while creating a
             * new node requires to the top of the list. This code
             * {@link #RESULT_OK} is used to identify the create/edit state
             */
            setResult(RESULT_OK);
        }
        return saved;
    }

    /**
     * 将当前便签作为快捷方式发送到系统桌面 Launcher（若便签尚未落库则先自动保存）。
     */
    private void sendToDesktop() {
        /**
         * Before send message to home, we should make sure that current
         * editing note is exists in databases. So, for new note, firstly
         * save it
         */
        if (!mWorkingNote.existInDatabase()) {
            saveNote();
        }

        if (mWorkingNote.getNoteId() > 0) {
            Intent sender = new Intent();
            Intent shortcutIntent = new Intent(this, NoteEditActivity.class);
            shortcutIntent.setAction(Intent.ACTION_VIEW);
            shortcutIntent.putExtra(Intent.EXTRA_UID, mWorkingNote.getNoteId());
            sender.putExtra(Intent.EXTRA_SHORTCUT_INTENT, shortcutIntent);
            sender.putExtra(Intent.EXTRA_SHORTCUT_NAME,
                    makeShortcutIconTitle(mWorkingNote.getContent()));
            sender.putExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE,
                    Intent.ShortcutIconResource.fromContext(this, R.drawable.icon_app));
            sender.putExtra("duplicate", true);
            sender.setAction("com.android.launcher.action.INSTALL_SHORTCUT");
            showToast(R.string.info_note_enter_desktop);
            sendBroadcast(sender);
        } else {
            /**
             * There is the condition that user has input nothing (the note is
             * not worthy saving), we have no note id, remind the user that he
             * should input something
             */
            Log.e(TAG, "Send to desktop error");
            showToast(R.string.error_note_empty_for_send_to_desktop);
        }
    }

    /**
     * 生成桌面快捷方式标题：剥离清单符号并截断至最大长度。
     *
     * @param content 便签正文
     * @return 快捷方式标题
     */
    private String makeShortcutIconTitle(String content) {
        content = content.replace(TAG_CHECKED, "");
        content = content.replace(TAG_UNCHECKED, "");
        return content.length() > SHORTCUT_ICON_TITLE_MAX_LEN ? content.substring(0,
                SHORTCUT_ICON_TITLE_MAX_LEN) : content;
    }

    /** 弹出短时 Toast 提示 */
    private void showToast(int resId) {
        showToast(resId, Toast.LENGTH_SHORT);
    }

    /** 弹出指定时长的 Toast 提示 */
    private void showToast(int resId, int duration) {
        Toast.makeText(this, resId, duration).show();
    }
}
