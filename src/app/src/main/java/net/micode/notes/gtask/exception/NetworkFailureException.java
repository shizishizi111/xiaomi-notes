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

package net.micode.notes.gtask.exception;

/**
 * Google Tasks 网络通信异常（受检异常）。
 * <p>
 * 在执行 HTTP/HTTPS 认证登录、拉取远程任务列表或提交同步变更遇到网络不可达、超时或 IO 异常时抛出，
 * 以便上层 {@link net.micode.notes.gtask.remote.GTaskManager} 向用户反馈网络错误状态。
 */
public class NetworkFailureException extends Exception {
    /** 序列化版本号 */
    private static final long serialVersionUID = 2107610287180234136L;

    /**
     * 构造无详细信息的网络异常实例。
     */
    public NetworkFailureException() {
        super();
    }

    /**
     * 构造带错误描述的网络异常实例。
     *
     * @param paramString 异常描述文本
     */
    public NetworkFailureException(String paramString) {
        super(paramString);
    }

    /**
     * 构造带错误描述与根因的网络异常实例。
     *
     * @param paramString    异常描述文本
     * @param paramThrowable 底层 IO 或网络异常原因
     */
    public NetworkFailureException(String paramString, Throwable paramThrowable) {
        super(paramString, paramThrowable);
    }
}
