package com.didichuxing.doraemonkit.plugin.transform.classtransform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.MethodInsnNode
import org.objectweb.asm.tree.MethodNode

/** 直接读取 -PamapSdk 选中的高德 JAR，无需在 JVM 上初始化 Android SDK。 */
class GPSAMapClassTransformerTest {
    private val proxyPackage = "com/didichuxing/doraemonkit/gps_mock/map/"

    @Test
    fun wrapsBothListenerPairsWithTheirOriginalInterface() {
        val client = instrument("location/AMapLocationClient")
        val navi = instrument("navi/AMapNavi")
        checkListener(client, "setLocationListener", "register", "location/AMapLocationListener")
        checkListener(client, "unRegisterLocationListener", "unregister", "location/AMapLocationListener")
        checkListener(navi, "addAMapNaviListener", "register", "navi/AMapNaviListener")
        checkListener(navi, "removeAMapNaviListener", "unregister", "navi/AMapNaviListener")
    }

    @Test
    fun preservesSdkCodeAndWrapsEveryLastKnownLocationReturn() {
        val client = instrument("location/AMapLocationClient")
        val location = "Lcom/amap/api/location/AMapLocation;"
        val method = client.methods.single { it.name == "getLastKnownLocation" && it.desc == "()$location" }
        val instructions = method.instructions.toArray()
        val returns = instructions.filter { it.opcode == Opcodes.ARETURN }
        assertTrue(returns.isNotEmpty())
        assertTrue(instructions.any { it is MethodInsnNode && !it.owner.startsWith(proxyPackage) })
        for (exit in returns) {
            val call = exit.previous as MethodInsnNode
            assertEquals(Opcodes.INVOKESTATIC, call.opcode)
            assertEquals(proxyPackage + "AMapLocationClientProxy", call.owner)
            assertEquals("mockLocation", call.name)
            assertEquals("($location)$location", call.desc)
        }
    }

    @Test
    fun skipsUnrelatedOverloadsAndSearchClasses() {
        val client = ClassNode().apply { name = "com/amap/api/location/AMapLocationClient" }
        client.methods.add(MethodNode(Opcodes.ACC_PUBLIC, "setLocationListener", "(I)V", null, null))
        client.methods.add(MethodNode(Opcodes.ACC_PUBLIC, "getLastKnownLocation", "()Ljava/lang/Object;", null, null))
        AMapHooks.instrument(client)
        assertTrue(client.methods.all { it.instructions.size() == 0 })
        val search = instrument("services/route/RouteSearch")
        assertTrue(search.methods.none { method ->
            method.instructions.toArray().any { it is MethodInsnNode && it.owner.startsWith(proxyPackage) }
        })
    }

    private fun instrument(className: String): ClassNode {
        val klass = ClassNode()
        javaClass.getResourceAsStream("/com/amap/api/$className.class")!!.use {
            ClassReader(it).accept(klass, 0)
        }
        AMapHooks.instrument(klass)
        val writer = ClassWriter(ClassWriter.COMPUTE_MAXS)
        klass.accept(writer)
        return ClassNode().also { ClassReader(writer.toByteArray()).accept(it, 0) }
    }

    private fun checkListener(klass: ClassNode, methodName: String, hook: String, listener: String) {
        val type = "Lcom/amap/api/$listener;"
        val method = klass.methods.single { it.name == methodName && it.desc == "($type)V" }
        val instructions = method.instructions.toArray()
        assertEquals(Opcodes.ALOAD, instructions[0].opcode)
        val call = instructions[1] as MethodInsnNode
        assertEquals(Opcodes.INVOKESTATIC, call.opcode)
        assertEquals(proxyPackage + listener.substringAfterLast('/') + "Proxy", call.owner)
        assertEquals(hook, call.name)
        assertEquals("($type)$type", call.desc)
        assertEquals(Opcodes.ASTORE, instructions[2].opcode)
    }
}
