package io.github.daqinshihuang.umusic;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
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
    private static final String LOCK = "disable_lock_screen";
    private static final int COPY_TAG = 0x55_4D_02;
    private static ClassLoader hostLoader;

    private QmHelperFeatures() {}

    static void install(Entry module, ClassLoader loader) {
        hostLoader = loader;
        installHomeRefresh(module);
        installCopyEnhance(module);
        installLockScreen(module);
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
                    if (!on(module, COPY) || !(c.getThisObject() instanceof TextView view)) return result;
                    // Album pages render text this widget only partially delivers: the host
                    // consumes the DOWN event and the long press never arrives, so the touch
                    // is claimed back before the listener can fire.
                    if (Boolean.FALSE.equals(result) && c.getArg(0) instanceof MotionEvent motion
                            && motion.getActionMasked() == MotionEvent.ACTION_DOWN
                            && albumTexts.containsKey(view)) {
                        return true;
                    }
                    if (view.getTag(COPY_TAG) != null) return result;
                    view.setTag(COPY_TAG, Boolean.TRUE);
                    view.setOnLongClickListener(v -> showCopy(module, view, null));
                    return result;
                }, "android.view.MotionEvent");
        installAlbumCopy(module);
    }

    /** Instances wired for album copy; used to reclaim the long press they consume. */
    private static final java.util.Map<TextView, Boolean> albumTexts =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /**
     * Album pages keep their own copyable text outside the comment list.
     *
     * <p>All three anchors are spelled-out class, method and field names, so they survive the
     * host's obfuscation pass. A page that renames one of them simply loses that surface.
     */
    private static void installAlbumCopy(Entry module) {
        hookAlbumText(module, "com.tencent.qqmusic.albumdetail.ui.viewholders.AlbumV2IntroduceViewHolder",
                "onHolderCreated", new Class<?>[]{View.class}, "lastTextContent", "tvAlbumDetail");
        hookAlbumText(module, "com.tencent.qqmusic.albumdetail.ui.view.AlbumIntroduceActionSheet",
                "onCreate", new Class<?>[]{Bundle.class}, null, "introduceTextView", "recommendTextView");
        hookAlbumText(module, "com.tencent.qqmusic.albumdetail.ui.AlbumDetailMoreFragment",
                "createView", new Class<?>[]{LayoutInflater.class, ViewGroup.class, Bundle.class},
                null, new String[0]);
    }

    /**
     * @param contentField full-text field on the holder, when it keeps one
     * @param textFields   named TextViews; empty means every ExpandableTextView field
     */
    private static void hookAlbumText(Entry module, String owner, String name, Class<?>[] args,
                                      String contentField, String... textFields) {
        ClassLoader loader = hostLoader;
        if (loader == null) return;
        try {
            Class<?> type = Class.forName(owner, false, loader);
            Method method = type.getDeclaredMethod(name, args);
            method.setAccessible(true);
            Field content = contentField == null ? null : declaredField(type, contentField);
            java.util.List<Field> texts = new java.util.ArrayList<>();
            if (textFields.length == 0) {
                for (Field field : type.getDeclaredFields()) {
                    if (!Modifier.isStatic(field.getModifiers())
                            && "com.tencent.expandabletextview.ExpandableTextView".equals(field.getType().getName())) {
                        texts.add(field);
                    }
                }
            } else {
                for (String textField : textFields) {
                    Field field = declaredField(type, textField);
                    if (field != null) texts.add(field);
                }
            }
            if (texts.isEmpty()) return;
            UiFeatures.bind(COPY, method, chain -> {
                Object result = chain.proceed();
                if (!on(module, COPY)) return result;
                for (Field field : texts) {
                    try {
                        field.setAccessible(true);
                        if (field.get(chain.getThisObject()) instanceof TextView view) {
                            bindAlbumText(module, view, chain.getThisObject(), content);
                        }
                    } catch (Throwable ignored) {
                        // A missing field only drops that label.
                    }
                }
                return result;
            });
        } catch (Throwable error) {
            // The anchor belongs to a page this build may not carry.
        }
    }

    private static Field declaredField(Class<?> owner, String name) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException | RuntimeException ignored) {
            return null;
        }
    }

    private static void bindAlbumText(Entry module, TextView view, Object holder, Field content) {
        if (view == null || view.getTag(COPY_TAG) != null) return;
        view.setTag(COPY_TAG, Boolean.TRUE);
        albumTexts.put(view, Boolean.TRUE);
        view.setOnLongClickListener(v -> showCopy(module, view, albumContent(holder, content)));
    }

    /** The holder's unabridged text, when it keeps one apart from the rendered label. */
    private static CharSequence albumContent(Object holder, Field content) {
        if (holder == null || content == null) return null;
        try {
            Object value = content.get(holder);
            return value instanceof CharSequence text && text.length() > 0 ? text : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean showCopy(Entry module, TextView view, CharSequence preferred) {
        try {
            if (!on(module, COPY)) return false;
            CharSequence text = preferred != null ? preferred : fullText(view);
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
        return Entry.defaultOn(key);
    }
}
