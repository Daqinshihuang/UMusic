# U音助手 1.0.1

桌面控制台版本（versionCode 23）。功能逻辑沿用 1.0.0，新增独立查看日志与版本信息的入口。

## 更新内容

### 新增

- 桌面图标与独立控制台：安装后可直接从桌面打开「U音助手」，无需进入 QQ 音乐。
- 日志页面：首页可查看运行记录、异常记录与抓包记录，支持刷新、清空与自动更新。
- 抓包记录：记录模块发起的签到及其他 CGI 请求的派发与回执结果（仅模块自身请求，不做全局抓包）。
- 关于页面：显示版本号、versionCode、包名与作用域，并提供「下载最新版本」入口。
- 异常记录：Hook 失败、初始化失败与未捕获异常会写入日志并保留堆栈摘要。

### 优化

- 日志写入通过模块内 ContentProvider 完成，跨进程写入不阻塞宿主主线程。
- 日志文件按 512 KB 自动轮转，仅保留最近一份历史文件。
- 版本号统一由 `release.json` 生成，避免文档与 APK 不一致。

### 修复

- 暂无应用内问题修复。

### 安装包

- 单包通吃版：`UMusic-Normal-v1.0.1-signed.apk`
- 校验文件：`UMusic-Normal-v1.0.1-signed.apk.sha256`、`SHA256SUMS`

> Normal 为单包通吃版：基于 libxposed API 102（LSPosed、LSPatch、NPatch 等免 Root 框架）+ 传统 Xposed API 82～93（Root / 传统框架）双入口，安装一个即可。
> 要求 Android 8.0（API 26）及以上系统。
> 安装前请核对同目录 SHA-256 文件。

# U音助手 1.0.0

首个正式版本（versionCode 22，与上游 UMusic 对齐）。

## 更新内容

### 新增

- 融合 QMHelper：新增搜索页快捷入口与推荐词净化、首页自动刷新抑制、长按自由复制、关闭 QQ 音乐锁屏。
- 单包双入口：同时支持 libxposed API 102 与 传统 Xposed API 82～93，安装一个 APK 即可。
- 适配免 Root 框架：LSPatch、NPatch、FPA 等按框架支持的入口加载。

### 优化

- 独立发行身份：包名 `io.github.daqinshihuang.umusic`，应用名与模块入口统一为「U音助手」。
- 保留 U 音骨架能力：广告与推广净化、本地会员与音效、自动签到与领奖、元宝入口、投放同步与 hostdb 版本适配。
- 最低系统版本下调至 Android 8.0（API 26）。

### 修复

- 首个版本，暂无历史问题修复。

### 安装包

- 单包通吃版：`UMusic-Normal-v1.0.0-signed.apk`
- 校验文件：`UMusic-Normal-v1.0.0-signed.apk.sha256`、`SHA256SUMS`

> Normal 为单包通吃版：基于 libxposed API 102（LSPosed、LSPatch、NPatch 等免 Root 框架）+ 传统 Xposed API 82～93（Root / 传统框架）双入口，安装一个即可。
> 要求 Android 8.0（API 26）及以上系统。
> 安装前请核对同目录 SHA-256 文件。
