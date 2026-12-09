package io.github.daqinshihuang.umusic;

import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.os.ParcelFileDescriptor;
import android.os.Process;

import java.io.FileNotFoundException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import io.github.libxposed.api.XposedInterface;

/**
 * 把 libxposed API 102 的调用适配到传统 Xposed API 82~93。
 *
 * <p>Entry 及其功能代码只依赖 {@link XposedInterface}；传统入口把本类挂到 Entry 上，
 * 于是 hook()/deoptimize() 等调用无需改写即可运行在 Root 或传统框架中。
 */
final class LegacyXposedInterface implements XposedInterface {
    private static final String MODULE_PACKAGE = "io.github.daqinshihuang.umusic";
    private final XC_LoadPackage.LoadPackageParam param;

    LegacyXposedInterface(XC_LoadPackage.LoadPackageParam param) {
        this.param = param;
    }

    @Override
    public String getFrameworkName() {
        return "Xposed";
    }

    @Override
    public String getFrameworkVersion() {
        return "82-93";
    }

    @Override
    public long getFrameworkVersionCode() {
        return 82;
    }

    @Override
    public long getFrameworkProperties() {
        return 0;
    }

    @Override
    public HookBuilder hook(Executable executable) {
        return new Builder(executable);
    }

    @Override
    public HookBuilder hookClassInitializer(Class<?> clazz) {
        throw new UnsupportedOperationException("class initializer hooks are not available on the legacy API");
    }

    @Override
    public boolean deoptimize(Executable executable) {
        // The traditional API has no deoptimization switch; hooks apply directly.
        return false;
    }

    @Override
    public Invoker<?, Method> getInvoker(Method method) {
        throw new UnsupportedOperationException("invokers are not available on the legacy API");
    }

    @Override
    public <T> CtorInvoker<T> getInvoker(Constructor<T> constructor) {
        throw new UnsupportedOperationException("invokers are not available on the legacy API");
    }

    @Override
    public void log(int priority, String tag, String message) {
        XposedBridge.log((tag == null ? "UMusic" : tag) + ": " + message);
    }

    @Override
    public void log(int priority, String tag, String message, Throwable throwable) {
        log(priority, tag, message + ": " + throwable);
    }

    @Override
    public ApplicationInfo getModuleApplicationInfo() {
        ApplicationInfo info = new ApplicationInfo();
        info.packageName = MODULE_PACKAGE;
        info.uid = Process.myUid();
        return info;
    }

    @Override
    public SharedPreferences getRemotePreferences(String group) {
        return null;
    }

    @Override
    public String[] listRemoteFiles() {
        return new String[0];
    }

    @Override
    public ParcelFileDescriptor openRemoteFile(String name) throws FileNotFoundException {
        throw new FileNotFoundException(name);
    }

    private static final class Builder implements HookBuilder {
        private final Executable executable;
        private String id = "umusic-legacy";

        Builder(Executable executable) {
            this.executable = executable;
        }

        @Override
        public HookBuilder setPriority(int priority) {
            return this;
        }

        @Override
        public HookBuilder setExceptionMode(ExceptionMode mode) {
            return this;
        }

        @Override
        public HookBuilder setId(String id) {
            if (id != null) {
                this.id = id;
            }
            return this;
        }

        @Override
        public HookHandle intercept(Hooker hooker) {
            XC_MethodHook.Unhook unhook = XposedBridge.hookMethod(executable, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam params) {
                    try {
                        params.setResult(hooker.intercept(new Chain(executable, params)));
                    } catch (Throwable error) {
                        params.setThrowable(error);
                    }
                }
            });
            return new Handle(executable, id, unhook);
        }
    }

    private static final class Chain implements XposedInterface.Chain {
        private final Executable executable;
        private final XC_MethodHook.MethodHookParam params;

        Chain(Executable executable, XC_MethodHook.MethodHookParam params) {
            this.executable = executable;
            this.params = params;
        }

        @Override
        public Executable getExecutable() {
            return executable;
        }

        @Override
        public Object getThisObject() {
            return params.thisObject;
        }

        @Override
        public List<Object> getArgs() {
            return Arrays.asList(params.args);
        }

        @Override
        public Object getArg(int index) {
            return params.args[index];
        }

        @Override
        public Object proceed() throws Throwable {
            return XposedBridge.invokeOriginalMethod(executable, params.thisObject, params.args);
        }

        @Override
        public Object proceed(Object[] args) throws Throwable {
            return XposedBridge.invokeOriginalMethod(executable, params.thisObject, args);
        }

        @Override
        public Object proceedWith(Object result) {
            return result;
        }

        @Override
        public Object proceedWith(Object result, Object[] args) {
            return result;
        }
    }

    private static final class Handle implements HookHandle {
        private final Executable executable;
        private final String id;
        private final XC_MethodHook.Unhook unhook;

        Handle(Executable executable, String id, XC_MethodHook.Unhook unhook) {
            this.executable = executable;
            this.id = id;
            this.unhook = unhook;
        }

        @Override
        public Executable getExecutable() {
            return executable;
        }

        @Override
        public void unhook() {
            unhook.unhook();
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public HookHandle replaceHook(Hooker hooker) {
            throw new UnsupportedOperationException("replaceHook is not available on the legacy API");
        }
    }
}
