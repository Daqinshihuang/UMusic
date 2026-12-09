package io.github.daqinshihuang.umusic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * Capabilities adopted from QMHelper (GPL-3.0) into the UMusic skeleton.
 *
 * <p>Only anchors that keep their names across host releases are used: search-page
 * cleanup, home-feed refresh suppression, long-press copy and the host lock-screen
 * switch. QMHelper's DexKit-driven locators for obfuscated player/album methods are
 * intentionally not imported, so a renamed host build degrades to "feature unavailable"
 * instead of breaking the host.
 */
final class QmHelperFeatures {
    private static final String COPY = "copy_enhance";
    private static final String REFRESH = "home_auto_refresh";
    private static final String SEARCH = "search_shortcuts";
    private static final String LOCK = "disable_lock_screen";
    private static final int COPY_TAG = 0x55_4D_02;

    private QmHelperFeatures() {}

    static void install(Entry module, ClassLoader loader) {
        installSearchCleanup(module);
        installHomeRefresh(module);
        installCopyEnhance(module);
        installLockScreen(module);
    }

    /** Hide search shortcuts and drop the recommended input hints handed to the page. */
    private static void installSearchCleanup(Entry module) {
        UiFeatures.register(SEARCH,
                "com.tencent.qqmusic.fragment.search.view.SearchFunctionView", "setData", void.class,
                c -> {
                    if (!on(module, SEARCH)) return c.proceed();
                    module.entered(SEARCH);
                    module.hit(SEARCH);
                    return null;
                }, "java.util.List");
        UiFeatures.register(SEARCH,
                "com.tencent.qqmusic.fragment.search.OnlineSearchFragment", "initData", void.class,
                c -> {
                    Object result = c.proceed();
                    if (on(module, SEARCH) && c.getArg(0) instanceof android.os.Bundle bundle) {
                        bundle.remove("BUNDLE_CURRENT_INPUT_HINTS");
                        bundle.remove("BUNDLE_AI_AGENT_SEARCH_HINT");
                        module.entered(SEARCH);
                        module.hit(SEARCH);
                    }
                    return result;
                }, "android.os.Bundle");
    }

    /** Cancel the two refresh triggers that keep re-rendering the home recommendation feed. */
    private static void installHomeRefresh(Entry module) {
        UiFeatures.register(REFRESH,
                "com.tencent.qqmusic.abtest.abtester.RecommendCrossDayRefreshABTester",
                "isCrossDayRefreshEnabled", boolean.class, c -> {
                    Object result = c.proceed();
                    if (Boolean.TRUE.equals(result) && on(module, REFRESH)) {
                        module.entered(REFRESH);
                        module.hit(REFRESH);
                        return false;
                    }
                    return result;
                });
        UiFeatures.register(REFRESH,
                "com.tencent.qqmusic.fragment.mainpage.MainDesktopFragment", "switch2RecTab", void.class,
                c -> {
                    if (on(module, REFRESH) && Boolean.TRUE.equals(c.getArg(0))) {
                        module.entered(REFRESH);
                        module.hit(REFRESH);
                        return c.proceed(new Object[]{false});
                    }
                    return c.proceed();
                }, "boolean");
    }

    /** Long-press an ExpandableTextView (comments / album intro) to copy or share its text. */
    private static void installCopyEnhance(Entry module) {
        UiFeatures.register(COPY,
                "com.tencent.expandabletextview.ExpandableTextView", "onTouchEvent", boolean.class,
                c -> {
                    Object result = c.proceed();
                    if (!on(module, COPY)) return result;
                    if (!(c.getThisObject() instanceof TextView view) || view.getTag(COPY_TAG) != null) {
                        return result;
                    }
                    view.setTag(COPY_TAG, Boolean.TRUE);
                    view.setOnLongClickListener(v -> showCopy(module, view));
                    return result;
                }, "android.view.MotionEvent");
    }

    private static boolean showCopy(Entry module, TextView view) {
        try {
            CharSequence text = fullText(view);
            String value = text == null ? "" : text.toString();
            if (value.trim().isEmpty()) return false;
            Context activity = activityOf(view.getContext());
            final Context context = activity == null ? view.getContext() : activity;
            final String payload = value;
            AlertDialog dialog = new AlertDialog.Builder(context)
                    .setTitle("自由复制")
                    .setMessage(value)
                    .setPositiveButton("复制", (d, w) -> copy(context, payload))
                    .setNeutralButton("分享", (d, w) -> share(context, payload))
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
            TextView message = dialog.findViewById(android.R.id.message);
            if (message != null) message.setTextIsSelectable(true);
            module.entered(COPY);
            module.hit(COPY);
            return true;
        } catch (Throwable error) {
            module.warning(COPY, "copy dialog", error);
            return false;
        }
    }

    /** The longest CharSequence field an ExpandableTextView keeps, falling back to its label. */
    private static CharSequence fullText(TextView view) {
        CharSequence best = view.getText();
        for (Class<?> type = view.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.getType() != CharSequence.class) continue;
                try {
                    field.setAccessible(true);
                    Object value = field.get(view);
                    if (value instanceof CharSequence candidate
                            && (best == null || candidate.length() > best.length())) best = candidate;
                } catch (Throwable ignored) {
                    // A missing field only reduces the copied text, never blocks the dialog.
                }
            }
        }
        return best;
    }

    private static void copy(Context context, String text) {
        try {
            ClipboardManager manager = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            manager.setPrimaryClip(ClipData.newPlainText("U音助手", text));
            Toast.makeText(context, "已复制", Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
            // Clipboard access can be denied on odd contexts; the dialog remains usable.
        }
    }

    private static void share(Context context, String text) {
        try {
            Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
            Intent chooser = Intent.createChooser(send, "分享文本");
            if (!(context instanceof Activity)) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(chooser);
        } catch (Throwable ignored) {
            // No share target; the copy action is still available.
        }
    }

    private static Context activityOf(Context context) {
        Context current = context;
        while (current instanceof ContextWrapper && !(current instanceof Activity)) {
            Context next = ((ContextWrapper) current).getBaseContext();
            if (next == current) return null;
            current = next;
        }
        return current instanceof Activity ? current : null;
    }

    /**
     * Keep the host's "use QQ Music lock screen" preference off.
     *
     * <p>The preference belongs to the host's {@code qqmusicplayer} store, so the hook only
     * rewrites that one key. Other preferences in the same process pass through untouched.
     */
    private static void installLockScreen(Entry module) {
        Context context = module.appContext();
        if (context != null) {
            try {
                SharedPreferences host = context.getSharedPreferences("qqmusicplayer", Context.MODE_MULTI_PROCESS);
                if (host.getBoolean("enableLockScreen", false)) {
                    host.edit().putBoolean("enableLockScreen", false).apply();
                }
            } catch (Throwable ignored) {
                // Reset is best-effort; the read hook still forces the off branch.
            }
        }
        UiFeatures.register(LOCK, "android.app.SharedPreferencesImpl", "getBoolean", boolean.class, c -> {
            Object result = c.proceed();
            if (on(module, LOCK) && "enableLockScreen".equals(c.getArg(0)) && isHostPrefs(c.getThisObject())) {
                module.entered(LOCK);
                module.hit(LOCK);
                return false;
            }
            return result;
        }, "java.lang.String", "boolean");
        UiFeatures.register(LOCK, "android.app.SharedPreferencesImpl$EditorImpl", "putBoolean", void.class, c -> {
            if (on(module, LOCK) && "enableLockScreen".equals(c.getArg(0)) && Boolean.TRUE.equals(c.getArg(1))
                    && isHostPrefs(c.getThisObject())) {
                module.entered(LOCK);
                module.hit(LOCK);
                return c.proceed(new Object[]{"enableLockScreen", false});
            }
            return c.proceed();
        }, "java.lang.String", "boolean");
    }

    private static boolean isHostPrefs(Object target) {
        Object current = target;
        for (int depth = 0; depth < 3 && current != null; depth++) {
            for (Field field : current.getClass().getDeclaredFields()) {
                if (field.getType() != File.class) continue;
                try {
                    field.setAccessible(true);
                    if (field.get(current) instanceof File file) {
                        return "qqmusicplayer.xml".equals(file.getName());
                    }
                } catch (Throwable ignored) {
                    // Try the next field / enclosing preferences object.
                }
            }
            Object parent = null;
            for (Field field : current.getClass().getDeclaredFields()) {
                if (!"android.app.SharedPreferencesImpl".equals(field.getType().getName())) continue;
                try {
                    field.setAccessible(true);
                    parent = field.get(current);
                } catch (Throwable ignored) {
                    // No accessible back-reference; stop walking.
                }
            }
            current = parent;
        }
        return false;
    }

    private static boolean on(Entry module, String key) {
        try {
            Context context = module.appContext();
            if (context == null) return defaultOn(key);
            return module.preferences(context).getBoolean(key, defaultOn(key));
        } catch (Throwable ignored) {
            return defaultOn(key);
        }
    }

    private static boolean defaultOn(String key) {
        return !(COPY.equals(key) || REFRESH.equals(key));
    }
}
