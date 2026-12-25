package com.didichuxing.doraemondemo.amap

import android.content.Context
import android.graphics.BitmapFactory
import com.amap.api.maps.AMap
import com.amap.api.maps.model.BitmapDescriptorFactory
import com.amap.api.navi.model.AMapNaviPath
import com.amap.api.navi.model.RouteOverlayOptions
import com.amap.api.navi.view.RouteOverLay
import com.blankj.utilcode.util.ConvertUtils

/**
 * 地图上的导航路径
 *
 * @author vinda
 * @since 2017/12/27
 */
class NaviRouteOverlay(
    aMap: AMap,
    aMapNaviPath: AMapNaviPath?,
    mContext: Context
) : RouteOverLay(
    aMap, aMapNaviPath, mContext
) {
    var routeId = 0

    /**
     * 非选中状态，使用比较浅的颜色，需要重新调用addToMap生效
     *
     * @param shadow
     */
    private fun setupOptions(shadow: Boolean) {
        val options: RouteOverlayOptions
        if (shadow) {
            options = customShadowRouteTexture()
            //setZindex(ROUTE_SHADOW_Z_INDEX)
        } else {
            options = customRouteTexture()
            //setZindex(ROUTE_NORMAL_Z_INDEX)
        }
        options.setOnRouteCameShow(false)
        routeOverlayOptions = options
    }

    private fun customShadowRouteTexture(): RouteOverlayOptions {
        val routeOverlayOptions = RouteOverlayOptions()
        var fis =
            BitmapDescriptorFactory::class.java.getResourceAsStream("/assets/img/dk_custtexture_aolr.png")
        val custtexture_aolr = BitmapFactory.decodeStream(fis)
        fis =
            BitmapDescriptorFactory::class.java.getResourceAsStream("/assets/img/dk_custtexture_b.png")
        val custtexture = BitmapFactory.decodeStream(fis)
        fis =
            BitmapDescriptorFactory::class.java.getResourceAsStream("/assets/img/dk_custtexture_no_b.png")
        val custtexture_no = BitmapFactory.decodeStream(fis)
        fis =
            BitmapDescriptorFactory::class.java.getResourceAsStream("/assets/img/dk_custtexture_green_b.png")
        val custtexture_green = BitmapFactory.decodeStream(fis)
        fis =
            BitmapDescriptorFactory::class.java.getResourceAsStream("/assets/img/dk_custtexture_slow_b.png")
        val custtexture_slow = BitmapFactory.decodeStream(fis)
        fis =
            BitmapDescriptorFactory::class.java.getResourceAsStream("/assets/img/dk_custtexture_bad_b.png")
        val custtexture_bad = BitmapFactory.decodeStream(fis)
        fis =
            BitmapDescriptorFactory::class.java.getResourceAsStream("/assets/img/dk_custtexture_grayred_b.png")
        val custtexture_grayred = BitmapFactory.decodeStream(fis)
        routeOverlayOptions.arrowOnTrafficRoute = custtexture_aolr
        routeOverlayOptions.normalRoute = custtexture
        routeOverlayOptions.unknownTraffic = custtexture_no
        routeOverlayOptions.smoothTraffic = custtexture_green
        routeOverlayOptions.slowTraffic = custtexture_slow
        routeOverlayOptions.jamTraffic = custtexture_bad
        routeOverlayOptions.veryJamTraffic = custtexture_grayred
        //设置导航线路的宽度, 单位：像素
        routeOverlayOptions.lineWidth =
            ConvertUtils.dp2px(LINE_WIDTH_DP.toFloat()).toFloat()
        return routeOverlayOptions
    }

    companion object {
        private const val LINE_WIDTH_DP = 14
        fun customRouteTexture(): RouteOverlayOptions {
            val routeOverlayOptions = RouteOverlayOptions()
            var fis =
                BitmapDescriptorFactory::class.java.getResourceAsStream("/assets/img/dk_custtexture_aolr.png")
            val custtexture_aolr = BitmapFactory.decodeStream(fis)
            fis =
                BitmapDescriptorFactory::class.java.getResourceAsStream("/assets/img/dk_custtexture.png")
            val custtexture = BitmapFactory.decodeStream(fis)
            fis =
                BitmapDescriptorFactory::class.java.getResourceAsStream("/assets/img/dk_custtexture_no.png")
            val custtexture_no = BitmapFactory.decodeStream(fis)
            fis =
                BitmapDescriptorFactory::class.java.getResourceAsStream("/assets/img/dk_custtexture_green.png")
            val custtexture_green = BitmapFactory.decodeStream(fis)
            fis =
                BitmapDescriptorFactory::class.java.getResourceAsStream("/assets/img/dk_custtexture_slow.png")
            val custtexture_slow = BitmapFactory.decodeStream(fis)
            fis =
                BitmapDescriptorFactory::class.java.getResourceAsStream("/assets/img/dk_custtexture_bad.png")
            val custtexture_bad = BitmapFactory.decodeStream(fis)
            fis =
                BitmapDescriptorFactory::class.java.getResourceAsStream("/assets/img/dk_custtexture_grayred.png")
            val custtexture_grayred = BitmapFactory.decodeStream(fis)
            routeOverlayOptions.arrowOnTrafficRoute = custtexture_aolr
            routeOverlayOptions.normalRoute = custtexture
            routeOverlayOptions.unknownTraffic = custtexture_no
            routeOverlayOptions.smoothTraffic = custtexture_green
            routeOverlayOptions.slowTraffic = custtexture_slow
            routeOverlayOptions.jamTraffic = custtexture_bad
            routeOverlayOptions.veryJamTraffic = custtexture_grayred
            //设置导航线路的宽度, 单位：像素
            routeOverlayOptions.lineWidth = ConvertUtils.dp2px(LINE_WIDTH_DP.toFloat()).toFloat()
            return routeOverlayOptions
        }
    }

    init {
        setupOptions(false)
        //不显示起点、终点
//        setStartPointBitmap(Bitmap.createBitmap(1, 1, Bitmap.Config.ALPHA_8))
//        setEndPointBitmap(Bitmap.createBitmap(1, 1, Bitmap.Config.ALPHA_8))
    }
}