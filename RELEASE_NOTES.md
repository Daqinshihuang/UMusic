# U音助手 1.1.1

修复 QQ 音乐 21.0.5.8 / 21.0.6.8 上不显示「U音助手设置」入口的问题。

## 修复

- 设置入口改为直接挂载宿主设置基类的构造函数与 `rebuildSetting()`，用宿主自身的 `Setting.Builder` 生成入口行，不再依赖混淆 Provider 载体与包类扫描；宿主刷新列表后入口自动重建，不会被冲掉。
- 入口安装不再等待版本解析完成，版本记录缺失或适配仍在重试时也能正常显示。
- 设置页开关同样改用宿主 Builder 构建，开关监听器在 `build()` 前挂载，符合宿主自身的行断言。

## 安装包

- 单包通吃版：`UMusic-Normal-v1.1.1-signed.apk`
- 校验文件：`UMusic-Normal-v1.1.1-signed.apk.sha256`、`SHA256SUMS`

> Normal 为单包通吃版：基于 libxposed API 102（LSPosed、LSPatch、NPatch 等免 Root 框架）+ 传统 Xposed API 82～93（Root / 传统框架）双入口，安装一个即可。
> 要求 Android 8.0（API 26）及以上系统。
> 安装前请核对同目录 SHA-256 文件。
