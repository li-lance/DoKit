# DoKit Android Maven 仓库

此分支提供公开的 Maven 文件。插件的 `buildscript.repositories` 和应用的依赖仓库都需要添加以下配置，无需 GitHub 账号或令牌。

```groovy
maven {
    url = uri("https://raw.githubusercontent.com/li-lance/DoKit/maven/")
    content { includeGroup "com.didichuxing.doraemonkit" }
}
```

[源代码与接入说明](https://github.com/li-lance/DoKit/blob/master/Android/README.md)
