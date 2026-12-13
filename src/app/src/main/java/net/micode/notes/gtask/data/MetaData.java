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

package net.micode.notes.gtask.data;

import android.database.Cursor;
import android.util.Log;

import net.micode.notes.tool.GTaskStringUtils;

import org.json.JSONException;
import org.json.JSONObject;


/**
 * Google Tasks 同步元数据节点类。
 * <p>
 * 继承自 {@link Task}，用于在远程专用列表 {@code [MIUI_Notes]METADATA} 中存储本地便签的
 * 完整结构化属性（颜色、提醒时间、文件夹、通话记录附加数据等）以及对应的远程任务 GID 映射关系。
 */
public class MetaData extends Task {
    /** 日志标签 */
    private final static String TAG = MetaData.class.getSimpleName();

    /** 与该元数据绑定的远程任务 GID */
    private String mRelatedGid = null;

    /**
     * 写入关联的远程任务 GID 并将元数据 JSON 序列化保存至任务备注字段。
     *
     * @param gid      关联远程任务 GID
     * @param metaInfo 包含便签与扩展数据的元数据 JSON 对象
     */
    public void setMeta(String gid, JSONObject metaInfo) {
        try {
            metaInfo.put(GTaskStringUtils.META_HEAD_GTASK_ID, gid);
        } catch (JSONException e) {
            Log.e(TAG, "failed to put related gid");
        }
        setNotes(metaInfo.toString());
        setName(GTaskStringUtils.META_NOTE_NAME); // 使用保护名称提示用户切勿手动修改或删除
    }

    /**
     * 获取该元数据节点所关联的远程任务 GID。
     *
     * @return 远程任务 GID，解析失败时为 {@code null}
     */
    public String getRelatedGid() {
        return mRelatedGid;
    }

    /**
     * 判断元数据是否有效（备注中是否携带元数据 JSON）。
     *
     * @return 存在备注文本返回 {@code true}
     */
    @Override
    public boolean isWorthSaving() {
        return getNotes() != null;
    }

    /**
     * 从远程返回的 JSON 中解析任务基础属性，并从中提取 {@link #mRelatedGid}。
     *
     * @param js 远程任务 JSON 对象
     */
    @Override
    public void setContentByRemoteJSON(JSONObject js) {
        super.setContentByRemoteJSON(js);
        if (getNotes() != null) {
            try {
                JSONObject metaInfo = new JSONObject(getNotes().trim());
                mRelatedGid = metaInfo.getString(GTaskStringUtils.META_HEAD_GTASK_ID);
            } catch (JSONException e) {
                Log.w(TAG, "failed to get related gid");
                mRelatedGid = null;
            }
        }
    }

    /**
     * 元数据节点不允许直接由本地便签 JSON 填充，调用将抛出 {@link IllegalAccessError}。
     *
     * @param js 本地 JSON 对象
     */
    @Override
    public void setContentByLocalJSON(JSONObject js) {
        throw new IllegalAccessError("MetaData:setContentByLocalJSON should not be called");
    }

    /**
     * 元数据节点不支持直接转换为本地便签 JSON，调用将抛出 {@link IllegalAccessError}。
     *
     * @return 不返回
     */
    @Override
    public JSONObject getLocalJSONFromContent() {
        throw new IllegalAccessError("MetaData:getLocalJSONFromContent should not be called");
    }

    /**
     * 元数据节点不直接参与单条便签同步动作决策，调用将抛出 {@link IllegalAccessError}。
     *
     * @param c 本地数据库游标
     * @return 不返回
     */
    @Override
    public int getSyncAction(Cursor c) {
        throw new IllegalAccessError("MetaData:getSyncAction should not be called");
    }

}
