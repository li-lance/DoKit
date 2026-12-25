package com.didichuxing.doraemonkit.plugin;

import com.android.build.api.artifact.ScopedArtifact;
import com.android.build.api.artifact.SingleArtifact;
import com.android.build.api.dsl.ApplicationExtension;
import com.android.build.api.variant.AndroidComponentsExtension;
import com.android.build.api.variant.ApplicationAndroidComponentsExtension;
import com.android.build.api.variant.ApplicationVariant;
import com.android.build.api.variant.ScopedArtifacts;
import com.didichuxing.doraemonkit.plugin.extension.DoKitExtension;
import org.gradle.api.Action;
import org.gradle.api.Project;
import org.gradle.api.artifacts.ArtifactCollection;
import org.gradle.api.artifacts.ResolvableDependencies;
import org.gradle.api.artifacts.component.ProjectComponentIdentifier;
import org.gradle.api.artifacts.result.ResolvedArtifactResult;
import org.gradle.api.attributes.Attribute;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.TaskProvider;

import java.util.Map;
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
        ApplicationExtension app = project.getExtensions().getByType(ApplicationExtension.class);
        android.onVariants(android.selector().all(), (Action<ApplicationVariant>) variant -> {
            // AGP 8.11 forbids reading debuggable while the variant is still being built.
            String buildType = variant.getBuildType();
            if (!options.getPluginEnable() || buildType == null || "release".equalsIgnoreCase(buildType)
                    || !app.getBuildTypes().getByName(buildType).isDebuggable()) return;
            String name = variant.getName();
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
                            t.getLibraries().set(librarySizes(variant.getRuntimeConfiguration().getIncoming()));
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

    private static Provider<Map<String, Long>> librarySizes(ResolvableDependencies runtime) {
        // Preserve published AAR/JAR sizes. A project, in contrast, exposes several
        // equally valid artifacts (resources, manifest, JNI, classes...) per variant.
        ArtifactCollection external = runtime.artifactView(view ->
                view.componentFilter(id -> !(id instanceof ProjectComponentIdentifier))).getArtifacts();
        ArtifactCollection projects = runtime.artifactView(view -> {
            view.componentFilter(id -> id instanceof ProjectComponentIdentifier);
            view.getAttributes().attribute(Attribute.of("artifactType", String.class), "android-classes-jar");
        }).getArtifacts();

        // Carry the producing tasks through the provider so a clean build measures
        // the local class JAR after it has been created, without eager resolution.
        return external.getArtifactFiles().plus(projects.getArtifactFiles()).getElements().map(files -> {
            Map<String, Long> sizes = new TreeMap<>();
            addSizes(sizes, external);
            addSizes(sizes, projects);
            return sizes;
        });
    }

    private static void addSizes(Map<String, Long> sizes, ArtifactCollection dependencies) {
        for (ResolvedArtifactResult artifact : dependencies) {
            sizes.merge(artifact.getId().getComponentIdentifier().getDisplayName(),
                    artifact.getFile().length(), Long::sum);
        }
    }
}
