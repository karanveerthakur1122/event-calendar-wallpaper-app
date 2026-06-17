package com.eventcalendar.wallpaper.app;

import android.Manifest;
import android.app.WallpaperManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.eventcalendar.wallpaper.R;
import com.eventcalendar.wallpaper.logic.ProgressCalculator;
import com.eventcalendar.wallpaper.logic.ProgressResult;
import com.eventcalendar.wallpaper.model.EventConfig;
import com.eventcalendar.wallpaper.model.EventType;
import com.eventcalendar.wallpaper.notification.NotificationHelper;
import com.eventcalendar.wallpaper.storage.EventStore;
import com.eventcalendar.wallpaper.storage.PreferencesManager;
import com.eventcalendar.wallpaper.utils.ShareUtils;
import com.eventcalendar.wallpaper.views.DotCalendarPreviewView;
import com.eventcalendar.wallpaper.wallpaper.EventWallpaperService;

import com.google.android.material.button.MaterialButton;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Home screen. Shows a live preview plus the headline numbers and the primary
 * actions, along with a switchable row of event profiles. Recomputes everything
 * in {@link #onResume()} so a day rollover or a return from another screen is
 * always reflected.
 */
public final class DashboardActivity extends AppCompatActivity {

    private static final int REQ_WRITE_STORAGE = 8001;

    private PreferencesManager prefs;
    private EventStore eventStore;
    private DotCalendarPreviewView previewView;
    private TextView titleText;
    private TextView percentText;
    private TextView progressText;
    private TextView remainingText;
    private LinearLayout eventChipRow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = PreferencesManager.getInstance(this);
        eventStore = EventStore.getInstance(this);
        // Re-arm the daily reminder in case it was cleared by a reboot before the
        // BootReceiver ran (e.g. on OEMs that delay BOOT_COMPLETED for new apps).
        NotificationHelper.rescheduleIfEnabled(this);
        setContentView(R.layout.activity_dashboard);

        previewView = findViewById(R.id.previewView);
        titleText = findViewById(R.id.titleText);
        percentText = findViewById(R.id.percentText);
        progressText = findViewById(R.id.progressText);
        remainingText = findViewById(R.id.remainingText);
        eventChipRow = findViewById(R.id.eventChipRow);

        findViewById(R.id.previewCard).setOnClickListener(v ->
                startActivity(new Intent(this, PreviewActivity.class)));
        findViewById(R.id.setWallpaperButton).setOnClickListener(v -> openWallpaperPicker());
        findViewById(R.id.customizeButton).setOnClickListener(v ->
                startActivity(new Intent(this, CustomizeActivity.class)));
        findViewById(R.id.shareButton).setOnClickListener(v -> shareWallpaper());
        findViewById(R.id.saveButton).setOnClickListener(v -> saveWallpaper());
        findViewById(R.id.editButton).setOnClickListener(v -> {
            Intent intent = new Intent(this, OnboardingActivity.class);
            intent.putExtra(OnboardingActivity.EXTRA_EDIT, true);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        previewView.refresh();
        updateStats();
        buildEventChips();
    }

    private void updateStats() {
        EventConfig event = eventStore.getActive();
        ProgressResult result = ProgressCalculator.calculate(
                event, prefs.getDob(), System.currentTimeMillis());

        titleText.setText(buildTitle(event));
        percentText.setText(String.format(Locale.getDefault(), "%.2f%%", result.progressPercentage));
        progressText.setText(result.progressText);
        remainingText.setText(result.remainingText);
    }

    private void buildEventChips() {
        eventChipRow.removeAllViews();
        List<EventConfig> events = eventStore.getAll();
        String activeId = eventStore.getActive().getId();

        LayoutInflater inflater = LayoutInflater.from(this);
        for (EventConfig event : events) {
            MaterialButton chip = (MaterialButton) inflater.inflate(
                    R.layout.item_event_chip, eventChipRow, false);
            chip.setText(chipLabel(event));
            boolean active = event.getId().equals(activeId);
            if (active) {
                chip.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(this, R.color.accent)));
                chip.setTextColor(ContextCompat.getColor(this, R.color.white));
            }
            chip.setOnClickListener(v -> {
                eventStore.setActive(event.getId());
                previewView.refresh();
                updateStats();
                buildEventChips();
            });
            chip.setOnLongClickListener(v -> {
                confirmDelete(event);
                return true;
            });
            eventChipRow.addView(chip);
        }

        MaterialButton addChip = (MaterialButton) inflater.inflate(
                R.layout.item_event_chip, eventChipRow, false);
        addChip.setText(R.string.add_event);
        addChip.setOnClickListener(v -> {
            Intent intent = new Intent(this, OnboardingActivity.class);
            intent.putExtra(OnboardingActivity.EXTRA_CREATE, true);
            startActivity(intent);
        });
        eventChipRow.addView(addChip);
    }

    private String chipLabel(EventConfig event) {
        String title = buildTitle(event);
        if (title == null || title.isEmpty()) {
            return getString(R.string.app_name);
        }
        return title;
    }

    private void confirmDelete(EventConfig event) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_event)
                .setMessage(R.string.delete_event_confirm)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    boolean ok = eventStore.delete(event.getId());
                    if (!ok) {
                        Toast.makeText(this, R.string.cant_delete_last, Toast.LENGTH_SHORT).show();
                    } else {
                        previewView.refresh();
                        updateStats();
                        buildEventChips();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private String buildTitle(EventConfig event) {
        EventType type = event.getEventType();
        if (type == EventType.YEAR_PROGRESS) {
            return LocalDate.now().getYear() + " Progress";
        }
        if (type == EventType.MONTH_PROGRESS) {
            LocalDate now = LocalDate.now();
            String month = now.getMonth().getDisplayName(
                    java.time.format.TextStyle.FULL, Locale.getDefault());
            return month + " Progress";
        }
        if (type == EventType.LIFE_IN_WEEKS) {
            return getString(R.string.type_life);
        }
        return event.getTitle();
    }

    private void openWallpaperPicker() {
        try {
            Intent intent = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
            intent.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    new ComponentName(this, EventWallpaperService.class));
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            try {
                startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER));
            } catch (ActivityNotFoundException e2) {
                Toast.makeText(this, R.string.live_wallpaper_unsupported,
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private void shareWallpaper() {
        boolean ok = ShareUtils.shareWallpaper(this);
        if (!ok) {
            Toast.makeText(this, R.string.share_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void saveWallpaper() {
        // On API <= 28 saving to the public Pictures dir needs WRITE_EXTERNAL_STORAGE
        // at runtime. API 29+ uses scoped storage via MediaStore and needs nothing.
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P
                && ContextCompat.checkSelfPermission(this,
                Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                    REQ_WRITE_STORAGE);
            return;
        }
        performSave();
    }

    private void performSave() {
        boolean ok = ShareUtils.saveToGallery(this);
        Toast.makeText(this, ok ? R.string.saved_to_gallery : R.string.save_failed,
                Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_WRITE_STORAGE) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                performSave();
            } else {
                Toast.makeText(this, R.string.storage_permission_needed,
                        Toast.LENGTH_LONG).show();
            }
        }
    }
}
