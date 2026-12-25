package com.didichuxing.doraemonkit.gps_mock.map;

import androidx.annotation.NonNull;

import com.amap.api.navi.AMapNaviListener;
import com.amap.api.navi.model.AMapNaviLocation;
import com.amap.api.navi.model.NaviLatLng;
import com.didichuxing.doraemonkit.config.GpsMockConfig;
import com.didichuxing.doraemonkit.gps_mock.gpsmock.GpsMockManager;
import com.didichuxing.doraemonkit.gps_mock.gpsmock.GpsMockProxyManager;

/**
 * didi Create on 2023/3/28 .
 * <p>
 * Copyright (c) 2023/3/28 by didiglobal.com.
 *
 * @author <a href="realonlyone@126.com">zhangjun</a>
 * @version 1.0
 * @Date 2023/3/28 8:13 下午
 * @Description 模拟高德导航定位，其他回调直接转发给宿主。
 */

public class AMapNaviListenerProxy extends AMapNaviListenerProxyNoOp {

    public AMapNaviListener aMapNaviListener;

    public static AMapNaviListener register(AMapNaviListener listener) {
        if (listener == null || listener instanceof AMapNaviListenerProxy) return listener;
        return new AMapNaviListenerProxy(listener);
    }

    public static AMapNaviListener unregister(AMapNaviListener listener) {
        if (listener == null) return null;
        AMapNaviListener proxy = GpsMockProxyManager.INSTANCE.removeAMapNaviListener(listener);
        return proxy != null ? proxy : listener;
    }

    public AMapNaviListenerProxy(@NonNull AMapNaviListener naviListener) {
        super(naviListener);
        this.aMapNaviListener = naviListener;
        GpsMockProxyManager.INSTANCE.addAMapNaviListenerProxy(this);
    }

    @Override
    public void onLocationChange(AMapNaviLocation aMapNaviLocation) {
        GpsMockManager manager = GpsMockManager.getInstance();
        if (aMapNaviLocation != null && manager.isMocking()) {
            aMapNaviLocation.setCoord(new NaviLatLng(manager.getLatitude(), manager.getLongitude()));
            aMapNaviLocation.setSpeed(GpsMockConfig.getRouteMockSpeed());
        }
        super.onLocationChange(aMapNaviLocation);
    }
}
