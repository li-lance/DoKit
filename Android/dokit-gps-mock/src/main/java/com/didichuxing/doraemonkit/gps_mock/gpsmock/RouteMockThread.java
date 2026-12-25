package com.didichuxing.doraemonkit.gps_mock.gpsmock;

import com.didichuxing.doraemonkit.model.LatLng;
import com.didichuxing.doraemonkit.util.ThreadUtils;
import com.didichuxing.doraemonkit.util.ToastUtils;

import java.util.ArrayList;
import java.util.List;

public class RouteMockThread extends Thread {
    private volatile boolean mIsMocking = false;
    private final Object mWaitMonitor = new Object();
    // 线程暂停标识
    private volatile boolean mSuspend = false;

    private int mIndex = 0;
    List<LatLng> mPoints = new ArrayList<>();
    // 坐标点移动间隔时间
    private long mIntervalTime;
    private RouteMockStatusCallback mRouteMockStatusCallback;

    @Override
    public void run() {
        try {
            while (!isInterrupted() && mIndex < mPoints.size()) {
                synchronized (mWaitMonitor) {
                    while (mSuspend) mWaitMonitor.wait();
                }
                LatLng point = mPoints.get(mIndex++);
                ThreadUtils.runOnUiThread(() -> {
                    if (mIsMocking) GpsMockManager.getInstance().performMock(point);
                });
                if (mIndex < mPoints.size()) Thread.sleep(mIntervalTime);
            }
        } catch (InterruptedException stopped) {
            interrupt();
        } finally {
            ThreadUtils.runOnUiThread(() -> {
                if (!mIsMocking) return;
                mIsMocking = false;
                ToastUtils.showShort("轨迹模拟已结束");
                RouteMockStatusCallback callback = mRouteMockStatusCallback;
                mRouteMockStatusCallback = null;
                if (callback != null) callback.onRouteMockFinish();
            });
        }
    }

    /**
     *
     * @param suspend true: 暂停模拟; false:继续模拟.
     */
    public void notifyThread(boolean suspend) {
        synchronized (mWaitMonitor) {
            mSuspend = suspend;
            if (!suspend) mWaitMonitor.notifyAll();
        }
    }

    // Called on the UI thread. Invalidate queued points before the view refreshes.
    void cancelPlayback() {
        mIsMocking = false;
        mRouteMockStatusCallback = null;
        interrupt();
    }

    public boolean isSuspend() {
        return this.mSuspend;
    }

    public boolean isMocking() {
        return mIsMocking;
    }

    public void setMocking(boolean mocking) {
        mIsMocking = mocking;
    }

    public List<LatLng> getPoints() {
        return mPoints;
    }

    public void setPoints(List<LatLng> points) {
        mPoints.clear();
        mPoints.addAll(points);
    }

    public void setIntervalTime(long intervalTime) {
        mIntervalTime = intervalTime;
    }

    public long getIntervalTime() {
        return mIntervalTime;
    }

    public void setRouteMockStatusCallback(RouteMockStatusCallback routeMockStatusCallback) {
        mRouteMockStatusCallback = routeMockStatusCallback;
    }

    public void clearRouteMockStatusCallback(){
        mRouteMockStatusCallback = null;
    }

    public interface RouteMockStatusCallback{
        void onRouteMockFinish();
    }
}
