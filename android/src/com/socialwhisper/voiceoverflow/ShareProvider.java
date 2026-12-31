package com.socialwhisper.voiceoverflow;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/** Minimal provider so shared WAV files are isolated from account switches. */
public class ShareProvider extends ContentProvider {
    private static final java.util.Map<String, String> SHARED_PATHS =
            new java.util.concurrent.ConcurrentHashMap<>();

    public static void registerSharedFile(String token, File file) {
        if (token == null || file == null) return;
        SHARED_PATHS.put(token, file.getAbsolutePath());
    }

    public static void clearSharedFiles() {
        SHARED_PATHS.clear();
    }

    @Override public boolean onCreate() { return true; }

    private File fileFor(Uri uri) {
        android.content.Context ctx = getContext();
        if (ctx == null || uri == null) return null;
        String seg = uri.getLastPathSegment();
        if (seg == null || seg.isEmpty()) return null;
        seg = new File(seg).getName(); // no path traversal
        // Only serve files explicitly registered for sharing (prevents account-switch leaks
        // and prevents arbitrary reads from accountDir).
        String registered = SHARED_PATHS.get(seg);
        if (registered != null) {
            File f = new File(registered);
            try {
                File allowedRoot = new File(ctx.getCacheDir(), "shares").getCanonicalFile();
                File canon = f.getCanonicalFile();
                if (canon.getPath().startsWith(allowedRoot.getPath() + File.separator) && canon.isFile()) {
                    return canon;
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (mode != null && !"r".equals(mode)) {
            throw new SecurityException("Read-only share provider");
        }
        File f = fileFor(uri);
        if (f == null || !f.exists()) throw new FileNotFoundException("Shared file not found");
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    private String mimeFor(File f) {
        if (f != null) {
            String n = f.getName().toLowerCase(java.util.Locale.ROOT);
            if (n.endsWith(".apk")) return "application/vnd.android.package-archive";
            if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
            if (n.endsWith(".png")) return "image/png";
            if (n.endsWith(".webp")) return "image/webp";
        }
        return "audio/wav";
    }

    @Override public String getType(Uri uri) { return mimeFor(fileFor(uri)); }

    @Override
    public Cursor query(Uri uri, String[] projection, String sel, String[] args, String sort) {
        File f = fileFor(uri);
        String[] cols = (projection != null && projection.length > 0)
                ? projection
                : new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor c = new MatrixCursor(cols);
        if (f != null && f.exists()) {
            Object[] row = new Object[cols.length];
            for (int i = 0; i < cols.length; i++) {
                if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) row[i] = f.getName();
                else if (OpenableColumns.SIZE.equals(cols[i])) row[i] = f.length();
                else if ("mime_type".equals(cols[i])) row[i] = mimeFor(f);
                else row[i] = null;
            }
            c.addRow(row);
        }
        return c;
    }

    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
