package com.didichuxing.doraemonkit.gps_mock.map;

import android.location.LocationManager;

import com.amap.api.location.AMapLocation;
import com.didichuxing.doraemonkit.config.GpsMockConfig;
import com.didichuxing.doraemonkit.gps_mock.gpsmock.GpsMockManager;

/** 统一处理 getLastKnownLocation 的返回值和定位监听回调。 */
public class AMapLocationClientProxy {

    public static AMapLocation mockLocation(AMapLocation original) {
        GpsMockManager manager = GpsMockManager.getInstance();
        if (!manager.isMocking()) {
            return original;
        }

        // 两版 SDK 都不允许用 setErrorCode(0) 清除已有错误。重新构造成功结果，
        // 正常定位则复制一份以保留扩展信息，避免污染 SDK 的缓存。
        AMapLocation location;
        if (original == null || original.getErrorCode() != AMapLocation.LOCATION_SUCCESS) {
            location = new AMapLocation(LocationManager.GPS_PROVIDER);
            location.setLocationType(AMapLocation.LOCATION_TYPE_GPS);
            location.setTime(System.currentTimeMillis());
        } else {
            location = original.clone();
        }
        location.setLongitude(manager.getLongitude());
        location.setLatitude(manager.getLatitude());
        location.setProvider(LocationManager.GPS_PROVIDER);
        if (manager.isMockingRoute()) {
            location.setSpeed(GpsMockConfig.getRouteMockSpeed());
        }
        location.setErrorInfo("success");
        return location;
    }
}
