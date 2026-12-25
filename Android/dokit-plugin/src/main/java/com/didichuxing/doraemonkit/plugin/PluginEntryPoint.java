package com.didichuxing.doraemonkit.plugin;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

/** Keep references to the removed Transform API out of the AGP 8 entry point. */
public final class PluginEntryPoint implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        if (hasScopedArtifacts() && ScopedPlugin.isAgp8(project)) {
            ScopedPlugin.apply(project);
        } else {
            new DoKitPlugin().apply(project);
        }
    }

    private static boolean hasScopedArtifacts() {
        try {
            Class.forName("com.android.build.api.artifact.ScopedArtifact", false,
                    PluginEntryPoint.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }
}
