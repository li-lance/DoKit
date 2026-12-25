package com.didichuxing.doraemonkit.gps_mock.lbs.route

import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.view.children
import com.amap.api.maps.AMapException
import com.amap.api.maps.BaseMapView
import com.amap.api.navi.AMapNavi
import com.didichuxing.doraemonkit.DoKit
import com.didichuxing.doraemonkit.R
import com.didichuxing.doraemonkit.gps_mock.gpsmock.GpsMockManager
import com.didichuxing.doraemonkit.kit.core.AbsDoKitView
import com.didichuxing.doraemonkit.kit.core.DoKitViewLayoutParams
import com.didichuxing.doraemonkit.util.ConvertUtils
import com.didichuxing.doraemonkit.util.CoordinateUtils
import com.didichuxing.doraemonkit.util.LogHelper
import kotlin.math.ceil


/**
 * ================================================
 * 作    者：jint（金台）
 * 版    本：1.0
 * 创建日期：2/25/21-14:44
 * 描    述：
 * 修订历史：
 * ================================================
 */
class AMapRealNavMockView : AbsDoKitView() {
    companion object {
        const val TAG = "RouteKitView"
    }


    private var mAMapNavi: AMapNavi? = null

    override fun onCreate(context: Context?) {
        try {
            mAMapNavi = AMapNavi.getInstance(activity.application)
        } catch (e: AMapException) {
            LogHelper.e(TAG, "高德导航初始化失败 ${e.message}")
        }
    }

    override fun onCreateView(context: Context?, rootView: FrameLayout?): View {
        return LayoutInflater.from(context).inflate(R.layout.dk_float_lbs_route, rootView, false)
    }

    lateinit var mSeekbar: SeekBar
    lateinit var mTvTip: TextView
    override fun onViewCreated(rootView: FrameLayout?) {
        rootView?.let {
            val close = it.findViewById<ImageView>(R.id.iv_close)
            mSeekbar = it.findViewById<SeekBar>(R.id.seekbar)
            mTvTip = it.findViewById<TextView>(R.id.tv_tip)
            mSeekbar.progress = 0
            val tvProgress = it.findViewById<TextView>(R.id.tv_progress)
            tvProgress.text = "当前导航进度: 0%"
            close.setOnClickListener {
                DoKit.removeFloating(this)
            }


            mSeekbar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    if (!GpsMockManager.getInstance().isMocking) {
                        LogHelper.i(TAG, "实时导航功能需要依赖位置模拟功能")
                        return
                    }
                    tvProgress.text = "当前导航进度: $progress%"
                    val points = mAMapNavi?.naviPath?.coordList ?: return
                    if (points.isEmpty()) return
                    val index = ceil(points.lastIndex * progress / 100.0).toInt()
                    val point = points[index]
                    // 导航路径使用 GCJ-02，模拟位置管理器统一接收 BD-09。
                    val bd09 = CoordinateUtils.gcj02ToBd09(point.longitude, point.latitude)
                    GpsMockManager.getInstance().mockLocationWithNotify(bd09[1], bd09[0])
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {
                }

                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                }

            })


        }


    }

    override fun initDokitViewLayoutParams(params: DoKitViewLayoutParams?) {
        params?.let {
            it.width = ConvertUtils.dp2px(300.0f)
            it.height = DoKitViewLayoutParams.WRAP_CONTENT
            it.gravity = Gravity.TOP or Gravity.LEFT
            it.x = 200
            it.y = 200
        }
    }


    override fun onResume() {
        super.onResume()
        val ready = !mAMapNavi?.naviPath?.coordList.isNullOrEmpty() &&
            (activity.window.decorView as ViewGroup).hasAMapView()
        mSeekbar.visibility = if (ready) View.VISIBLE else View.GONE
        mTvTip.visibility = if (ready) View.GONE else View.VISIBLE
    }

    private fun ViewGroup.hasAMapView(): Boolean = children.any {
        it is BaseMapView || (it is ViewGroup && it.hasAMapView())
    }

}
