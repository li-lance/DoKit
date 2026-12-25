# DoKit Android Maven 仓库

此分支提供公开的 Maven 文件。插件的 `buildscript.repositories` 和应用的依赖仓库都需要添加以下配置，无需 GitHub 账号或令牌。

```groovy
maven {
    url = uri("https://raw.githubusercontent.com/li-lance/DoKit/maven/")
    content { includeGroup "com.didichuxing.doraemonkit" }
}
```

当前版本为 `3.7.14.13-kotlin-13`，保留 `3.7.14.11-kotlin-13` 和 `3.7.14.12-kotlin-13`。请将 `dokitx-plugin`、`dokitx`、`dokitx-gps-mock` 统一到同一版本。高德整合包和分包共用一套 DoKit 产物。

`.13` 移除了百度地图 SDK 及插桩，修复了停止轨迹模拟后按钮未复位的问题。升级时请删除旧的 `gps.baidu` 配置，并重新设置一次模拟坐标。

[与原项目的差异](https://github.com/li-lance/DoKit/blob/master/README.md) · [Android 接入与验证说明](https://github.com/li-lance/DoKit/blob/master/Android/README.md)
