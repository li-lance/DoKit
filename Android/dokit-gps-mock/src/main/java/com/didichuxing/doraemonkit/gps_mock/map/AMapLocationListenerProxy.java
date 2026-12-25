package com.didichuxing.doraemonkit.gps_mock.map;

import com.amap.api.location.AMapLocation;
import com.amap.api.location.AMapLocationListener;
import com.didichuxing.doraemonkit.gps_mock.gpsmock.GpsMockProxyManager;

public class AMapLocationListenerProxy implements AMapLocationListener {
    public final AMapLocationListener aMapLocationListener;

    public static AMapLocationListener register(AMapLocationListener listener) {
        if (listener == null || listener instanceof AMapLocationListenerProxy) return listener;
        return new AMapLocationListenerProxy(listener);
    }

    public static AMapLocationListener unregister(AMapLocationListener listener) {
        if (listener == null) return null;
        AMapLocationListener proxy = GpsMockProxyManager.INSTANCE.removeAMapLocationListener(listener);
        return proxy != null ? proxy : listener;
    }

    public AMapLocationListenerProxy(AMapLocationListener aMapLocationListener) {
        this.aMapLocationListener = aMapLocationListener;
        GpsMockProxyManager.INSTANCE.addAMapLocationListenerProxy(this);
    }

    @Override
    public void onLocationChanged(AMapLocation mapLocation) {
        if (aMapLocationListener != null) {
            aMapLocationListener.onLocationChanged(AMapLocationClientProxy.mockLocation(mapLocation));
        }
    }
}
