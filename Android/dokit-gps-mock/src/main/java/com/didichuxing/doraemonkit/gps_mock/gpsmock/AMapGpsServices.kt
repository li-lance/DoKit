package com.didichuxing.doraemonkit.gps_mock.gpsmock

import android.content.Context
import android.widget.FrameLayout
import com.amap.api.maps.CameraUpdateFactory
import com.amap.api.maps.MapView
import com.amap.api.maps.model.LatLng as MapPoint
import com.amap.api.maps.model.LatLngBounds
import com.amap.api.maps.model.MarkerOptions
import com.amap.api.maps.model.PolylineOptions
import com.amap.api.services.core.LatLonPoint
import com.amap.api.services.route.*
import com.didichuxing.doraemonkit.model.LatLng

/** Created only on request. The host owns its AMap key and privacy consent flow. */
internal class AMapPicker(container: FrameLayout, select: (LatLng) -> Unit) {
    private val view = MapView(container.context)

    init {
        view.onCreate(null)
        view.map.setOnMapClickListener {
            val point = LatLng(it.latitude, it.longitude)
            select(point)
            showPoint(point)
        }
        container.addView(view)
        view.onResume()
    }

    fun showPoint(point: LatLng) {
        val position = MapPoint(point.latitude, point.longitude)
        view.map.clear()
        view.map.addMarker(MarkerOptions().position(position))
        view.map.moveCamera(CameraUpdateFactory.newLatLngZoom(position, 15f))
    }

    fun showRoute(points: List<LatLng>) {
        val line = PolylineOptions().width(12f).color(0xff1967d2.toInt())
        val bounds = LatLngBounds.builder()
        points.forEach {
            val position = MapPoint(it.latitude, it.longitude)
            line.add(position)
            bounds.include(position)
        }
        view.map.clear()
        view.map.addPolyline(line)
        view.map.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(), 48))
    }

    fun resume() = view.onResume()
    fun pause() = view.onPause()
    fun destroy() = view.onDestroy()
}

internal class AMapDriveRequest(context: Context) : RouteSearch.OnRouteSearchListener {
    private val search = RouteSearch(context)
    private var result: ((Int, List<LatLng>, Double) -> Unit)? = null

    fun start(from: LatLng, to: LatLng, callback: (Int, List<LatLng>, Double) -> Unit) {
        val ends = RouteSearch.FromAndTo(LatLonPoint(from.latitude, from.longitude),
            LatLonPoint(to.latitude, to.longitude))
        result = callback
        search.setRouteSearchListener(this)
        search.calculateDriveRouteAsyn(RouteSearch.DriveRouteQuery(
            ends, RouteSearch.DRIVING_SINGLE_DEFAULT, null, null, ""))
    }

    fun cancel() {
        result = null
    }

    override fun onDriveRouteSearched(response: DriveRouteResult?, code: Int) {
        val complete = result ?: return
        result = null
        val path = response?.paths?.firstOrNull()
        val points = path?.steps.orEmpty().flatMap { it.polyline.orEmpty() }
            .map { LatLng(it.latitude, it.longitude) }
        complete(code, points, path?.distance?.toDouble() ?: 0.0)
    }

    override fun onBusRouteSearched(result: BusRouteResult?, code: Int) {}
    override fun onWalkRouteSearched(result: WalkRouteResult?, code: Int) {}
    override fun onRideRouteSearched(result: RideRouteResult?, code: Int) {}
}
