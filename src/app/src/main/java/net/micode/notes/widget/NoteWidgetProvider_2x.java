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

package net.micode.notes.widget;

import android.appwidget.AppWidgetManager;
import android.content.Context;

import net.micode.notes.R;
import net.micode.notes.data.Notes;
import net.micode.notes.tool.ResourceParser;


/**
 * 2x2 尺寸桌面便签微件提供者。
 * <p>
 * 继承自 {@link NoteWidgetProvider}，绑定 {@code widget_2x} 布局与对应的 2x 背景资源。
 */
public class NoteWidgetProvider_2x extends NoteWidgetProvider {
    /**
     * 桌面微件定期或广播触发更新时回调。
     *
     * @param context          Android 上下文
     * @param appWidgetManager 微件管理器
     * @param appWidgetIds     需刷新的微件 ID 列表
     */
    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        super.update(context, appWidgetManager, appWidgetIds);
    }

    /**
     * 返回 2x2 微件布局资源 ID。
     *
     * @return {@link R.layout#widget_2x}
     */
    @Override
    protected int getLayoutId() {
        return R.layout.widget_2x;
    }

    /**
     * 根据背景颜色索引返回 2x2 微件对应的背景图资源。
     *
     * @param bgId 颜色索引 ID
     * @return 背景图 Drawable 资源 ID
     */
    @Override
    protected int getBgResourceId(int bgId) {
        return ResourceParser.WidgetBgResources.getWidget2xBgResource(bgId);
    }

    /**
     * 返回 2x2 微件类型常量。
     *
     * @return {@link Notes#TYPE_WIDGET_2X}
     */
    @Override
    protected int getWidgetType() {
        return Notes.TYPE_WIDGET_2X;
    }
}
