# 构建与发布

本项目采用单仓库发布：源码、构建脚本、Release 与下载资产都在 `Daqinshihuang/UMusic`，不再维护第二个模块仓库。

## 发布流程

1. 更新 `release.json` 与 `RELEASE_NOTES.md`，运行契约回归：

   ```sh
   for test in tools/test_*.py; do python3 "$test"; done
   ```

2. 确认 README 的宿主版本与验证边界准确，不提交私钥、抓包、设备截图或个人数据。
3. GitHub Secrets 配置签名材料：`KEYSTORE_B64`（Base64 JKS）、`KEY_ALIAS`、`KEYSTORE_PASSWORD`、`KEY_PASSWORD`。GitHub 不允许读取已保存的 Secret。
4. push `main` 触发构建；push `v1.0.0` 类标签触发发布。标签必须与 `release.json` 的 `version_name` 一致，否则脚本直接退出。
5. 发布完成后在同一仓库的 Releases 页面下载 APK 与校验文件。

## 发布资产

走标签构建时，`dist/` 内的文件会原样上传到本仓库 Release：

| 资产 | 说明 |
| --- | --- |
| `UMusic-Normal-v<version>-signed.apk` | 单包通吃版，libxposed API 102 + 传统 Xposed API 82～93 双入口 |
| `UMusic-Normal-v<version>-signed.apk.sha256` | 单文件 SHA-256 |
| `SHA256SUMS` | 与前一文件内容一致的校验清单 |

标签只使用 `v<versionName>`（如 `v1.0.0`），不再生成 `<versionCode>-<versionName>` 形式的模块标签。

`tools/publish_release.py` 每次都是**对账**而非创建：缺 Release 就建，已有就更新标题与正文，附件只在内容不同时才替换，并删除旧命名或其他遗留附件。因此部分失败后重跑可以修复状态。

手动触发 `workflow_dispatch` 只做构建，不会发布；正式发布必须推送标签，避免在分支上产出与标签不对应的字节。

## 签名

PR 构建没有发布密钥时生成一次性测试证书；标签正式发布必须使用持久签名。本项目使用独立发行签名，不继承上游 UMusic 的签名。

发布前确认：

- `release.json` 的 `package`、`title` 与本仓库一致；
- `tools/manifest.py` 的 `PACKAGE` 与 `release.json` 一致；
- 宿主适配记录从本仓库 `hostdb/` 读取，不指向上游仓库；
- 不把上游的签名、Release 资产或收录记录混入本项目。

## 本地验收

```sh
SIGNING_KEYSTORE=/path/to/umusic.jks \
SIGNING_PASSWORD='库密码' \
SIGNING_KEY_ALIAS='umusic' \
SIGNING_KEY_PASSWORD='密钥密码' \
python3 tools/build.py
```

产物为 `build/umusic.apk`；可使用 `apksigner verify` 或仓库内的 `uber-apk-signer` 校验签名，并核对包名、versionName、versionCode 与 minSdk。

## 模块商店同步

模块已提交至 Xposed 模块仓库：

- 提交 Issue：https://github.com/Xposed-Modules-Repo/submission/issues/3065
- 模块仓库：https://github.com/Xposed-Modules-Repo/io.github.daqinshihuang.umusic
- 首发 Release：`22-1.0.0`

`.github/workflows/sync-lsposed-repo.yml` 参考芝麻粒-F 的流程：主仓库标签构建完成后，下载主仓库 Release 中的 APK，读取其 versionCode/versionName，在模块仓库创建或更新 `<versionCode>-<versionName>` 标签与 Release。首次同步的 README、SUMMARY、LICENSE 与 `22-1.0.0` 已手动推送。

需要在 `Daqinshihuang/UMusic` 的 Actions Secrets 中配置：

| Secret | 内容 |
| --- | --- |
| `LSPOSED_REPO_TOKEN` | 对 `Xposed-Modules-Repo/io.github.daqinshihuang.umusic` 有 `contents:write` 的 GitHub Token，可与芝麻粒-F 使用同一个值 |

模块仓库的 Repository description 必须在网页端填写为模块显示名（官方机器人明确说明 API 权限不足），否则不会出现在模块商店列表。官方机器人也会扫描主仓库 Release，CI 同步用于消除扫描延迟；两者重复发布同一 `22-1.0.0` 时以覆盖方式处理。
