#!/usr/bin/env python3
"""Runs the player and cloud promotion hooks against minimal host contracts."""
import pathlib
import subprocess
import tempfile

ROOT = pathlib.Path(__file__).resolve().parent.parent
baseline = ROOT / 'tools/test_ui_daily.py'
scope = {'__file__': str(baseline)}
exec(compile(baseline.read_text().split('\nwith tempfile.TemporaryDirectory(', 1)[0], str(baseline), 'exec'), scope)
files, src = scope['files'], scope['src']
files.pop('io/github/daqinshihuang/umusic/UiDailyTest.java')
src('io.github.daqinshihuang.umusic.HostDb', '''package io.github.daqinshihuang.umusic;
import java.util.*;
final class HostDb {
    static class Record {
        String versionName;
        Map<String, String> hooks = new HashMap<>();
        Target target(String role) { return Target.decode(hooks.get(role)); }
    }
    static class Target {
        String owner, method;
        String[] params = new String[0];
        boolean classOnly() { return method == null || method.isEmpty(); }
        static Target decode(String value) {
            if (value == null) return null;
            Target target = new Target();
            int hash = value.indexOf('#');
            if (hash < 0) { target.owner = value.replace('/', '.'); target.method = ""; return target; }
            target.owner = value.substring(0, hash).replace('/', '.');
            String rest = value.substring(hash + 1);
            int open = rest.indexOf('(');
            if (open < 0) { target.method = rest; return target; }
            int close = rest.lastIndexOf(')');
            target.method = rest.substring(0, open);
            String inside = rest.substring(open + 1, close < open ? rest.length() : close).replace('/', '.');
            target.params = inside.isEmpty() ? new String[0] : inside.split(",");
            return target;
        }
    }
}''')

src('com.tencent.qqmusic.business.playernew.view.bi', 'package com.tencent.qqmusic.business.playernew.view; public class bi {}')
src('com.tme.qqmusic.knative.data.KuiklyRouterInfo', 'package com.tme.qqmusic.knative.data; public class KuiklyRouterInfo {}')
src('com.tencent.qqmusic.business.playernew.view.cj', '''package com.tencent.qqmusic.business.playernew.view;
import android.view.View;
import com.tme.qqmusic.knative.data.KuiklyRouterInfo;
public class cj {
    public static int reminders;
    public void n2(bi host, String type, View a, View b, View c, View d, KuiklyRouterInfo router) {
        reminders++;
    }
}''')
src('com.tencent.qqmusic.business.ad.freemode.x1', '''package com.tencent.qqmusic.business.ad.freemode;
public class x1 {
    public static int dialogs;
    public void f0() { dialogs++; }
}''')
src('com.tencent.qqmusic.fragment.jump.k', '''package com.tencent.qqmusic.fragment.jump;
public class k {
    public static int jumps;
    public void H(android.content.Context context, String route) { jumps++; }
}''')
src('io.github.daqinshihuang.umusic.PromoTest', '''package io.github.daqinshihuang.umusic;
import com.tencent.qqmusic.business.ad.freemode.x1;
import com.tencent.qqmusic.business.playernew.view.bi;
import com.tencent.qqmusic.business.playernew.view.cj;
import com.tencent.qqmusic.fragment.jump.k;
import com.tme.qqmusic.knative.data.KuiklyRouterInfo;
import java.lang.reflect.Method;
public class PromoTest {
    static void check(boolean value, String description) {
        if (!value) throw new AssertionError(description);
    }
    static Object call(Object owner, String name, Class<?>[] types, Object... arguments) throws Exception {
        Method method = owner.getClass().getDeclaredMethod(name, types);
        return Entry.call(owner, owner.getClass(), name, types, arguments, values -> method.invoke(owner, values));
    }
    public static void main(String[] args) throws Exception {
        Entry module = new Entry();
        ClassLoader loader = PromoTest.class.getClassLoader();
        UiFeatures.install(module, loader);
        HostDb.Record record = new HostDb.Record();
        record.hooks.put("vip.weak_reminder",
                "com.tencent.qqmusic.business.playernew.view.cj#n2(com.tencent.qqmusic.business.playernew.view.bi,java.lang.String,android.view.View,android.view.View,android.view.View,android.view.View,com.tme.qqmusic.knative.data.KuiklyRouterInfo)");
        record.hooks.put("ad.green_trial_dialog", "com.tencent.qqmusic.business.ad.freemode.x1#f0()");
        record.hooks.put("ad.free_listen_route", "com.tencent.qqmusic.fragment.jump.k#H(android.content.Context,java.lang.String)");
        PromoFeatures.installResolved(module, record, loader);

        cj player = new cj();
        Class<?>[] reminderTypes = {bi.class, String.class, android.view.View.class,
                android.view.View.class, android.view.View.class, android.view.View.class, KuiklyRouterInfo.class};
        android.view.View view = new android.view.View();
        call(player, "n2", reminderTypes, new bi(), "text", view, view, view, view, new KuiklyRouterInfo());
        check(cj.reminders == 0, "player membership reminder is skipped");
        check(module.hits.get("hide_vip_weak_reminder") == 1, "reminder hits are counted");
        module.toggles.put("hide_vip_weak_reminder", false);
        call(player, "n2", reminderTypes, new bi(), "text", view, view, view, view, new KuiklyRouterInfo());
        check(cj.reminders == 1, "switching the reminder off restores it");
        module.toggles.put("hide_vip_weak_reminder", true);

        x1 trial = new x1();
        call(trial, "f0", new Class<?>[0]);
        check(x1.dialogs == 0, "green-trial dialog is skipped");
        module.toggles.put("block_promo_dialogs", false);
        call(trial, "f0", new Class<?>[0]);
        check(x1.dialogs == 1, "switching the promo dialog off restores it");
        module.toggles.put("block_promo_dialogs", true);

        k jump = new k();
        Class<?>[] jumpTypes = {android.content.Context.class, String.class};
        call(jump, "H", jumpTypes, new android.content.Context(), "mqq://qqmusic/dialog_advip_countdown?scene=1");
        check(k.jumps == 0, "free-listen promo route is skipped");
        call(jump, "H", jumpTypes, new android.content.Context(), "mqq://qqmusic/album?id=1");
        check(k.jumps == 1, "other routes keep working");
        module.toggles.put("block_promo_dialogs", false);
        call(jump, "H", jumpTypes, new android.content.Context(), "mqq://qqmusic/dialog_advip_countdown?scene=1");
        check(k.jumps == 2, "switching the promo dialogs off restores the route");
        System.out.println("PASS: player reminder, green-trial dialog and promo route follow their switches");
    }
}''')

with tempfile.TemporaryDirectory(prefix='umusic-promo-') as directory:
    work = pathlib.Path(directory)
    for name in ('UiFeatures', 'PromoFeatures'):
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
    subprocess.run(['java', '-cp', str(classes), 'io.github.daqinshihuang.umusic.PromoTest'], check=True)
