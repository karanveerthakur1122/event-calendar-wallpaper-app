package com.eventcalendar.wallpaper.app;

import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;

import androidx.appcompat.app.AppCompatActivity;

import com.eventcalendar.wallpaper.R;
import com.eventcalendar.wallpaper.views.DotCalendarPreviewView;

/**
 * Immersive full-screen preview with pinch-zoom and pan. It only mutates the
 * view's transient transform - the persisted wallpaper position is untouched
 * unless the user saves a customisation elsewhere.
 */
public final class PreviewActivity extends AppCompatActivity {

    private DotCalendarPreviewView previewView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_preview);

        previewView = findViewById(R.id.previewView);
        previewView.setInteractive(true);
        previewView.refresh();

        hideSystemBars();
    }

    @Override
    protected void onResume() {
        super.onResume();
        previewView.refresh();
    }

    private void hideSystemBars() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.systemBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
    }
}
