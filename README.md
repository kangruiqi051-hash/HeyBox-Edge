<div align="center">

# HeyBox Edge · 盒界

让小黑盒首页的状态栏回到原位，让帖子底部的手势栏与页面同色。

[**下载 APK**](https://github.com/kangruiqi051-hash/HeyBox-Edge/releases/latest)　·　[反馈问题](https://github.com/kangruiqi051-hash/HeyBox-Edge/issues)

</div>

## 修复效果

| 页面 | 启用前 | 启用后 |
| --- | --- | --- |
| 首页 | 状态栏隐藏，标题上方多出一块空白 | 时间与电量正常显示，标题紧接状态栏 |
| 图文帖 · 浅色模式 | 白色评论区下方有一道黑边 | 白色背景配深色手势条 |
| 搜索结果 · 浅色模式 | 键盘收起后底部为黑色 | 白色背景配深色手势条 |
| 图片预览 | 黑色背景 | 保留黑底，退出后恢复帖子配色 |

模块只在小黑盒主进程运行，无需网络权限。首页复用应用已有的状态栏占位，帖子页和搜索页根据状态栏图标明暗选择导航栏配色。

## 安装与停用

1. 在已安装 LSPosed 的设备上下载并安装 Release 中的 APK。
2. 在 LSPosed 中启用「小黑盒系统栏修复」，作用域只勾选 **小黑盒**（`com.max.xiaoheihe`）。
3. 强行停止小黑盒，再重新打开。模块没有桌面入口。

如需恢复原状，在 LSPosed 中停用模块并重启小黑盒即可。

## 兼容性

安装要求为 Android 11 及以上，框架需支持传统 Xposed API 82。已在 Android 17、LSPosed 2.2.3、小黑盒 1.3.404 的浅色手势导航环境验证冷启动、搜索与键盘收起、图文帖、大图预览和返回首页。深色模式、视频页面与其他版本尚未实测。

模块按页面类名匹配。若应用更新后失效，请在 Issue 中附上系统、小黑盒和 LSPosed 版本、复现步骤及隐去个人信息的截图。

## 本地构建

Windows 下使用 PowerShell 7.4+、JDK 21、Android SDK Platform 35 和 Build Tools 35.0.0。设置 `JAVA_HOME` 和 `ANDROID_HOME` 后，在仓库根目录运行：

```powershell
./build.ps1
```

脚本下载并校验 Xposed API 82，生成 `build/HeyBox-Edge-debug.apk`。调试签名保存在 `build/debug.p12`，与发行版签名不同，无法直接覆盖安装发行版。

本项目为独立开发的第三方模块，与小黑盒官方无关联。
