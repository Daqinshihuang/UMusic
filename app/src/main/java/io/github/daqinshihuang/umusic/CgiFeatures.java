package io.github.daqinshihuang.umusic;

import io.github.libxposed.api.XposedInterface;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

/**
 * Rewrites the CGI responses that carry comment banners.
 *
 * <p>Every response passes through one parser. The comment page's banners arrive under the
 * {@code notice} path, so the parser's own body is left untouched and only that one list is
 * dropped. Field access uses Gson's public API, so a host that moves the model classes around
 * keeps working as long as the response shape does.
 */
final class CgiFeatures {
    private static final String FEATURE = "block_comment_banners";
    private static final String NOTICE = "notice";
    private static final String BANNERS = "Banners";
    private static final Set<Method> installed = new HashSet<>();

    private CgiFeatures() {}

    static void installResolved(Entry module, HostDb.Record record, ClassLoader loader) {
        HostDb.Target target = HostDb.Target.decode(record.hooks.get("cgi.response"));
        if (target == null || target.classOnly()) return;
        try {
            Method parser = parser(Class.forName(target.owner, false, loader), target.method);
            if (parser == null || !installed.add(parser)) return;
            if (!UiFeatures.bind(FEATURE, parser, chain -> filter(module, chain))) {
                installed.remove(parser);
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            // This host build does not expose the response parser this record describes.
        }
    }

    /** The parser takes (module, path, body, converter); the path and body are what we need. */
    private static Method parser(Class<?> type, String name) {
        for (Method method : type.getDeclaredMethods()) {
            Class<?>[] params = method.getParameterTypes();
            if (!method.getName().equals(name) || method.getReturnType() != void.class
                    || params.length < 3 || params[1] != String.class
                    || !"JsonObject".equals(params[2].getSimpleName())) continue;
            return method;
        }
        return null;
    }

    private static Object filter(Entry module, XposedInterface.Chain chain) throws Throwable {
        if (!module.enabled(FEATURE)) return chain.proceed();
        Object path = chain.getArg(1);
        Object body = chain.getArg(2);
        if (!NOTICE.equals(path) || body == null) return chain.proceed();
        try {
            Object section = call(body, "get", path);
            if (section == null) return chain.proceed();
            Object data = call(section, "getAsJsonObject");
            if (data == null) return chain.proceed();
            Object banners = call(data, "get", BANNERS);
            Object size = banners == null ? null : call(banners, "size");
            if (!(size instanceof Number) || ((Number) size).intValue() <= 0) return chain.proceed();
            call(data, "remove", BANNERS);
            module.entered(FEATURE);
            module.hit(FEATURE);
        } catch (ReflectiveOperationException ignored) {
            // A response that does not look like the known shape is passed through unchanged.
        }
        return chain.proceed();
    }

    private static Object call(Object target, String name, Object... args)
            throws ReflectiveOperationException {
        Class<?>[] types = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) types[i] = String.class;
        return target.getClass().getMethod(name, types).invoke(target, args);
    }
}
