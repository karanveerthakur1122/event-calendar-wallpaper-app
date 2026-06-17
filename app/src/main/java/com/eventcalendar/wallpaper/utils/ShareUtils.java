package com.eventcalendar.wallpaper.utils;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.DisplayMetrics;

import androidx.core.content.FileProvider;

import com.eventcalendar.wallpaper.R;

import java.io.OutputStream;

import com.eventcalendar.wallpaper.logic.ProgressCalculator;
import com.eventcalendar.wallpaper.logic.ProgressResult;
import com.eventcalendar.wallpaper.model.EventConfig;
import com.eventcalendar.wallpaper.renderer.DotCalendarRenderer;
import com.eventcalendar.wallpaper.renderer.RenderConfig;
import com.eventcalendar.wallpaper.storage.EventStore;
import com.eventcalendar.wallpaper.storage.PreferencesManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Renders the current wallpaper to an offscreen {@link Bitmap} using the exact
 * same {@link DotCalendarRenderer} as the live wallpaper, then shares it via a
 * {@link FileProvider} + {@code ACTION_SEND}.
 */
public final class ShareUtils {

    private static final String AUTHORITY_SUFFIX = ".fileprovider";
    private static final String SHARE_DIR = "shared";
    private static final String SHARE_FILE = "event_calendar_wallpaper.png";

    private ShareUtils() {
    }

    /**
     * Produces a full-resolution wallpaper bitmap. Caller owns the bitmap and
     * should recycle it when done if it is large.
     */
    public static Bitmap renderToBitmap(Context context, int width, int height) {
        PreferencesManager prefs = PreferencesManager.getInstance(context);

        RenderConfig config = prefs.buildRenderConfig();
        config.width = width;
        config.height = height;
        config.applyCenteredZoom(width, height);

        EventConfig event = EventStore.getInstance(context).getActive();
        ProgressResult result = ProgressCalculator.calculate(
                event, prefs.getDob(), System.currentTimeMillis());

        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        new DotCalendarRenderer().render(canvas, width, height, config, result);
        return bitmap;
    }

    /** Renders at the device screen resolution. */
    public static Bitmap renderAtScreenSize(Context context) {
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        int w = Math.max(1, dm.widthPixels);
        int h = Math.max(1, dm.heightPixels);
        return renderToBitmap(context, w, h);
    }

    /**
     * Renders the wallpaper, writes it to the share cache directory and fires a
     * chooser. Returns true on success.
     */
    public static boolean shareWallpaper(Context context) {
        Bitmap bitmap = renderAtScreenSize(context);
        try {
            Uri uri = saveToCache(context, bitmap);
            if (uri == null) {
                return false;
            }
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("image/png");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Intent chooser = Intent.createChooser(send,
                    context.getString(R.string.share_chooser_title));
            chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            context.startActivity(chooser);
            return true;
        } finally {
            bitmap.recycle();
        }
    }

    /**
     * Renders the wallpaper and writes it to the device gallery (Pictures).
     * Returns true on success.
     */
    public static boolean saveToGallery(Context context) {
        Bitmap bitmap = renderAtScreenSize(context);
        try {
            String name = "event_calendar_" + System.currentTimeMillis() + ".png";
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                return saveViaMediaStore(context, bitmap, name);
            }
            return saveLegacy(bitmap, name);
        } finally {
            bitmap.recycle();
        }
    }

    private static boolean saveViaMediaStore(Context context, Bitmap bitmap, String name) {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        values.put(MediaStore.Images.Media.RELATIVE_PATH,
                Environment.DIRECTORY_PICTURES + "/EventCalendar");
        values.put(MediaStore.Images.Media.IS_PENDING, 1);

        Uri uri = context.getContentResolver()
                .insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (uri == null) {
            return false;
        }
        try (OutputStream out = context.getContentResolver().openOutputStream(uri)) {
            if (out == null) {
                return false;
            }
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (IOException e) {
            return false;
        }
        values.clear();
        values.put(MediaStore.Images.Media.IS_PENDING, 0);
        context.getContentResolver().update(uri, values, null, null);
        return true;
    }

    @SuppressWarnings("deprecation")
    private static boolean saveLegacy(Bitmap bitmap, String name) {
        // On API 23-28 WRITE_EXTERNAL_STORAGE is a runtime permission; if it was
        // not granted the file ops throw SecurityException. Catch it (and any IO
        // failure) so "Save to Gallery" degrades to a false result, never a crash.
        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_PICTURES), "EventCalendar");
            if (!dir.exists() && !dir.mkdirs()) {
                return false;
            }
            File file = new File(dir, name);
            try (FileOutputStream out = new FileOutputStream(file)) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
                out.flush();
            }
            return true;
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    private static Uri saveToCache(Context context, Bitmap bitmap) {
        File dir = new File(context.getCacheDir(), SHARE_DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            return null;
        }
        File file = new File(dir, SHARE_FILE);
        try (FileOutputStream out = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.flush();
        } catch (IOException e) {
            return null;
        }
        String authority = context.getPackageName() + AUTHORITY_SUFFIX;
        return FileProvider.getUriForFile(context, authority, file);
    }
}
