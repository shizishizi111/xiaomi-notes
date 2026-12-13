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
 * Google Tasks 同步操作失败运行时异常。
 * <p>
 * 当远程 API 返回非成功状态码、本地数据库操作失败或同步状态不一致时由
 * {@link net.micode.notes.gtask.remote.GTaskClient} 与 {@link net.micode.notes.gtask.remote.GTaskManager} 抛出。
 */
public class ActionFailureException extends RuntimeException {
    /** 序列化版本号 */
    private static final long serialVersionUID = 4425249765923293627L;

    /**
     * 构造无详细信息的异常实例。
     */
    public ActionFailureException() {
        super();
    }

    /**
     * 构造带错误描述信息的异常实例。
     *
     * @param paramString 异常描述文本
     */
    public ActionFailureException(String paramString) {
        super(paramString);
    }

    /**
     * 构造带错误描述与根因异常的实例。
     *
     * @param paramString    异常描述文本
     * @param paramThrowable 原始异常原因
     */
    public ActionFailureException(String paramString, Throwable paramThrowable) {
        super(paramString, paramThrowable);
    }
}
