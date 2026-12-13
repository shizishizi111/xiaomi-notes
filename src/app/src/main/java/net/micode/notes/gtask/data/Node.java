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

import org.json.JSONObject;

/**
 * Google Tasks 同步树节点抽象基类（同步数据模型层）。
 * <p>
 * 抽象了任务（{@link Task}）与任务列表（{@link TaskList}）的公共属性（远程 GID、名称、
 * 最后修改时间、删除标志）以及双向同步动作常量（{@code SYNC_ACTION_*}），并定义协议序列化
 * 与冲突决策抽象方法。
 */
public abstract class Node {
    /** 同步决策：双方均无变化，无需同步 */
    public static final int SYNC_ACTION_NONE = 0;

    /** 同步决策：本地新增，需推送到远端 */
    public static final int SYNC_ACTION_ADD_REMOTE = 1;

    /** 同步决策：远端新增，需拉取到本地 */
    public static final int SYNC_ACTION_ADD_LOCAL = 2;

    /** 同步决策：本地已删，需删除远端 */
    public static final int SYNC_ACTION_DEL_REMOTE = 3;

    /** 同步决策：远端已删，需删除本地 */
    public static final int SYNC_ACTION_DEL_LOCAL = 4;

    /** 同步决策：本地较新，更新远端 */
    public static final int SYNC_ACTION_UPDATE_REMOTE = 5;

    /** 同步决策：远端较新，更新本地 */
    public static final int SYNC_ACTION_UPDATE_LOCAL = 6;

    /** 同步决策：双向修改冲突 */
    public static final int SYNC_ACTION_UPDATE_CONFLICT = 7;

    /** 同步决策：同步校验出错 */
    public static final int SYNC_ACTION_ERROR = 8;

    /** 远程 Google Tasks 全局唯一标识符 */
    private String mGid;

    /** 节点名称（便签首行/正文或列表名） */
    private String mName;

    /** 远端记录的最后修改时间戳 */
    private long mLastModified;

    /** 远端删除标记 */
    private boolean mDeleted;

    /**
     * 默认构造方法，初始化空节点属性。
     */
    public Node() {
        mGid = null;
        mName = "";
        mLastModified = 0;
        mDeleted = false;
    }

    /**
     * 生成向远端创建该节点的批量请求 JSON。
     *
     * @param actionId 请求序列号
     * @return 创建动作 JSON 对象
     */
    public abstract JSONObject getCreateAction(int actionId);

    /**
     * 生成向远端更新该节点的批量请求 JSON。
     *
     * @param actionId 请求序列号
     * @return 更新动作 JSON 对象
     */
    public abstract JSONObject getUpdateAction(int actionId);

    /**
     * 使用远端服务器返回的 JSON 数据填充本节点属性。
     *
     * @param js 远端 JSON 对象
     */
    public abstract void setContentByRemoteJSON(JSONObject js);

    /**
     * 使用本地数据库导出的 JSON 数据填充本节点属性。
     *
     * @param js 本地 JSON 对象
     */
    public abstract void setContentByLocalJSON(JSONObject js);

    /**
     * 将本节点当前内容转换为适合写入本地数据库的 JSON 结构。
     *
     * @return 本地 JSON 对象
     */
    public abstract JSONObject getLocalJSONFromContent();

    /**
     * 将当前远端节点与本地数据库游标行进行比对，判定本次应执行的同步动作类型。
     *
     * @param c 指向本地对应记录的数据库游标
     * @return 同步动作枚举常量（{@code SYNC_ACTION_*}）
     */
    public abstract int getSyncAction(Cursor c);

    /**
     * 设置远程全局 ID。
     *
     * @param gid 远程 GID
     */
    public void setGid(String gid) {
        this.mGid = gid;
    }

    /**
     * 设置节点名称。
     *
     * @param name 节点名称
     */
    public void setName(String name) {
        this.mName = name;
    }

    /**
     * 设置最后修改时间戳。
     *
     * @param lastModified 时间戳（毫秒）
     */
    public void setLastModified(long lastModified) {
        this.mLastModified = lastModified;
    }

    /**
     * 设置删除标记。
     *
     * @param deleted 是否已删除
     */
    public void setDeleted(boolean deleted) {
        this.mDeleted = deleted;
    }

    /**
     * 获取远程全局 ID。
     *
     * @return 远程 GID
     */
    public String getGid() {
        return this.mGid;
    }

    /**
     * 获取节点名称。
     *
     * @return 节点名称
     */
    public String getName() {
        return this.mName;
    }

    /**
     * 获取最后修改时间戳。
     *
     * @return 毫秒时间戳
     */
    public long getLastModified() {
        return this.mLastModified;
    }

    /**
     * 获取删除标记。
     *
     * @return {@code true} 表示已删除
     */
    public boolean getDeleted() {
        return this.mDeleted;
    }

}
