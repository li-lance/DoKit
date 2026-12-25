package com.didichuxing.doraemonkit.reflection;

import static android.os.Build.VERSION.SDK_INT;
import static com.didichuxing.doraemonkit.reflection.BootstrapClass.exemptAll;

import android.content.Context;

/**
 * @author weishu
 * @date 2018/6/7.
 * https://github.com/tiann/FreeReflection
 */
public class Reflection {
    /** Kept for existing callers. DoKit startup no longer calls this method or loads DEX files. */
    @Deprecated
    public static int unseal(Context context) {
        return SDK_INT < 28 || exemptAll() ? 0 : -1;
    }
}
