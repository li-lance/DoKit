# Android接入指南

本分支的接入方式和验证范围见下文。[与原项目的差异](../README.md#android-分支与原项目的差异)汇总了高德 SDK、插桩和启动流程的调整。

## AGP 8 和匿名 Maven 接入

本分支的 `3.7.14.13-kotlin-13` 同时包含旧版 Transform 入口和 AGP 8 的 ScopedArtifacts 入口。插件会根据宿主 AGP 自动选择。AGP 8 宿主使用 JDK 17，把插件放在应用模块的 `com.android.application` 之后。插件只处理可调试的非 Release 应用变体，包含它们依赖的 SDK。库模块无需重复应用。

在根项目的 `buildscript.repositories` 和应用的依赖仓库（如 `settings.gradle` 的 `dependencyResolutionManagement.repositories`）都添加以下配置。由原 GitHub Packages 地址迁移时，移除该地址和对应的凭据配置，保留 Google 和 Maven Central。

```groovy
maven {
    url = uri("https://raw.githubusercontent.com/li-lance/DoKit/maven/")
    content { includeGroup "com.didichuxing.doraemonkit" }
}
```

```groovy
// 根项目 build.gradle 的 buildscript.dependencies
classpath 'com.didichuxing.doraemonkit:dokitx-plugin:3.7.14.13-kotlin-13'

// 应用模块 build.gradle
apply plugin: 'com.didi.dokit'
dependencies {
    debugImplementation 'com.didichuxing.doraemonkit:dokitx:3.7.14.13-kotlin-13'
    debugImplementation 'com.didichuxing.doraemonkit:dokitx-gps-mock:3.7.14.13-kotlin-13'
}
```

如果宿主缺少 Volley 或 Android-SpinKit 的旧版本，可参考[独立宿主测试](dokit-plugin/src/test/agp8/build.gradle)中仅为这两个依赖组配置的镜像。

在 Debug 的 `Application.onCreate()` 中初始化一次。保留宿主已有的 `customKits(kits)` 配置。若不需要 DoKit 的启动上报，可在 `build()` 前调用 `disableUpload()`。

```kotlin
DoKit.Builder(this).disableUpload().build()
```

### 升级到 .13

- 同步更新 `dokitx-plugin`、`dokitx` 和 `dokitx-gps-mock` 到 `3.7.14.13-kotlin-13`。公开仓库保留 `.11` 和 `.12`，回退也请保持三项版本一致。
- 删除 `dokit { gps { baidu ... } }` 中的 `baidu` 配置，即使旧值是 `false` 也要移除。插件和 GPS 模块已移除百度地图插桩、旧页面、百度定位监听器、内嵌 JAR 和原生库。宿主若有独立使用的百度业务依赖，请由业务模块自行管理。
- 位置输入、导航和轨迹回放统一使用 GCJ-02。旧版模拟开关与点位缓存不再沿用，首次升级后请重新选择测试点并开启模拟。直接调用 `GpsMockManager` 的代码也应传入 GCJ-02 坐标。
- 点击“停止模拟”或取消勾选后，按钮立即恢复“规划驾车路线并模拟”。重新勾选轨迹模拟即可再启动，旧轨迹待处理的坐标不会覆盖新位置。

### .12 起的构建和启动修复

- 多模块应用可以重新开启 `thirdLibEnable`。AGP 8 下，本地 Android Library 统计对应变体的 `android-classes-jar` 大小，外部库统计原始 AAR 或 JAR 大小。本地库的数值不含资源或 JNI，也不代表最终 APK 增量。关闭统计不会关闭高德插桩。
- 插件在变体创建后判断构建类型是否可调试，解决 AGP 8.11.1 在 `beforeVariants` 阶段读取 `debuggable` 抛出的 `PropertyAccessNotAllowedException`。
- Android 10（API 29）及以上使用 [Activity 生命周期回调](https://developer.android.com/reference/android/app/Application.ActivityLifecycleCallbacks) 统计页面耗时，启动时跳过 `HandlerHooker`。旧系统保留原有计时钩子。两条启动路径都无需写入或加载动态 DEX，宿主无需降低 targetSdk 或修改文件权限。

## 高德定位与导航模拟

宿主工程只选一组高德依赖。整合包已包含定位、搜索、地图和导航，与分包共用会产生重复类。两组共用同一套 DoKit 产物，GPS 模块只在编译时引用高德 SDK，实际版本由宿主提供。

| 本仓库的构建参数 | 高德依赖 |
| --- | --- |
| `-PamapSdk=combined`（默认） | `com.amap.api:navi-3dmap-location-search:11.2.100_3dmap11.2.100_loc11.2.100_sea9.8.1` |
| `-PamapSdk=split` | `com.amap.api:location:6.2.0`、`com.amap.api:search:7.7.0`、`com.amap.api:navi-3dmap:7.7.1_3dmap7.7.0` |

宿主无需设置 `amapSdk`。保持 `DOKIT_PLUGIN_SWITCH=true`。AGP 8 通过应用变体中的实际类识别 GPS 模块，旧版入口还需 `DOKIT_THIRD_LIB_SWITCH=true`。高德开关默认开启，下面是仅启用 GPS 和第三方库统计的应用模块配置。

```groovy
dokit {
    gpsEnable = true
    gps { amap = true }
    thirdLibEnable = true
    networkEnable = false
    bigImageEnable = false
    webViewEnable = false
    slowMethodEnable = false
}
```

插件处理定位回调、最后一次定位和导航监听。搜索接口由宿主的高德 SDK 提供，不做插桩。

### Mock GPS 页面与地图 Key

进入 DoKit → LBS → Mock GPS。高德宿主沿用应用已有的高德 Key，无需再申请百度 Key。页面打开时不会自动创建地图或调用在线路线服务。

| 操作 | 接入条件与用法 |
| --- | --- |
| 手动模拟 | 无需地图 Key 或在线地图。勾选位置模拟，按 **经度,纬度** 输入 GCJ-02 坐标，如 `120.12345,30.54321`，点击“开始模拟”。取消勾选即停止 |
| 地图选点 | 需要高德地图 SDK、可用的高德 Key 和网络。点击“打开高德地图选点”，选中输入框后点击地图 |
| 轨迹模拟 | 需要高德搜索 SDK、可用的高德 Key 和网络。勾选轨迹模拟，输入或选取起终点，设置速度（km/h），点击“规划驾车路线并模拟”。按首条驾车路线回放，可提前停止 |

如果宿主使用清单方式配置高德 Key，请检查当前 Debug 变体的合并清单中 `<application>` 下已有以下声明。示例占位符由宿主的 `manifestPlaceholders` 提供。已有配置无需重复添加。

```xml
<meta-data android:name="com.amap.api.v2.apikey" android:value="${AMAP_API_KEY}" />
```

在线功能沿用宿主的包名、签名和授权配置。请确认高德 Key 覆盖当前渠道的 Debug 包名及签名，并由宿主完成高德 SDK 的隐私授权流程。DoKit 不会代替用户同意。

**模拟器排查**　联调中曾在单核模拟器上遇到高德 SDK 线程池异常，改为四核后恢复。遇到相同现象可先用四核模拟器复测。当前没有足够证据确定具体 SDK 版本或触发条件。

## 验证范围与回归测试

`.13` 在两组含本地 Android Library 的 Kotlin 1.9.24 宿主中验证。两组都使用 JDK 17、AndroidX 和 Jetifier。

| AGP / Gradle | compileSdk / targetSdk | 高德依赖 | 检查内容 |
| --- | --- | --- | --- |
| 8.6.1 / 8.7 | 33 / 33 | 分包 | 开启统计组装 Debug，读取本地库及高德依赖，手动定位 |
| 8.11.1 / 8.14.3 | 35 / 35 | 整合包 | 关闭统计组装 Debug，Android 16 模拟器两次冷启动，手动定位 |

两个宿主均在四核 Android 16 模拟器上验证了非法输入拦截、通过高德代理读回手动坐标、停止轨迹后按钮复位、立即重启和合成轨迹回放。测试关闭了 DoKit 启动上报，未使用业务 Key。在线地图加载和真实驾车规划仍需在已授权的宿主验证。

仓库另提供[独立 AGP 8 测试工程](dokit-plugin/src/test/agp8/build.gradle)，包含 `:local-library` 和 `galaxy` 渠道。它从 Maven 加载插件，编译 SDK 为 35，检查 Debug APK 构建、插入的代理调用、统计内容、百度 SDK 残留和 DEX 回归。进入 `Android/`，使用 JDK 17 和对应版本的 Gradle 运行。可添加 `-PdokitRepo=/absolute/path/to/maven` 指向本地仓库。

```sh
# Gradle 8.7
gradle -p dokit-plugin/src/test/agp8 verifyDoKit -PtestAgp=8.6.1 -PamapSdk=split

# Gradle 8.14.3
gradle -p dokit-plugin/src/test/agp8 verifyDoKit -PtestAgp=8.11.1 -PamapSdk=combined -PnoStats
gradle -p dokit-plugin/src/test/agp8 verifyDoKit -PtestAgp=8.11.1 -PnoAmap
gradle -p dokit-plugin/src/test/agp8 verifyDoKit -PtestAgp=8.11.1 -PnoGps
```

构建 DoKit 本身时使用本工程的 Gradle Wrapper 和 JDK 11，可用两组真实 SDK 分别验证插桩和 GPS 模块。

```sh
./gradlew :dokit-plugin:test :dokit-gps-mock:testDebugUnitTest :dokit-gps-mock:assembleDebug -PamapSdk=combined
./gradlew :dokit-plugin:test :dokit-gps-mock:testDebugUnitTest :dokit-gps-mock:assembleDebug -PamapSdk=split
```

连接 Android 设备后可运行定位和导航回调测试，将 `combined` 替换为 `split` 即可验证分包。

```sh
./gradlew :dokit-gps-mock:connectedDebugAndroidTest -PamapSdk=combined \
  -Pandroid.testInstrumentationRunnerArguments.class=com.didichuxing.doraemonkit.gps_mock.map.AMapCompatibilityTest
```

---

## 原项目接入资料

以下保留原项目的版本记录及其他功能说明。使用本分支时，请以上方的 Maven 地址、坐标和版本为准。

**由于jcenter事件的影响，我们需要将DoKit For Android迁移到mavenCentral()，但是需要更改groupId.所以大家要注意一下，具体的更新信息如下：**

**lastversion:3.5.0；kotlin编译插件为1.4.32 ；支持Gradle 6.8及以上**
**lastversion:3.5.0.1； kotlin编译插件为1.3.72； 支持Gradle 6.8及以下**

|DoKit|最新版本|描述|
|-|-|-|
|3.3.5及以后的Androidx|debugImplementation "io.github.didi.dokit:${aarName}: ${lastversion}"|(1)dokitx的library和plugin的groupId及版本号需要保持一致;(2)AGP最低版本要求3.3.0+|
|3.3.5及以前的Androidx版本|debugImplementation "com.didichuxing.doraemonkit:${aarName}:3.3.5"|（1）dokitx的library和plugin的groupId及版本号需要保持一致； (2)AGP最低版本要求3.3.0+|
|支持android support|debugImplementation "com.didichuxing.doraemonkit:${aarName}:3.3.5"|support放弃更新，请大家尽快升级和适配Androidx|

**${aarName}需要改为指定的名称，参考如下:**
```
//核心模块

debugImplementation "io.github.didi.dokit:dokitx:${lastversion}"

//文件同步模块

debugImplementation "io.github.didi.dokit:dokitx-ft:${lastversion}"

//一机多控模块

debugImplementation "io.github.didi.dokit:dokitx-mc:${lastversion}"

//weex模块

debugImplementation "io.github.didi.dokit:dokitx-weex:${lastversion}"

//no-op 模块

releaseImplementation "io.github.didi.dokit:dokitx-no-op:${lastversion}"
```

**debugImplementation 需要根据自己的构建改成对应的productFlavor**


**下面所有的例子均用dokitx举例。要使用support版本请将dokitx改为dokit即可。
v3.3.5以后的版本需要添加mavenCentral()仓库**


## 接入步骤
#### 1. Gradle 依赖

```groovy
dependencies {
    debugImplementation 'io.github.didi.dokit:dokitx:${lastversion}'
    releaseImplementation 'io.github.didi.dokit:dokitx-no-op:${lastversion}'
}
```

**滴滴内部业务:**

滴滴内部业务线接入请添加模块


```
//数据mock内部网络库支持
debugImplementation 'io.github.didi.dokit:dokitx-rpc:${lastversion}'
//一机多控内部网络库支持
debugImplementation 'io.github.didi.dokit:dokitx-rpc-mc:${lastversion}'
```



最新版本参见[这里](https://github.com/didi/DoraemonKit/blob/master/Doc/android-ReleaseNotes.md)。


#### 2. 初始化

在 App 启动的时候进行初始化。

```kotlin
overide fun onCreate() { 
   DoKit.Builder(this)
            .productId("需要使用平台功能的话，需要到dokit.cn平台申请id")
            .build()
} 
```


#### 3. 流量监控以及其他AOP功能（可选）
AOP包括以下几个功能:
1)腾讯、高德地图的经纬度模拟
2)UrlConnection、Okhttp 抓包以及后续的接口hook功能
3)App 启动耗时统计
4)慢函数
5)大图

在项目的 `build.gradle` 中添加 classpath。

```groovy
buildscript {
    dependencies {
        classpath 'io.github.didi.dokit:dokitx-plugin:${lastversion}'
    }
}
```

在 app 的 `build.gradle` 中添加 plugin。

```groovy
apply plugin: 'com.didi.dokit'

```

**插件配置选项:**
添加到app module 的build.gradle文件下 与android {}处于同一级
```groovy
dokitExt {
    //通用设置
    comm {
        //地图经纬度开关
        gpsSwitch true
        //网络开关
        networkSwitch true
        //大图开关
        bigImgSwitch true
        //webView js 抓包
        webViewSwitch true
    }

    slowMethod {
        //调用栈模式配置 对应gradle.properties中DOKIT_METHOD_STRATEGY=0
        stackMethod {
            //默认值为 5ms 小于该值的函数在调用栈中不显示
            thresholdTime 10
            //调用栈函数入口 千万不要用我默认的配置 如果有特殊需求修改成项目中自己的入口 假如不需要可以去掉该字段
            enterMethods = ["com.didichuxing.doraemondemo.MainDebugActivity.test1"]
            //黑名单 粒度最小到类 暂不支持到方法  千万不要用我默认的配置 如果有特殊需求修改成项目中自己的入口 假如不需要可以去掉该字段
            methodBlacklist = ["com.facebook.drawee.backends.pipeline.Fresco"]
        }
        //普通模式配置 对应gradle.properties中DOKIT_METHOD_STRATEGY=1
        normalMethod {
            //默认值为 500ms 小于该值的函数在运行时不会在控制台中被打印
            thresholdTime 500
            //需要针对函数插装的包名 千万不要用我默认的配置 如果有特殊需求修改成项目中自己的项目包名 假如不需要可以去掉该字段
            packageNames = ["com.didichuxing.doraemondemo"]
            //不需要针对函数插装的包名&类名 千万不要用我默认的配置 如果有特殊需求修改成项目中自己的项目包名 假如不需要可以去掉该字段
            methodBlacklist = ["com.didichuxing.doraemondemo.dokit"]
        }
    }
}
```

其中**strategy**和**methodSwitch**配置项已经弃用。新的配置开关位于项目根目录下的**gradle.properties**中。

具体的配置如下所示：
```
// dokit全局配置
// 插件开关
DOKIT_PLUGIN_SWITCH=true
// DOKIT读取三方库会和booster冲突 如果你的项目中也集成了booster 建议将开关改成false
DOKIT_THIRD_LIB_SWITCH=true
// 插件日志
DOKIT_LOG_SWITCH=true
// 自定义Webview的全限定名 主要是作用于h5 js抓包和数据mock
DOKIT_WEBVIEW_CLASS_NAME=com/didichuxing/doraemonkit/widget/webview/MyWebView
// dokit 慢函数开关
DOKIT_METHOD_SWITCH=true
// dokit 函数调用栈层级
DOKIT_METHOD_STACK_LEVEL=4
// 0:默认模式 打印函数调用栈 需添加指定入口  默认为application onCreate 和attachBaseContext
// 1:普通模式 运行时打印某个函数的耗时 全局业务代码函数插入
DOKIT_METHOD_STRATEGY=0
```

**理由**:
为了减少项目的编译时间，所以慢函数的默认开关为false。再加上plugin的transform注册必须早于project.afterEvaluate。所以无法通过原先的配置项拿到配置信息，只能通过在全局的gradle.properties中的配置可以拿到。

**tips：**
当修改完DoKit插件的相关配置以后一定要clean一下重新编译才能生效。这是AS的缓存增量编译导致的，暂时没有其他好的解决方案。

#### 4. 自定义功能组件（可选）

自定义组件需要实现 IKit 接口，该接口对应哆啦A梦功能面板中的组件。

以代驾乘客端为例，实现环境切换组件如下。

```kotlin
class DemoKit : AbstractKit() {
    override val category: Int
        get() = Category.BIZ
    override val name: Int
        get() = R.string.dk_kit_demo
    override val icon: Int
        get() = R.mipmap.dk_sys_info

    override fun onClickWithReturn(activity: Activity): Boolean {
        SimpleDoKitStarter.startFloating(DemoDokitView::class.java)
        return true
    }

    override fun onAppInit(context: Context?) {
    }

}
```

在初始化的时候注册自定义组件。

```kotlin
override fun onCreate() {
    DoKit.Builder(this)
            .productId("需要使用平台功能的话，需要到dokit.cn平台申请id")
	    .customKits(mapKits)
            .build()
}
```

**DoKit入口api**
```kotlin
public class DoKit private constructor() {
    companion object {
        


        /**
         * 主icon是否处于显示状态
         */
        @JvmStatic
        val isMainIconShow: Boolean
            get() = false


        /**
         * 显示主icon
         */
        @JvmStatic
        fun show() {
        }

        /**
         * 直接显示工具面板页面
         */
        @JvmStatic
        fun showToolPanel() {
        }

        /**
         * 直接隐藏工具面板
         */
        @JvmStatic
        fun hideToolPanel() {
        }

        /**
         * 隐藏主icon
         */
        @JvmStatic
        fun hide() {
        }

        /**
         * 启动悬浮窗
         * @JvmStatic:允许使用java的静态方法的方式调用
         * @JvmOverloads :在有默认参数值的方法中使用@JvmOverloads注解，则Kotlin就会暴露多个重载方法。
         */
        @JvmStatic
        @JvmOverloads
        fun launchFloating(
            targetClass: Class<out AbsDokitView>,
            mode: DoKitViewLaunchMode = DoKitViewLaunchMode.SINGLE_INSTANCE,
            bundle: Bundle? = null
        ) {
        }


        /**
         * 启动悬浮窗
         * @JvmStatic:允许使用java的静态方法的方式调用
         * @JvmOverloads :在有默认参数值的方法中使用@JvmOverloads注解，则Kotlin就会暴露多个重载方法。
         */
        @JvmStatic
        @JvmOverloads
        fun launchFloating(
            targetClass: KClass<out AbsDokitView>,
            mode: DoKitViewLaunchMode = DoKitViewLaunchMode.SINGLE_INSTANCE,
            bundle: Bundle? = null
        ) {
        }

        /**
         * 移除悬浮窗
         * @JvmStatic:允许使用java的静态方法的方式调用
         * @JvmOverloads :在有默认参数值的方法中使用@JvmOverloads注解，则Kotlin就会暴露多个重载方法。
         */
        @JvmStatic
        fun removeFloating(targetClass: Class<out AbsDokitView>) {
        }

        /**
         * 移除悬浮窗
         * @JvmStatic:允许使用java的静态方法的方式调用
         * @JvmOverloads :在有默认参数值的方法中使用@JvmOverloads注解，则Kotlin就会暴露多个重载方法。
         */
        @JvmStatic
        fun removeFloating(targetClass: KClass<out AbsDokitView>) {
        }

        /**
         * 移除悬浮窗
         * @JvmStatic:允许使用java的静态方法的方式调用
         * @JvmOverloads :在有默认参数值的方法中使用@JvmOverloads注解，则Kotlin就会暴露多个重载方法。
         */
        @JvmStatic
        fun removeFloating(dokitView: AbsDokitView) {
        }


        /**
         * 启动全屏页面
         * @JvmStatic:允许使用java的静态方法的方式调用
         * @JvmOverloads :在有默认参数值的方法中使用@JvmOverloads注解，则Kotlin就会暴露多个重载方法。
         */
        @JvmStatic
        @JvmOverloads
        fun launchFullScreen(
            targetClass: Class<out BaseFragment>,
            context: Context? = null,
            bundle: Bundle? = null,
            isSystemFragment: Boolean = false
        ) {
        }

        /**
         * 启动全屏页面
         * @JvmStatic:允许使用java的静态方法的方式调用
         * @JvmOverloads :在有默认参数值的方法中使用@JvmOverloads注解，则Kotlin就会暴露多个重载方法。
         */
        @JvmStatic
        @JvmOverloads
        fun launchFullScreen(
            targetClass: KClass<out BaseFragment>,
            context: Context? = null,
            bundle: Bundle? = null,
            isSystemFragment: Boolean = false
        ) {
        }


        @JvmStatic
        fun <T : AbsDokitView> getDoKitView(
            activity: Activity?,
            clazz: Class<out T>
        ): T? {
            return null
        }

        @JvmStatic
        fun <T : AbsDokitView> getDoKitView(
            activity: Activity?,
            clazz: KClass<out T>
        ): T? {
            return null
        }

        /**
         * 发送自定义一机多控事件
         */
        @JvmStatic
        fun sendCustomEvent(
            eventType: String,
            view: View? = null,
            param: Map<String, String>? = null
        ) {
        }
        /**
         * 获取一机多控类型
         */
        @JvmStatic
        fun mcMode(): WSMode {
            return WSMode.UNKNOW
        }
    }


    class Builder(private val app: Application) {
        private var productId: String = ""
        private var mapKits: LinkedHashMap<String, List<AbstractKit>> = linkedMapOf()
        private var listKits: List<AbstractKit> = arrayListOf()

        init {
        }

        fun productId(productId: String): Builder {
            return this
        }

        /**
         * mapKits & listKits 二选一
         */
        fun customKits(mapKits: LinkedHashMap<String, List<AbstractKit>>): Builder {
            return this
        }

        /**
         * mapKits & listKits 二选一
         */
        fun customKits(listKits: List<AbstractKit>): Builder {
            return this
        }

        /**
         * H5任意门全局回调
         */
        fun webDoorCallback(callback: WebDoorManager.WebDoorCallback): Builder {
            return this
        }

        /**
         * 禁用app信息上传开关，该上传信息只为做DoKit接入量的统计，如果用户需要保护app隐私，可调用该方法进行禁用
         */
        fun disableUpload(): Builder {
            return this
        }

        fun debug(debug: Boolean): Builder {
            return this
        }

        /**
         * 是否显示主入口icon
         */
        fun alwaysShowMainIcon(alwaysShow: Boolean): Builder {
            return this
        }

        /**
         * 设置加密数据库密码
         */
        fun databasePass(map: Map<String, String>): Builder {
            return this
        }

        /**
         * 设置文件管理助手http端口号
         */
        fun fileManagerHttpPort(port: Int): Builder {
            return this
        }

        /**
         * 一机多控端口号
         */
        fun mcWSPort(port: Int): Builder {
            return this
        }

        /**
         * 一机多控自定义拦截器
         */
        fun mcClientProcess(interceptor: McClientProcessor): Builder {
            return this
        }

        /**
         *设置dokit的性能监控全局回调
         */
        fun callBack(callback: DoKitCallBack): Builder {
            return this
        }


        /**
         * 设置扩展网络拦截器的代理对象
         */
        fun netExtInterceptor(extInterceptorProxy: DokitExtInterceptor.DokitExtInterceptorProxy): Builder {
            return this
        }


        fun build() {
        }
    }
}
```
开启插件调试
./gradlew :app:assembleDebug -Dorg.gradle.daemon=false -Dorg.gradle.debug=true


#### 5. FAQ

参考[这里](http://xingyun.xiaojukeji.com/docs/dokit/#/SDKProblems)
