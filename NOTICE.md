# 来源、版权与第三方声明

Copyright (C) 2026 U音助手 contributors (GitHub: Daqinshihuang).
本项目以 [TanCan1998/umusic](https://github.com/TanCan1998/umusic) 为骨架，并融合 [xiangfa-test/QMHelper](https://github.com/xiangfa-test/QMHelper) 的部分能力。上游版权与许可证随代码一并保留；本项目的独立发行改造与文档由本仓库维护者完成。
本项目主要由 AI 生成与迭代；本声明仅适用于贡献者有权许可的内容，不覆盖第三方既有版权。
项目整体许可证：GPL-3.0-only，见 [LICENSE](LICENSE)。

## 上游来源

| 项目 | 与本项目的关系 | 许可证 |
| --- | --- | --- |
| [TanCan1998/umusic](https://github.com/TanCan1998/umusic) | 项目骨架、净化功能、宿主适配、构建与发布流程 | GPL-3.0-only |
| [xiangfa-test/QMHelper](https://github.com/xiangfa-test/QMHelper) | 搜索页净化、首页刷新抑制、长按复制、锁屏开关等功能来源 | GPL-3.0 |
| [zjns/QMHelper](https://github.com/zjns/QMHelper) | QMHelper 原版，上述功能的更早实现 | GPL-3.0 |
| [TanCan1998/uxian](https://github.com/TanCan1998/uxian) | 功能开关、原生入口与挂载诊断设计参考 | GPL-3.0-only |

```
zjns/QMHelper ──> xiangfa-test/QMHelper ──功能融合──┐
TanCan1998/uxian ──设计参考──> TanCan1998/umusic ──骨架──┴──> Daqinshihuang/UMusic
```

上游名称、作者与仓库地址继续保留在源文件、许可证与本声明中；本项目是与上游包名不同的独立发行版，不冒称官方版本，也不代表上游作者的背书。

## 第三方组件

libxposed API / service：Apache-2.0；LSPosed 框架：GPL-3.0，作为运行环境不随 APK 打包。本项目只编译依赖 libxposed API，运行时由框架提供。

QMHelper 采用 GPL-3.0；本项目将其搜索页净化、首页刷新抑制、长按复制与锁屏开关等能力改写为 Java 并接入 UMusic 的 Hook 与设置体系，来源与许可证原文保留在 [licenses/LICENSE-qmhelper.txt](licenses/LICENSE-qmhelper.txt)。

Robolectric Android API jar、R8、Kotlin 编译器、Pillow 与 uber-apk-signer 仅为构建工具，仓库不重新分发它们的二进制。来源和校验记录见 `tools/dependencies.json`。

## 许可证文件

| 组件 / 项目 | 许可证 | 文件 |
| --- | --- | --- |
| 本项目自身 | GPL-3.0-only | [LICENSE](LICENSE) |
| [QMHelper](https://github.com/xiangfa-test/QMHelper) | GPL-3.0 | [licenses/LICENSE-qmhelper.txt](licenses/LICENSE-qmhelper.txt) |
| [LSPosed/LSPosed](https://github.com/LSPosed/LSPosed) | GPL-3.0 | [licenses/LICENSE-lsposed.txt](licenses/LICENSE-lsposed.txt) |
| [libxposed/api](https://github.com/libxposed/api) | Apache-2.0 | [licenses/LICENSE-libxposed-api.txt](licenses/LICENSE-libxposed-api.txt) |

修改和分发时必须保留相应版权、来源与许可证信息，并履行 GPL-3.0 的对应源代码提供义务。上游名称与来源注释不构成对任何违规用途的授权或背书。
