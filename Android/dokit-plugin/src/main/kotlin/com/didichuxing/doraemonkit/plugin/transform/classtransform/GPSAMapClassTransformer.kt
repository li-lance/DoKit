package com.didichuxing.doraemonkit.plugin.transform.classtransform

import com.didichuxing.doraemonkit.plugin.DoKitExtUtil
import com.didichuxing.doraemonkit.plugin.extension.DoKitExtension
import com.didiglobal.booster.transform.TransformContext
import org.gradle.api.Project
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.InsnList
import org.objectweb.asm.tree.MethodInsnNode
import org.objectweb.asm.tree.MethodNode
import org.objectweb.asm.tree.VarInsnNode

class GPSAMapClassTransformer : AbsClassTransformer() {
    override fun transform(project: Project, dokit: DoKitExtension, context: TransformContext, klass: ClassNode): ClassNode {
        if (dokit.gpsEnable && dokit.gps.amap && DoKitExtUtil.DOKIT_GPS_MOCK_INCLUDE) {
            AMapHooks.instrument(klass)
        }
        return klass
    }
}

/** 整合包和分包共享以下公开 API，内部实现和混淆名不同。 */
internal object AMapHooks {
    private const val LOCATION_CLIENT = "com/amap/api/location/AMapLocationClient"
    private const val NAVI = "com/amap/api/navi/AMapNavi"
    private const val LOCATION = "Lcom/amap/api/location/AMapLocation;"
    private const val LOCATION_LISTENER = "Lcom/amap/api/location/AMapLocationListener;"
    private const val NAVI_LISTENER = "Lcom/amap/api/navi/AMapNaviListener;"
    private const val PROXIES = "com/didichuxing/doraemonkit/gps_mock/map/"

    fun instrument(klass: ClassNode) {
        if (klass.name != LOCATION_CLIENT && klass.name != NAVI) return
        for (method in klass.methods) {
            if (method.access and (Opcodes.ACC_STATIC or Opcodes.ACC_ABSTRACT or Opcodes.ACC_NATIVE) != 0) continue
            when (klass.name) {
                LOCATION_CLIENT -> when (method.name) {
                    "setLocationListener" -> method.wrapListener(LOCATION_LISTENER, "AMapLocationListenerProxy", "register")
                    "unRegisterLocationListener" -> method.wrapListener(LOCATION_LISTENER, "AMapLocationListenerProxy", "unregister")
                    "getLastKnownLocation" -> method.wrapLastKnownLocation()
                }
                NAVI -> when (method.name) {
                    "addAMapNaviListener" -> method.wrapListener(NAVI_LISTENER, "AMapNaviListenerProxy", "register")
                    "removeAMapNaviListener" -> method.wrapListener(NAVI_LISTENER, "AMapNaviListenerProxy", "unregister")
                }
            }
        }
    }

    private fun MethodNode.wrapListener(listener: String, proxy: String, hook: String) {
        if (desc != "($listener)V") return
        instructions.insert(InsnList().apply {
            add(VarInsnNode(Opcodes.ALOAD, 1))
            add(MethodInsnNode(Opcodes.INVOKESTATIC, PROXIES + proxy,
                hook, "($listener)$listener", false))
            add(VarInsnNode(Opcodes.ASTORE, 1))
        })
    }

    private fun MethodNode.wrapLastKnownLocation() {
        if (desc != "()$LOCATION") return
        // 保留 SDK 原有逻辑，所有返回路径（包括返回 null）都处理栈顶的定位结果。
        for (insn in instructions.toArray()) {
            if (insn.opcode == Opcodes.ARETURN) {
                instructions.insertBefore(insn, MethodInsnNode(Opcodes.INVOKESTATIC,
                    PROXIES + "AMapLocationClientProxy", "mockLocation", "($LOCATION)$LOCATION", false))
            }
        }
    }
}
