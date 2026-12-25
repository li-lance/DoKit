package com.didichuxing.doraemonkit.gps_mock.map;

import android.location.Location;
import android.location.LocationManager;

import com.amap.api.maps.LocationSource;
import com.didichuxing.doraemonkit.gps_mock.gpsmock.GpsMockManager;

/**
 * ================================================
 * 作    者：jint（金台）
 * 版    本：1.0
 * 创建日期：3/25/21-16:08
 * 描    述：
 * 修订历史：
 * ================================================
 */
public class AMapLocationChangedListenerProxy implements LocationSource.OnLocationChangedListener {
    LocationSource.OnLocationChangedListener mOnLocationChangedListener;

    public AMapLocationChangedListenerProxy(LocationSource.OnLocationChangedListener mOnLocationChangedListener) {
        this.mOnLocationChangedListener = mOnLocationChangedListener;
    }


    @Override
    public void onLocationChanged(Location location) {
        GpsMockManager manager = GpsMockManager.getInstance();
        if (manager.isMocking() && location != null) {
            location.setLatitude(manager.getLatitude());
            location.setLongitude(manager.getLongitude());
            location.setProvider(LocationManager.GPS_PROVIDER);
        }
        if (mOnLocationChangedListener != null) {
            mOnLocationChangedListener.onLocationChanged(location);
        }
    }
}
