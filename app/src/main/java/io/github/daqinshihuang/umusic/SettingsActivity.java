package io.github.daqinshihuang.umusic;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Launcher console for the module: log pages plus version and update entry points.
 *
 * <p>The module still injects its settings into QQ Music. This Activity is deliberately
 * dependency-free so it can live in the same hand-built APK as the hooks.
 */
public final class SettingsActivity extends Activity {
    private static final String SOURCE = "https://github.com/Daqinshihuang/UMusic";
    private static final String LATEST = SOURCE + "/releases/latest";
    /** Verified range documented in README.md; other versions fall back to dynamic scanning. */
    private static final String QQ_RANGE = "20.9.8.8～21.0.6.8（versionCode 7608～7808）";
    private static final int HEADER = Color.rgb(12, 71, 58);
    private static final int ACCENT = Color.rgb(37, 212, 161);
    private static final int PAGE = Color.rgb(246, 248, 247);
    private static final int TEXT = Color.rgb(28, 36, 33);
    private static final int MUTED = Color.rgb(112, 124, 119);
    private static final int RUN = 0, ERROR = 1, CAPTURE = 2, ABOUT = 3;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private int page = RUN;
    private String category = LogStore.RUN;
    private TextView logView;
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            if (logView == null) return;
            logView.setText(content(category));
            handler.postDelayed(this, 2000);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setStatusBarColor(HEADER);
        home();
        if (getActionBar() != null) getActionBar().hide();
    }

    @Override protected void onResume() {
        super.onResume();
        if (logView != null) {
            handler.removeCallbacks(refresh);
            handler.post(refresh);
        }
    }

    @Override protected void onPause() {
        super.onPause();
        handler.removeCallbacks(refresh);
    }

    @Override public void onBackPressed() {
        if (page == ABOUT || logView != null) {
            home();
        } else {
            super.onBackPressed();
        }
    }

    private void home() {
        page = RUN;
        logView = null;
        handler.removeCallbacks(refresh);
        LinearLayout root = column();
        root.addView(header("U音助手", "版本 " + versionText(), null));

        LinearLayout body = column();
        body.setPadding(dp(18), dp(18), dp(18), dp(24));

        LinearLayout summary = card();
        summary.addView(label("日志概览", 15, TEXT, true));
        summary.addView(label("运行 " + LogStore.count(this, LogStore.RUN)
                + " 条 · 异常 " + LogStore.count(this, LogStore.ERROR)
                + " 条 · 抓包 " + LogStore.count(this, LogStore.CAPTURE) + " 条", 13, MUTED, false));
        summary.addView(label("日志由模块在 QQ 音乐进程内写入，启动宿主并触发功能后才会产生。", 12, MUTED, false));
        body.addView(summary);

        boolean running = LogStore.count(this, LogStore.RUN) + LogStore.count(this, LogStore.ERROR) > 0;
        LinearLayout state = card();
        state.addView(label(running ? "模块状态：已检测到运行记录" : "模块状态：尚未检测到运行记录",
                15, running ? HEADER : Color.rgb(176, 64, 32), true));
        state.addView(label("宿主适配记录：" + hostVersions(), 12, MUTED, false));
        state.addView(label(running
                ? "在 QQ 音乐中打开「我的 → 更多 → U音设置」可调整功能开关。"
                : "请先在框架中启用本模块并勾选 QQ 音乐作用域，强制停止宿主后重新打开；"
                + "启动时应出现「U音助手已加载」提示。若仍为空，说明模块没有被框架加载。",
                12, MUTED, false));
        body.addView(state);

        body.addView(primary("打开 QQ 音乐", this::openHost));
        body.addView(entry("复制诊断信息", "版本、日志计数与适配记录", this::copyDiagnostics));

        body.addView(entry("运行记录", "模块加载、功能注册与拦截记录", () -> openLog(RUN, LogStore.RUN)));
        body.addView(entry("异常记录", "Hook 失败、未捕获异常与堆栈", () -> openLog(ERROR, LogStore.ERROR)));
        body.addView(entry("抓包记录", "模块发起的签到与其他 CGI 回执", () -> openLog(CAPTURE, LogStore.CAPTURE)));
        body.addView(entry("关于", "版本信息与最新版本下载", this::about));

        body.addView(label("入口：QQ 音乐 → 我的 → 右上角更多 → 设置下方「U音设置」", 12, MUTED, false));
        root.addView(scroll(body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
    }

    private void openLog(int kind, String name) {
        page = kind;
        category = name;
        logView = new TextView(this);
        logView.setTextColor(TEXT);
        logView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        logView.setTypeface(Typeface.MONOSPACE);
        logView.setTextIsSelectable(true);
        logView.setPadding(dp(16), dp(12), dp(16), dp(24));
        logView.setText(content(name));

        LinearLayout root = column();
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(HEADER);
        bar.setPadding(dp(10), dp(10), dp(10), dp(10));
        bar.addView(action("‹ 返回", this::home));
        TextView title = label(LogStore.title(name), 17, Color.WHITE, true);
        title.setPadding(dp(8), 0, 0, 0);
        bar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        bar.addView(action("刷新", () -> logView.setText(content(name))));
        bar.addView(action("清空", () -> {
            LogStore.clear(this, name);
            logView.setText(content(name));
            Toast.makeText(this, "已清空", Toast.LENGTH_SHORT).show();
        }));
        root.addView(bar);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.WHITE);
        scroll.addView(logView);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
        handler.removeCallbacks(refresh);
        handler.postDelayed(refresh, 1000);
    }

    private void about() {
        page = ABOUT;
        logView = null;
        handler.removeCallbacks(refresh);
        LinearLayout root = column();
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(HEADER);
        bar.setPadding(dp(10), dp(10), dp(10), dp(10));
        bar.addView(action("‹ 返回", this::home));
        TextView title = label("关于", 17, Color.WHITE, true);
        title.setPadding(dp(8), 0, 0, 0);
        bar.addView(title);
        root.addView(bar);

        LinearLayout body = column();
        body.setPadding(dp(18), dp(18), dp(18), dp(24));
        LinearLayout info = card();
        info.addView(label("U音助手", 20, TEXT, true));
        info.addView(label("版本 " + versionText(), 14, MUTED, false));
        info.addView(label("包名 " + getPackageName(), 13, MUTED, false));
        info.addView(label("作用域 com.tencent.qqmusic", 13, MUTED, false));
        info.addView(label("基于 libxposed API 102 与传统 Xposed API 82～93 双入口。", 13, MUTED, false));
        body.addView(info);

        body.addView(primary("下载最新版本", () -> open(LATEST)));
        body.addView(entry("查看源码", SOURCE, () -> open(SOURCE)));
        body.addView(label("本模块免费开源。请从本仓库或模块商店获取安装包，不要使用来源不明的闭源修改版。", 12, MUTED, false));

        root.addView(scroll(body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
    }

    private String versionText() {
        try {
            android.content.pm.PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            return info.versionName + " (" + info.versionCode + ")";
        } catch (Throwable ignored) {
            return BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + ")";
        }
    }

    private String hostVersions() {
        try {
            String[] names = getAssets().list("hostdb");
            if (names == null || names.length == 0) return "内置快照";
            java.util.Arrays.sort(names);
            StringBuilder text = new StringBuilder();
            for (String name : names) {
                String version = name.endsWith(".json") ? name.substring(0, name.length() - 5) : name;
                if (text.length() > 0) text.append(" / ");
                text.append(version);
            }
            return text.toString();
        } catch (Throwable ignored) {
            return "内置快照";
        }
    }

    private void openHost() {
        Intent intent = getPackageManager().getLaunchIntentForPackage("com.tencent.qqmusic");
        if (intent == null) {
            Toast.makeText(this, "未安装 QQ 音乐", Toast.LENGTH_SHORT).show();
            return;
        }
        startActivity(intent);
    }

    private void copyDiagnostics() {
        String text = "U音助手 " + versionText()
                + "\n宿主记录：" + hostVersions()
                + "\n运行 " + LogStore.count(this, LogStore.RUN)
                + " / 异常 " + LogStore.count(this, LogStore.ERROR)
                + " / 抓包 " + LogStore.count(this, LogStore.CAPTURE);
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (clipboard != null) clipboard.setPrimaryClip(ClipData.newPlainText("U音助手诊断", text));
        Toast.makeText(this, "诊断信息已复制", Toast.LENGTH_SHORT).show();
    }

    private String content(String name) {
        String text = LogStore.read(this, name);
        if (text.length() > 200_000) text = "…（仅显示最近 200 KB）\n" + text.substring(text.length() - 200_000);
        return text.isEmpty()
                ? "暂无记录。\n\n先在 QQ 音乐中启用本模块并触发对应功能，再回到这里刷新。"
                : text;
    }

    private void open(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable error) {
            Toast.makeText(this, "没有可用浏览器，请手动访问：" + url, Toast.LENGTH_LONG).show();
        }
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(PAGE);
        return layout;
    }

    private ScrollView scroll(View content) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(content);
        return scroll;
    }

    private View header(String title, String subtitle, Runnable back) {
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setBackgroundColor(HEADER);
        head.setPadding(dp(20), dp(26), dp(20), dp(22));
        head.addView(label(title, 24, Color.WHITE, true));
        head.addView(label(subtitle, 13, Color.rgb(198, 232, 221), false));
        head.addView(label("适配 QQ 音乐 " + QQ_RANGE, 12, Color.rgb(198, 232, 221), false));
        return head;
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setLineSpacing(dp(4), 1f);
        view.setPadding(0, dp(3), 0, dp(3));
        return view;
    }

    private TextView action(String text, Runnable click) {
        TextView view = label(text, 14, Color.WHITE, false);
        view.setPadding(dp(10), dp(8), dp(10), dp(8));
        view.setOnClickListener(v -> click.run());
        return view;
    }

    private LinearLayout card() {
        LinearLayout layout = column();
        layout.setBackground(rounded(Color.WHITE, 14));
        layout.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(12);
        layout.setLayoutParams(params);
        return layout;
    }

    private View entry(String title, String subtitle, Runnable click) {
        LinearLayout layout = card();
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        layout.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout texts = column();
        texts.setBackgroundColor(Color.TRANSPARENT);
        texts.addView(label(title, 16, TEXT, true));
        texts.addView(label(subtitle, 12, MUTED, false));
        layout.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        layout.addView(label("›", 24, ACCENT, true));
        layout.setOnClickListener(v -> click.run());
        return layout;
    }

    private View primary(String text, Runnable click) {
        TextView view = label(text, 16, Color.WHITE, true);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(16), dp(15), dp(16), dp(15));
        view.setBackground(rounded(HEADER, 14));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(12);
        view.setLayoutParams(params);
        view.setOnClickListener(v -> click.run());
        return view;
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
