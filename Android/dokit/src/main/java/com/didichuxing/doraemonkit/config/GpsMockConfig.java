package com.didichuxing.doraemonkit.config;

import com.didichuxing.doraemonkit.constant.CachesKey;
import com.didichuxing.doraemonkit.constant.SharedPrefsKey;
import com.didichuxing.doraemonkit.model.LatLng;
import com.didichuxing.doraemonkit.util.DoKitCacheUtils;
import com.didichuxing.doraemonkit.util.DoKitSPUtil;

/**
 * Created by wanglikun on 2018/9/20.
 */

public class GpsMockConfig {
    /**
     * @return
     */
    public static boolean isGPSMockOpen() {
        return DoKitSPUtil.getBoolean(SharedPrefsKey.GPS_MOCK_OPEN, false);
    }

    /**
     * @param open
     */
    public static void setGPSMockOpen(boolean open) {
        DoKitSPUtil.putBoolean(SharedPrefsKey.GPS_MOCK_OPEN, open);
    }

    public static boolean isPosMockOpen() {
        return DoKitSPUtil.getBoolean(SharedPrefsKey.POS_MOCK_OPEN, false);
    }

    public static void putPosMockOpen(boolean open) {
        DoKitSPUtil.putBoolean(SharedPrefsKey.POS_MOCK_OPEN, open);
    }

    public static boolean isRouteMockOpen() {
        return DoKitSPUtil.getBoolean(SharedPrefsKey.ROUTE_MOCK_OPEN, false);
    }

    public static void putRouteMockOpen(boolean open) {
        DoKitSPUtil.putBoolean(SharedPrefsKey.ROUTE_MOCK_OPEN, open);
    }

    public static void putRouteMockSpeed(float speed) {
        DoKitSPUtil.putFloat(SharedPrefsKey.ROUTE_MOCK_SPEED, speed);
    }

    public static float getRouteMockSpeed() {
        return DoKitSPUtil.getFloat(SharedPrefsKey.ROUTE_MOCK_SPEED, 60.0f);
    }

    public static LatLng getMockLocation() {
        return (LatLng) DoKitCacheUtils.readObject(CachesKey.MOCK_LOCATION);
    }

    public static void saveMockLocation(LatLng latLng) {
        DoKitCacheUtils.saveObject(CachesKey.MOCK_LOCATION, latLng);
    }
}
