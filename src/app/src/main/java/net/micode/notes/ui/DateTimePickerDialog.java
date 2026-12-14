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

import java.util.Calendar;

import net.micode.notes.R;
import net.micode.notes.ui.DateTimePicker;
import net.micode.notes.ui.DateTimePicker.OnDateTimeChangedListener;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.DialogInterface.OnClickListener;
import android.text.format.DateFormat;
import android.text.format.DateUtils;

/**
 * 日期时间选择对话框（UI 层自定义组件）。
 * <p>
 * 继承自 {@link AlertDialog}，内部嵌入自定义滚轮选择视图 {@link DateTimePicker}，
 * 实时在对话框标题栏同步展示所选时间，并在点击确认时通过 {@link OnDateTimeSetListener} 回调时间戳。
 */
public class DateTimePickerDialog extends AlertDialog implements OnClickListener {

    /** 当前选中的日历时间 */
    private Calendar mDate = Calendar.getInstance();
    /** 是否采用 24 小时制显示 */
    private boolean mIs24HourView;
    /** 日期时间确认回调监听器 */
    private OnDateTimeSetListener mOnDateTimeSetListener;
    /** 内嵌的日期时间滚轮控件 */
    private DateTimePicker mDateTimePicker;

    /**
     * 日期时间设置确认回调接口。
     */
    public interface OnDateTimeSetListener {
        /**
         * 用户点击确认按钮时触发。
         *
         * @param dialog 当前对话框实例
         * @param date   选定的毫秒级时间戳
         */
        void OnDateTimeSet(AlertDialog dialog, long date);
    }

    /**
     * 构造方法，初始化内嵌选择器与初始时间。
     *
     * @param context Android 上下文
     * @param date    初始显示时间戳（毫秒）
     */
    public DateTimePickerDialog(Context context, long date) {
        super(context);
        mDateTimePicker = new DateTimePicker(context);
        setView(mDateTimePicker);
        mDateTimePicker.setOnDateTimeChangedListener(new OnDateTimeChangedListener() {
            public void onDateTimeChanged(DateTimePicker view, int year, int month,
                    int dayOfMonth, int hourOfDay, int minute) {
                mDate.set(Calendar.YEAR, year);
                mDate.set(Calendar.MONTH, month);
                mDate.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                mDate.set(Calendar.HOUR_OF_DAY, hourOfDay);
                mDate.set(Calendar.MINUTE, minute);
                updateTitle(mDate.getTimeInMillis());
            }
        });
        mDate.setTimeInMillis(date);
        mDate.set(Calendar.SECOND, 0); // 闹钟秒数归零，精确到分钟
        mDateTimePicker.setCurrentDate(mDate.getTimeInMillis());
        setButton(context.getString(R.string.datetime_dialog_ok), this);
        setButton2(context.getString(R.string.datetime_dialog_cancel), (OnClickListener)null);
        set24HourView(DateFormat.is24HourFormat(this.getContext()));
        updateTitle(mDate.getTimeInMillis());
    }

    /**
     * 设置是否使用 24 小时制。
     *
     * @param is24HourView {@code true} 表示 24 小时制
     */
    public void set24HourView(boolean is24HourView) {
        mIs24HourView = is24HourView;
    }

    /**
     * 注册确认按钮回调监听器。
     *
     * @param callBack 回调接口实现
     */
    public void setOnDateTimeSetListener(OnDateTimeSetListener callBack) {
        mOnDateTimeSetListener = callBack;
    }

    /**
     * 根据当前时间戳格式化并更新对话框标题栏。
     *
     * @param date 毫秒时间戳
     */
    private void updateTitle(long date) {
        int flag =
            DateUtils.FORMAT_SHOW_YEAR |
            DateUtils.FORMAT_SHOW_DATE |
            DateUtils.FORMAT_SHOW_TIME;
        flag |= mIs24HourView ? DateUtils.FORMAT_24HOUR : DateUtils.FORMAT_24HOUR;
        setTitle(DateUtils.formatDateTime(this.getContext(), date, flag));
    }

    /**
     * 点击确定按钮后将选定时间戳通知给监听器。
     *
     * @param arg0 对话框
     * @param arg1 按钮索引
     */
    public void onClick(DialogInterface arg0, int arg1) {
        if (mOnDateTimeSetListener != null) {
            mOnDateTimeSetListener.OnDateTimeSet(this, mDate.getTimeInMillis());
        }
    }

}