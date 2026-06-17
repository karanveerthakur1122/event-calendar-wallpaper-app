package com.eventcalendar.wallpaper.views;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.eventcalendar.wallpaper.R;

import java.util.Locale;

/**
 * Thin wrapper that shows {@link ColorPickerView} inside an {@link AlertDialog}.
 * Kept as a plain helper (not a DialogFragment) so callers get a simple
 * callback and there is no fragment state to manage.
 */
public final class ColorPickerDialog {

    public interface OnColorSelected {
        void onColorSelected(int color);
    }

    private ColorPickerDialog() {
    }

    public static void show(Context context, int initialColor, OnColorSelected callback) {
        View content = LayoutInflater.from(context).inflate(R.layout.dialog_color_picker, null);
        ColorPickerView picker = content.findViewById(R.id.colorPicker);
        View preview = content.findViewById(R.id.colorPreview);
        TextView hex = content.findViewById(R.id.hexPreview);

        picker.setColor(initialColor);
        preview.setBackgroundColor(initialColor);
        hex.setText(formatHex(initialColor));

        picker.setOnColorChangedListener(color -> {
            preview.setBackgroundColor(color);
            hex.setText(formatHex(color));
        });

        new AlertDialog.Builder(context)
                .setTitle(R.string.pick_color)
                .setView(content)
                .setPositiveButton(R.string.color_ok, (dialog, which) -> {
                    if (callback != null) {
                        callback.onColorSelected(picker.getColor());
                    }
                })
                .setNegativeButton(R.string.color_cancel, null)
                .show();
    }

    private static String formatHex(int color) {
        return String.format(Locale.US, "#%06X", 0xFFFFFF & color);
    }
}
