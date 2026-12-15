package io.github.daqinshihuang.umusic;

import android.app.Notification;
import android.content.Context;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

/**
 * Blocks QQ Music's promotional notifications at their own builders.
 *
 * <p>Three reminders share one switch: the all-songs-free expiry, the free-mode expiry and
 * the car-ad notification. Each anchor comes from the bundled host record, so a renamed host
 * build simply loses that one reminder instead of scanning at runtime.
 */
final class PushFeatures {
    private static final String FEATURE = "block_promotional_push";
    private static final String PUSH = "com.tencent.qqmusic.business.ad.freemode.push.";
    private static final String CAR = "com.tencent.qqmusic.business.ad.carAd.";
    private static final Set<Method> installed = new HashSet<>();

    private PushFeatures() {}

    static void installResolved(Entry module, HostDb.Record record, ClassLoader loader) {
        skip(module, record, loader, "push.all_songs", PUSH, new Class<?>[0]);
        skip(module, record, loader, "push.free_mode", PUSH, new Class<?>[0]);
        skip(module, record, loader, "push.car_ad", CAR,
                new Class<?>[]{Context.class, Notification.class});
    }

    private static void skip(Entry module, HostDb.Record record, ClassLoader loader,
                             String role, String ownerPrefix, Class<?>[] args) {
        HostDb.Target target = HostDb.Target.decode(record.hooks.get(role));
        if (target == null || target.classOnly() || !target.owner.startsWith(ownerPrefix)) return;
        try {
            Method method = Class.forName(target.owner, false, loader)
                    .getDeclaredMethod(target.method, args);
            if (method.getReturnType() != void.class) throw new NoSuchMethodException(role);
            if (!installed.add(method)) return;
            if (!UiFeatures.bind(FEATURE, method, chain -> {
                if (!module.enabled(FEATURE)) return chain.proceed();
                module.entered(FEATURE);
                module.hit(FEATURE);
                return null;
            })) {
                installed.remove(method);
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            // The build this record describes does not carry that reminder.
        }
    }
}
