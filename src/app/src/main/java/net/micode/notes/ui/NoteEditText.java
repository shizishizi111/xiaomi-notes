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
import android.graphics.Rect;
import android.text.Layout;
import android.text.Selection;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.URLSpan;
import android.util.AttributeSet;
import android.util.Log;
import android.view.ContextMenu;
import android.view.KeyEvent;
import android.view.MenuItem;
import android.view.MenuItem.OnMenuItemClickListener;
import android.view.MotionEvent;
import android.widget.EditText;

import net.micode.notes.R;

import java.util.HashMap;
import java.util.Map;

/**
 * 便签清单与正文行自定义输入框（UI 层核心输入组件）。
 * <p>
 * 继承自 {@link EditText}，针对清单（CheckList）多行编辑场景增强了三项能力：
 * <ul>
 *     <li>触摸定位光标时按视图内偏移量精确落位，避免清单容器滚动干扰；</li>
 *     <li>拦截回车键（{@code KEYCODE_ENTER}）和行首退格键（{@code KEYCODE_DEL}），
 *     通过 {@link OnTextViewChangeListener} 通知 {@link NoteEditActivity} 拆分或合并清单项；</li>
 *     <li>长按选中文本中的电话/网址/邮箱 {@link URLSpan} 时，在上下文菜单注入快捷跳转入口。</li>
 * </ul>
 */
public class NoteEditText extends EditText {
    /** 日志标签 */
    private static final String TAG = "NoteEditText";
    /** 当前输入框在清单列表容器中的位置索引 */
    private int mIndex;
    /** 按下删除键前的光标起始位置，用于判断是否位于行首 */
    private int mSelectionStartBeforeDelete;

    /** 电话链接协议前缀 */
    private static final String SCHEME_TEL = "tel:" ;
    /** 网页链接协议前缀 */
    private static final String SCHEME_HTTP = "http:" ;
    /** 邮件链接协议前缀 */
    private static final String SCHEME_EMAIL = "mailto:" ;

    /** URL 协议前缀到上下文菜单提示文本资源的映射表 */
    private static final Map<String, Integer> sSchemaActionResMap = new HashMap<String, Integer>();
    static {
        sSchemaActionResMap.put(SCHEME_TEL, R.string.note_link_tel);
        sSchemaActionResMap.put(SCHEME_HTTP, R.string.note_link_web);
        sSchemaActionResMap.put(SCHEME_EMAIL, R.string.note_link_email);
    }

    /**
     * 清单文本变化与换行/删行回调接口，由 {@link NoteEditActivity} 实现。
     */
    public interface OnTextViewChangeListener {
        /**
         * 当行首按下退格键且非首行时触发，通知宿主移除当前清单项并合并文本到上一行。
         *
         * @param index 当前清单项索引
         * @param text  当前清单项残留文本
         */
        void onEditTextDelete(int index, String text);

        /**
         * 当按下回车键时触发，在当前行之后插入新的清单输入框并迁移光标后半段文本。
         *
         * @param index 新插入清单项的目标索引
         * @param text  携带到下一行的文本内容
         */
        void onEditTextEnter(int index, String text);

        /**
         * 焦点或文本非空状态改变时触发，用于控制清单右侧删除按钮等附属选项的显隐。
         *
         * @param index   清单项索引
         * @param hasText 是否包含文本或正处于聚焦状态
         */
        void onTextChange(int index, boolean hasText);
    }

    /** 文本变更回调监听器 */
    private OnTextViewChangeListener mOnTextViewChangeListener;

    /**
     * 代码动态创建实例用的构造方法。
     *
     * @param context Android 上下文
     */
    public NoteEditText(Context context) {
        super(context, null);
        mIndex = 0;
    }

    /**
     * 设置当前输入框在清单中的索引下标。
     *
     * @param index 列表索引
     */
    public void setIndex(int index) {
        mIndex = index;
    }

    /**
     * 注册文本与按键结构变化监听器。
     *
     * @param listener 监听器实现
     */
    public void setOnTextViewChangeListener(OnTextViewChangeListener listener) {
        mOnTextViewChangeListener = listener;
    }

    /**
     * XML 布局解析构造方法。
     *
     * @param context Android 上下文
     * @param attrs   属性集合
     */
    public NoteEditText(Context context, AttributeSet attrs) {
        super(context, attrs, android.R.attr.editTextStyle);
    }

    /**
     * 带默认样式的 XML 布局构造方法。
     *
     * @param context  Android 上下文
     * @param attrs    属性集合
     * @param defStyle 默认样式属性
     */
    public NoteEditText(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
    }

    /**
     * 处理触摸按下事件：根据触摸点在文本布局中的行列位置手动设置精确光标。
     *
     * @param event 触摸事件
     * @return 事件消费结果
     */
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:

                int x = (int) event.getX();
                int y = (int) event.getY();
                x -= getTotalPaddingLeft();
                y -= getTotalPaddingTop();
                x += getScrollX();
                y += getScrollY();

                Layout layout = getLayout();
                int line = layout.getLineForVertical(y);
                int off = layout.getOffsetForHorizontal(line, x);
                Selection.setSelection(getText(), off);
                break;
        }

        return super.onTouchEvent(event);
    }

    /**
     * 按键按下时拦截清单模式下的回车键默认换行行为，并记录删除键按下前的光标起点。
     *
     * @param keyCode 按键码
     * @param event   按键事件
     * @return 是否拦截消费
     */
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_ENTER:
                if (mOnTextViewChangeListener != null) {
                    return false; // 交由 onKeyUp 拆分新建下一项，避免插入原生换行符
                }
                break;
            case KeyEvent.KEYCODE_DEL:
                mSelectionStartBeforeDelete = getSelectionStart();
                break;
            default:
                break;
        }
        return super.onKeyDown(keyCode, event);
    }

    /**
     * 按键抬起时触发清单拆行（Enter）或合并删行（行首 Del）逻辑。
     *
     * @param keyCode 按键码
     * @param event   按键事件
     * @return 是否已处理
     */
    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        switch(keyCode) {
            case KeyEvent.KEYCODE_DEL:
                if (mOnTextViewChangeListener != null) {
                    if (0 == mSelectionStartBeforeDelete && mIndex != 0) {
                        mOnTextViewChangeListener.onEditTextDelete(mIndex, getText().toString());
                        return true;
                    }
                } else {
                    Log.d(TAG, "OnTextViewChangeListener was not seted");
                }
                break;
            case KeyEvent.KEYCODE_ENTER:
                if (mOnTextViewChangeListener != null) {
                    int selectionStart = getSelectionStart();
                    String text = getText().subSequence(selectionStart, length()).toString();
                    setText(getText().subSequence(0, selectionStart));
                    mOnTextViewChangeListener.onEditTextEnter(mIndex + 1, text);
                } else {
                    Log.d(TAG, "OnTextViewChangeListener was not seted");
                }
                break;
            default:
                break;
        }
        return super.onKeyUp(keyCode, event);
    }

    /**
     * 焦点状态变化时通知宿主更新当前行附属控件状态。
     *
     * @param focused               是否获得焦点
     * @param direction             焦点切换方向
     * @param previouslyFocusedRect 前一个焦点区域
     */
    @Override
    protected void onFocusChanged(boolean focused, int direction, Rect previouslyFocusedRect) {
        if (mOnTextViewChangeListener != null) {
            if (!focused && TextUtils.isEmpty(getText())) {
                mOnTextViewChangeListener.onTextChange(mIndex, false);
            } else {
                mOnTextViewChangeListener.onTextChange(mIndex, true);
            }
        }
        super.onFocusChanged(focused, direction, previouslyFocusedRect);
    }

    /**
     * 长按弹出上下文菜单时，若选区内恰好包含单个超链接（电话/网页/邮件），追加对应的快捷打开菜单项。
     *
     * @param menu 上下文菜单
     */
    @Override
    protected void onCreateContextMenu(ContextMenu menu) {
        if (getText() instanceof Spanned) {
            int selStart = getSelectionStart();
            int selEnd = getSelectionEnd();

            int min = Math.min(selStart, selEnd);
            int max = Math.max(selStart, selEnd);

            final URLSpan[] urls = ((Spanned) getText()).getSpans(min, max, URLSpan.class);
            if (urls.length == 1) {
                int defaultResId = 0;
                for(String schema: sSchemaActionResMap.keySet()) {
                    if(urls[0].getURL().indexOf(schema) >= 0) {
                        defaultResId = sSchemaActionResMap.get(schema);
                        break;
                    }
                }

                if (defaultResId == 0) {
                    defaultResId = R.string.note_link_other;
                }

                menu.add(0, 0, 0, defaultResId).setOnMenuItemClickListener(
                        new OnMenuItemClickListener() {
                            public boolean onMenuItemClick(MenuItem item) {
                                // 触发 URLSpan 默认跳转 Intent
                                urls[0].onClick(NoteEditText.this);
                                return true;
                            }
                        });
            }
        }
        super.onCreateContextMenu(menu);
    }
}
