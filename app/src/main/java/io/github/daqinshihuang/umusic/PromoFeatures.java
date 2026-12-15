package io.github.daqinshihuang.umusic;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

/**
 * Player and cloud promotions whose anchors are recorded per host build.
 *
 * <p>The player reminder and the green-trial dialog are skipped at their own entry
 * point, which the host treats as "not shown" and leaves its playback flags alone.
 * The free-listen page is also opened by a server-configured route, so only that
 * route is dropped; every other jump keeps working.
 */
final class PromoFeatures {
    static final String REMINDER = "hide_vip_weak_reminder";
    static final String DIALOG = "block_promo_dialogs";
    private static final String PLAYER = "com.tencent.qqmusic.business.playernew.view.";
    private static final String FREEMODE = "com.tencent.qqmusic.business.ad.freemode.";
    private static final String JUMP = "com.tencent.qqmusic.fragment.jump.";
    private static final String PROMO_PAGE = "dialog_advip_countdown";
    private static final Set<Method> installed = new HashSet<>();

    private PromoFeatures() {}

    static void installResolved(Entry module, HostDb.Record record, ClassLoader loader) {
        if (record == null) return;
        skip(module, record, loader, "vip.weak_reminder", REMINDER, PLAYER);
        skip(module, record, loader, "ad.green_trial_dialog", DIALOG, FREEMODE);
        route(module, record, loader);
    }

    /** Hooks a void dialog builder whose whole job is to raise the promotion. */
    private static void skip(Entry module, HostDb.Record record, ClassLoader loader,
                             String role, String feature, String prefix) {
        HostDb.Target target = HostDb.Target.decode(record.hooks.get(role));
        if (target == null || target.classOnly() || !target.owner.startsWith(prefix)) return;
        try {
            Method method = method(loader, target);
            if (method.getReturnType() != void.class || !installed.add(method)) return;
            if (!UiFeatures.bind(feature, method, chain -> {
                if (!module.enabled(feature)) return chain.proceed();
                module.entered(feature);
                module.hit(feature);
                return null;
            })) {
                installed.remove(method);
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            // The build this record describes does not carry that promotion.
        }
    }

    private static void route(Entry module, HostDb.Record record, ClassLoader loader) {
        HostDb.Target target = HostDb.Target.decode(record.hooks.get("ad.free_listen_route"));
        if (target == null || target.classOnly() || !target.owner.startsWith(JUMP)) return;
        try {
            Method method = method(loader, target);
            if (method.getReturnType() != void.class || !installed.add(method)) return;
            if (!UiFeatures.bind(DIALOG, method, chain -> {
                if (!module.enabled(DIALOG)) return chain.proceed();
                String route = null;
                for (int i = 0; i < target.params.length; i++) {
                    if (chain.getArg(i) instanceof String value) route = value;
                }
                // The same jump helper also opens ordinary pages, so the promo page
                // is recognised by its own route name rather than by the caller.
                if (route == null || !route.contains(PROMO_PAGE)) return chain.proceed();
                module.entered(DIALOG);
                module.hit(DIALOG);
                return null;
            })) {
                installed.remove(method);
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            // The build this record describes does not carry that route.
        }
    }

    private static Method method(ClassLoader loader, HostDb.Target target)
            throws ReflectiveOperationException {
        Class<?>[] types = new Class<?>[target.params.length];
        for (int i = 0; i < types.length; i++) types[i] = type(loader, target.params[i]);
        return Class.forName(target.owner, false, loader).getDeclaredMethod(target.method, types);
    }

    private static Class<?> type(ClassLoader loader, String name) throws ClassNotFoundException {
        switch (name) {
            case "int": return int.class;
            case "long": return long.class;
            case "short": return short.class;
            case "byte": return byte.class;
            case "char": return char.class;
            case "boolean": return boolean.class;
            case "float": return float.class;
            case "double": return double.class;
            default: return Class.forName(name, false, loader);
        }
    }
}
