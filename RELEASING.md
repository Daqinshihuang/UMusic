# 构建与发布

1. 更新 `release.json` 与 `RELEASE_NOTES.md`，运行契约回归。
2. 确认 README 的宿主版本与验证边界准确，不提交私钥、抓包、设备截图或个人数据。**分发仓库的 README 与 SUMMARY 不需要手动维护**：`tools/render_module_readme.py` 从本仓库 README 渲染，发布时自动推送。
3. GitHub Secrets：`KEYSTORE_B64`（Base64 JKS）、`KEY_ALIAS`、`KEYSTORE_PASSWORD`、`KEY_PASSWORD`、`MODULE_REPO_TOKEN`（可选，需对个人分发仓库有 `contents:write`；官方收录仓库通过组织令牌或后续登记流程处理）。前四项为本项目新生成的独立签名密钥，与 Sesame-F 等其它项目无关；GitHub 不允许读取已保存的 Secret。
4. push `main` 触发构建；push `v1.0.0` 类标签触发发布。源码仓库始终生成 Release；设置 `MODULE_REPO_TOKEN` 且分发仓库已存在时，三处使用同一 APK 字节及 SHA256SUMS。

## 三个仓库的分工

| 仓库 | 内容 | 作用 |
| --- | --- | --- |
| `Daqinshihuang/UMusic` | 源码、构建脚本、`hostdb/`、CI | 唯一开发入口，源码与构建说明在此 |
| `Xposed-Modules-Repo/io.github.daqinshihuang.umusic` | LICENSE / README / SUMMARY / Release | 官方收录仓，需另行提交审核 |
| `Daqinshihuang/io.github.daqinshihuang.umusic` | 同上 | 个人镜像，官方收录失效时仍可分发 |

标签命名不同，脚本按各自的规范生成：

- 源码仓：`v<versionName>`，如 `v1.0.0`，由推送的标签触发；
- 分发仓：`<versionCode>-<versionName>`，如 `22-1.0.0`，跟随 Xposed-Modules-Repo 的惯例。**模块 tag 只从 `release.json` 生成，不沿用触发 CI 的 ref**，打错源码标签会直接报错退出，不会产出编号错误的模块版本。

`tools/publish_release.py` 每次都是**对账**而非创建：缺 Release 就建，已有就更新标题与正文，附件只在缺失或大小不同时才上传。因此部分失败后重跑可以修复状态，不会卡在「Release 已存在」。

手动重同步用 `workflow_dispatch` 并填 tag：该模式（`SYNC_ONLY=1`）**不重新构建**，而是从源码仓已有 Release 下载产物再镜像，避免在分支上重建出与标签不对应的字节。

主仓库：https://github.com/Daqinshihuang/UMusic
个人模块分发：https://github.com/Daqinshihuang/io.github.daqinshihuang.umusic

个人模块仓库为 README / SUMMARY / Release 分发，不存放源码。官方收录尚未登记；在获得目标仓库写权限前，不会自动向 Xposed-Modules-Repo 推送。

PR 构建没有发布密钥时生成一次性测试证书；标签正式发布必须使用持久签名。本项目使用独立发行签名，不继承上游签名。

## 独立身份

本项目包名为 `io.github.daqinshihuang.umusic`，与上游 `io.github.tancan1998.umusic` 不同。发布前确认：

- `release.json` 的 `package`、`title`、`module_repository` 与本仓库一致；
- `tools/manifest.py` 的 `PACKAGE` 与 `release.json` 一致；
- 宿主适配记录从本仓库 `hostdb/` 读取，不再指向上游仓库；
- 不把上游的官方收录记录、签名或 Release 资产混入本项目。
