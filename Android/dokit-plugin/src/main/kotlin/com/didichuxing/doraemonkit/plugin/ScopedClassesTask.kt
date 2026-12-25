package com.didichuxing.doraemonkit.plugin

import com.didichuxing.doraemonkit.plugin.extension.DoKitExtension
import com.didichuxing.doraemonkit.plugin.extension.SlowMethodExtension
import com.didichuxing.doraemonkit.plugin.processor.DoKitComponentHandler
import com.didichuxing.doraemonkit.plugin.stack_method.MethodStackNodeUtil
import com.didichuxing.doraemonkit.plugin.thirdlib.ThirdLibInfo
import com.didichuxing.doraemonkit.plugin.transform.classtransform.*
import org.gradle.api.DefaultTask
import org.gradle.api.file.Directory
import org.gradle.api.file.RegularFile
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.*
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.tree.ClassNode
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import javax.xml.parsers.SAXParserFactory

/** One full classpath per debuggable application variant, including the host's SDKs. */
abstract class ScopedClassesTask : DefaultTask() {
    @get:Classpath abstract val jars: ListProperty<RegularFile>
    @get:Classpath abstract val directories: ListProperty<Directory>
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty
    @get:Input abstract val options: Property<DoKitExtension>
    @get:Input abstract val variantName: Property<String>
    @get:Input abstract val libraries: MapProperty<String, Long>
    @get:Input abstract val logEnabled: Property<Boolean>
    @get:Input abstract val methodEnabled: Property<Boolean>
    @get:Input abstract val methodStrategy: Property<Int>
    @get:Input abstract val stackLevel: Property<Int>
    @get:Input abstract val webViewClass: Property<String>
    @get:OutputFile abstract val output: RegularFileProperty

    @TaskAction
    fun instrument() {
        val inputs = ClassInputs(jars.get().map { it.asFile }, directories.get().map { it.asFile })
        val result = output.get().asFile
        // No DoKit runtime on this variant (e.g. a flavor with only the no-op library).
        if (!inputs.contains("com/didichuxing/doraemonkit/DoKitReal.class")) {
            inputs.write(result) { _, bytes -> bytes }
            return
        }

        // The original slow-method visitors share a call graph. Never mix two variants.
        synchronized(DoKitExtUtil) {
            try {
                configureVisitors(inputs)
                transform(inputs, result)
            } finally {
                MethodStackNodeUtil.METHOD_STACK_KEYS.clear()
                DoKitExtUtil.THIRD_LIB_INFOS.clear()
            }
        }
    }

    private fun configureVisitors(inputs: ClassInputs) {
        val handler = DoKitComponentHandler()
        SAXParserFactory.newInstance().apply {
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        }.newSAXParser().parse(manifest.get().asFile, handler)
        DoKitExtUtil.apply {
            DOKIT_PLUGIN_SWITCH = true
            DOKIT_LOG_SWITCH = logEnabled.get()
            DOKIT_GPS_MOCK_INCLUDE = inputs.contains("com/didichuxing/doraemonkit/gps_mock/map/AMapLocationClientProxy.class")
            WEBVIEW_CLASS_NAME = webViewClass.get()
            SLOW_METHOD_SWITCH = methodEnabled.get()
            SLOW_METHOD_STRATEGY = methodStrategy.get()
            STACK_METHOD_LEVEL = stackLevel.get().coerceAtLeast(1)
            THIRD_LIB_INFOS.clear()
            libraries.get().forEach { (name, size) -> THIRD_LIB_INFOS.add(ThirdLibInfo(name, size)) }
            setAppPackageName(handler.appPackageName)
            setApplications(handler.applications)
            init(options.get())
        }
        MethodStackNodeUtil.METHOD_STACK_KEYS.clear()
        repeat(DoKitExtUtil.STACK_METHOD_LEVEL) { MethodStackNodeUtil.METHOD_STACK_KEYS.add(mutableSetOf()) }
    }

    private fun transform(inputs: ClassInputs, result: File) {
        val config = options.get()
        val name = variantName.get()
        val common = CommClassTransformer()
        val visitors = commonVisitors(common)
        val levels = if (methodEnabled.get() && methodStrategy.get() == SlowMethodExtension.STRATEGY_STACK)
            DoKitExtUtil.STACK_METHOD_LEVEL else 1

        // Each stack level depends on the methods discovered across ALL classes at the previous level.
        var sources = inputs
        for (level in 0 until levels) {
            val targets: Set<String>? = if (level == 0) null else MethodStackNodeUtil.METHOD_STACK_KEYS[level - 1]
                .mapTo(hashSetOf<String>()) { it.substringBefore('&') }
            val pass = if (level == 0) visitors else listOf(MSDClassTransformer(level))
            val destination = if (level == levels - 1) result else File(temporaryDir, "level-$level.jar")
            sources.write(destination) { path, bytes ->
                val className = path.removeSuffix(".class").replace('/', '.')
                if (targets != null && className !in targets) return@write bytes
                val reader = ClassReader(bytes)
                val ignored = DoKitExtUtil.ignorePackageNames(className)
                if (ignored && (level != 0 || reader.superName != "android/app/Activity")) return@write bytes
                val node = ClassNode()
                reader.accept(node, 0)
                if (level == 0) common.instrumentActivity(node)
                if (!ignored) pass.forEach { it.transform(config, name, node) }
                val writer = ClassWriter(reader, ClassWriter.COMPUTE_MAXS)
                node.accept(writer)
                writer.toByteArray()
            }
            sources = ClassInputs(listOf(destination), emptyList())
        }
    }
}

private class ClassInputs(val jars: List<File>, val directories: List<File>) {
    fun contains(path: String) = directories.any { File(it, path).isFile } ||
        jars.any { file -> ZipFile(file).use { it.getEntry(path) != null } }

    // Resources, manifests and native libraries stay in AGP's own packaging pipelines.
    fun write(destination: File, transform: (String, ByteArray) -> ByteArray) {
        ZipOutputStream(destination.outputStream().buffered()).use { output ->
            output.setLevel(1)
            fun writeClass(path: String, bytes: () -> ByteArray) {
                if (!path.endsWith(".class") || path == "module-info.class" || path.startsWith("META-INF/")) return
                output.putNextEntry(ZipEntry(path).apply { time = 0 })
                output.write(transform(path, bytes()))
                output.closeEntry()
            }
            for (directory in directories) {
                directory.walkTopDown().filter { it.isFile }.forEach { file ->
                    writeClass(file.relativeTo(directory).invariantSeparatorsPath) { file.readBytes() }
                }
            }
            for (jar in jars) {
                ZipFile(jar).use { zip ->
                    for (entry in zip.entries()) {
                        writeClass(entry.name) { zip.getInputStream(entry).use { it.readBytes() } }
                    }
                }
            }
        }
    }
}
