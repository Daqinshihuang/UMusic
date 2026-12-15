# U音助手 1.2.1

跟进上游 U 音最新改动，同步宿主适配工具链，补齐专辑页长按复制，并完善内置宿主适配记录。

## 上游同步

- `TanCan1998/umusic@1caba8f`：同步宿主识别与适配工具链（`tools/fetch_host.py`、`.gitattributes`、宿主记录区间测试），以及 hostdb 工作流的版本一致性校验。
- `xiangfa-test/QMHelper@a83dce1`：融合专辑简介三处长按复制，并回收被宿主消费的 DOWN 触摸事件。
- 内置 21.0.6.8 宿主快照与上游对齐：补全为 32 条映射，新增搜索热词广告，保留原有投屏映射。

## 新增

- 专辑页：专辑详情、简介面板与「更多」面板中的简介支持长按复制，优先复制未折叠的完整文字。

## 优化

- 搜索页：「清空搜索框提示文字」现在同时清理独立搜索页输入框内的推荐占位，提交搜索与历史记录不受影响。
- 适配记录带提取版本号：同一 APK 的新映射可增量补全，旧记录不会被空记录覆盖。

## 安装包

- 单包通吃版：`UMusic-Normal-v1.2.1-signed.apk`
- 校验文件：`UMusic-Normal-v1.2.1-signed.apk.sha256`、`SHA256SUMS`

> Normal 为单包通吃版：基于 libxposed API 102（LSPosed、LSPatch、NPatch 等免 Root 框架）+ 传统 Xposed API 82～93（Root / 传统框架）双入口，安装一个即可。
> 要求 Android 8.0（API 26）及以上系统。
> 安装前请核对同目录 SHA-256 文件。
