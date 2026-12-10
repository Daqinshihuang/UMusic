package io.github.daqinshihuang.umusic;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Process;

/**
 * Receives log lines from the module running inside the host and stores them in this
 * package's private files, which the launcher Activity reads directly.
 *
 * <p>Writes are accepted only from this module or QQ Music. Everything else is rejected so
 * an unrelated app cannot flood the log or read hook diagnostics.
 */
public final class LogProvider extends ContentProvider {
    private static final String HOST = "com.tencent.qqmusic";

    @Override public boolean onCreate() {
        return true;
    }

    @Override public Uri insert(Uri uri, ContentValues values) {
        if (!mayWrite()) throw new SecurityException("log writer not allowed");
        String category = values == null ? null : values.getAsString("category");
        String message = values == null ? null : values.getAsString("message");
        LogStore.append(getContext(), category, message);
        return uri;
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection,
                                 String[] selectionArgs, String sortOrder) {
        if (!mayWrite()) throw new SecurityException("log reader not allowed");
        String category = uri == null ? LogStore.RUN : uri.getLastPathSegment();
        MatrixCursor cursor = new MatrixCursor(new String[]{"_id", "line"});
        String text = LogStore.read(getContext(), category);
        int row = 0;
        for (String line : text.split("\n")) {
            if (!line.isEmpty()) cursor.addRow(new Object[]{(long) row++, line});
        }
        return cursor;
    }

    @Override public int delete(Uri uri, String selection, String[] selectionArgs) {
        if (!mayWrite()) throw new SecurityException("log cleaner not allowed");
        LogStore.clear(getContext(), uri == null ? LogStore.RUN : uri.getLastPathSegment());
        return 1;
    }

    @Override public String getType(Uri uri) {
        return null;
    }

    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }

    private boolean mayWrite() {
        int uid = Binder.getCallingUid();
        if (uid == Process.myUid()) return true;
        try {
            PackageManager manager = getContext().getPackageManager();
            String[] packages = manager.getPackagesForUid(uid);
            if (packages != null) {
                for (String name : packages) if (HOST.equals(name)) return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }
}
