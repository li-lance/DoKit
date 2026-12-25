package com.didichuxing.doraemonkit.gps_mock.map;

import com.amap.api.location.AMapLocation;
import com.amap.api.location.AMapLocationListener;
import com.amap.api.navi.AMapNaviListener;
import com.amap.api.navi.MyNaviListener;
import com.didichuxing.doraemonkit.gps_mock.gpsmock.GpsMockManager;
import com.didichuxing.doraemonkit.model.LatLng;

import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public class AMapCompatibilityTest {
    private final GpsMockManager manager = GpsMockManager.getInstance();

    @After
    public void stopMock() {
        manager.interruptRouteMockThread();
        manager.stopMock();
    }

    @Test
    public void cancellingRouteResetsStateBeforeTheNextUiFrame() {
        List<LatLng> points = Arrays.asList(new LatLng(30, 120), new LatLng(31, 121));
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            for (int repeat = 0; repeat < 2; repeat++) {
                manager.startRoutePlayback(points, 1000, 36, () -> fail("cancelled route finished"));
                assertTrue(manager.isMockingRoute());
                manager.interruptRouteMockThread();
                assertFalse(manager.isMockingRoute());
            }
        });
    }

    @Test
    public void disabledMockReturnsOriginalIncludingNull() {
        manager.stopMock();
        AMapLocation original = new AMapLocation("network");
        assertSame(original, AMapLocationClientProxy.mockLocation(original));
        assertNull(AMapLocationClientProxy.mockLocation(null));
    }

    @Test
    public void mockHandlesMissingAndFailedLocationsWithoutChangingSdkCache() {
        manager.startMock();
        manager.mockLocationWithNotify(39.91, 116.41);
        AMapLocation failed = new AMapLocation("network");
        failed.setErrorCode(12);
        AMapLocation cached = new AMapLocation("network");
        cached.setCity("北京");
        cached.setLatitude(30);
        for (AMapLocation original : new AMapLocation[]{null, failed, cached}) {
            AMapLocation result = AMapLocationClientProxy.mockLocation(original);
            assertNotSame(original, result);
            assertEquals(AMapLocation.LOCATION_SUCCESS, result.getErrorCode());
            assertEquals("gps", result.getProvider());
            assertEquals(116.41, result.getLongitude(), 1e-7);
            assertEquals(39.91, result.getLatitude(), 1e-7);
        }
        assertEquals(12, failed.getErrorCode());
        assertEquals(30, cached.getLatitude(), 0);
        assertEquals("北京", AMapLocationClientProxy.mockLocation(cached).getCity());
    }

    @Test
    public void locationCallbackUsesSameMockAndUnregistersByIdentity() {
        manager.startMock();
        manager.mockLocationWithNotify(39.91, 116.41);
        List<AMapLocation> results = new ArrayList<>();
        AMapLocationListener listener = results::add;
        AMapLocationListener proxy = AMapLocationListenerProxy.register(listener);
        try {
            proxy.onLocationChanged(null);
            assertEquals(1, results.size());
            AMapLocation expected = AMapLocationClientProxy.mockLocation(null);
            assertEquals(expected.getLongitude(), results.get(0).getLongitude(), 0);
            assertEquals(expected.getLatitude(), results.get(0).getLatitude(), 0);
        } finally {
            assertSame(proxy, AMapLocationListenerProxy.unregister(listener));
        }
        assertSame(listener, AMapLocationListenerProxy.unregister(listener));
    }

    @Test
    public void forwardsNavigationCallbacksAvailableInHostSdk() {
        List<String> events = new ArrayList<>();
        MyNaviListener listener = (MyNaviListener) Proxy.newProxyInstance(
                MyNaviListener.class.getClassLoader(), new Class<?>[]{MyNaviListener.class},
                (proxy, method, args) -> {
                    events.add(method.getName());
                    return null;
                });
        AMapNaviListener proxy = AMapNaviListenerProxy.register(listener);
        try {
            proxy.onInitNaviSuccess();
            assertEquals("onInitNaviSuccess", events.get(0));
            ((AMapNaviListenerProxy) proxy).onUpdateGpsSignalStrength(3);
            try {
                MyNaviListener.class.getMethod("onUpdateGpsSignalStrength", int.class);
                assertEquals("onUpdateGpsSignalStrength", events.get(1));
            } catch (NoSuchMethodException oldSdk) {
                assertEquals(1, events.size());
            }
        } finally {
            assertSame(proxy, AMapNaviListenerProxy.unregister(listener));
        }
    }
}
