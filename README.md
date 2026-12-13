# Nrfr Next

Android 版 1.2.2（7）。基于 [Ackites/Nrfr](https://github.com/Ackites/Nrfr) 的本地衍生版本。应用使用系统 CarrierConfig 服务覆盖所选订阅的国家码和运营商显示名称。它不会改写 SIM 芯片，不保证改变基带注册、实际接入的网络或每个应用看到的地区。

## 使用

1. 首次启动默认使用 Root。允许本应用使用 su 即可，无需安装 Shizuku。已有明确的授权方式选择会保留。右上角可切换 Shizuku。
2. 展开 SIM 列表，核对卡槽、当前国家码和运营商。先记下已有覆盖值。只填写希望更改的字段，然后点击保存。应用在写入前重新确认订阅，并按请求字段回读验证。
3. “添加常用”优先填入手动选择的内容，没有选择时取当前覆盖。点击卡片直接应用，右侧菜单可编辑、置顶、移动或删除。常用列表和最近成功记录按卡槽保存，换卡后请先核对。删除卡片不会修改系统配置。
4. “还原设置”请求系统清除该订阅的覆盖项。它不会恢复到上一次自定义值。若回读仍显示旧值，请重启并核对。失败或超时后先重新读取，系统可能异步完成操作。
5. 设置里可切换 Material 3 Expressive 与 Miuix 风格、跟随系统或指定浅色、深色、AMOLED，选择十种强调色或 Android 12 及以上的动态取色。两套风格共用 Compose Material 3 组件、配置和业务逻辑，未引入第三方 Miuix SDK。语言支持简中、繁中、英语、日语和跟随系统。不支持的系统主语言回退简中。

Root 使用一次性 UID 0 进程调用系统 Binder。完成后退出，无常驻服务，无开机接收器。Shizuku 通过其 Binder 包装调用同一实现。某些系统允许 Shell 读取却禁止写入。此时可使用直接 Root。权限不足、ROM 接口缺失、未装卡和未能验证写入是不同情况。详见 [兼容性与验证记录](docs/Next-report.md)。

## 1.2.0 个性化

设置里可直接点选显示模式和色板，关闭动态取色可恢复之前的手动颜色。桌面入口可切换原版和角色图标，部分启动器可能需要刷新或重新添加快捷方式。应用信息页可能仍显示应用默认图标。卡片可独立选择 SIM、角色或简洁定位图形。置顶和普通配置分别排序。

本轮使用 Android 15 模拟器测试两种界面、图标、语言、常用配置和 Shizuku 读写。UID 0 仅通过模拟器 su 启动项目助手验证。1.1.0 历史报告不代表新版真机验证。

## 本地构建

使用 JDK 21、Gradle 8.9、Android SDK 34、AGP 8.7.0-rc01、Kotlin 2.0.0，最低 API 26，target 34。仓库只有 wrapper 配置，请安装 Gradle。沿用上游隐藏 API 编译方案，在独立 SDK 副本的 platforms/android-34 中准备 [扩展 android.jar](https://github.com/Reginer/aosp-android-jar/tree/main/android-34)，通过未跟踪的 local.properties 指向该 SDK。避免替换日常开发环境的 SDK。首次构建需要下载依赖。

```powershell
gradle -PsideBySide assembleDebug testDebugUnitTest assembleDebugAndroidTest lintDebug
adb -s <设备序列号> install -r app/build/outputs/apk/debug/app-debug.apk
gradle assembleRelease
```

并装 Debug 包名为 com.github.nrfr.root，沿用本机测试签名可覆盖旧测试版。默认构建仍为 com.github.nrfr。Release 未配发布签名。签名不同请勿直接卸载旧版本，卸载会丢失本地偏好。桌面辅助工具保留原状，未同步 Android 分支版本。

## 来源和许可

上游 © 2024 Antkites（GitHub Ackites），保留 [Apache License 2.0](LICENSE) 和既有版权信息。2026-12-13 的衍生修改包括直接 Root 支持、双界面与语言、主题、常用配置、错误处理和品牌图标。新图标由用户提供，未核实独立再分发授权。发布前请确认素材权利与发布签名。

[改版前说明](docs/README-before-Next.md) · [历史一加测试](docs/ColorOS15.md) · [界面与语言](docs/Interface.md)
