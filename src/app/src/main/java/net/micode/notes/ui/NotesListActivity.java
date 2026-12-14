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
import android.app.AlertDialog;
import android.app.Dialog;
import android.appwidget.AppWidgetManager;
import android.content.AsyncQueryHandler;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.AsyncTask;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.ActionMode;
import android.view.ContextMenu;
import android.view.ContextMenu.ContextMenuInfo;
import android.view.Display;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MenuItem.OnMenuItemClickListener;
import android.view.MotionEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.View.OnCreateContextMenuListener;
import android.view.View.OnTouchListener;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemClickListener;
import android.widget.AdapterView.OnItemLongClickListener;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import net.micode.notes.R;
import net.micode.notes.data.Notes;
import net.micode.notes.data.Notes.DataColumns;
import net.micode.notes.data.Notes.DataConstants;
import net.micode.notes.data.Notes.NoteColumns;
import net.micode.notes.data.Notes.TextNote;
import net.micode.notes.feature.export.MarkdownExporter;
import net.micode.notes.feature.search.NoteSearchFilter;
import net.micode.notes.feature.security.NoteLockStore;
import net.micode.notes.feature.tag.NoteTagManager;
import net.micode.notes.gtask.remote.GTaskSyncService;
import net.micode.notes.model.WorkingNote;
import net.micode.notes.tool.BackupUtils;
import net.micode.notes.tool.DataUtils;
import net.micode.notes.tool.ResourceParser;
import net.micode.notes.ui.NotesListAdapter.AppWidgetAttribute;
import net.micode.notes.widget.NoteWidgetProvider_2x;
import net.micode.notes.widget.NoteWidgetProvider_4x;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * 便签主页列表界面（UI 层主入口 Activity）。
 * <p>
 * 负责展示根目录便签与文件夹、子文件夹及通话记录文件夹内容，提供以下核心能力：
 * <ul>
 *     <li>通过 {@link BackgroundQueryHandler} 异步加载数据库游标并绑定至 {@link NotesListAdapter}；</li>
 *     <li>长按便签进入多选 {@link ActionMode}（支持全选、批量删除、批量移动文件夹）；</li>
 *     <li>长按文件夹弹出上下文菜单（打开、删除、重命名）；</li>
 *     <li>新建便签、新建文件夹、导出纯文本备份、触发云同步、搜索及跳转系统设置。</li>
 * </ul>
 */
public class NotesListActivity extends Activity implements OnClickListener, OnItemLongClickListener {
    /** 异步查询令牌：主列表/子文件夹内容 */
    private static final int FOLDER_NOTE_LIST_QUERY_TOKEN = 0;

    /** 异步查询令牌：移动目标文件夹清单 */
    private static final int FOLDER_LIST_QUERY_TOKEN      = 1;

    /** 文件夹上下文菜单项：删除 */
    private static final int MENU_FOLDER_DELETE = 0;

    /** 文件夹上下文菜单项：查看 */
    private static final int MENU_FOLDER_VIEW = 1;

    /** 文件夹上下文菜单项：重命名 */
    private static final int MENU_FOLDER_CHANGE_NAME = 2;

    /** 偏好键：是否已向首次使用用户插入欢迎引导便签 */
    private static final String PREFERENCE_ADD_INTRODUCTION = "net.micode.notes.introduction";

    /**
     * 当前列表所处的层级视图状态枚举。
     */
    private enum ListEditState {
        /** 根目录便签与文件夹视图 */
        NOTE_LIST,
        /** 用户自建子文件夹内部视图 */
        SUB_FOLDER,
        /** 系统通话记录文件夹视图 */
        CALL_RECORD_FOLDER
    };

    /** 当前列表视图状态 */
    private ListEditState mState;

    /** 异步 ContentResolver 查询处理器 */
    private BackgroundQueryHandler mBackgroundQueryHandler;

    /** 列表数据适配器 */
    private NotesListAdapter mNotesListAdapter;

    /** 主列表 ListView 控件 */
    private ListView mNotesListView;

    /** 底部悬浮新建便签按钮 */
    private Button mAddNewNote;

    /** 透明区域触摸穿透分发状态标志 */
    private boolean mDispatch;

    /** 触摸按下时的初始 Y 坐标 */
    private int mOriginY;

    /** 透传至列表的调整后 Y 坐标 */
    private int mDispatchY;

    /** 子文件夹顶部标题栏 */
    private TextView mTitleBar;

    /** 当前所在文件夹主键 ID */
    private long mCurrentFolderId;

    /** ContentResolver 实例 */
    private ContentResolver mContentResolver;

    /** 多选 ActionMode 回调处理器 */
    private ModeCallback mModeCallBack;

    /** 日志标签 */
    private static final String TAG = "NotesListActivity";

    /** 列表滚动速率常量 */
    public static final int NOTES_LISTVIEW_SCROLL_RATE = 30;

    /** 当前长按选中的条目数据对象 */
    private NoteItemData mFocusNoteDataItem;

    /** 子文件夹查询过滤条件 */
    private static final String NORMAL_SELECTION = NoteColumns.PARENT_ID + "=?";

    /** 根目录查询过滤条件（排除系统文件夹，仅当通话记录有内容时才显示通话文件夹） */
    private static final String ROOT_FOLDER_SELECTION = "(" + NoteColumns.TYPE + "<>"
            + Notes.TYPE_SYSTEM + " AND " + NoteColumns.PARENT_ID + "=?)" + " OR ("
            + NoteColumns.ID + "=" + Notes.ID_CALL_RECORD_FOLDER + " AND "
            + NoteColumns.NOTES_COUNT + ">0)";

    /** 打开已有便签的请求码 */
    private final static int REQUEST_CODE_OPEN_NODE = 102;
    /** 新建便签的请求码 */
    private final static int REQUEST_CODE_NEW_NODE  = 103;

    /** 过滤提示横幅容器与文本 */
    private View mFilterBanner;
    private TextView mFilterStatusText;
    /** 当前激活的关键词检索词 */
    private String mActiveKeywordQuery = "";
    /** 当前激活的标签筛选条件 */
    private String mActiveTagFilter = "";
    /** 当前列表排序方式 */
    private NoteSearchFilter.SortOrder mSortOrder = NoteSearchFilter.SortOrder.MODIFIED_DESC;

    /**
     * Activity 创建入口：加载列表布局、初始化控件及首次运行引导便签。
     *
     * @param savedInstanceState 状态恢复包
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.note_list);
        WindowInsetsHelper.applySystemBarInsets(this);
        initResources();

        /**
         * Insert an introduction when user firstly use this application
         */
        setAppInfoFromRawRes();
    }

    /**
     * 从编辑页返回时若发生保存变更（{@code RESULT_OK}），重置适配器游标触发重新加载。
     *
     * @param requestCode 请求码
     * @param resultCode  返回结果码
     * @param data        返回数据 Intent
     */
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (resultCode == RESULT_OK
                && (requestCode == REQUEST_CODE_OPEN_NODE || requestCode == REQUEST_CODE_NEW_NODE)) {
            mNotesListAdapter.changeCursor(null);
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    /**
     * 首次启动应用时从 {@code R.raw.introduction} 读取默认使用指南并插入一条红色引导便签。
     */
    private void setAppInfoFromRawRes() {
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(this);
        if (!sp.getBoolean(PREFERENCE_ADD_INTRODUCTION, false)) {
            StringBuilder sb = new StringBuilder();
            InputStream in = null;
            try {
                 in = getResources().openRawResource(R.raw.introduction);
                if (in != null) {
                    InputStreamReader isr = new InputStreamReader(in);
                    BufferedReader br = new BufferedReader(isr);
                    char [] buf = new char[1024];
                    int len = 0;
                    while ((len = br.read(buf)) > 0) {
                        sb.append(buf, 0, len);
                    }
                } else {
                    Log.e(TAG, "Read introduction file error");
                    return;
                }
            } catch (IOException e) {
                e.printStackTrace();
                return;
            } finally {
                if(in != null) {
                    try {
                        in.close();
                    } catch (IOException e) {
                        // TODO Auto-generated catch block
                        e.printStackTrace();
                    }
                }
            }

            WorkingNote note = WorkingNote.createEmptyNote(this, Notes.ID_ROOT_FOLDER,
                    AppWidgetManager.INVALID_APPWIDGET_ID, Notes.TYPE_WIDGET_INVALIDE,
                    ResourceParser.RED);
            note.setWorkingText(sb.toString());
            if (note.saveNote()) {
                sp.edit().putBoolean(PREFERENCE_ADD_INTRODUCTION, true).commit();
            } else {
                Log.e(TAG, "Save introduction note error");
                return;
            }
        }
    }

    /**
     * Activity 启动回调：触发异步查询以加载当前目录下的便签与文件夹列表。
     */
    @Override
    protected void onStart() {
        super.onStart();
        startAsyncNotesListQuery();
    }

    /**
     * 绑定列表视图、页脚、适配器、新建按钮及长按/点击事件监听器。
     */
    private void initResources() {
        mContentResolver = this.getContentResolver();
        mBackgroundQueryHandler = new BackgroundQueryHandler(this.getContentResolver());
        mCurrentFolderId = Notes.ID_ROOT_FOLDER;
        mNotesListView = (ListView) findViewById(R.id.notes_list);
        mNotesListView.addFooterView(LayoutInflater.from(this).inflate(R.layout.note_list_footer, null),
                null, false);
        mNotesListView.setOnItemClickListener(new OnListItemClickListener());
        mNotesListView.setOnItemLongClickListener(this);
        mNotesListAdapter = new NotesListAdapter(this);
        mNotesListView.setAdapter(mNotesListAdapter);
        mAddNewNote = (Button) findViewById(R.id.btn_new_note);
        mAddNewNote.setOnClickListener(this);
        mAddNewNote.setOnTouchListener(new NewNoteOnTouchListener());
        mDispatch = false;
        mDispatchY = 0;
        mOriginY = 0;
        mTitleBar = (TextView) findViewById(R.id.tv_title_bar);
        mFilterBanner = findViewById(R.id.ll_filter_banner);
        mFilterStatusText = (TextView) findViewById(R.id.tv_filter_status);
        Button clearFilterBtn = (Button) findViewById(R.id.btn_clear_filter);
        if (clearFilterBtn != null) {
            clearFilterBtn.setOnClickListener(new OnClickListener() {
                public void onClick(View v) {
                    clearActiveFilters();
                }
            });
        }
        mState = ListEditState.NOTE_LIST;
        mModeCallBack = new ModeCallback();
    }

    private void clearActiveFilters() {
        mActiveKeywordQuery = "";
        mActiveTagFilter = "";
        updateFilterBanner();
        startAsyncNotesListQuery();
    }

    private void updateFilterBanner() {
        if (mFilterBanner == null || mFilterStatusText == null) {
            return;
        }
        boolean hasQuery = !TextUtils.isEmpty(mActiveKeywordQuery);
        boolean hasTag = !TextUtils.isEmpty(mActiveTagFilter);
        boolean isCreatedSort = mSortOrder == NoteSearchFilter.SortOrder.CREATED_DESC;
        if (!hasQuery && !hasTag && !isCreatedSort) {
            mFilterBanner.setVisibility(View.GONE);
            return;
        }
        StringBuilder sb = new StringBuilder();
        if (hasQuery) {
            sb.append("搜索: \"").append(mActiveKeywordQuery).append('"');
        }
        if (hasTag) {
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append("标签: ").append(mActiveTagFilter);
        }
        if (isCreatedSort) {
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append("排序: 按创建时间");
        }
        mFilterStatusText.setText(sb.toString());
        mFilterBanner.setVisibility(View.VISIBLE);
    }

    /**
     * 列表多选批量操作回调类：管理 ActionMode 顶部全选下拉菜单、选中状态维护与删除/移动菜单分发。
     */
    private class ModeCallback implements ListView.MultiChoiceModeListener, OnMenuItemClickListener {
        private DropdownMenu mDropDownMenu;
        private ActionMode mActionMode;
        private MenuItem mMoveMenu;

        public boolean onCreateActionMode(ActionMode mode, Menu menu) {
            getMenuInflater().inflate(R.menu.note_list_options, menu);
            menu.findItem(R.id.delete).setOnMenuItemClickListener(this);
            mMoveMenu = menu.findItem(R.id.move);
            if (mFocusNoteDataItem.getParentId() == Notes.ID_CALL_RECORD_FOLDER
                    || DataUtils.getUserFolderCount(mContentResolver) == 0) {
                mMoveMenu.setVisible(false);
            } else {
                mMoveMenu.setVisible(true);
                mMoveMenu.setOnMenuItemClickListener(this);
            }
            mActionMode = mode;
            mNotesListAdapter.setChoiceMode(true);
            mNotesListView.setLongClickable(false);
            mAddNewNote.setVisibility(View.GONE);

            View customView = LayoutInflater.from(NotesListActivity.this).inflate(
                    R.layout.note_list_dropdown_menu, null);
            mode.setCustomView(customView);
            mDropDownMenu = new DropdownMenu(NotesListActivity.this,
                    (Button) customView.findViewById(R.id.selection_menu),
                    R.menu.note_list_dropdown);
            mDropDownMenu.setOnDropdownMenuItemClickListener(new PopupMenu.OnMenuItemClickListener(){
                public boolean onMenuItemClick(MenuItem item) {
                    mNotesListAdapter.selectAll(!mNotesListAdapter.isAllSelected());
                    updateMenu();
                    return true;
                }

            });
            return true;
        }

        private void updateMenu() {
            int selectedCount = mNotesListAdapter.getSelectedCount();
            // Update dropdown menu
            String format = getResources().getString(R.string.menu_select_title, selectedCount);
            mDropDownMenu.setTitle(format);
            MenuItem item = mDropDownMenu.findItem(R.id.action_select_all);
            if (item != null) {
                if (mNotesListAdapter.isAllSelected()) {
                    item.setChecked(true);
                    item.setTitle(R.string.menu_deselect_all);
                } else {
                    item.setChecked(false);
                    item.setTitle(R.string.menu_select_all);
                }
            }
        }

        public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
            // TODO Auto-generated method stub
            return false;
        }

        public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
            // TODO Auto-generated method stub
            return false;
        }

        public void onDestroyActionMode(ActionMode mode) {
            mNotesListAdapter.setChoiceMode(false);
            mNotesListView.setLongClickable(true);
            mAddNewNote.setVisibility(View.VISIBLE);
        }

        public void finishActionMode() {
            mActionMode.finish();
        }

        public void onItemCheckedStateChanged(ActionMode mode, int position, long id,
                boolean checked) {
            mNotesListAdapter.setCheckedItem(position, checked);
            updateMenu();
        }

        public boolean onMenuItemClick(MenuItem item) {
            if (mNotesListAdapter.getSelectedCount() == 0) {
                Toast.makeText(NotesListActivity.this, getString(R.string.menu_select_none),
                        Toast.LENGTH_SHORT).show();
                return true;
            }

            int id = item.getItemId();
            if (id == R.id.delete) {
                AlertDialog.Builder builder = new AlertDialog.Builder(NotesListActivity.this);
                builder.setTitle(getString(R.string.alert_title_delete));
                builder.setIcon(android.R.drawable.ic_dialog_alert);
                builder.setMessage(getString(R.string.alert_message_delete_notes,
                                         mNotesListAdapter.getSelectedCount()));
                builder.setPositiveButton(android.R.string.ok,
                                         new DialogInterface.OnClickListener() {
                                             public void onClick(DialogInterface dialog,
                                                     int which) {
                                                 batchDelete();
                                             }
                                         });
                builder.setNegativeButton(android.R.string.cancel, null);
                builder.show();
            } else if (id == R.id.move) {
                startQueryDestinationFolders();
            } else {
                return false;
            }
            return true;
        }
    }

    /**
     * 新建按钮透明区域触摸监听器：将点击在按钮上方斜切透明区内的事件透传给底层 ListView，
     * 避免遮挡最后一条便签的点击操作。
     */
    private class NewNoteOnTouchListener implements OnTouchListener {

        public boolean onTouch(View v, MotionEvent event) {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN: {
                    Display display = getWindowManager().getDefaultDisplay();
                    int screenHeight = display.getHeight();
                    int newNoteViewHeight = mAddNewNote.getHeight();
                    int start = screenHeight - newNoteViewHeight;
                    int eventY = start + (int) event.getY();
                    /**
                     * Minus TitleBar's height
                     */
                    if (mState == ListEditState.SUB_FOLDER) {
                        eventY -= mTitleBar.getHeight();
                        start -= mTitleBar.getHeight();
                    }
                    /**
                     * HACKME:When click the transparent part of "New Note" button, dispatch
                     * the event to the list view behind this button. The transparent part of
                     * "New Note" button could be expressed by formula y=-0.12x+94（Unit:pixel）
                     * and the line top of the button. The coordinate based on left of the "New
                     * Note" button. The 94 represents maximum height of the transparent part.
                     * Notice that, if the background of the button changes, the formula should
                     * also change. This is very bad, just for the UI designer's strong requirement.
                     */
                    if (event.getY() < (event.getX() * (-0.12) + 94)) {
                        View view = mNotesListView.getChildAt(mNotesListView.getChildCount() - 1
                                - mNotesListView.getFooterViewsCount());
                        if (view != null && view.getBottom() > start
                                && (view.getTop() < (start + 94))) {
                            mOriginY = (int) event.getY();
                            mDispatchY = eventY;
                            event.setLocation(event.getX(), mDispatchY);
                            mDispatch = true;
                            return mNotesListView.dispatchTouchEvent(event);
                        }
                    }
                    break;
                }
                case MotionEvent.ACTION_MOVE: {
                    if (mDispatch) {
                        mDispatchY += (int) event.getY() - mOriginY;
                        event.setLocation(event.getX(), mDispatchY);
                        return mNotesListView.dispatchTouchEvent(event);
                    }
                    break;
                }
                default: {
                    if (mDispatch) {
                        event.setLocation(event.getX(), mDispatchY);
                        mDispatch = false;
                        return mNotesListView.dispatchTouchEvent(event);
                    }
                    break;
                }
            }
            return false;
        }

    };

    /**
     * 发起异步数据库查询，按类型降序及当前选定排序字段拉取列表（支持关键词实时过滤）。
     */
    private void startAsyncNotesListQuery() {
        String baseSelection = (mCurrentFolderId == Notes.ID_ROOT_FOLDER) ? ROOT_FOLDER_SELECTION
                : NORMAL_SELECTION;
        List<String> args = new ArrayList<String>();
        args.add(String.valueOf(mCurrentFolderId));

        String selection = baseSelection;
        if (!TextUtils.isEmpty(mActiveKeywordQuery) || !TextUtils.isEmpty(mActiveTagFilter)) {
            StringBuilder kwBuilder = new StringBuilder();
            kwBuilder.append("(").append(baseSelection).append(")");
            if (!TextUtils.isEmpty(mActiveKeywordQuery)) {
                String[] tokens = mActiveKeywordQuery.trim().split("\\s+");
                for (String token : tokens) {
                    if (!token.isEmpty()) {
                        kwBuilder.append(" AND ").append(NoteColumns.SNIPPET).append(" LIKE ?");
                        args.add("%" + token + "%");
                    }
                }
            }
            if (!TextUtils.isEmpty(mActiveTagFilter)) {
                kwBuilder.append(" AND ").append(NoteColumns.SNIPPET).append(" LIKE ?");
                args.add("%" + mActiveTagFilter + "%");
            }
            selection = kwBuilder.toString();
        }

        String dateCol = mSortOrder == NoteSearchFilter.SortOrder.CREATED_DESC
                ? NoteColumns.CREATED_DATE
                : NoteColumns.MODIFIED_DATE;
        mBackgroundQueryHandler.startQuery(FOLDER_NOTE_LIST_QUERY_TOKEN, null,
                Notes.CONTENT_NOTE_URI, NoteItemData.PROJECTION, selection,
                args.toArray(new String[0]), NoteColumns.TYPE + " DESC," + dateCol + " DESC");
    }

    /**
     * 异步查询处理器：区分主列表刷新与移动目标文件夹列表弹窗两个查询令牌。
     */
    private final class BackgroundQueryHandler extends AsyncQueryHandler {
        public BackgroundQueryHandler(ContentResolver contentResolver) {
            super(contentResolver);
        }

        @Override
        protected void onQueryComplete(int token, Object cookie, Cursor cursor) {
            switch (token) {
                case FOLDER_NOTE_LIST_QUERY_TOKEN:
                    mNotesListAdapter.changeCursor(cursor);
                    break;
                case FOLDER_LIST_QUERY_TOKEN:
                    if (cursor != null && cursor.getCount() > 0) {
                        showFolderListMenu(cursor);
                    } else {
                        Log.e(TAG, "Query folder failed");
                    }
                    break;
                default:
                    return;
            }
        }
    }

    /**
     * 弹出目标文件夹选择对话框，用户选中后批量将勾选便签移动至该文件夹。
     *
     * @param cursor 目标文件夹数据库游标
     */
    private void showFolderListMenu(Cursor cursor) {
        AlertDialog.Builder builder = new AlertDialog.Builder(NotesListActivity.this);
        builder.setTitle(R.string.menu_title_select_folder);
        final FoldersListAdapter adapter = new FoldersListAdapter(this, cursor);
        builder.setAdapter(adapter, new DialogInterface.OnClickListener() {

            public void onClick(DialogInterface dialog, int which) {
                DataUtils.batchMoveToFolder(mContentResolver,
                        mNotesListAdapter.getSelectedItemIds(), adapter.getItemId(which));
                Toast.makeText(
                        NotesListActivity.this,
                        getString(R.string.format_move_notes_to_folder,
                                mNotesListAdapter.getSelectedCount(),
                                adapter.getFolderName(NotesListActivity.this, which)),
                        Toast.LENGTH_SHORT).show();
                mModeCallBack.finishActionMode();
            }
        });
        builder.show();
    }

    /**
     * 在当前文件夹下跳转 {@link NoteEditActivity} 创建一条新便签。
     */
    private void createNewNote() {
        Intent intent = new Intent(this, NoteEditActivity.class);
        intent.setAction(Intent.ACTION_INSERT_OR_EDIT);
        intent.putExtra(Notes.INTENT_EXTRA_FOLDER_ID, mCurrentFolderId);
        this.startActivityForResult(intent, REQUEST_CODE_NEW_NODE);
    }

    /**
     * 在后台异步任务中执行批量删除（未同步时物理删除，已同步时移入回收站），并在完成后刷新对应桌面微件。
     */
    private void batchDelete() {
        new AsyncTask<Void, Void, HashSet<AppWidgetAttribute>>() {
            protected HashSet<AppWidgetAttribute> doInBackground(Void... unused) {
                HashSet<AppWidgetAttribute> widgets = mNotesListAdapter.getSelectedWidget();
                if (!isSyncMode()) {
                    // if not synced, delete notes directly
                    if (DataUtils.batchDeleteNotes(mContentResolver, mNotesListAdapter
                            .getSelectedItemIds())) {
                    } else {
                        Log.e(TAG, "Delete notes error, should not happens");
                    }
                } else {
                    // in sync mode, we'll move the deleted note into the trash
                    // folder
                    if (!DataUtils.batchMoveToFolder(mContentResolver, mNotesListAdapter
                            .getSelectedItemIds(), Notes.ID_TRASH_FOLER)) {
                        Log.e(TAG, "Move notes to trash folder error, should not happens");
                    }
                }
                return widgets;
            }

            @Override
            protected void onPostExecute(HashSet<AppWidgetAttribute> widgets) {
                if (widgets != null) {
                    for (AppWidgetAttribute widget : widgets) {
                        if (widget.widgetId != AppWidgetManager.INVALID_APPWIDGET_ID
                                && widget.widgetType != Notes.TYPE_WIDGET_INVALIDE) {
                            updateWidget(widget.widgetId, widget.widgetType);
                        }
                    }
                }
                mModeCallBack.finishActionMode();
            }
        }.execute();
    }

    /**
     * 删除指定用户文件夹并同步刷新该文件夹内便签绑定的桌面微件。
     *
     * @param folderId 待删除文件夹 ID
     */
    private void deleteFolder(long folderId) {
        if (folderId == Notes.ID_ROOT_FOLDER) {
            Log.e(TAG, "Wrong folder id, should not happen " + folderId);
            return;
        }

        HashSet<Long> ids = new HashSet<Long>();
        ids.add(folderId);
        HashSet<AppWidgetAttribute> widgets = DataUtils.getFolderNoteWidget(mContentResolver,
                folderId);
        if (!isSyncMode()) {
            // if not synced, delete folder directly
            DataUtils.batchDeleteNotes(mContentResolver, ids);
        } else {
            // in sync mode, we'll move the deleted folder into the trash folder
            DataUtils.batchMoveToFolder(mContentResolver, ids, Notes.ID_TRASH_FOLER);
        }
        if (widgets != null) {
            for (AppWidgetAttribute widget : widgets) {
                if (widget.widgetId != AppWidgetManager.INVALID_APPWIDGET_ID
                        && widget.widgetType != Notes.TYPE_WIDGET_INVALIDE) {
                    updateWidget(widget.widgetId, widget.widgetType);
                }
            }
        }
    }

    /**
     * 打开指定便签进入编辑页；若该便签已开启隐私锁，则先弹窗校验 PIN 码。
     *
     * @param data 被点击的便签数据项
     */
    private void openNode(final NoteItemData data) {
        if (NoteLockStore.isNoteLocked(this, data.getId())) {
            final EditText etPin = new EditText(this);
            etPin.setHint("请输入 4-6 位隐私锁 PIN 码");
            etPin.setInputType(InputType.TYPE_CLASS_NUMBER
                    | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
            etPin.setSingleLine(true);

            new AlertDialog.Builder(this)
                    .setTitle("隐私便签已锁定")
                    .setView(etPin)
                    .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int which) {
                            String input = etPin.getText().toString().trim();
                            if (NoteLockStore.verifyPin(NotesListActivity.this, input)) {
                                launchNoteEditor(data.getId());
                            } else {
                                Toast.makeText(NotesListActivity.this, "PIN 码错误",
                                        Toast.LENGTH_SHORT).show();
                            }
                        }
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
            return;
        }
        launchNoteEditor(data.getId());
    }

    private void launchNoteEditor(long noteId) {
        Intent intent = new Intent(this, NoteEditActivity.class);
        intent.setAction(Intent.ACTION_VIEW);
        intent.putExtra(Intent.EXTRA_UID, noteId);
        this.startActivityForResult(intent, REQUEST_CODE_OPEN_NODE);
    }

    /**
     * 进入指定子文件夹或通话记录文件夹，更新状态与顶部标题栏并重新查询列表。
     *
     * @param data 被点击的文件夹数据项
     */
    private void openFolder(NoteItemData data) {
        mCurrentFolderId = data.getId();
        startAsyncNotesListQuery();
        if (data.getId() == Notes.ID_CALL_RECORD_FOLDER) {
            mState = ListEditState.CALL_RECORD_FOLDER;
            mAddNewNote.setVisibility(View.GONE);
        } else {
            mState = ListEditState.SUB_FOLDER;
        }
        if (data.getId() == Notes.ID_CALL_RECORD_FOLDER) {
            mTitleBar.setText(R.string.call_record_folder_name);
        } else {
            mTitleBar.setText(data.getSnippet());
        }
        mTitleBar.setVisibility(View.VISIBLE);
    }

    /**
     * 按钮点击回调：响应“新建便签”悬浮按钮点击。
     *
     * @param v 被点击视图
     */
    public void onClick(View v) {
        if (v.getId() == R.id.btn_new_note) {
            createNewNote();
        }
    }

    private void showSoftInput() {
        InputMethodManager inputMethodManager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (inputMethodManager != null) {
            inputMethodManager.toggleSoftInput(InputMethodManager.SHOW_FORCED, 0);
        }
    }

    private void hideSoftInput(View view) {
        InputMethodManager inputMethodManager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        inputMethodManager.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }

    /**
     * 弹出新建文件夹或重命名文件夹输入对话框，带重名校验与空输入确定按钮禁用控制。
     *
     * @param create {@code true} 表示新建文件夹，{@code false} 表示重命名当前长按文件夹
     */
    private void showCreateOrModifyFolderDialog(final boolean create) {
        final AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_edit_text, null);
        final EditText etName = (EditText) view.findViewById(R.id.et_foler_name);
        showSoftInput();
        if (!create) {
            if (mFocusNoteDataItem != null) {
                etName.setText(mFocusNoteDataItem.getSnippet());
                builder.setTitle(getString(R.string.menu_folder_change_name));
            } else {
                Log.e(TAG, "The long click data item is null");
                return;
            }
        } else {
            etName.setText("");
            builder.setTitle(this.getString(R.string.menu_create_folder));
        }

        builder.setPositiveButton(android.R.string.ok, null);
        builder.setNegativeButton(android.R.string.cancel, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface dialog, int which) {
                hideSoftInput(etName);
            }
        });

        final Dialog dialog = builder.setView(view).show();
        final Button positive = (Button)dialog.findViewById(android.R.id.button1);
        positive.setOnClickListener(new OnClickListener() {
            /**
     * 按钮点击回调：响应“新建便签”悬浮按钮点击。
     *
     * @param v 被点击视图
     */
    public void onClick(View v) {
                hideSoftInput(etName);
                String name = etName.getText().toString();
                if (DataUtils.checkVisibleFolderName(mContentResolver, name)) {
                    Toast.makeText(NotesListActivity.this, getString(R.string.folder_exist, name),
                            Toast.LENGTH_LONG).show();
                    etName.setSelection(0, etName.length());
                    return;
                }
                if (!create) {
                    if (!TextUtils.isEmpty(name)) {
                        ContentValues values = new ContentValues();
                        values.put(NoteColumns.SNIPPET, name);
                        values.put(NoteColumns.TYPE, Notes.TYPE_FOLDER);
                        values.put(NoteColumns.LOCAL_MODIFIED, 1);
                        mContentResolver.update(Notes.CONTENT_NOTE_URI, values, NoteColumns.ID
                                + "=?", new String[] {
                            String.valueOf(mFocusNoteDataItem.getId())
                        });
                    }
                } else if (!TextUtils.isEmpty(name)) {
                    ContentValues values = new ContentValues();
                    values.put(NoteColumns.SNIPPET, name);
                    values.put(NoteColumns.TYPE, Notes.TYPE_FOLDER);
                    mContentResolver.insert(Notes.CONTENT_NOTE_URI, values);
                }
                dialog.dismiss();
            }
        });

        if (TextUtils.isEmpty(etName.getText())) {
            positive.setEnabled(false);
        }
        /**
         * When the name edit text is null, disable the positive button
         */
        etName.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // TODO Auto-generated method stub

            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (TextUtils.isEmpty(etName.getText())) {
                    positive.setEnabled(false);
                } else {
                    positive.setEnabled(true);
                }
            }

            public void afterTextChanged(Editable s) {
                // TODO Auto-generated method stub

            }
        });
    }

    /**
     * 返回键处理：处于子文件夹或通话记录文件夹时返回根目录列表，否则正常退出应用。
     */
    @Override
    public void onBackPressed() {
        switch (mState) {
            case SUB_FOLDER:
                mCurrentFolderId = Notes.ID_ROOT_FOLDER;
                mState = ListEditState.NOTE_LIST;
                startAsyncNotesListQuery();
                mTitleBar.setVisibility(View.GONE);
                break;
            case CALL_RECORD_FOLDER:
                mCurrentFolderId = Notes.ID_ROOT_FOLDER;
                mState = ListEditState.NOTE_LIST;
                mAddNewNote.setVisibility(View.VISIBLE);
                mTitleBar.setVisibility(View.GONE);
                startAsyncNotesListQuery();
                break;
            case NOTE_LIST:
                super.onBackPressed();
                break;
            default:
                break;
        }
    }

    /**
     * 发送广播刷新指定桌面微件内容。
     *
     * @param appWidgetId   微件 ID
     * @param appWidgetType 微件尺寸类型
     */
    private void updateWidget(int appWidgetId, int appWidgetType) {
        Intent intent = new Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        if (appWidgetType == Notes.TYPE_WIDGET_2X) {
            intent.setClass(this, NoteWidgetProvider_2x.class);
        } else if (appWidgetType == Notes.TYPE_WIDGET_4X) {
            intent.setClass(this, NoteWidgetProvider_4x.class);
        } else {
            Log.e(TAG, "Unspported widget type");
            return;
        }

        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, new int[] {
            appWidgetId
        });

        sendBroadcast(intent);
        setResult(RESULT_OK, intent);
    }

    private final OnCreateContextMenuListener mFolderOnCreateContextMenuListener = new OnCreateContextMenuListener() {
        public void onCreateContextMenu(ContextMenu menu, View v, ContextMenuInfo menuInfo) {
            if (mFocusNoteDataItem != null) {
                menu.setHeaderTitle(mFocusNoteDataItem.getSnippet());
                menu.add(0, MENU_FOLDER_VIEW, 0, R.string.menu_folder_view);
                menu.add(0, MENU_FOLDER_DELETE, 0, R.string.menu_folder_delete);
                menu.add(0, MENU_FOLDER_CHANGE_NAME, 0, R.string.menu_folder_change_name);
            }
        }
    };

    @Override
    public void onContextMenuClosed(Menu menu) {
        if (mNotesListView != null) {
            mNotesListView.setOnCreateContextMenuListener(null);
        }
        super.onContextMenuClosed(menu);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        if (mFocusNoteDataItem == null) {
            Log.e(TAG, "The long click data item is null");
            return false;
        }
        switch (item.getItemId()) {
            case MENU_FOLDER_VIEW:
                openFolder(mFocusNoteDataItem);
                break;
            case MENU_FOLDER_DELETE:
                AlertDialog.Builder builder = new AlertDialog.Builder(this);
                builder.setTitle(getString(R.string.alert_title_delete));
                builder.setIcon(android.R.drawable.ic_dialog_alert);
                builder.setMessage(getString(R.string.alert_message_delete_folder));
                builder.setPositiveButton(android.R.string.ok,
                        new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface dialog, int which) {
                                deleteFolder(mFocusNoteDataItem.getId());
                            }
                        });
                builder.setNegativeButton(android.R.string.cancel, null);
                builder.show();
                break;
            case MENU_FOLDER_CHANGE_NAME:
                showCreateOrModifyFolderDialog(false);
                break;
            default:
                break;
        }

        return true;
    }

    /**
     * 每次打开选项菜单时按当前所在视图层级加载对应菜单布局并同步“同步/取消同步”标题。
     *
     * @param menu 选项菜单
     * @return 始终返回 {@code true}
     */
    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        menu.clear();
        if (mState == ListEditState.NOTE_LIST) {
            getMenuInflater().inflate(R.menu.note_list, menu);
            // set sync or sync_cancel
            menu.findItem(R.id.menu_sync).setTitle(
                    GTaskSyncService.isSyncing() ? R.string.menu_sync_cancel : R.string.menu_sync);
        } else if (mState == ListEditState.SUB_FOLDER) {
            getMenuInflater().inflate(R.menu.sub_folder, menu);
        } else if (mState == ListEditState.CALL_RECORD_FOLDER) {
            getMenuInflater().inflate(R.menu.call_record_folder, menu);
        } else {
            Log.e(TAG, "Wrong state:" + mState);
        }
        return true;
    }

    /**
     * 处理主界面选项菜单点击事件（新建文件夹、导出文本、云同步、设置、新建便签、搜索）。
     *
     * @param item 菜单项
     * @return 始终返回 {@code true}
     */
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_new_folder) {
            showCreateOrModifyFolderDialog(true);
        } else if (id == R.id.menu_export_text) {
            exportNoteToText();
        } else if (id == R.id.menu_sync) {
            if (isSyncMode()) {
                if (TextUtils.equals(item.getTitle(), getString(R.string.menu_sync))) {
                    GTaskSyncService.startSync(this);
                } else {
                    GTaskSyncService.cancelSync(this);
                }
            } else {
                startPreferenceActivity();
            }
        } else if (id == R.id.menu_setting) {
            startPreferenceActivity();
        } else if (id == R.id.menu_new_note) {
            createNewNote();
        } else if (id == R.id.menu_search) {
            showKeywordSearchDialog();
        } else if (id == R.id.menu_sort) {
            toggleSortOrder();
        } else if (id == R.id.menu_export_md) {
            exportAllNotesToMarkdown();
        } else if (id == R.id.menu_filter_tag) {
            showTagFilterDialog();
        }
        return true;
    }

    /**
     * 汇总全部便签中的 {@code #标签} 并弹出按标签筛选对话框。
     */
    private void showTagFilterDialog() {
        List<String> snippets = new ArrayList<String>();
        Cursor c = mContentResolver.query(
                Notes.CONTENT_NOTE_URI,
                new String[] { NoteColumns.SNIPPET },
                NoteColumns.TYPE + "=? AND " + NoteColumns.PARENT_ID + "<>?",
                new String[] { String.valueOf(Notes.TYPE_NOTE), String.valueOf(Notes.ID_TRASH_FOLER) },
                null);
        if (c != null) {
            try {
                while (c.moveToNext()) {
                    snippets.add(c.getString(0));
                }
            } finally {
                c.close();
            }
        }

        final List<String> allTags = NoteTagManager.collectAllUniqueTags(snippets);
        if (allTags.isEmpty()) {
            Toast.makeText(this, "暂无 #标签，可在编辑页使用“标签管理”添加", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] items = new String[allTags.size() + 1];
        items[0] = "全部标签（清除筛选）";
        for (int i = 0; i < allTags.size(); i++) {
            items[i + 1] = allTags.get(i);
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.menu_filter_tag)
                .setItems(items, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int which) {
                        mActiveTagFilter = which == 0 ? "" : allTags.get(which - 1);
                        updateFilterBanner();
                        startAsyncNotesListQuery();
                    }
                })
                .show();
    }

    /**
     * 弹出多关键字检索对话框，实时过滤当前文件夹下的便签记录。
     */
    private void showKeywordSearchDialog() {
        final EditText etQuery = new EditText(this);
        etQuery.setHint("输入关键词（空格分隔支持多词组合）");
        etQuery.setText(mActiveKeywordQuery);
        etQuery.setSingleLine(true);

        new AlertDialog.Builder(this)
                .setTitle(R.string.menu_search)
                .setView(etQuery)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int which) {
                        mActiveKeywordQuery = etQuery.getText().toString().trim();
                        updateFilterBanner();
                        startAsyncNotesListQuery();
                    }
                })
                .setNeutralButton("清除", new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int which) {
                        clearActiveFilters();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /**
     * 切换列表排序维度（按最后修改时间倒序 / 按创建时间倒序）。
     */
    private void toggleSortOrder() {
        mSortOrder = mSortOrder == NoteSearchFilter.SortOrder.MODIFIED_DESC
                ? NoteSearchFilter.SortOrder.CREATED_DESC
                : NoteSearchFilter.SortOrder.MODIFIED_DESC;
        updateFilterBanner();
        startAsyncNotesListQuery();
        Toast.makeText(
                this,
                mSortOrder == NoteSearchFilter.SortOrder.CREATED_DESC
                        ? "已切换为按创建时间倒序"
                        : "已切换为按修改时间倒序",
                Toast.LENGTH_SHORT).show();
    }

    /**
     * 批量将全部有效便签导出为一份汇总 Markdown 文件。
     */
    private void exportAllNotesToMarkdown() {
        List<MarkdownExporter.NoteRecord> records = loadAllNoteRecordsForMarkdown();
        if (records.isEmpty()) {
            Toast.makeText(this, "当前没有可导出的便签", Toast.LENGTH_SHORT).show();
            return;
        }
        MarkdownExporter exporter = new MarkdownExporter();
        final String markdown = exporter.formatBatchNotes(records);

        File exportDir = getExternalFilesDir("exports");
        if (exportDir == null) {
            exportDir = new File(getFilesDir(), "exports");
        }
        if (!exportDir.exists() && !exportDir.mkdirs()) {
            Toast.makeText(this, "创建导出目录失败", Toast.LENGTH_SHORT).show();
            return;
        }
        File outFile = new File(exportDir, "MiNotes_Export_" + System.currentTimeMillis() + ".md");
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            fos.write(markdown.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            Toast.makeText(this, "Markdown 导出失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("批量 Markdown 导出成功")
                .setMessage("共导出 " + records.size() + " 条便签至：\n" + outFile.getAbsolutePath())
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private List<MarkdownExporter.NoteRecord> loadAllNoteRecordsForMarkdown() {
        List<MarkdownExporter.NoteRecord> list = new ArrayList<MarkdownExporter.NoteRecord>();
        Cursor c = mContentResolver.query(
                Notes.CONTENT_NOTE_URI,
                new String[] { NoteColumns.ID, NoteColumns.SNIPPET, NoteColumns.MODIFIED_DATE },
                NoteColumns.TYPE + "=? AND " + NoteColumns.PARENT_ID + "<>?",
                new String[] { String.valueOf(Notes.TYPE_NOTE), String.valueOf(Notes.ID_TRASH_FOLER) },
                NoteColumns.MODIFIED_DATE + " DESC");
        if (c == null) {
            return list;
        }
        try {
            while (c.moveToNext()) {
                long noteId = c.getLong(0);
                String snippet = c.getString(1);
                long modified = c.getLong(2);
                boolean checklist = isNoteChecklistMode(noteId);
                list.add(new MarkdownExporter.NoteRecord(noteId, snippet, modified, checklist));
            }
        } finally {
            c.close();
        }
        return list;
    }

    private boolean isNoteChecklistMode(long noteId) {
        Cursor dc = mContentResolver.query(
                Notes.CONTENT_DATA_URI,
                new String[] { DataColumns.DATA1 },
                DataColumns.NOTE_ID + "=? AND " + DataColumns.MIME_TYPE + "=?",
                new String[] { String.valueOf(noteId), DataConstants.NOTE },
                null);
        if (dc == null) {
            return false;
        }
        try {
            if (dc.moveToFirst()) {
                return dc.getInt(0) == TextNote.MODE_CHECK_LIST;
            }
        } finally {
            dc.close();
        }
        return false;
    }

    @Override
    public boolean onSearchRequested() {
        startSearch(null, false, null /* appData */, false);
        return true;
    }

    /**
     * 异步调用 {@link BackupUtils#exportToText()} 将全部便签导出到外部存储文本文件，并弹窗展示结果路径。
     */
    private void exportNoteToText() {
        final BackupUtils backup = BackupUtils.getInstance(NotesListActivity.this);
        new AsyncTask<Void, Void, Integer>() {

            @Override
            protected Integer doInBackground(Void... unused) {
                return backup.exportToText();
            }

            @Override
            protected void onPostExecute(Integer result) {
                if (result == BackupUtils.STATE_SD_CARD_UNMOUONTED) {
                    AlertDialog.Builder builder = new AlertDialog.Builder(NotesListActivity.this);
                    builder.setTitle(NotesListActivity.this
                            .getString(R.string.failed_sdcard_export));
                    builder.setMessage(NotesListActivity.this
                            .getString(R.string.error_sdcard_unmounted));
                    builder.setPositiveButton(android.R.string.ok, null);
                    builder.show();
                } else if (result == BackupUtils.STATE_SUCCESS) {
                    AlertDialog.Builder builder = new AlertDialog.Builder(NotesListActivity.this);
                    builder.setTitle(NotesListActivity.this
                            .getString(R.string.success_sdcard_export));
                    builder.setMessage(NotesListActivity.this.getString(
                            R.string.format_exported_file_location, backup
                                    .getExportedTextFileName(), backup.getExportedTextFileDir()));
                    builder.setPositiveButton(android.R.string.ok, null);
                    builder.show();
                } else if (result == BackupUtils.STATE_SYSTEM_ERROR) {
                    AlertDialog.Builder builder = new AlertDialog.Builder(NotesListActivity.this);
                    builder.setTitle(NotesListActivity.this
                            .getString(R.string.failed_sdcard_export));
                    builder.setMessage(NotesListActivity.this
                            .getString(R.string.error_sdcard_export));
                    builder.setPositiveButton(android.R.string.ok, null);
                    builder.show();
                }
            }

        }.execute();
    }

    /**
     * 判断当前是否已绑定同步 Google 账号。
     *
     * @return {@code true} 表示处于同步模式
     */
    private boolean isSyncMode() {
        return NotesPreferenceActivity.getSyncAccountName(this).trim().length() > 0;
    }

    /**
     * 跳转至系统设置界面 {@link NotesPreferenceActivity}。
     */
    private void startPreferenceActivity() {
        Activity from = getParent() != null ? getParent() : this;
        Intent intent = new Intent(from, NotesPreferenceActivity.class);
        from.startActivityIfNeeded(intent, -1);
    }

    /**
     * 列表短按点击监听器：多选模式下切换勾选状态，普通模式下打开文件夹或便签详情页。
     */
    private class OnListItemClickListener implements OnItemClickListener {

        public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
            if (view instanceof NotesListItem) {
                NoteItemData item = ((NotesListItem) view).getItemData();
                if (mNotesListAdapter.isInChoiceMode()) {
                    if (item.getType() == Notes.TYPE_NOTE) {
                        position = position - mNotesListView.getHeaderViewsCount();
                        mModeCallBack.onItemCheckedStateChanged(null, position, id,
                                !mNotesListAdapter.isSelectedItem(position));
                    }
                    return;
                }

                switch (mState) {
                    case NOTE_LIST:
                        if (item.getType() == Notes.TYPE_FOLDER
                                || item.getType() == Notes.TYPE_SYSTEM) {
                            openFolder(item);
                        } else if (item.getType() == Notes.TYPE_NOTE) {
                            openNode(item);
                        } else {
                            Log.e(TAG, "Wrong note type in NOTE_LIST");
                        }
                        break;
                    case SUB_FOLDER:
                    case CALL_RECORD_FOLDER:
                        if (item.getType() == Notes.TYPE_NOTE) {
                            openNode(item);
                        } else {
                            Log.e(TAG, "Wrong note type in SUB_FOLDER");
                        }
                        break;
                    default:
                        break;
                }
            }
        }

    }

    /**
     * 发起异步查询获取可用的移动目标文件夹列表（排除回收站与当前所在文件夹）。
     */
    private void startQueryDestinationFolders() {
        String selection = NoteColumns.TYPE + "=? AND " + NoteColumns.PARENT_ID + "<>? AND " + NoteColumns.ID + "<>?";
        selection = (mState == ListEditState.NOTE_LIST) ? selection:
            "(" + selection + ") OR (" + NoteColumns.ID + "=" + Notes.ID_ROOT_FOLDER + ")";

        mBackgroundQueryHandler.startQuery(FOLDER_LIST_QUERY_TOKEN,
                null,
                Notes.CONTENT_NOTE_URI,
                FoldersListAdapter.PROJECTION,
                selection,
                new String[] {
                        String.valueOf(Notes.TYPE_FOLDER),
                        String.valueOf(Notes.ID_TRASH_FOLER),
                        String.valueOf(mCurrentFolderId)
                },
                NoteColumns.MODIFIED_DATE + " DESC");
    }

    /**
     * 列表长按监听：长按普通便签启动多选 ActionMode，长按文件夹注册上下文菜单监听器。
     *
     * @param parent   列表视图
     * @param view     被长按的行视图
     * @param position 位置索引
     * @param id       记录主键 ID
     * @return 始终返回 {@code false} 以允许上下文菜单继续弹出
     */
    public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
        if (view instanceof NotesListItem) {
            mFocusNoteDataItem = ((NotesListItem) view).getItemData();
            if (mFocusNoteDataItem.getType() == Notes.TYPE_NOTE && !mNotesListAdapter.isInChoiceMode()) {
                if (mNotesListView.startActionMode(mModeCallBack) != null) {
                    mModeCallBack.onItemCheckedStateChanged(null, position, id, true);
                    mNotesListView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                } else {
                    Log.e(TAG, "startActionMode fails");
                }
            } else if (mFocusNoteDataItem.getType() == Notes.TYPE_FOLDER) {
                mNotesListView.setOnCreateContextMenuListener(mFolderOnCreateContextMenuListener);
            }
        }
        return false;
    }
}
