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
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.Button;
import android.widget.PopupMenu;
import android.widget.PopupMenu.OnMenuItemClickListener;

import net.micode.notes.R;

/**
 * 下拉菜单封装组件（UI 层辅助视图）。
 * <p>
 * 将触发按钮 {@link Button} 与系统 {@link PopupMenu} 绑定，主要用于列表多选批量操作栏中的
 * “全选 / 取消全选”下拉菜单展示与点击事件分发。
 */
public class DropdownMenu {
    /** 触发下拉弹出的锚点按钮 */
    private Button mButton;
    /** 系统弹出菜单组件 */
    private PopupMenu mPopupMenu;
    /** 菜单项集合 */
    private Menu mMenu;

    /**
     * 构造方法：加载指定菜单资源并绑定按钮点击弹出事件。
     *
     * @param context Android 上下文
     * @param button  锚点按钮
     * @param menuId  菜单 XML 资源 ID
     */
    public DropdownMenu(Context context, Button button, int menuId) {
        mButton = button;
        mButton.setBackgroundResource(R.drawable.dropdown_icon);
        mPopupMenu = new PopupMenu(context, mButton);
        mMenu = mPopupMenu.getMenu();
        mPopupMenu.getMenuInflater().inflate(menuId, mMenu);
        mButton.setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                mPopupMenu.show();
            }
        });
    }

    /**
     * 设置下拉菜单项点击事件监听器。
     *
     * @param listener 菜单点击回调
     */
    public void setOnDropdownMenuItemClickListener(OnMenuItemClickListener listener) {
        if (mPopupMenu != null) {
            mPopupMenu.setOnMenuItemClickListener(listener);
        }
    }

    /**
     * 根据资源 ID 查找菜单项。
     *
     * @param id 菜单项 ID
     * @return 对应的 {@link MenuItem}
     */
    public MenuItem findItem(int id) {
        return mMenu.findItem(id);
    }

    /**
     * 设置锚点按钮当前显示的标题文字（如“已选择 N 项”）。
     *
     * @param title 标题字符序列
     */
    public void setTitle(CharSequence title) {
        mButton.setText(title);
    }
}
