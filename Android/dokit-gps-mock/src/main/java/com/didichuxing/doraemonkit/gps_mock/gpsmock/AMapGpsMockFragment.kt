package com.didichuxing.doraemonkit.gps_mock.gpsmock

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import com.didichuxing.doraemonkit.config.GpsMockConfig
import com.didichuxing.doraemonkit.gps_mock.R
import com.didichuxing.doraemonkit.kit.core.BaseFragment
import com.didichuxing.doraemonkit.model.LatLng
import com.didichuxing.doraemonkit.util.CoordinateUtils
import com.didichuxing.doraemonkit.widget.titlebar.HomeTitleBar

/** Manual entry remains available without creating a map or contacting a search service. */
class AMapGpsMockFragment : BaseFragment(), RouteMockThread.RouteMockStatusCallback {
    private val manager = GpsMockManager.getInstance()
    private lateinit var manual: CheckBox
    private lateinit var route: CheckBox
    private lateinit var point: EditText
    private lateinit var start: EditText
    private lateinit var end: EditText
    private lateinit var speed: EditText
    private lateinit var mock: Button
    private lateinit var drive: Button
    private lateinit var status: TextView
    private var picker: AMapPicker? = null
    private var request: AMapDriveRequest? = null

    override fun onRequestLayout() = R.layout.dk_fragment_amap_gps_mock

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        findViewById<HomeTitleBar>(R.id.title_bar).setListener { finish() }
        manual = findViewById(R.id.cb_toggle_pos_mock)
        route = findViewById(R.id.cb_toggle_route_mock)
        point = findViewById(R.id.edt_input_pos)
        start = findViewById(R.id.tv_route_start)
        end = findViewById(R.id.tv_route_end)
        speed = findViewById(R.id.edt_route_speed)
        mock = findViewById(R.id.btn_mock_pos)
        drive = findViewById(R.id.btn_mock_route1)
        status = findViewById(R.id.dk_amap_status)
        speed.setText(GpsMockConfig.getRouteMockSpeed().toString())
        GpsMockConfig.getMockLocation()?.let {
            val gcj = CoordinateUtils.bd09ToGcj02(it.longitude, it.latitude)
            point.setText("${gcj[0]},${gcj[1]}")
        }
        manual.isChecked = GpsMockConfig.isPosMockOpen() && GpsMockConfig.isGPSMockOpen()
        route.isChecked = manager.isMockingRoute ||
            (GpsMockConfig.isRouteMockOpen() && GpsMockConfig.isGPSMockOpen())
        if (manager.isMockingRoute) manager.setStatusCallback(this)
        manual.setOnCheckedChangeListener { _, checked ->
            if (checked) route.isChecked = false else stop()
            updateControls()
        }
        route.setOnCheckedChangeListener { _, checked ->
            if (checked) {
                manual.isChecked = false
                if (start.text.isBlank()) start.setText(point.text)
            } else stop()
            updateControls()
        }
        mock.setOnClickListener {
            val gcj = readPoint(point) ?: return@setOnClickListener
            activate(false)
            manager.performMock(gcj.toMockPoint())
            status.setText(R.string.dk_amap_running)
            picker?.showPoint(gcj)
        }
        drive.setOnClickListener {
            if (manager.isMockingRoute || request != null) route.isChecked = false else plan()
        }
        findViewById<Button>(R.id.dk_amap_pick).setOnClickListener { openMap(it) }
        updateControls()
    }

    private fun openMap(button: View) {
        val container = findViewById<FrameLayout>(R.id.dk_amap_container)
        try {
            picker = AMapPicker(container) { selected ->
                val field = when {
                    !route.isChecked -> point
                    end.hasFocus() || (!start.hasFocus() && start.text.isNotBlank()) -> end
                    else -> start
                }
                field.setText("${selected.longitude},${selected.latitude}")
                if (field === start) end.requestFocus()
            }
            button.visibility = View.GONE
            container.visibility = View.VISIBLE
            parseGcjPoint(point.text.toString())?.let { picker?.showPoint(it) }
        } catch (e: Exception) {
            status.setText(R.string.dk_amap_map_unavailable)
        } catch (e: LinkageError) {
            status.setText(R.string.dk_amap_map_unavailable)
        }
    }

    private fun readPoint(input: EditText): LatLng? {
        val value = parseGcjPoint(input.text.toString())
        input.error = if (value == null) getString(R.string.dk_amap_invalid_coordinate) else null
        return value
    }

    private fun plan() {
        val from = readPoint(start) ?: return
        val to = readPoint(end) ?: return
        val kmh = speed.text.toString().toFloatOrNull()
        if (kmh == null || !kmh.isFinite() || kmh <= 0) {
            speed.error = getString(R.string.dk_amap_invalid_speed)
            return
        }
        speed.error = null
        try {
            val current = AMapDriveRequest(requireContext().applicationContext)
            request = current
            status.setText(R.string.dk_amap_planning)
            updateControls()
            current.start(from, to) { code, points, distance ->
                if (request !== current || view == null) return@start
                request = null
                when {
                    code != 1000 -> status.text = getString(R.string.dk_amap_route_error, code)
                    points.size < 2 || distance <= 0 -> status.setText(R.string.dk_amap_bad_route)
                    else -> {
                        activate(true)
                        GpsMockConfig.putRouteMockSpeed(kmh)
                        manager.startRoutePlayback(points.map { it.toMockPoint() }, distance, kmh.toDouble(), this)
                        picker?.showRoute(points)
                        status.setText(R.string.dk_amap_route_running)
                    }
                }
                updateControls()
            }
        } catch (e: Exception) {
            planningFailed()
        } catch (e: LinkageError) {
            planningFailed()
        }
    }

    private fun planningFailed() {
        request?.cancel()
        request = null
        status.setText(R.string.dk_amap_route_unavailable)
        updateControls()
    }

    private fun updateControls() {
        mock.isEnabled = manual.isChecked
        drive.isEnabled = route.isChecked
        drive.setText(if (manager.isMockingRoute || request != null) R.string.btn_text_stop_mock
            else R.string.dk_amap_plan_drive)
    }

    private fun activate(driving: Boolean) {
        GpsMockConfig.setGPSMockOpen(true)
        GpsMockConfig.putPosMockOpen(!driving)
        GpsMockConfig.putRouteMockOpen(driving)
        manager.startMock()
    }

    private fun stop() {
        request?.cancel()
        request = null
        manager.removeStatusCallback()
        manager.interruptRouteMockThread()
        clearMockState()
        status.text = ""
    }

    override fun onRouteMockFinish() {
        if (view != null) route.isChecked = false
    }

    override fun onResume() {
        super.onResume()
        picker?.resume()
    }

    override fun onPause() {
        picker?.pause()
        super.onPause()
    }

    override fun onDestroyView() {
        request?.cancel()
        request = null
        // Keep playback alive when leaving the page, without retaining the Fragment.
        if (manager.isMockingRoute) manager.setStatusCallback { clearMockState() }
        picker?.destroy()
        picker = null
        super.onDestroyView()
    }
}

private fun clearMockState() {
    GpsMockManager.getInstance().stopMock()
    GpsMockConfig.setGPSMockOpen(false)
    GpsMockConfig.putPosMockOpen(false)
    GpsMockConfig.putRouteMockOpen(false)
}

internal fun parseGcjPoint(text: String): LatLng? {
    val parts = text.trim().split(',', '，')
    if (parts.size != 2) return null
    val lng = parts[0].trim().toDoubleOrNull() ?: return null
    val lat = parts[1].trim().toDoubleOrNull() ?: return null
    if (lng !in -180.0..180.0 || lat !in -90.0..90.0) return null
    return LatLng(lat, lng)
}

// Other DoKit providers use BD-09 internally. Convert only at the mock boundary.
internal fun LatLng.toMockPoint(): LatLng {
    val bd = CoordinateUtils.gcj02ToBd09(longitude, latitude)
    return LatLng(bd[1], bd[0])
}
