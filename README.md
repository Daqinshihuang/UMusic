# U音助手（UMusic）

当前版本 **1.2.0**，内部版本码 27。同步上游 U 音 1.13 的宿主适配与功能改动，新增评论区广告屏蔽、搜索快捷入口与热词开关，以及播放页分享引导、音乐宠物、直播引导和更多页小红点开关。以 [TanCan1998/umusic](https://github.com/TanCan1998/umusic) 为骨架完成独立发行，并融合 [xiangfa-test/QMHelper](https://github.com/xiangfa-test/QMHelper) 的稳定功能。

U音助手是 QQ 音乐净化模块：开屏、摇一摇、蒙层、我的页及搜索广告净化，会员引导与金币入口整理、本地会员显示和音效、自动签到与领奖、入口整理与搜索净化。入口：我的 → 右上角更多 → 原设置下一行「U音助手设置」。

- App 显示名：**U音助手**
- 项目与 APK 标识：`UMusic` / `umusic`
- 包名：`io.github.daqinshihuang.umusic`
- 运行环境：Android 8.0（API 26）及以上；单包双入口，兼容 libxposed API 102（LSPosed、LSPatch、NPatch 等）与传统 Xposed API 82～93（Root / 传统框架、FPA 等）
- 上游骨架：<https://github.com/TanCan1998/umusic>
- 融合功能：<https://github.com/xiangfa-test/QMHelper>
- 本仓库：<https://github.com/Daqinshihuang/UMusic>

本仓库是独立发行版本，不是上游的镜像或官方版本：包名、应用名与设置入口均已独立，配置不与上游共享，也不代表上游作者的背书。上游代码主要由 AI（OpenAI ChatGPT / Codex，通过 Minis）生成并迭代；AI 生成不代表已经过完整人工安全审计。

## 主要功能

- **广告与推广净化**：开屏、摇一摇、蒙层、我的页、搜索及评论区广告净化，播放页与迷你播放器推广拦截。
- **会员与入口整理**：会员引导与金币入口整理、元宝入口开关、本地会员显示和音效；可分别隐藏播放页分享引导、音乐宠物、直播引导与更多页小红点。
- **自动签到与领奖**：覆盖普通日签、会员成长值、金币中心和抽奖页签到；按账号、日期、活动分别去重，并在设置中显示分项结果。
- **播放与设备**：同步设备投放播放状态，从当前音箱回读歌曲编号、进度和播放状态。
- **搜索净化**：隐藏首页搜索推荐词、搜索页快捷入口与热词，并可清空搜索框提示文字。
- **首页与锁屏**：可按需禁止首页跨天自动刷新与切回推荐页时的刷新，关闭 QQ 音乐锁屏。
- **长按自由复制**：在评论与专辑简介处长按，查看全文并复制或分享（默认关闭）。
- **按版本适配**：按当前 QQ 音乐版本读取随包记录或发布数据库，加载时校验类与签名，设置入口另有本机扫描回退。
- **单包双入口**：同一个 APK 同时提供 libxposed API 102 与传统 Xposed API 82～93 入口，LSPosed、LSPatch、NPatch、FPA 等框架按自身支持的方式加载。
- **桌面控制台**：安装后可从桌面打开「U音助手」，查看运行记录、异常记录与抓包记录，并在关于页查看版本号与下载最新版本。

## 安装与使用

1. 从本仓库 Releases 或 Xposed 模块商店（`io.github.daqinshihuang.umusic`）下载 APK。
2. 在 LSPosed、LSPatch、NPatch、FPA 等框架中启用 **U音助手**，作用域设为 QQ 音乐（`com.tencent.qqmusic`），然后重启宿主。APK 同时携带 libxposed API 102 与传统 Xposed API 82～93 入口，框架会按自身支持的方式加载，无需选择版本。
3. 打开宿主「我的」→ 右上角更多 → 原设置下一行「U音助手设置」，按需开启功能。
4. 需要排查问题时，从桌面打开「U音助手」，在首页查看运行记录、异常记录与抓包记录；关于页提供版本号与最新版本下载入口。

包名为 `io.github.daqinshihuang.umusic`，与上游 `io.github.tancan1998.umusic` 不同，可与上游安装在同一设备，但**不要同时对 QQ 音乐启用两个模块**。本版本不自动读取或迁移上游配置，首次使用按默认值开始。

设置复用 QQ 音乐原生分组样式，功能分为通用、播放与设备、广告与推广、界面与入口、会员与签到。「播放与设备 → 同步设备投放播放状态」从当前音箱回读歌曲编号、进度和播放状态；仅在 QQ 音乐将设备作为独立播放器时生效，不切换投放协议，也不猜测缺少编号的曲目。

本地会员显示不提供服务端会员权益，不保证付费歌曲完整播放或下载授权。自动日签在宿主运行且已登录时触发，不提供脱离宿主的后台定时服务。连续签到天数依据本地成功记录，不等同服务器历史。

## 宿主适配与验证

下表为上游在 QQ 音乐上的实测记录；本仓库的独立包名与融合功能仍需在对应版本上复测。

| 宿主 | 包名 | 验证范围 |
| --- | --- | --- |
| QQ 音乐 21.0.6.8 / versionCode 7808 | `com.tencent.qqmusic` | 对商店 APK 的 27 个 DEX 静态提取出 15 条映射；搜索热词广告存在歧义，未写入。不是逐项真机验证 |
| QQ 音乐 21.0.5.8 / versionCode 7758 | `com.tencent.qqmusic` | 2026-12-04 在小爱音箱上实测后台自然切歌、播放中拖动和暂停续播；真机确认设置五组。另已核对本版本播放页底部推广钩子 |
| QQ 音乐 21.0.5.5 / versionCode 7755 | `com.tencent.qqmusic` | 2026-12-04 真机冷启动加载内置记录，播放器广告钩子 10/10 已挂载。12-01 验证远程记录拉取与冷启动开屏跳过，11-30 验证设置入口及搜索、元宝、会员和金币入口挂载 |
| QQ 音乐 21.0.0.8 / versionCode 7708 | `com.tencent.qqmusic` | 2026-11-19 本机验证原生设置、启动 toast、下拉金币入口、本地会员与领现金入口的开关效果，以及切歌后的迷你播放器推广拦截 |
| QQ 音乐 20.9.8.8 / versionCode 7608 | `com.tencent.qqmusic` | 2026-12-09 ARM64 真机验证：开启元宝隐藏后，输入「晴天」、显示联想并提交，结果页返回周杰伦《晴天》。另有会员成长值、金币中心和抽奖页签到的早期实测版本 |

模块按当前 QQ 音乐版本读取随包记录或发布数据库。底部推广钩子的映射由入队日志、方法签名和事件调用关系生成，加载时校验类与签名，并通过枚举值识别底部位置。旧缓存缺少该映射时会在后台查询发布数据库。设置入口另有本机扫描回退。诊断分别显示挂载、调用和拦截次数。

## 授权说明

本项目在以下上游项目基础上独立发行，并保留其版权声明、许可证与来源注释：

| 上游项目 | 在本次发行中的角色 | 许可证 |
| --- | --- | --- |
| [TanCan1998/umusic](https://github.com/TanCan1998/umusic) | 项目骨架、净化功能、宿主适配、构建与发布流程 | GPL-3.0-only |
| [xiangfa-test/QMHelper](https://github.com/xiangfa-test/QMHelper) | 搜索页净化、首页刷新抑制、长按复制、锁屏开关等功能来源 | GPL-3.0 |
| [zjns/QMHelper](https://github.com/zjns/QMHelper) | QMHelper 原版，上述功能的更早实现 | GPL-3.0 |
| [TanCan1998/uxian](https://github.com/TanCan1998/uxian) | 功能开关、原生入口与挂载诊断设计参考 | GPL-3.0-only |
| [libxposed/api](https://github.com/libxposed/api) | 模块运行时接口（API 102） | Apache-2.0 |
| [LSPosed/LSPosed](https://github.com/LSPosed/LSPosed) | 运行框架，不随 APK 打包 | GPL-3.0 |

```
zjns/QMHelper ──> xiangfa-test/QMHelper ──功能融合──┐
TanCan1998/uxian ──设计参考──> TanCan1998/umusic ──骨架──┴──> Daqinshihuang/UMusic
```

本项目不是上述项目的官方版本，也未获得其背书。

## 开源协议与致谢

本项目以 **GNU GPL v3.0（GPL-3.0-only）** 发布，完整条款见 [LICENSE](LICENSE)。复制、修改与分发须遵守 GPL，包括分发修改版时提供相应源码及保留版权/许可证声明。

第三方组件及其许可证原文收录于 [licenses/](licenses/) 目录：

| 组件 / 项目 | 许可证 | 文件 |
| --- | --- | --- |
| 本项目自身 | GPL-3.0-only | [LICENSE](LICENSE) |
| [QMHelper](https://github.com/xiangfa-test/QMHelper) | GPL-3.0 | [LICENSE-qmhelper.txt](licenses/LICENSE-qmhelper.txt) |
| [LSPosed/LSPosed](https://github.com/LSPosed/LSPosed) | GPL-3.0 | [LICENSE-lsposed.txt](licenses/LICENSE-lsposed.txt) |
| [libxposed/api](https://github.com/libxposed/api) | Apache-2.0 | [LICENSE-libxposed-api.txt](licenses/LICENSE-libxposed-api.txt) |

GPL 不授予宿主商标、账号或服务端内容的权利。本项目不包含官方宿主 APK 或反编译源码。Robolectric Android API jar、R8、Kotlin 编译器、Pillow 与 uber-apk-signer 仅为构建工具，仓库不重新分发它们的二进制；来源和校验记录见 `tools/dependencies.json`。

感谢 [TanCan1998](https://github.com/TanCan1998) 的 U 音骨架，感谢 [zjns](https://github.com/zjns) 与 [xiangfa-test](https://github.com/xiangfa-test) 的 QMHelper，以及 [libxposed](https://github.com/libxposed/api)、[LSPosed](https://github.com/LSPosed/LSPosed) 和相关开源工具贡献者。完整的来源与第三方声明见 [NOTICE](NOTICE.md)。

## 本项目修改说明

本仓库不是上游的纯代码镜像，已做独立发行改造与功能融合：

- **独立身份**：包名改为 `io.github.daqinshihuang.umusic`，应用名与模块入口统一为 **U音助手**，使用自己的设置入口、诊断包名与发布配置；配置、状态文件与上游不共享。
- **功能融合**：从 QMHelper 引入并改写为 Java 的稳定能力，包括搜索页快捷入口与推荐词净化、首页自动刷新抑制、长按自由复制、关闭 QQ 音乐锁屏。
- **取长避短**：QMHelper 中依赖 DexKit 动态定位混淆方法的下载封面、音乐宠物、个人卡片精简、实验性性能开关等能力，暂不并入，避免宿主更新后出现不可控行为；后续在真机复核后逐步补充。
- **保留骨架能力**：继续使用 U 音的广告净化、本地会员与音效、自动签到、投放同步与 hostdb 版本适配。
- **来源保留**：保留上游与 QMHelper 的 [NOTICE.md](NOTICE.md)、[LICENSE](LICENSE) 与许可证原文，不删除版权与来源注释。

## 隐私与源码范围

公开 Git 历史已压缩，仅保留关键源码与发布配置提交，作者邮箱使用 GitHub noreply。仓库排除真实抓包数据库、请求回执、账户和位置示例、截图、宿主反编译代码、会话、令牌、签名私钥、本地研究记录及构建产物。模块运行所需的账户状态来自本机宿主，不在源码中预置真实账户。

配置与运行状态写入 QQ 音乐进程的数据目录（如 `/data/data/com.tencent.qqmusic/files/umusic/` 与宿主进程的 SharedPreferences），仅在设备本地保存，通常需要 Root 才能读取。模块 APK 自身未声明 `INTERNET` 权限；注入后仅通过宿主网络权限拉取本仓库 `hostdb/` 中的版本适配记录，不向作者控制的服务器发送账号或播放数据。

## 构建

GitHub Actions 使用 `ubuntu-latest`、Temurin JDK 17，以及发布时查询的最新官方稳定 Action：checkout v7.0.1、setup-java v6.2.0、upload-artifact v7.0.2，固定完整提交 SHA，Dependabot 每周检查更新。`ubuntu-latest` 跟随 GitHub 托管的最新稳定 Ubuntu 镜像。

```sh
python3 tools/bootstrap.py
python3 -m pip install -r requirements-build.txt
python3 tools/build.py
```

依赖版本、下载地址和 SHA-256 在 `tools/dependencies.json`；工具下载到 `.tools/`，不依赖维护者设备路径。产物为 `build/umusic.apk`。普通本地构建使用测试证书；正式 CI 使用 GitHub Secrets 中的独立签名密钥。推送 `v*` 标签后，APK 与校验文件发布到本仓库 Releases，详见 [发布说明](RELEASING.md)。

## 独立发行说明

- 包名与上游不同，新旧包名无法原地覆盖；上游用户迁移时请先在框架中停用上游模块，再安装并启用 U音助手，且不要同时启用两份模块。
- 本版本使用独立签名，不继承上游签名；请先备份上游配置，本版本不读取上游数据。
- 上游的官方收录记录、Release 与包名迁移历史不适用于本仓库；本项目采用单仓库发布，下载与更新都只在本仓库 Releases。

## 特别说明

- 本模块免费开源提供，作者未收取任何费用，也未授权任何人代为收费分发。GPL-3.0 允许他人自行分发、甚至收取一定费用，但**通过第三方付费获得的副本与作者无关**，作者不保证其完整性、安全性与更新；如你付费购买，请向收款方主张权利。
- 鉴于项目的特殊性，作者不承诺持续更新，可能在任何时间**停止维护、停止更新或归档**本仓库。
- 本项目**不接受**任何以修改数据实际获利为目的的功能贡献。

## 合规与免责

本项目仅供个人学习与技术研究，是非官方开源项目，与腾讯、QQ 音乐及其关联方无任何隶属、合作、授权或背书关系。注入和自动化行为可能违反平台协议，并可能导致账号限制、权益回收或封禁；使用者须自行评估并承担全部风险。

**禁止营销薅羊毛、绕过风控等违规用途。** 不得用于商业牟利、代挂、批量控制账号、代他人操作或任何违法违规行为。项目按“现状”提供，不附带可用性、连续性或不被平台识别的担保。

完整条款见 [DISCLAIMER.md](DISCLAIMER.md)。问题与权利通知请提交到[项目 Issues](https://github.com/Daqinshihuang/UMusic/issues)。

## 文档

| 文档 | 内容 |
| --- | --- |
| [README](README.md) | 项目简介、功能、安装、宿主适配、授权与开源信息 |
| [NOTICE](NOTICE.md) | 来源、版权与第三方声明 |
| [DISCLAIMER](DISCLAIMER.md) | 项目性质、使用风险、数据处理与责任范围的完整免责声明 |
| [RELEASING](RELEASING.md) | 构建、签名与发布流程 |
| [RELEASE_NOTES](RELEASE_NOTES.md) | 版本更新日志 |
| [LICENSE](LICENSE) | GNU GPL v3.0 完整条款 |
| [licenses/](licenses/) | 第三方组件许可证原文 |
