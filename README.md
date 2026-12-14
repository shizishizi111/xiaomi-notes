# 小米便签（MiCode/Notes）— 2026秋软件工程开源软件泛读、质量分析与维护实践

> **第 20 组（2026秋软件工程01）课程实践仓库**  
> 基于开源项目 [MiCode/Notes](https://github.com/MiCode/Notes)（`v0.1-original`）完成现代 Android Gradle 迁移、全量四级中文代码标注、静态质量基线评估、Android 12–16 兼容性与安全修复、五大生产力/AI 新特性扩展、自动化单元测试建设及真实真机验收。

## 一、团队信息与协作分支

| 成员姓名 | 角色 | GitHub 账号 | 开发分支 | 核心负责内容 | 贡献度 |
| --- | --- | --- | --- | --- | --- |
| 袁诗文 | 组长 | `shizi-shizi` | `shizi-shizi` | 仓库统筹、Gradle/SDK 36 迁移、Android 12–16 运行安全修复、DeepSeek AI 智能助手（8 类 + 16 单测）、真机适配与报告整合 | 1.10 |
| 王陈业 | 组员 | `rtzsh` | `rtzsh` | `data/tool/model` 包标注、多关键词检索排序、编辑页实时字数统计、GFM Markdown 导出（3 类 + 11 单测） | 0.95 |
| 龚健 | 组员 | `Mr-ship` | `Mr-ship` | `gtask/ui` 包标注、`#标签`管理筛选、加盐 SHA-256 PIN 隐私锁（3 类 + 9 单测） | 0.95 |

### Git 分支策略
- `master`：基线快照（`v0.1-original`）与最终发布版本（`v1.0-release`）
- `develop`：主集成开发分支，包含全量标注、三大成员特性合入及 Android 16 Material ActionBar / WindowInsets 适配
- `shizi-shizi` / `rtzsh` / `Mr-ship`：三位成员独立功能开发分支，通过 `--no-ff` 合并至 `develop`

---

## 二、仓库目录结构

```text
xiaomi-notes/
├── doc/                                              # 四份官方课程实践交付文档
│   ├── 开源软件质量分析报告-小米便签.docx
│   ├── 开源软件泛读标注和维护报告-小米便签.docx
│   ├── 阅读维护开源软件成果汇报-小米便签.pptx
│   └── 阅读维护开源软件团队自评报告-第20组.xlsx
├── src/                                              # Android Gradle 9.3.1 / AGP 9.1.0 工程源码
│   ├── app/src/main/java/net/micode/notes/           # 主源码（54 个 Java 类，15,234 行）
│   ├── app/src/test/java/net/micode/notes/           # JUnit 4 单元测试（8 套件，36 条用例）
│   └── config/                                       # Checkstyle 10.21.2 & PMD 7.9.0 门禁规则
└── README.md
```

---

## 三、核心实践成果摘要

1. **全量四级中文代码标注**：覆盖原始全部 **8 个包、39 个 Java 类**（类级、方法级、语句块级、语句级），注释行数由 **1,206 行增长至 3,927 行（净增 +2,721 行）**。
2. **现代构建与 Android 16 适配**：迁移至 Gradle 9.3.1 / AGP 9.1.0（`compileSdk=36`, `targetSdk=36`, `minSdk=24`, Java 11）；修复 `PendingIntent.FLAG_IMMUTABLE`、`NotificationChannel`、Scoped Storage 外部私有沙盒及 `SecurityException` 防护；升级可见 Material ActionBar 与 `WindowInsetsHelper` Edge-to-Edge 安全区适配。
3. **五大扩展特性**：
   - `net.micode.notes.ai`：OpenAI 兼容接口（实测接入 DeepSeek `deepseek-chat`）实现智能摘要、润色、待办提取与标签推荐（API Key 仅保于应用私有沙盒）。
   - `feature.search`：多关键词 AND 检索、4 种排序与实时中英文词数/清单完成度统计。
   - `feature.export`：GFM 标准 Markdown（`- [ ]` / `- [x]`）单篇及批量导出。
   - `feature.tag`：`#标签` 自动提取、标签管理与首页筛选。
   - `feature.security`：4–6 位 PIN 码 `SecureRandom` 16B 随机盐 + SHA-256 哈希与常量时间校验锁定。
4. **质量门禁与真机实测**：
   - 原始基线：Checkstyle **332** 处（39 文件）/ PMD **139** 处（22 文件）
   - 维护扩展模块：Checkstyle **0 违规** / PMD **0 违规**（14 核心新类）
   - 单元测试：**8 个 JUnit 4 套件、36 条用例 100% 通过**（耗时 `0.036s`）
   - 真机实测：在 **Xiaomi 14（Android 16 / SDK 36）** 完成安装、全功能交互、真实 DeepSeek API 调用及 `logcat` 零崩溃验证。

---

## 四、本地构建与质量校验命令

在 Windows PowerShell 下于 `src/` 目录执行：

```powershell
$env:JAVA_HOME = "D:\AndroidStudio\Androidstudio\jbr"
$env:ANDROID_HOME = "D:\AndroidStudio\sdk"
.\gradlew.bat testDebugUnitTest checkstyleMaintained pmdMaintained assembleDebug --console=plain
```

---

## 五、官方交付物链接

- [开源软件质量分析报告-小米便签.docx](doc/开源软件质量分析报告-小米便签.docx)（9 页，5 张图）
- [开源软件泛读标注和维护报告-小米便签.docx](doc/开源软件泛读标注和维护报告-小米便签.docx)（23 页，24 张图）
- [阅读维护开源软件成果汇报-小米便签.pptx](doc/阅读维护开源软件成果汇报-小米便签.pptx)（15 页）
- [阅读维护开源软件团队自评报告-第20组.xlsx](doc/阅读维护开源软件团队自评报告-第20组.xlsx)
