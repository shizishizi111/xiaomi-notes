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

package net.micode.notes.tool;

import android.content.Context;
import android.preference.PreferenceManager;

import net.micode.notes.R;
import net.micode.notes.ui.NotesPreferenceActivity;

/**
 * 便签主题颜色与字体样式资源映射解析器（工具层）。
 * <p>
 * 集中管理 5 种便签背景配色（黄/蓝/白/绿/红）与 4 档字体大小在编辑页、列表项、桌面微件之间的
 * 静态资源索引映射，并提供默认背景色读取逻辑（支持随机皮肤开关）。
 */
public class ResourceParser {

    /** 背景颜色索引：黄色（默认） */
    public static final int YELLOW           = 0;
    /** 背景颜色索引：蓝色 */
    public static final int BLUE             = 1;
    /** 背景颜色索引：白色 */
    public static final int WHITE            = 2;
    /** 背景颜色索引：绿色 */
    public static final int GREEN            = 3;
    /** 背景颜色索引：红色 */
    public static final int RED              = 4;

    /** 默认背景色索引 */
    public static final int BG_DEFAULT_COLOR = YELLOW;

    /** 字体大小索引：小号 */
    public static final int TEXT_SMALL       = 0;
    /** 字体大小索引：中号（默认） */
    public static final int TEXT_MEDIUM      = 1;
    /** 字体大小索引：大号 */
    public static final int TEXT_LARGE       = 2;
    /** 字体大小索引：超大号 */
    public static final int TEXT_SUPER       = 3;

    /** 默认字体大小索引 */
    public static final int BG_DEFAULT_FONT_SIZE = TEXT_MEDIUM;

    /**
     * 编辑页正文字体与标题栏背景资源映射表。
     */
    public static class NoteBgResources {
        /** 编辑区背景图片资源数组（下标对应颜色 ID） */
        private final static int [] BG_EDIT_RESOURCES = new int [] {
            R.drawable.edit_yellow,
            R.drawable.edit_blue,
            R.drawable.edit_white,
            R.drawable.edit_green,
            R.drawable.edit_red
        };

        /** 编辑页顶部标题栏背景图片资源数组 */
        private final static int [] BG_EDIT_TITLE_RESOURCES = new int [] {
            R.drawable.edit_title_yellow,
            R.drawable.edit_title_blue,
            R.drawable.edit_title_white,
            R.drawable.edit_title_green,
            R.drawable.edit_title_red
        };

        /**
         * 根据颜色 ID 获取编辑区背景资源 ID。
         *
         * @param id 颜色索引
         * @return Drawable 资源 ID
         */
        public static int getNoteBgResource(int id) {
            return BG_EDIT_RESOURCES[id];
        }

        /**
         * 根据颜色 ID 获取编辑页标题栏背景资源 ID。
         *
         * @param id 颜色索引
         * @return Drawable 资源 ID
         */
        public static int getNoteTitleBgResource(int id) {
            return BG_EDIT_TITLE_RESOURCES[id];
        }
    }

    /**
     * 获取新建便签时的默认背景色 ID；若用户在设置中开启了“默认随机背景色”，则随机返回 0~4 之一。
     *
     * @param context Android 上下文
     * @return 背景颜色索引
     */
    public static int getDefaultBgId(Context context) {
        if (PreferenceManager.getDefaultSharedPreferences(context).getBoolean(
                NotesPreferenceActivity.PREFERENCE_SET_BG_COLOR_KEY, false)) {
            return (int) (Math.random() * NoteBgResources.BG_EDIT_RESOURCES.length);
        } else {
            return BG_DEFAULT_COLOR;
        }
    }

    /**
     * 首页列表中便签条目（首条、中间条、末条、单条、文件夹）背景资源映射表。
     */
    public static class NoteItemBgResources {
        /** 列表分组顶部圆角背景 */
        private final static int [] BG_FIRST_RESOURCES = new int [] {
            R.drawable.list_yellow_up,
            R.drawable.list_blue_up,
            R.drawable.list_white_up,
            R.drawable.list_green_up,
            R.drawable.list_red_up
        };

        /** 列表分组中间直角背景 */
        private final static int [] BG_NORMAL_RESOURCES = new int [] {
            R.drawable.list_yellow_middle,
            R.drawable.list_blue_middle,
            R.drawable.list_white_middle,
            R.drawable.list_green_middle,
            R.drawable.list_red_middle
        };

        /** 列表分组底部圆角背景 */
        private final static int [] BG_LAST_RESOURCES = new int [] {
            R.drawable.list_yellow_down,
            R.drawable.list_blue_down,
            R.drawable.list_white_down,
            R.drawable.list_green_down,
            R.drawable.list_red_down,
        };

        /** 列表独立单条全圆角背景 */
        private final static int [] BG_SINGLE_RESOURCES = new int [] {
            R.drawable.list_yellow_single,
            R.drawable.list_blue_single,
            R.drawable.list_white_single,
            R.drawable.list_green_single,
            R.drawable.list_red_single
        };

        /**
         * 获取分组首行背景资源。
         *
         * @param id 颜色索引
         * @return Drawable 资源 ID
         */
        public static int getNoteBgFirstRes(int id) {
            return BG_FIRST_RESOURCES[id];
        }

        /**
         * 获取分组末行背景资源。
         *
         * @param id 颜色索引
         * @return Drawable 资源 ID
         */
        public static int getNoteBgLastRes(int id) {
            return BG_LAST_RESOURCES[id];
        }

        /**
         * 获取独立单条背景资源。
         *
         * @param id 颜色索引
         * @return Drawable 资源 ID
         */
        public static int getNoteBgSingleRes(int id) {
            return BG_SINGLE_RESOURCES[id];
        }

        /**
         * 获取分组中间行背景资源。
         *
         * @param id 颜色索引
         * @return Drawable 资源 ID
         */
        public static int getNoteBgNormalRes(int id) {
            return BG_NORMAL_RESOURCES[id];
        }

        /**
         * 获取文件夹条目专用背景资源。
         *
         * @return 文件夹背景资源 ID
         */
        public static int getFolderBgRes() {
            return R.drawable.list_folder;
        }
    }

    /**
     * 桌面微件（2x2 与 4x4）背景图片资源映射表。
     */
    public static class WidgetBgResources {
        /** 2x2 桌面微件背景数组 */
        private final static int [] BG_2X_RESOURCES = new int [] {
            R.drawable.widget_2x_yellow,
            R.drawable.widget_2x_blue,
            R.drawable.widget_2x_white,
            R.drawable.widget_2x_green,
            R.drawable.widget_2x_red,
        };

        /**
         * 获取 2x2 微件背景资源。
         *
         * @param id 颜色索引
         * @return Drawable 资源 ID
         */
        public static int getWidget2xBgResource(int id) {
            return BG_2X_RESOURCES[id];
        }

        /** 4x4 桌面微件背景数组 */
        private final static int [] BG_4X_RESOURCES = new int [] {
            R.drawable.widget_4x_yellow,
            R.drawable.widget_4x_blue,
            R.drawable.widget_4x_white,
            R.drawable.widget_4x_green,
            R.drawable.widget_4x_red
        };

        /**
         * 获取 4x4 微件背景资源。
         *
         * @param id 颜色索引
         * @return Drawable 资源 ID
         */
        public static int getWidget4xBgResource(int id) {
            return BG_4X_RESOURCES[id];
        }
    }

    /**
     * 字体大小外观样式资源映射表。
     */
    public static class TextAppearanceResources {
        /** 4 档字体样式数组 */
        private final static int [] TEXTAPPEARANCE_RESOURCES = new int [] {
            R.style.TextAppearanceNormal,
            R.style.TextAppearanceMedium,
            R.style.TextAppearanceLarge,
            R.style.TextAppearanceSuper
        };

        /**
         * 根据字号索引获取样式资源 ID（当索引越界时回退到默认字号索引）。
         *
         * @param id 字号索引
         * @return Style 资源 ID
         */
        public static int getTexAppearanceResource(int id) {
            /* 防御性校验：避免 SharedPreferences 中历史脏值导致数组越界 */
            if (id >= TEXTAPPEARANCE_RESOURCES.length) {
                return BG_DEFAULT_FONT_SIZE;
            }
            return TEXTAPPEARANCE_RESOURCES[id];
        }

        /**
         * 获取可选字号档位总数。
         *
         * @return 样式数组长度
         */
        public static int getResourcesSize() {
            return TEXTAPPEARANCE_RESOURCES.length;
        }
    }
}
