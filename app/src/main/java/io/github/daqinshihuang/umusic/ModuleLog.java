package io.github.daqinshihuang.umusic;

import android.content.ContentValues;
import android.content.Context;
import android.util.Log;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Best-effort log bridge from the QQ Music process to the launcher UI.
 *
 * <p>The module cannot write another package's files directly, so entries are inserted into
 * {@link LogProvider}. Writes run on a daemon thread: a provider start or disk hiccup must
 * never stall a hook callback or host startup.
 */
final class ModuleLog {
    private static final String TAG = "UMusic";
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "umusic-log");
        thread.setDaemon(true);
        return thread;
    });
    private static volatile Context context;

    private ModuleLog() {}

    static void attach(Context host) {
        if (host != null) {
            try {
                context = host.getApplicationContext();
            } catch (Throwable ignored) {
                context = host;
            }
        }
    }

    static void run(String message) {
        send(LogStore.RUN, message);
    }

    static void capture(String message) {
        send(LogStore.CAPTURE, message);
    }

    static void error(String message, Throwable error) {
        StringBuilder text = new StringBuilder(message == null ? "异常" : message);
        if (error != null) {
            StringWriter buffer = new StringWriter();
            error.printStackTrace(new PrintWriter(buffer));
            String trace = buffer.toString();
            if (trace.length() > 4000) trace = trace.substring(0, 4000) + "...";
            text.append('\n').append(trace);
        }
        send(LogStore.ERROR, text.toString());
    }

    private static void send(String category, String message) {
        if (message == null) return;
        Context host = context;
        if (host == null) {
            Log.i(TAG, "[" + category + "] " + message);
            return;
        }
        try {
            IO.execute(() -> {
                try {
                    ContentValues values = new ContentValues();
                    values.put("category", category);
                    values.put("message", message);
                    host.getContentResolver().insert(LogStore.CONTENT_URI, values);
                } catch (Throwable error) {
                    Log.w(TAG, "log write failed", error);
                }
            });
        } catch (Throwable error) {
            Log.w(TAG, "log queue failed", error);
        }
    }
}
