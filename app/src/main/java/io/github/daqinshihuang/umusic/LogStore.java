package io.github.daqinshihuang.umusic;

import android.content.Context;
import android.net.Uri;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Append-only log files shared by the hooked host process and the launcher UI.
 *
 * <p>The module writes through {@link LogProvider}; the provider and the Activity run in the
 * module's own process and UID, so both can read the same files under {@code files/logs}.
 */
final class LogStore {
    static final String AUTHORITY = "io.github.daqinshihuang.umusic.logs";
    static final Uri CONTENT_URI = Uri.parse("content://" + AUTHORITY + "/log");
    static final String RUN = "run";
    static final String ERROR = "error";
    static final String CAPTURE = "capture";
    private static final long MAX_BYTES = 512 * 1024;

    private LogStore() {}

    static synchronized void append(Context context, String category, String message) {
        if (context == null || message == null) return;
        try {
            File file = file(context, category);
            if (file.length() > MAX_BYTES) {
                File older = new File(file.getParentFile(), file.getName() + ".1");
                older.delete();
                file.renameTo(older);
            }
            String line = "[" + new SimpleDateFormat("MM-dd HH:mm:ss", Locale.ROOT).format(new Date())
                    + "] " + message + "\n";
            try (FileOutputStream output = new FileOutputStream(file, true)) {
                output.write(line.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Throwable ignored) {
        }
    }

    static synchronized String read(Context context, String category) {
        try {
            File file = file(context, category);
            if (!file.isFile()) return "";
            long keep = Math.min(file.length(), MAX_BYTES);
            byte[] data = new byte[(int) keep];
            try (java.io.FileInputStream input = new java.io.FileInputStream(file)) {
                long skip = file.length() - keep;
                while (skip > 0) {
                    long skipped = input.skip(skip);
                    if (skipped <= 0) break;
                    skip -= skipped;
                }
                int offset = 0;
                while (offset < data.length) {
                    int read = input.read(data, offset, data.length - offset);
                    if (read < 0) break;
                    offset += read;
                }
            }
            return new String(data, StandardCharsets.UTF_8);
        } catch (Throwable ignored) {
            return "";
        }
    }

    static synchronized void clear(Context context, String category) {
        try {
            File file = file(context, category);
            new File(file.getParentFile(), file.getName() + ".1").delete();
            file.delete();
        } catch (Throwable ignored) {
        }
    }

    static int count(Context context, String category) {
        String text = read(context, category);
        if (text.isEmpty()) return 0;
        int lines = 1;
        for (int i = 0; i < text.length(); i++) if (text.charAt(i) == '\n') lines++;
        return lines;
    }

    static String title(String category) {
        if (ERROR.equals(category)) return "异常记录";
        if (CAPTURE.equals(category)) return "抓包记录";
        return "运行记录";
    }

    private static File file(Context context, String category) {
        String name = RUN;
        if (ERROR.equals(category)) name = ERROR;
        else if (CAPTURE.equals(category)) name = CAPTURE;
        File dir = new File(context.getFilesDir(), "logs");
        if (!dir.isDirectory() && !dir.mkdirs()) return new File(dir, name + ".log");
        return new File(dir, name + ".log");
    }
}
