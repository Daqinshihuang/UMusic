# 来源、版权与第三方声明

Copyright (C) 2026 U 音 contributors (GitHub: TanCan1998).
本仓库 [Daqinshihuang/UMusic](https://github.com/Daqinshihuang/UMusic) 的代码、文档、测试与构建配置导入自上游 [TanCan1998/umusic](https://github.com/TanCan1998/umusic)，上游版权与许可证随代码一并保留；本仓库仅按 [Sesame-F](https://github.com/Daqinshihuang/Sesame-F) 的文档排版规则整理说明文字，未使用其模块代码。
本项目主要由 AI 生成与迭代；本声明仅适用于贡献者有权许可的内容，不覆盖第三方既有版权。
项目整体许可证：GPL-3.0-only，见 [LICENSE](LICENSE)。

## 上游来源

| 项目 | 与本项目的关系 | 许可证 |
| --- | --- | --- |
| [TanCan1998/umusic](https://github.com/TanCan1998/umusic) | 本仓库代码、文档、测试与发布配置的直接上游 | GPL-3.0-only |
| [TanCan1998/uxian](https://github.com/TanCan1998/uxian) | 功能开关、原生入口与挂载诊断设计参考 | GPL-3.0-only |

```
TanCan1998/uxian ──设计参考──> TanCan1998/umusic ──代码导入──> Daqinshihuang/UMusic
```

上游名称、作者与仓库地址继续保留在源文件、许可证与本声明中；本仓库不冒称官方版本，也不代表上游作者的背书。

## 第三方组件

感谢 [U 闲](https://github.com/TanCan1998/uxian) 的功能开关、原生入口与挂载诊断设计，以及 [libxposed](https://github.com/libxposed/api)、[LSPosed](https://github.com/LSPosed/LSPosed) 和相关开源工具贡献者。

芝麻粒 M 与 Sesame-GR / Sesame-TK 的参考实现按其 GPL-3.0 条款保留；XQuickEnergy 两条上游为 Apache-2.0。相关原文保存在 [licenses/](licenses/)，不据此宣称本项目直接使用全部上游代码或 UI。

libxposed API / service：Apache-2.0；LSPosed 框架：GPL-3.0，作为运行环境不随 APK 打包。U 音只编译依赖 libxposed API，运行时由框架提供。

Miuix 仅为芝麻粒 M 使用的组件，本项目未使用/打包；保留其许可证作为上游来源说明。

Robolectric Android API jar、R8、Kotlin 编译器、Pillow 与 uber-apk-signer 仅为构建工具，仓库不重新分发它们的二进制。来源和校验记录见 `tools/dependencies.json`。

## 许可证文件

| 组件 / 项目 | 许可证 | 文件 |
| --- | --- | --- |
| 本项目自身 | GPL-3.0-only | [LICENSE](LICENSE) |
| [Dragon813/Sesame-GR](https://github.com/Dragon813/Sesame-GR) | GPL-3.0 | [licenses/LICENSE-dragon813-sesame-gr.txt](licenses/LICENSE-dragon813-sesame-gr.txt) |
| [Sesame-M](https://github.com/aw1y2z/Sesame-M) | GPL-3.0 | [licenses/LICENSE-sesame-m.txt](licenses/LICENSE-sesame-m.txt) |
| [LSPosed/LSPosed](https://github.com/LSPosed/LSPosed) | GPL-3.0 | [licenses/LICENSE-lsposed.txt](licenses/LICENSE-lsposed.txt) |
| [constanline/XQuickEnergy](https://github.com/constanline/XQuickEnergy) | Apache-2.0 | [licenses/LICENSE-xquickenergy-constanline.txt](licenses/LICENSE-xquickenergy-constanline.txt) |
| [pansong291/XQuickEnergy](https://github.com/pansong291/XQuickEnergy) | Apache-2.0 | [licenses/LICENSE-xquickenergy-pansong291.txt](licenses/LICENSE-xquickenergy-pansong291.txt) |
| [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix) | Apache-2.0 | [licenses/LICENSE-miuix.txt](licenses/LICENSE-miuix.txt) |
| [libxposed/api](https://github.com/libxposed/api) | Apache-2.0 | [licenses/LICENSE-libxposed-api.txt](licenses/LICENSE-libxposed-api.txt) |

修改和分发时必须保留相应版权、来源与许可证信息，并履行 GPL-3.0 的对应源代码提供义务。上游名称与来源注释不构成对任何违规用途的授权或背书。
