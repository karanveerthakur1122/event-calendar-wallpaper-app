package com.eventcalendar.wallpaper.app;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.eventcalendar.wallpaper.R;
import com.eventcalendar.wallpaper.model.CalendarUnit;
import com.eventcalendar.wallpaper.model.EventConfig;
import com.eventcalendar.wallpaper.model.EventType;
import com.eventcalendar.wallpaper.storage.EventStore;
import com.eventcalendar.wallpaper.storage.PreferencesManager;
import com.eventcalendar.wallpaper.utils.DateUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.time.LocalDate;
import java.util.Calendar;

/**
 * First-run setup (also reused for "Edit Event"). Captures the calendar type and
 * any dates it needs, validates them, persists via {@link PreferencesManager}
 * and moves on to the dashboard.
 */
public final class OnboardingActivity extends AppCompatActivity {

    public static final String EXTRA_EDIT = "extra_edit";
    public static final String EXTRA_CREATE = "extra_create";

    private static final long NO_DATE = 0L;

    private PreferencesManager prefs;
    private EventStore eventStore;

    private RadioGroup typeGroup;
    private View lifeGroup;
    private View customGroup;
    private MaterialButton dobButton;
    private MaterialButton startButton;
    private MaterialButton endButton;
    private TextInputEditText titleInput;
    private Spinner unitSpinner;

    private long dobMillis = NO_DATE;
    private long startMillis = NO_DATE;
    private long endMillis = NO_DATE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = PreferencesManager.getInstance(this);
        eventStore = EventStore.getInstance(this);

        boolean editMode = getIntent().getBooleanExtra(EXTRA_EDIT, false);
        boolean createMode = getIntent().getBooleanExtra(EXTRA_CREATE, false);
        if (prefs.isOnboardingCompleted() && !editMode && !createMode) {
            startActivity(new Intent(this, DashboardActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_onboarding);

        typeGroup = findViewById(R.id.typeGroup);
        lifeGroup = findViewById(R.id.lifeGroup);
        customGroup = findViewById(R.id.customGroup);
        dobButton = findViewById(R.id.dobButton);
        startButton = findViewById(R.id.startButton);
        endButton = findViewById(R.id.endButton);
        titleInput = findViewById(R.id.titleInput);
        unitSpinner = findViewById(R.id.unitSpinner);

        ArrayAdapter<CalendarUnit> unitAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, CalendarUnit.values());
        unitSpinner.setAdapter(unitAdapter);

        typeGroup.setOnCheckedChangeListener((group, checkedId) -> updateVisibility());
        dobButton.setOnClickListener(v -> pickDate(dobMillis, millis -> {
            dobMillis = millis;
            dobButton.setText(DateUtils.formatDate(millis));
        }));
        startButton.setOnClickListener(v -> pickDate(startMillis, millis -> {
            startMillis = millis;
            startButton.setText(DateUtils.formatDate(millis));
        }));
        endButton.setOnClickListener(v -> pickDate(endMillis, millis -> {
            endMillis = millis;
            endButton.setText(DateUtils.formatDate(millis));
        }));
        findViewById(R.id.continueButton).setOnClickListener(v -> onContinue());

        if (getIntent().getBooleanExtra(EXTRA_EDIT, false)) {
            prefill();
        }
        updateVisibility();
    }

    private void prefill() {
        EventConfig event = prefs.getEventConfig();
        switch (event.getEventType()) {
            case YEAR_PROGRESS:
                typeGroup.check(R.id.typeYear);
                break;
            case MONTH_PROGRESS:
                typeGroup.check(R.id.typeMonth);
                break;
            case CUSTOM_COUNTDOWN:
                typeGroup.check(R.id.typeCustom);
                break;
            case LIFE_IN_WEEKS:
            default:
                typeGroup.check(R.id.typeLife);
                break;
        }

        dobMillis = prefs.getDob();
        if (dobMillis > 0) {
            dobButton.setText(DateUtils.formatDate(dobMillis));
        }
        startMillis = event.getStartDateMillis();
        if (startMillis > 0) {
            startButton.setText(DateUtils.formatDate(startMillis));
        }
        endMillis = event.getEndDateMillis();
        if (endMillis > 0) {
            endButton.setText(DateUtils.formatDate(endMillis));
        }
        if (!TextUtils.isEmpty(event.getTitle())) {
            titleInput.setText(event.getTitle());
        }
        unitSpinner.setSelection(event.getUnit().ordinal());
    }

    private void updateVisibility() {
        EventType type = selectedType();
        lifeGroup.setVisibility(type == EventType.LIFE_IN_WEEKS ? View.VISIBLE : View.GONE);
        customGroup.setVisibility(type == EventType.CUSTOM_COUNTDOWN ? View.VISIBLE : View.GONE);
    }

    private EventType selectedType() {
        int id = typeGroup.getCheckedRadioButtonId();
        if (id == R.id.typeYear) {
            return EventType.YEAR_PROGRESS;
        } else if (id == R.id.typeMonth) {
            return EventType.MONTH_PROGRESS;
        } else if (id == R.id.typeCustom) {
            return EventType.CUSTOM_COUNTDOWN;
        }
        return EventType.LIFE_IN_WEEKS;
    }

    private void onContinue() {
        EventType type = selectedType();
        EventConfig event = new EventConfig();
        event.setEventType(type);

        if (type == EventType.LIFE_IN_WEEKS) {
            if (dobMillis <= 0) {
                toast(R.string.err_dob_missing);
                return;
            }
            if (isFuture(dobMillis)) {
                toast(R.string.err_dob_future);
                return;
            }
            event.setUnit(CalendarUnit.WEEK);
            event.setTitle(getString(R.string.type_life));
            prefs.setDob(dobMillis);

        } else if (type == EventType.CUSTOM_COUNTDOWN) {
            String title = titleInput.getText() != null
                    ? titleInput.getText().toString().trim() : "";
            if (TextUtils.isEmpty(title)) {
                toast(R.string.err_title_missing);
                return;
            }
            if (startMillis <= 0 || endMillis <= 0) {
                toast(R.string.err_dates_missing);
                return;
            }
            if (endMillis <= startMillis) {
                toast(R.string.err_end_before_start);
                return;
            }
            event.setTitle(title);
            event.setStartDateMillis(startMillis);
            event.setEndDateMillis(endMillis);
            event.setUnit((CalendarUnit) unitSpinner.getSelectedItem());

        } else {
            // Year / month progress need no extra input.
            event.setUnit(CalendarUnit.DAY);
            event.setTitle(type == EventType.YEAR_PROGRESS
                    ? getString(R.string.type_year) : getString(R.string.type_month));
        }

        boolean editMode = getIntent().getBooleanExtra(EXTRA_EDIT, false);
        boolean createMode = getIntent().getBooleanExtra(EXTRA_CREATE, false);
        if (editMode) {
            String activeId = prefs.getActiveEventId();
            event.setId(activeId != null ? activeId : "default");
        } else if (createMode) {
            event.setId(EventStore.newId());
        } else {
            event.setId("default");
        }
        eventStore.save(event);
        prefs.setOnboardingCompleted(true);

        Intent intent = new Intent(this, DashboardActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private interface DatePicked {
        void onPicked(long millis);
    }

    private void pickDate(long initialMillis, DatePicked callback) {
        Calendar cal = Calendar.getInstance();
        if (initialMillis > 0) {
            cal.setTimeInMillis(initialMillis);
        }
        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(year, month, dayOfMonth, 0, 0, 0);
            picked.set(Calendar.MILLISECOND, 0);
            callback.onPicked(picked.getTimeInMillis());
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    private boolean isFuture(long millis) {
        return DateUtils.toLocalDate(millis).isAfter(LocalDate.now());
    }

    private void toast(int resId) {
        Toast.makeText(this, resId, Toast.LENGTH_SHORT).show();
    }
}
