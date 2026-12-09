# U 音（UMusic）

当前版本 **1.11**，内部版本码 22。修复开启「关闭元宝入口」后旧版 QQ 音乐无法输入搜索词的问题。

U 音是 QQ 音乐净化模块：开屏、摇一摇、蒙层、我的页及搜索广告净化，会员引导与金币入口整理、本地会员显示和音效、自动签到与领奖、元宝入口开关。入口：我的 → 右上角更多 → 原设置下一行「U 音设置」。

- App 显示名：**U 音**
- 项目与 APK 标识：`UMusic` / `umusic`
- 包名：`io.github.tancan1998.umusic`
- 运行环境：Android 9 及以上，LSPosed/LSPatch 等兼容 libxposed API 102 的框架
- 上游仓库：<https://github.com/TanCan1998/umusic>
- 本仓库：<https://github.com/Daqinshihuang/UMusic>

本仓库的代码、文档、测试与构建配置导入自上游 [TanCan1998/umusic](https://github.com/TanCan1998/umusic)，并按 [Sesame-F](https://github.com/Daqinshihuang/Sesame-F) 的文档排版规则补充上游来源、版权与开源信息。代码功能、包名与发布配置与上游保持一致，未做身份隔离改动。上游为 **AI 生成项目**：主要代码、文档、测试及构建配置由 AI（OpenAI ChatGPT / Codex，通过 Minis）生成并迭代，由项目维护者提出需求、审核并提供实测反馈。AI 生成不代表已经过完整人工安全审计。

## 为了大家的资金安全与个人信息安全，强烈建议

1. **不要使用任何未开放源代码的修改版！**
2. **不要使用任何未开放源代码的修改版！**
3. **不要使用任何未开放源代码的修改版！**

本项目完全免费开源。请只从本仓库、上游仓库或你信任且能够提供完整对应源代码的构建获取程序，不要购买、传播或使用来源不明的闭源修改版。

## 主要功能

- **广告与推广净化**：开屏、摇一摇、蒙层、我的页及搜索广告净化，播放页与迷你播放器推广拦截。
- **会员与入口整理**：会员引导与金币入口整理、元宝入口开关、本地会员显示和音效。
- **自动签到与领奖**：自动签到覆盖普通日签、会员成长值、金币中心和抽奖页签到；签到及领奖后查询服务器状态，按账号、日期、活动分别去重，并在设置中显示分项结果。
- **播放与设备**：同步设备投放播放状态，从当前音箱回读歌曲编号、进度和播放状态。
- **原生设置入口**：复用 QQ 音乐原生分组样式，不提供独立后台页面；功能状态显示在对应开关下方。
- **按版本适配**：按当前 QQ 音乐版本读取随包记录或发布数据库，加载时校验类与签名，设置入口另有本机扫描回退。

0.10 起自动签到覆盖普通日签、会员成长值、金币中心和抽奖页签到。2026-11-07 在 QQ 音乐 20.9.8.8 / 7608 本机验证会员成长值与两类活动签到已确认，当时日签金币页面为“明日签到领160金币”。其他同协议活动在宿主打开页面时识别，未逐一验证所有限时活动。广告、分享、邀请及播放任务不等于直接签到。

## 安装与使用

1. 从本仓库或[上游 Releases](https://github.com/TanCan1998/umusic/releases) 下载 APK。
2. 在兼容 libxposed API 102 的框架中启用模块，并将作用域设为对应宿主（QQ 音乐），然后重启宿主。
3. 打开宿主「我的」→ 右上角更多 → 原设置下一行「U 音设置」，按需开启功能。

包名为 `io.github.tancan1998.umusic`。U 音最低 Android 9（上游 U 闲最低 Android 8）。设置复用 QQ 音乐原生分组样式，功能分为通用、播放与设备、广告与推广、界面与入口、会员与签到。

「播放与设备 → 同步设备投放播放状态」从当前音箱回读歌曲编号、进度和播放状态。仅在 QQ 音乐将设备作为独立播放器时生效；PCM、文件传输和手机本地播放沿用原逻辑。不切换投放协议，也不猜测缺少编号的曲目。部分音箱暂停后上报 `STOPPED`，导致继续时从头播放；模块仅在宿主的继续播放流程中、确认仍是同一设备和同一首歌且进度确实回退后，恢复暂停断点。

本地会员显示不提供服务端会员权益，不保证付费歌曲完整播放或下载授权。自动日签在宿主运行且已登录时触发，不提供脱离宿主的后台定时服务。连续签到天数依据本地成功记录，不等同服务器历史。

首次公开发行使用独立持久签名，无法直接覆盖早期本地测试证书安装的同包名模块。请先备份配置，再由使用者决定如何迁移；不要卸载宿主。

## 宿主适配与验证

| 宿主 | 包名 | 验证范围 |
| --- | --- | --- |
| QQ 音乐 21.0.5.8 / versionCode 7758 | `com.tencent.qqmusic` | 2026-12-04 在小爱音箱上实测后台自然切歌、播放中拖动和暂停续播；真机确认 U 音设置五组。暂停时直接拖动不在本次修复范围内。另已核对本版本播放页底部推广钩子 |
| QQ 音乐 21.0.5.5 / versionCode 7755 | `com.tencent.qqmusic` | 2026-12-04 真机冷启动加载内置记录，播放器广告钩子 10/10 已挂载。12-01 验证远程记录拉取与冷启动开屏跳过，11-30 验证 U 音设置入口及搜索、元宝、会员和金币入口挂载 |
| QQ 音乐 21.0.0.8 / versionCode 7708 | `com.tencent.qqmusic` | 2026-11-19 本机验证原生设置、启动 toast、下拉金币入口、本地会员与领现金入口的开关效果，以及切歌后的迷你播放器推广拦截 |
| QQ 音乐 20.9.8.8 / versionCode 7608 | `com.tencent.qqmusic` | 2026-12-09 ARM64 真机验证：开启元宝隐藏后，输入「晴天」、显示联想并提交，结果页返回周杰伦《晴天》。另有会员成长值、金币中心和抽奖页签到的早期实测版本 |

模块按当前 QQ 音乐版本读取随包记录或发布数据库。底部推广钩子的映射由入队日志、方法签名和事件调用关系生成，加载时校验类与签名，并通过枚举值识别底部位置。旧缓存缺少该映射时会在后台查询发布数据库。设置入口另有本机扫描回退。诊断分别显示挂载、调用和拦截次数。

## 授权说明

本项目基于以下上游项目导入与开发，并保留其版权声明、许可证与来源注释：

| 上游项目 | 在本次导入中的角色 | 许可证 |
| --- | --- | --- |
| [TanCan1998/umusic](https://github.com/TanCan1998/umusic) | 主体代码、文档、测试、构建与发布配置 | GPL-3.0-only |
| [TanCan1998/uxian](https://github.com/TanCan1998/uxian) | 功能开关、原生入口与挂载诊断设计参考 | GPL-3.0-only |
| [libxposed/api](https://github.com/libxposed/api) | 模块运行时接口（API 102） | Apache-2.0 |
| [LSPosed/LSPosed](https://github.com/LSPosed/LSPosed) | 运行框架，不随 APK 打包 | GPL-3.0 |

本项目不是上述项目的官方版本，也未获得其背书。上游与本仓库的关系：

```
TanCan1998/uxian ──设计参考──> TanCan1998/umusic ──代码导入──> Daqinshihuang/UMusic
```

芝麻粒 M 与 Sesame-GR / Sesame-TK 的参考实现按其 GPL-3.0 条款保留；XQuickEnergy 两条上游为 Apache-2.0。相关原文保存在 `licenses/`，不据此宣称本项目直接使用全部上游代码或 UI。

## 开源协议与致谢

本项目以 **GNU GPL v3.0（GPL-3.0-only）** 发布，完整条款见 [LICENSE](LICENSE)。复制、修改与分发须遵守 GPL，包括分发修改版时提供相应源码及保留版权/许可证声明。

第三方组件及其许可证原文收录于 [licenses/](licenses/) 目录：

| 组件 / 项目 | 许可证 | 文件 |
| --- | --- | --- |
| 本项目自身 | GPL-3.0-only | [LICENSE](LICENSE) |
| [Dragon813/Sesame-GR](https://github.com/Dragon813/Sesame-GR) | GPL-3.0 | [LICENSE-dragon813-sesame-gr.txt](licenses/LICENSE-dragon813-sesame-gr.txt) |
| [Sesame-M](https://github.com/aw1y2z/Sesame-M) | GPL-3.0 | [LICENSE-sesame-m.txt](licenses/LICENSE-sesame-m.txt) |
| [LSPosed/LSPosed](https://github.com/LSPosed/LSPosed) | GPL-3.0 | [LICENSE-lsposed.txt](licenses/LICENSE-lsposed.txt) |
| [constanline/XQuickEnergy](https://github.com/constanline/XQuickEnergy) | Apache-2.0 | [LICENSE-xquickenergy-constanline.txt](licenses/LICENSE-xquickenergy-constanline.txt) |
| [pansong291/XQuickEnergy](https://github.com/pansong291/XQuickEnergy) | Apache-2.0 | [LICENSE-xquickenergy-pansong291.txt](licenses/LICENSE-xquickenergy-pansong291.txt) |
| [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix) | Apache-2.0 | [LICENSE-miuix.txt](licenses/LICENSE-miuix.txt) |
| [libxposed/api](https://github.com/libxposed/api) | Apache-2.0 | [LICENSE-libxposed-api.txt](licenses/LICENSE-libxposed-api.txt) |

GPL 不授予宿主商标、账号或服务端内容的权利。本项目不包含官方宿主 APK 或反编译源码。Miuix 仅为参考实现使用的组件，本项目未使用/打包，保留其许可证作为上游来源说明。Robolectric Android API jar、R8、Kotlin 编译器、Pillow 与 uber-apk-signer 仅为构建工具，仓库不重新分发它们的二进制；来源和校验记录见 `tools/dependencies.json`。

感谢 [U 闲](https://github.com/TanCan1998/uxian) 的功能开关、原生入口与挂载诊断设计，以及 [libxposed](https://github.com/libxposed/api)、[LSPosed](https://github.com/LSPosed/LSPosed) 和相关开源工具贡献者。完整的来源与第三方声明见 [NOTICE](NOTICE.md)。

## 本项目修改说明

相对上游，本仓库只做**代码导入与文档整理**，不改变模块身份：

- **代码导入**：完整导入 `TanCan1998/umusic` 的源码、`hostdb/`、测试与构建脚本，包名、应用名、资源与发布配置保持不变。
- **文档排版**：参照 [Sesame-F](https://github.com/Daqinshihuang/Sesame-F) 的排版规则重写 README，补充上游信息、版权声明、开源协议与第三方许可证表格。
- **合规声明**：新增根目录 [DISCLAIMER.md](DISCLAIMER.md)，完整说明项目性质、使用风险、数据处理与责任范围。
- **来源保留**：保留上游 [NOTICE.md](NOTICE.md)、[LICENSE](LICENSE) 与 `licenses/`，不删除任何上游版权与来源注释。

## 隐私与源码范围

公开 Git 历史已压缩，仅保留关键源码与发布配置提交，作者邮箱使用 GitHub noreply。仓库排除真实抓包数据库、请求回执、账户和位置示例、截图、宿主反编译代码、会话、令牌、签名私钥、本地研究记录及构建产物。模块运行所需的账户状态来自本机宿主，不在源码中预置真实账户。AI/宿主/框架均非本项目的官方背书方。

## 构建

GitHub Actions 使用 `ubuntu-latest`、Temurin JDK 17，以及发布时查询的最新官方稳定 Action：checkout v7.0.1、setup-java v6.2.0、upload-artifact v7.0.2，固定完整提交 SHA，Dependabot 每周检查更新。`ubuntu-latest` 跟随 GitHub 托管的最新稳定 Ubuntu 镜像。

```sh
python3 tools/bootstrap.py
python3 -m pip install -r requirements-build.txt
python3 tools/build.py
```

依赖版本、下载地址和 SHA-256 在 `tools/dependencies.json`；工具下载到 `.tools/`，不依赖维护者设备路径。产物为 `build/umusic.apk`。普通本地构建使用测试证书；正式 CI 使用 GitHub Secrets 中的持久密钥。推送 `v*` 标签后，同一份 APK 与 SHA256SUMS 会发布到源码仓库、官方收录仓库和个人模块分发仓库，三处文档由源码 README 统一渲染，详见 [发布说明](RELEASING.md)。

## 上游历史与包名迁移

官方机器人拒绝旧包名 `com.xiandehuang.umusic` 的域名验证。上游发行版改为 `io.github.tancan1998.umusic`，源码命名空间、模块入口、资源包名、Provider authority、重启 action 和调用方检查均同步迁移。旧版 Release 仅保留历史，不应与新版同时启用在同一宿主。

新旧包名不同，无法原地覆盖。迁移时请先停用旧模块，再安装并启用新版、设置宿主作用域后重启宿主；不要同时启用两份模块。模块发行签名继续使用原项目的持久签名。宿主私有配置键维持原样。2026-11-06 上游本机已迁移到新包名，0.10 于 2026-11-07 完成新增签到流程与原生设置的实机验证。

上游官方登记 [#2463](https://github.com/Xposed-Modules-Repo/submission/issues/2463) 已获 XposedBot 批准，官方仓库为 <https://github.com/Xposed-Modules-Repo/io.github.tancan1998.umusic>。本仓库为代码导入仓库，不代表已被官方收录，也不代表上游的官方背书。

## 特别说明

- 本模块由上游作者免费开源提供，作者未收取任何费用，也未授权任何人代为收费分发。GPL-3.0 允许他人自行分发、甚至收取一定费用，但**通过第三方付费获得的副本与作者无关**，作者不保证其完整性、安全性与更新；如你付费购买，请向收款方主张权利。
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
