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
