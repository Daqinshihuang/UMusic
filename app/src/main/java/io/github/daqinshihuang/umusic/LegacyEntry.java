package io.github.daqinshihuang.umusic;

import android.content.pm.ApplicationInfo;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import io.github.libxposed.api.XposedModuleInterface;

/**
 * 传统 Xposed API 82~93 入口，由 assets/xposed_init 声明。
 *
 * <p>现代 libxposed API 102 入口仍是 {@link Entry}（META-INF/xposed/java_init.list）。
 * 两套入口复用同一套功能代码：这里把传统回调适配成 libxposed 的接口后交给 Entry。
 */
public final class LegacyEntry implements IXposedHookLoadPackage {

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam param) throws Throwable {
        if (!"com.tencent.qqmusic".equals(param.packageName)) {
            return;
        }
        Entry module = new Entry();
        module.attachFramework(new LegacyXposedInterface(param), () -> { });
        module.onPackageLoaded(new PackageParam(param));
    }

    private static final class PackageParam implements XposedModuleInterface.PackageLoadedParam {
        private final XC_LoadPackage.LoadPackageParam param;

        PackageParam(XC_LoadPackage.LoadPackageParam param) {
            this.param = param;
        }

        @Override
        public String getPackageName() {
            return param.packageName;
        }

        @Override
        public ApplicationInfo getApplicationInfo() {
            return param.appInfo;
        }

        @Override
        public boolean isFirstPackage() {
            return param.isFirstApplication;
        }

        @Override
        public ClassLoader getDefaultClassLoader() {
            return param.classLoader;
        }
    }
}
