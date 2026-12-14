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

package net.micode.notes.data;

import android.content.Context;
import android.database.Cursor;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.provider.ContactsContract.Data;
import android.telephony.PhoneNumberUtils;
import android.util.Log;

import java.util.HashMap;

/**
 * 联系人查询辅助类（数据访问层）。
 * <p>
 * 负责根据电话号码从系统通讯录 {@link android.provider.ContactsContract} 中检索联系人显示名称，
 * 并在内存中通过静态缓存 {@code sContactCache} 减少重复的 ContentResolver 查询开销。
 * 主要供通话记录便签模块（如 {@link net.micode.notes.ui.NoteEditActivity} 和
 * {@link net.micode.notes.ui.NotesListItem}）使用。
 */
public class Contact {
    /** 电话号码到联系人显示名称的内存缓存 */
    private static HashMap<String, String> sContactCache;
    /** 日志标签 */
    private static final String TAG = "Contact";

    /** 查询系统联系人数据的 SQL 过滤条件模板，'+' 占位符将替换为最小匹配号码 */
    private static final String CALLER_ID_SELECTION = "PHONE_NUMBERS_EQUAL(" + Phone.NUMBER
    + ",?) AND " + Data.MIMETYPE + "='" + Phone.CONTENT_ITEM_TYPE + "'"
    + " AND " + Data.RAW_CONTACT_ID + " IN "
            + "(SELECT raw_contact_id "
            + " FROM phone_lookup"
            + " WHERE min_match = '+')";

    /**
     * 根据电话号码获取对应的联系人显示名称。
     *
     * @param context     Android 上下文，用于获取 {@link android.content.ContentResolver}
     * @param phoneNumber 需要查询的电话号码字符串
     * @return 若匹配成功返回联系人显示名称，否则返回 {@code null}
     */
    public static String getContact(Context context, String phoneNumber) {
        // 懒加载初始化内存缓存
        if(sContactCache == null) {
            sContactCache = new HashMap<String, String>();
        }

        // 命中缓存则直接返回，避免跨进程查询通讯录
        if(sContactCache.containsKey(phoneNumber)) {
            return sContactCache.get(phoneNumber);
        }

        /* 构造最小匹配条件并通过 ContentResolver 查询系统通讯录（防御未授予通讯录权限时的 SecurityException） */
        String selection = CALLER_ID_SELECTION.replace("+",
                PhoneNumberUtils.toCallerIDMinMatch(phoneNumber));
        Cursor cursor = null;
        try {
            cursor = context.getContentResolver().query(
                    Data.CONTENT_URI,
                    new String [] { Phone.DISPLAY_NAME },
                    selection,
                    new String[] { phoneNumber },
                    null);
        } catch (SecurityException e) {
            Log.w(TAG, "READ_CONTACTS permission denied when querying contact", e);
            return null;
        }

        /* 读取首行记录并写入缓存，同时在 finally 中确保游标关闭 */
        if (cursor != null) {
            try {
                if (cursor.moveToFirst()) {
                    String name = cursor.getString(0);
                    sContactCache.put(phoneNumber, name); // 写入缓存供后续复用
                    return name;
                }
            } catch (IndexOutOfBoundsException e) {
                Log.e(TAG, " Cursor get string error " + e.toString());
                return null;
            } finally {
                cursor.close(); // 释放数据库游标资源
            }
        }
        Log.d(TAG, "No contact matched with number:" + phoneNumber);
        return null;
    }
}
