package com.didichuxing.doraemonkit.plugin;

import com.android.build.api.artifact.ScopedArtifact;
import com.android.build.api.artifact.SingleArtifact;
import com.android.build.api.variant.AndroidComponentsExtension;
import com.android.build.api.variant.ApplicationAndroidComponentsExtension;
import com.android.build.api.variant.ApplicationVariant;
import com.android.build.api.variant.ApplicationVariantBuilder;
import com.android.build.api.variant.ScopedArtifacts;
import com.didichuxing.doraemonkit.plugin.extension.DoKitExtension;
import org.gradle.api.Action;
import org.gradle.api.Project;
import org.gradle.api.artifacts.ArtifactCollection;
import org.gradle.api.artifacts.result.ResolvedArtifactResult;
import org.gradle.api.tasks.TaskProvider;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

final class ScopedPlugin {
    static boolean isAgp8(Project project) {
        AndroidComponentsExtension<?, ?, ?> android = project.getExtensions()
                .findByType(AndroidComponentsExtension.class);
        return android != null && android.getPluginVersion().getMajor() >= 8;
    }

    static void apply(Project project) {
        DoKitExtension options = project.getExtensions().create("dokit", DoKitExtension.class);
        // The application consumes project classes and library dependencies together.
        // Transforming individual library modules as well would apply the hooks twice.
        if (!project.getPluginManager().hasPlugin("com.android.application")
                || !flag(project, "DOKIT_PLUGIN_SWITCH", "true").equalsIgnoreCase("true")) {
            return;
        }
        ApplicationAndroidComponentsExtension android = project.getExtensions()
                .getByType(ApplicationAndroidComponentsExtension.class);
        Set<String> debugVariants = new HashSet<>();
        android.beforeVariants(android.selector().all(), (Action<ApplicationVariantBuilder>) builder -> {
            if (builder.getDebuggable() && !"release".equalsIgnoreCase(builder.getBuildType())) {
                debugVariants.add(builder.getName());
            }
        });
        android.onVariants(android.selector().all(), (Action<ApplicationVariant>) variant -> {
            String name = variant.getName();
            if (!debugVariants.contains(name) || !options.getPluginEnable()) return;
            String taskName = "dokit" + Character.toUpperCase(name.charAt(0)) + name.substring(1) + "Classes";
            TaskProvider<ScopedClassesTask> task = project.getTasks().register(taskName,
                    ScopedClassesTask.class, t -> {
                        t.getOptions().set(options.snapshot());
                        t.getVariantName().set(name);
                        t.getManifest().set(variant.getArtifacts().get(SingleArtifact.MERGED_MANIFEST.INSTANCE));
                        t.getLogEnabled().set(Boolean.parseBoolean(flag(project, "DOKIT_LOG_SWITCH", "false")));
                        t.getMethodEnabled().set(Boolean.parseBoolean(flag(project, "DOKIT_METHOD_SWITCH", "false")));
                        t.getMethodStrategy().set(Integer.parseInt(flag(project, "DOKIT_METHOD_STRATEGY", "0")));
                        t.getStackLevel().set(Integer.parseInt(flag(project, "DOKIT_METHOD_STACK_LEVEL", "5")));
                        t.getWebViewClass().set(flag(project, "DOKIT_WEBVIEW_CLASS_NAME", ""));
                        if (options.getThirdLibEnable() && Boolean.parseBoolean(flag(project, "DOKIT_THIRD_LIB_SWITCH", "true"))) {
                            ArtifactCollection dependencies = variant.getRuntimeConfiguration().getIncoming().getArtifacts();
                            t.getLibraries().set(project.provider(() -> librarySizes(dependencies)));
                        }
                    });
            variant.getArtifacts().forScope(ScopedArtifacts.Scope.ALL).use(task).toTransform(
                    ScopedArtifact.CLASSES.INSTANCE, ScopedClassesTask::getJars,
                    ScopedClassesTask::getDirectories, ScopedClassesTask::getOutput);
        });
    }

    private static String flag(Project project, String name, String fallback) {
        Object value = project.findProperty(name);
        return value == null ? fallback : value.toString();
    }

    private static Map<String, Long> librarySizes(ArtifactCollection dependencies) {
        Map<String, Long> sizes = new TreeMap<>();
        for (ResolvedArtifactResult artifact : dependencies) {
            sizes.put(artifact.getId().getComponentIdentifier().getDisplayName(), artifact.getFile().length());
        }
        return sizes;
    }
}
