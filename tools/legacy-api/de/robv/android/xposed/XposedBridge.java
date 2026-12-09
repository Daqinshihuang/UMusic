package de.robv.android.xposed;

import java.lang.reflect.Member;

/** Compile-only stub of the traditional Xposed runtime bridge. */
public final class XposedBridge {

    private XposedBridge() {
    }

    public static XC_MethodHook.Unhook hookMethod(Member member, XC_MethodHook callback) {
        throw new UnsupportedOperationException("stub");
    }

    public static Object invokeOriginalMethod(Member member, Object thisObject, Object[] args) throws Throwable {
        throw new UnsupportedOperationException("stub");
    }

    public static void log(String message) {
        throw new UnsupportedOperationException("stub");
    }

    public static void log(Throwable throwable) {
        throw new UnsupportedOperationException("stub");
    }
}
