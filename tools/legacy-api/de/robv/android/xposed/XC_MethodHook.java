package de.robv.android.xposed;

import java.lang.reflect.Member;

/** Compile-only stub of the traditional Xposed method hook callback. */
public class XC_MethodHook {

    public XC_MethodHook() {
    }

    public XC_MethodHook(int priority) {
    }

    protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
    }

    protected void afterHookedMethod(MethodHookParam param) throws Throwable {
    }

    public static final class MethodHookParam {
        public Member method;
        public Object thisObject;
        public Object[] args;
        private Object result;
        private Throwable throwable;

        public Object getResult() {
            return result;
        }

        public void setResult(Object result) {
            this.result = result;
            this.throwable = null;
        }

        public Throwable getThrowable() {
            return throwable;
        }

        public void setThrowable(Throwable throwable) {
            this.throwable = throwable;
            this.result = null;
        }

        public boolean hasThrowable() {
            return throwable != null;
        }
    }

    public static final class Unhook {
        private final java.lang.Runnable action;

        public Unhook(java.lang.Runnable action) {
            this.action = action;
        }

        public void unhook() {
            action.run();
        }
    }
}
