package com.eventcalendar.wallpaper.app;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CompoundButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.Spinner;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.eventcalendar.wallpaper.R;
import com.eventcalendar.wallpaper.model.ShapeType;
import com.eventcalendar.wallpaper.notification.NotificationHelper;
import com.eventcalendar.wallpaper.renderer.RenderConfig;
import com.eventcalendar.wallpaper.renderer.ThemeConfig;
import com.eventcalendar.wallpaper.storage.PreferencesManager;
import com.eventcalendar.wallpaper.views.ColorPickerDialog;
import com.eventcalendar.wallpaper.views.DotCalendarPreviewView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;

/**
 * Live customisation editor. Every control writes straight to
 * {@link PreferencesManager} and refreshes the preview, so what you see is what
 * the wallpaper will look like. The running wallpaper (if any) also picks the
 * change up through its SharedPreferences listener.
 */
public final class CustomizeActivity extends AppCompatActivity {

    private static final int DOT_SIZE_MIN = 4;
    private static final int DOT_SIZE_RANGE = 36;   // -> 4..40 px
    private static final int SPACING_RANGE = 30;    // -> 0..30 px
    private static final int SAFE_RANGE = 400;      // -> 0..400 px
    private static final int COLUMNS_MAX = 50;      // 0 = auto
    private static final int ALPHA_MIN = 20;
    private static final int ALPHA_RANGE = 235;     // -> 20..255
    private static final int ZOOM_RANGE = 500;      // -> 1.0..6.0 (x100)
    private static final int TIMER_LEVEL_MAX = 4;   // progress 0..4 -> level 1..5

    private static final int REQ_NOTIFICATIONS = 91;

    private PreferencesManager prefs;
    private DotCalendarPreviewView previewView;

    /** Suppresses listener writes while we set initial control state. */
    private boolean binding = false;

    private RadioGroup shapeGroup;
    private RadioGroup themeGroup;
    private Spinner spinnerPosition;
    private View customThemeColors;
    private TextInputEditText motivationalInput;
    private MaterialButton reminderTimeButton;

    /** When true, dragging the preview moves the timer instead of the grid. */
    private boolean dragMovesTimer = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = PreferencesManager.getInstance(this);
        setContentView(R.layout.activity_customize);

        previewView = findViewById(R.id.previewView);
        previewView.setPositionEditing(true);
        previewView.setOnOffsetChangeListener(this::onPreviewDragged);

        shapeGroup = findViewById(R.id.shapeGroup);
        themeGroup = findViewById(R.id.themeGroup);
        spinnerPosition = findViewById(R.id.spinnerPosition);
        customThemeColors = findViewById(R.id.customThemeColors);
        motivationalInput = findViewById(R.id.motivationalInput);
        reminderTimeButton = findViewById(R.id.reminderTimeButton);

        setupPositionSpinner();
        bindFromPrefs();
        attachListeners();

        findViewById(R.id.doneButton).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        previewView.refresh();
    }

    private void setupPositionSpinner() {
        String[] labels = {
                getString(R.string.pos_center),
                getString(R.string.pos_fullscreen),
                getString(R.string.pos_bottom_text)
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, labels);
        spinnerPosition.setAdapter(adapter);
    }

    private void bindFromPrefs() {
        binding = true;

        switch (prefs.getShapeType()) {
            case SQUARE: shapeGroup.check(R.id.shapeSquare); break;
            case ROUNDED_SQUARE: shapeGroup.check(R.id.shapeRounded); break;
            case DIAMOND: shapeGroup.check(R.id.shapeDiamond); break;
            case HEART: shapeGroup.check(R.id.shapeHeart); break;
            case STAR: shapeGroup.check(R.id.shapeStar); break;
            case CROSS: shapeGroup.check(R.id.shapeCross); break;
            case DOT: default: shapeGroup.check(R.id.shapeDot); break;
        }

        if (prefs.isUseCustomTheme()) {
            themeGroup.check(R.id.themeCustom);
        } else {
            switch (prefs.getThemeId()) {
                case ThemeConfig.DARK_RED: themeGroup.check(R.id.themeDarkRed); break;
                case ThemeConfig.MONOCHROME: themeGroup.check(R.id.themeMono); break;
                case ThemeConfig.CLEAN_WHITE: themeGroup.check(R.id.themeWhite); break;
                case ThemeConfig.NEON: themeGroup.check(R.id.themeNeon); break;
                case ThemeConfig.AMOLED_BLACK: default: themeGroup.check(R.id.themeAmoled); break;
            }
        }
        customThemeColors.setVisibility(prefs.isUseCustomTheme() ? View.VISIBLE : View.GONE);
        refreshCustomColorSwatches();

        checkBox(R.id.cbHideText).setChecked(!prefs.isShowText());
        checkBox(R.id.cbPercentage).setChecked(prefs.isShowPercentage());
        checkBox(R.id.cbRemaining).setChecked(prefs.isShowRemaining());
        checkBox(R.id.cbMotivational).setChecked(prefs.isShowMotivational());
        motivationalInput.setText(prefs.getMotivationalText());

        seek(R.id.seekDotSize).setMax(DOT_SIZE_RANGE);
        seek(R.id.seekDotSize).setProgress(Math.round(prefs.getDotSize()) - DOT_SIZE_MIN);
        seek(R.id.seekSpacing).setMax(SPACING_RANGE);
        seek(R.id.seekSpacing).setProgress(Math.round(prefs.getDotSpacing()));
        seek(R.id.seekColumns).setMax(COLUMNS_MAX);
        seek(R.id.seekColumns).setProgress(prefs.getColumns());
        updateColumnsLabel(prefs.getColumns());
        seek(R.id.seekRemainingAlpha).setMax(ALPHA_RANGE);
        seek(R.id.seekRemainingAlpha).setProgress(clamp(prefs.getRemainingAlpha() - ALPHA_MIN, 0, ALPHA_RANGE));
        seek(R.id.seekSafeTop).setMax(SAFE_RANGE);
        seek(R.id.seekSafeTop).setProgress(Math.round(prefs.getSafeTopOffset()));
        seek(R.id.seekSafeBottom).setMax(SAFE_RANGE);
        seek(R.id.seekSafeBottom).setProgress(Math.round(prefs.getSafeBottomOffset()));
        seek(R.id.seekZoom).setMax(ZOOM_RANGE);
        seek(R.id.seekZoom).setProgress(clamp(Math.round(prefs.getScale() * 100f) - 100, 0, ZOOM_RANGE));

        spinnerPosition.setSelection(positionIndex(prefs.getGridPosition()));

        ((CompoundButton) findViewById(R.id.switchGlow)).setChecked(prefs.isShowCurrentGlow());

        ((CompoundButton) findViewById(R.id.switchReminder)).setChecked(prefs.isNotifyEnabled());
        updateReminderTimeLabel();

        ((CompoundButton) findViewById(R.id.switchTimer)).setChecked(prefs.isTimerEnabled());
        seek(R.id.seekTimerLevel).setMax(TIMER_LEVEL_MAX);
        seek(R.id.seekTimerLevel).setProgress(clamp(prefs.getTimerLevel() - 1, 0, TIMER_LEVEL_MAX));
        updateTimerLevelLabel(prefs.getTimerLevel());

        binding = false;
    }

    private void attachListeners() {
        shapeGroup.setOnCheckedChangeListener((g, id) -> {
            if (binding) return;
            if (id == R.id.shapeSquare) prefs.setShapeType(ShapeType.SQUARE);
            else if (id == R.id.shapeRounded) prefs.setShapeType(ShapeType.ROUNDED_SQUARE);
            else if (id == R.id.shapeDiamond) prefs.setShapeType(ShapeType.DIAMOND);
            else if (id == R.id.shapeHeart) prefs.setShapeType(ShapeType.HEART);
            else if (id == R.id.shapeStar) prefs.setShapeType(ShapeType.STAR);
            else if (id == R.id.shapeCross) prefs.setShapeType(ShapeType.CROSS);
            else prefs.setShapeType(ShapeType.DOT);
            apply();
        });

        themeGroup.setOnCheckedChangeListener((g, id) -> {
            if (binding) return;
            if (id == R.id.themeCustom) {
                prefs.setUseCustomTheme(true);
                customThemeColors.setVisibility(View.VISIBLE);
                refreshCustomColorSwatches();
            } else {
                prefs.setUseCustomTheme(false);
                customThemeColors.setVisibility(View.GONE);
                if (id == R.id.themeDarkRed) prefs.setThemeId(ThemeConfig.DARK_RED);
                else if (id == R.id.themeMono) prefs.setThemeId(ThemeConfig.MONOCHROME);
                else if (id == R.id.themeWhite) prefs.setThemeId(ThemeConfig.CLEAN_WHITE);
                else if (id == R.id.themeNeon) prefs.setThemeId(ThemeConfig.NEON);
                else prefs.setThemeId(ThemeConfig.AMOLED_BLACK);
            }
            apply();
        });

        bindCustomColorButton(R.id.btnColorBg, "bg");
        bindCustomColorButton(R.id.btnColorLived, "lived");
        bindCustomColorButton(R.id.btnColorRemaining, "remaining");
        bindCustomColorButton(R.id.btnColorCurrent, "current");
        bindCustomColorButton(R.id.btnColorText, "text");
        bindCustomColorButton(R.id.btnColorSecondary, "secondary");

        CompoundButton.OnCheckedChangeListener textListener = (b, checked) -> {
            if (binding) return;
            prefs.setShowText(!checkBox(R.id.cbHideText).isChecked());
            prefs.setShowPercentage(checkBox(R.id.cbPercentage).isChecked());
            prefs.setShowRemaining(checkBox(R.id.cbRemaining).isChecked());
            prefs.setShowMotivational(checkBox(R.id.cbMotivational).isChecked());
            apply();
        };
        checkBox(R.id.cbHideText).setOnCheckedChangeListener(textListener);
        checkBox(R.id.cbPercentage).setOnCheckedChangeListener(textListener);
        checkBox(R.id.cbRemaining).setOnCheckedChangeListener(textListener);
        checkBox(R.id.cbMotivational).setOnCheckedChangeListener(textListener);

        motivationalInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (binding) return;
                prefs.setMotivationalText(s.toString());
                apply();
            }
        });

        seek(R.id.seekDotSize).setOnSeekBarChangeListener(new SimpleSeek(() ->
                prefs.setDotSize(seek(R.id.seekDotSize).getProgress() + DOT_SIZE_MIN)));
        seek(R.id.seekSpacing).setOnSeekBarChangeListener(new SimpleSeek(() ->
                prefs.setDotSpacing(seek(R.id.seekSpacing).getProgress())));
        seek(R.id.seekColumns).setOnSeekBarChangeListener(new SimpleSeek(() -> {
            int cols = seek(R.id.seekColumns).getProgress();
            prefs.setColumns(cols);
            updateColumnsLabel(cols);
        }));
        seek(R.id.seekRemainingAlpha).setOnSeekBarChangeListener(new SimpleSeek(() ->
                prefs.setRemainingAlpha(seek(R.id.seekRemainingAlpha).getProgress() + ALPHA_MIN)));
        seek(R.id.seekSafeTop).setOnSeekBarChangeListener(new SimpleSeek(() ->
                prefs.setSafeTopOffset(seek(R.id.seekSafeTop).getProgress())));
        seek(R.id.seekSafeBottom).setOnSeekBarChangeListener(new SimpleSeek(() ->
                prefs.setSafeBottomOffset(seek(R.id.seekSafeBottom).getProgress())));
        seek(R.id.seekZoom).setOnSeekBarChangeListener(new SimpleSeek(() ->
                prefs.setScale((seek(R.id.seekZoom).getProgress() + 100) / 100f)));

        findViewById(R.id.resetPositionButton).setOnClickListener(v -> {
            prefs.clearOffset();
            prefs.clearTimerOffset();
            apply();
        });

        spinnerPosition.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view,
                                       int position, long id) {
                if (binding) return;
                prefs.setGridPosition(positionValue(position));
                apply();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });

        ((CompoundButton) findViewById(R.id.switchGlow)).setOnCheckedChangeListener((b, checked) -> {
            if (binding) return;
            prefs.setShowCurrentGlow(checked);
            apply();
        });

        findViewById(R.id.colorDefaultButton).setOnClickListener(v -> {
            prefs.clearCurrentColorOverride();
            apply();
        });
        findViewById(R.id.customColorButton).setOnClickListener(v -> {
            int initial = prefs.hasCurrentColorOverride()
                    ? prefs.getCurrentColorOverride() : prefs.buildThemeConfig().currentColor;
            ColorPickerDialog.show(this, initial, color -> {
                prefs.setCurrentColorOverride(color);
                apply();
            });
        });

        ((MaterialSwitch) findViewById(R.id.switchReminder)).setOnCheckedChangeListener((b, checked) -> {
            if (binding) return;
            prefs.setNotifyEnabled(checked);
            if (checked) {
                if (hasNotificationPermission()) {
                    activateReminder();
                } else {
                    // Schedule now; post the confirmation once permission is granted.
                    ensureNotificationPermission();
                }
            } else {
                NotificationHelper.cancel(this);
            }
        });

        reminderTimeButton.setOnClickListener(v -> {
            TimePickerDialog dialog = new TimePickerDialog(this, (view, hour, minute) -> {
                prefs.setNotifyTime(hour, minute);
                updateReminderTimeLabel();
                if (prefs.isNotifyEnabled()) {
                    NotificationHelper.schedule(this, hour, minute);
                }
            }, prefs.getNotifyHour(), prefs.getNotifyMinute(), true);
            dialog.show();
        });

        ((MaterialSwitch) findViewById(R.id.switchTimer)).setOnCheckedChangeListener((b, checked) -> {
            if (binding) return;
            prefs.setTimerEnabled(checked);
            apply();
        });

        seek(R.id.seekTimerLevel).setOnSeekBarChangeListener(new SimpleSeek(() -> {
            int level = seek(R.id.seekTimerLevel).getProgress() + 1;
            prefs.setTimerLevel(level);
            updateTimerLevelLabel(level);
        }));

        ((MaterialSwitch) findViewById(R.id.switchDragTarget)).setOnCheckedChangeListener((b, checked) ->
                dragMovesTimer = checked);
    }

    private void bindCustomColorButton(int id, String which) {
        findViewById(id).setOnClickListener(v -> {
            ThemeConfig fallback = ThemeConfig.amoledBlack();
            int initial = prefs.getCustomColor(which, defaultFor(which, fallback));
            ColorPickerDialog.show(this, initial, color -> {
                prefs.setCustomColor(which, color);
                refreshCustomColorSwatches();
                apply();
            });
        });
    }

    private int defaultFor(String which, ThemeConfig t) {
        switch (which) {
            case "lived": return t.livedColor;
            case "remaining": return t.remainingColor;
            case "current": return t.currentColor;
            case "text": return t.textColor;
            case "secondary": return t.secondaryTextColor;
            case "bg":
            default: return t.backgroundColor;
        }
    }

    private void refreshCustomColorSwatches() {
        ThemeConfig fallback = ThemeConfig.amoledBlack();
        tintButton(R.id.btnColorBg, prefs.getCustomColor("bg", fallback.backgroundColor));
        tintButton(R.id.btnColorLived, prefs.getCustomColor("lived", fallback.livedColor));
        tintButton(R.id.btnColorRemaining, prefs.getCustomColor("remaining", fallback.remainingColor));
        tintButton(R.id.btnColorCurrent, prefs.getCustomColor("current", fallback.currentColor));
        tintButton(R.id.btnColorText, prefs.getCustomColor("text", fallback.textColor));
        tintButton(R.id.btnColorSecondary, prefs.getCustomColor("secondary", fallback.secondaryTextColor));
    }

    private void tintButton(int id, int color) {
        MaterialButton btn = findViewById(id);
        btn.setStrokeColor(ColorStateList.valueOf(color));
        btn.setStrokeWidth(dp(4));
    }

    private void onPreviewDragged(float dx, float dy) {
        int w = previewView.getWidth();
        int h = previewView.getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        if (dragMovesTimer) {
            // Timer is drawn outside the zoom transform, so do not divide by scale.
            float nx = prefs.getTimerOffsetX() + dx / w;
            float ny = prefs.getTimerOffsetY() + dy / h;
            prefs.setTimerOffset(nx, ny);
        } else {
            // Convert the screen-space drag into a resolution-independent fraction.
            // Divide by scale so dragging tracks the finger at any zoom level.
            float scale = Math.max(0.1f, prefs.getScale());
            float nx = prefs.getOffsetX() + dx / (w * scale);
            float ny = prefs.getOffsetY() + dy / (h * scale);
            prefs.setOffset(nx, ny);
        }
        previewView.refresh();
    }

    private boolean hasNotificationPermission() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATIONS);
        }
    }

    /** Schedules the daily alarm and posts an immediate confirmation. */
    private void activateReminder() {
        NotificationHelper.schedule(this, prefs.getNotifyHour(), prefs.getNotifyMinute());
        NotificationHelper.notifyNow(this);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIFICATIONS) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED
                    && prefs.isNotifyEnabled()) {
                activateReminder();
            } else {
                // Permission denied - reflect it back in the switch.
                prefs.setNotifyEnabled(false);
                binding = true;
                ((CompoundButton) findViewById(R.id.switchReminder)).setChecked(false);
                binding = false;
            }
        }
    }

    private void updateReminderTimeLabel() {
        reminderTimeButton.setText(String.format(Locale.getDefault(),
                "%s: %02d:%02d", getString(R.string.reminder_time),
                prefs.getNotifyHour(), prefs.getNotifyMinute()));
    }

    private void updateTimerLevelLabel(int level) {
        android.widget.TextView label = findViewById(R.id.timerLevelLabel);
        int resId;
        switch (level) {
            case 1: resId = R.string.timer_level_1; break;
            case 2: resId = R.string.timer_level_2; break;
            case 3: resId = R.string.timer_level_3; break;
            case 4: resId = R.string.timer_level_4; break;
            case 5:
            default: resId = R.string.timer_level_5; break;
        }
        label.setText(getString(resId));
    }

    private void updateColumnsLabel(int cols) {
        android.widget.TextView label = findViewById(R.id.columnsLabel);
        String suffix = cols == 0 ? getString(R.string.columns_auto) : String.valueOf(cols);
        label.setText(getString(R.string.columns_label) + ": " + suffix);
    }

    private void apply() {
        previewView.refresh();
    }

    private int positionIndex(String value) {
        if (RenderConfig.LAYOUT_FULLSCREEN.equals(value)) return 1;
        if (RenderConfig.LAYOUT_BOTTOM_TEXT.equals(value)) return 2;
        return 0;
    }

    private String positionValue(int index) {
        switch (index) {
            case 1: return RenderConfig.LAYOUT_FULLSCREEN;
            case 2: return RenderConfig.LAYOUT_BOTTOM_TEXT;
            case 0:
            default: return RenderConfig.LAYOUT_CENTER;
        }
    }

    private android.widget.CheckBox checkBox(int id) {
        return findViewById(id);
    }

    private SeekBar seek(int id) {
        return findViewById(id);
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private static int clamp(int v, int min, int max) {
        if (v < min) return min;
        if (v > max) return max;
        return v;
    }

    /** Reusable SeekBar listener that runs an action on change and refreshes. */
    private final class SimpleSeek implements SeekBar.OnSeekBarChangeListener {
        private final Runnable onChange;

        SimpleSeek(Runnable onChange) {
            this.onChange = onChange;
        }

        @Override
        public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
            if (binding) return;
            onChange.run();
            apply();
        }

        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {
        }

        @Override
        public void onStopTrackingTouch(SeekBar seekBar) {
        }
    }
}
