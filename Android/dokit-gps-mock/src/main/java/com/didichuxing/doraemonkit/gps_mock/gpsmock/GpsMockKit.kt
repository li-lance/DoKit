package com.didichuxing.doraemonkit.gps_mock.gpsmock

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import com.didichuxing.doraemonkit.R
import com.didichuxing.doraemonkit.aop.DokitPluginConfig
import com.didichuxing.doraemonkit.kit.AbstractKit
import com.didichuxing.doraemonkit.kit.core.BaseFragment
import com.didichuxing.doraemonkit.util.DoKitCommUtil
import com.didichuxing.doraemonkit.util.ToastUtils
import com.google.auto.service.AutoService

/**
 * Created by wanglikun on 2018/9/20.
 */
@AutoService(AbstractKit::class)
class GpsMockKit : AbstractKit() {
    override val name: Int
        get() = R.string.dk_kit_gps_mock
    override val icon: Int
        get() = R.mipmap.dk_gps_mock

    override fun onClickWithReturn(activity: Activity): Boolean {
        if (!DokitPluginConfig.SWITCH_DOKIT_PLUGIN) {
            ToastUtils.showShort(DoKitCommUtil.getString(R.string.dk_plugin_close_tip))
            return false
        }
        if (!DokitPluginConfig.SWITCH_GPS) {
            ToastUtils.showShort(DoKitCommUtil.getString(R.string.dk_plugin_gps_close_tip))
            return false
        }
        startUniversalActivity(gpsPage(activity), activity, null, true)
        return true
    }

    override fun onAppInit(context: Context?) {}
    override val isInnerKit: Boolean
        get() = true

    override fun innerKitId(): String {
        return "dokit_sdk_comm_ck_gps"
    }
}

// Keep the legacy Baidu screen for Baidu hosts only. Never initialize either SDK
// during Application.onCreate or rely on the optional third-party library report.
internal fun gpsPage(context: Context?): Class<out BaseFragment> {
    if (context != null) {
        val meta = context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA).metaData
        if (!meta?.getString("com.baidu.lbsapi.API_KEY").isNullOrBlank() &&
            meta?.getString("com.amap.api.v2.apikey").isNullOrBlank()) {
            return GpsMockFragment::class.java
        }
    }
    return AMapGpsMockFragment::class.java
}
