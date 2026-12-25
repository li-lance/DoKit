package com.didichuxing.doraemonkit.plugin.extension


/**
 * didi Create on 2023/3/21 .
 *
 * Copyright (c) 2023/3/21 by didiglobal.com.
 *
 * @author <a href="realonlyone@126.com">zhangjun</a>
 * @version 1.0
 * @Date 2023/3/21 5:36 下午
 * @Description 用一句话说明文件功能
 * @see DoKitExtension
 */

open class GpsExtension(
    var local: Boolean = true,
    var tencent: Boolean = true,
    var amap: Boolean = true,
    var didi: Boolean = true
) : java.io.Serializable {


    fun local(boolean: Boolean) {
        local = boolean
    }

    fun tencent(boolean: Boolean) {
        tencent = boolean
    }

    fun amap(boolean: Boolean) {
        amap = boolean
    }

    fun didi(boolean: Boolean) {
        didi = boolean
    }

    override fun toString(): String {
        return "GpsExtension(local=$local, amap=$amap, tencent=$tencent, didi=$didi)"
    }
}
