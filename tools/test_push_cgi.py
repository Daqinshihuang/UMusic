#!/usr/bin/env python3
"""Runs the push and CGI feature hooks against minimal host contracts."""
import pathlib
import subprocess
import tempfile

ROOT = pathlib.Path(__file__).resolve().parent.parent
baseline = ROOT / 'tools/test_ui_daily.py'
scope = {'__file__': str(baseline)}
exec(compile(baseline.read_text().split('\nwith tempfile.TemporaryDirectory(', 1)[0], str(baseline), 'exec'), scope)
files, src = scope['files'], scope['src']
files.pop('io/github/daqinshihuang/umusic/UiDailyTest.java')

src('android.app.Notification', 'package android.app; public class Notification {}')
src('com.google.gson.JsonArray', '''package com.google.gson;
import java.util.ArrayList;
import java.util.List;
public class JsonArray {
    public final List<Object> items = new ArrayList<>();
    public int size() { return items.size(); }
}''')
src('com.google.gson.JsonObject', '''package com.google.gson;
import java.util.HashMap;
import java.util.Map;
public class JsonObject {
    public final Map<String, Object> values = new HashMap<>();
    public Object get(String key) { return values.get(key); }
    public JsonObject getAsJsonObject() { return this; }
    public void remove(String key) { values.remove(key); }
    public boolean has(String key) { return values.containsKey(key); }
}''')
src('com.tencent.qqmusiccommon.cgi.response.ModuleResp', 'package com.tencent.qqmusiccommon.cgi.response; public class ModuleResp {}')
src('com.tencent.qqmusiccommon.cgi.converter.base.c', 'package com.tencent.qqmusiccommon.cgi.converter.base; public class c {}')
src('com.tencent.qqmusiccommon.cgi.response.parser.a', '''package com.tencent.qqmusiccommon.cgi.response.parser;
import com.google.gson.JsonObject;
public class a {
    public int parsed;
    public void d(com.tencent.qqmusiccommon.cgi.response.ModuleResp module, String path,
                  JsonObject body, com.tencent.qqmusiccommon.cgi.converter.base.c converter) {
        parsed++;
    }
}''')
src('com.tencent.qqmusic.business.ad.freemode.push.RenamedPush', '''package com.tencent.qqmusic.business.ad.freemode.push;
public class RenamedPush {
    public static int allSongs, freeMode;
    public void q() { allSongs++; }
    public void r() { freeMode++; }
}''')
src('com.tencent.qqmusic.business.ad.carAd.RenamedCar', '''package com.tencent.qqmusic.business.ad.carAd;
public class RenamedCar {
    public static int sent;
    public void m(android.content.Context context, android.app.Notification notification) { sent++; }
}''')
src('io.github.daqinshihuang.umusic.PushCgiTest', '''package io.github.daqinshihuang.umusic;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.tencent.qqmusic.business.ad.freemode.push.RenamedPush;
import com.tencent.qqmusic.business.ad.carAd.RenamedCar;
import com.tencent.qqmusiccommon.cgi.response.parser.a;
import java.lang.reflect.Method;
public class PushCgiTest {
    static void check(boolean value, String description) {
        if (!value) throw new AssertionError(description);
    }
    static Object call(Object owner, String name, Class<?>[] types, Object... arguments) throws Exception {
        Method method = owner.getClass().getDeclaredMethod(name, types);
        return Entry.call(owner, owner.getClass(), name, types, arguments, values -> method.invoke(owner, values));
    }
    public static void main(String[] args) throws Exception {
        Entry module = new Entry();
        ClassLoader loader = PushCgiTest.class.getClassLoader();
        UiFeatures.install(module, loader);
        HostDb.Record record = new HostDb.Record();
        record.hooks.put("push.all_songs", "com.tencent.qqmusic.business.ad.freemode.push.RenamedPush#q");
        record.hooks.put("push.free_mode", "com.tencent.qqmusic.business.ad.freemode.push.RenamedPush#r");
        record.hooks.put("push.car_ad", "com.tencent.qqmusic.business.ad.carAd.RenamedCar#m");
        record.hooks.put("cgi.response", "com.tencent.qqmusiccommon.cgi.response.parser.a#d");
        PushFeatures.installResolved(module, record, loader);
        CgiFeatures.installResolved(module, record, loader);

        RenamedPush push = new RenamedPush();
        call(push, "q", new Class<?>[0]);
        call(push, "r", new Class<?>[0]);
        check(RenamedPush.allSongs == 0 && RenamedPush.freeMode == 0, "promotional push builders are skipped");
        check(module.hits.get("block_promotional_push") == 2, "push hits are counted");
        module.toggles.put("block_promotional_push", false);
        call(push, "q", new Class<?>[0]);
        check(RenamedPush.allSongs == 1, "switching the feature off restores the builder");
        module.toggles.put("block_promotional_push", true);

        RenamedCar car = new RenamedCar();
        Class<?>[] carTypes = {android.content.Context.class, android.app.Notification.class};
        call(car, "m", carTypes, new android.content.Context(), new android.app.Notification());
        check(RenamedCar.sent == 0, "car-ad notification is skipped");
        module.toggles.put("block_promotional_push", false);
        call(car, "m", carTypes, new android.content.Context(), new android.app.Notification());
        check(RenamedCar.sent == 1, "car-ad notification returns when the switch is off");
        module.toggles.put("block_promotional_push", true);

        a parser = new a();
        Class<?>[] cgiTypes = {Class.forName("com.tencent.qqmusiccommon.cgi.response.ModuleResp"),
                String.class, JsonObject.class,
                Class.forName("com.tencent.qqmusiccommon.cgi.converter.base.c")};
        JsonArray banners = new JsonArray();
        banners.items.add("banner");
        JsonObject data = new JsonObject();
        data.values.put("Banners", banners);
        JsonObject root = new JsonObject();
        root.values.put("notice", data);
        call(parser, "d", cgiTypes, null, "notice", root, null);
        check(parser.parsed == 1 && !data.has("Banners"), "comment banners are dropped before parsing");
        check(module.hits.get("block_comment_banners") == 1, "comment banner hits are counted");

        JsonObject other = new JsonObject();
        other.values.put("RecItems", banners);
        JsonObject otherRoot = new JsonObject();
        otherRoot.values.put("recommend", other);
        call(parser, "d", cgiTypes, null, "recommend", otherRoot, null);
        check(other.has("RecItems"), "other CGI paths are untouched");

        JsonObject kept = new JsonObject();
        JsonArray keptBanners = new JsonArray();
        keptBanners.items.add("banner");
        kept.values.put("Banners", keptBanners);
        JsonObject keptRoot = new JsonObject();
        keptRoot.values.put("notice", kept);
        module.toggles.put("block_comment_banners", false);
        call(parser, "d", cgiTypes, null, "notice", keptRoot, null);
        check(kept.has("Banners"), "switching the feature off restores the response");
        System.out.println("PASS: promotional push, car-ad notification and comment banners follow their switches");
    }
}''')

with tempfile.TemporaryDirectory(prefix='umusic-push-cgi-') as directory:
    work = pathlib.Path(directory)
    for name in ('UiFeatures', 'PushFeatures', 'CgiFeatures'):
        relative = f'io/github/daqinshihuang/umusic/{name}.java'
        files[relative] = (ROOT / 'app/src/main/java' / relative).read_text()
    for name, text in files.items():
        path = work / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text)
    classes = work / 'classes'
    result = subprocess.run(['javac', '-encoding', 'UTF-8', '-d', str(classes)]
                            + [str(p) for p in work.rglob('*.java')], capture_output=True, text=True)
    if result.returncode:
        raise SystemExit(result.stderr)
    subprocess.run(['java', '-cp', str(classes), 'io.github.daqinshihuang.umusic.PushCgiTest'], check=True)
