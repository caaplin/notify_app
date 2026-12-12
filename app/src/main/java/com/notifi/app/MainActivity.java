package com.notifi.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity {
    // Exact theme palette
    private static final int DEEP_INDIGO = 0xFF051230;
    private static final int JASPER_RED = 0xFFEB5324;
    private static final int BENZOL_GREEN = 0xFF00978D;
    private static final int NEAR_BLACK = 0xFF080C16;
    private static final int PURE_WHITE = 0xFFFFFFFF;

    // Light mode surface tokens (default)
    private static final int LIGHT_BG = 0xFFF4F7FC;
    private static final int LIGHT_CARD = 0xFFFFFFFF;
    private static final int LIGHT_BORDER = 0xFFD5DFF2;
    private static final int LIGHT_MUTED = 0xFF465780;
    private static final int LIGHT_SUB_TOP = 0xFFC2CEE8;
    private static final int LIGHT_OFF_BG = 0xFFDCE3F2;

    // Dark mode surface tokens
    private static final int DARK_BG = DEEP_INDIGO;
    private static final int DARK_CARD = 0xFF0B1B42;
    private static final int DARK_BORDER = 0xFF172B5E;
    private static final int DARK_MUTED = 0xFFB8C4E0;
    private static final int DARK_CONFIG_BG = 0xFF07173D;
    private static final int DARK_OFF_BG = 0xFF1C2D5C;

    private static final int[] PRESET_MINUTES = {15, 30, 60, 120};
    private static final int REQ_POST_NOTIFICATIONS = 4001;

    private TaskDbHelper db;
    private final List<TaskItem> tasks = new ArrayList<>();
    private TaskAdapter adapter;
    private SimpleDateFormat timeFmt;

    private LinearLayout rootLayout;
    private FrameLayout listHost;
    private ListView listView;
    private TextView emptyView;

    private TextView pendingSummaryView;
    private TextView themeToggleBtn;
    private TextView statusPillBtn;

    private LinearLayout configBar;
    private View configDivider;
    private TextView configLabelView;
    private TextView intervalBadgeView;
    private TextView notifyToggleBtn;
    private final List<TextView> presetChips = new ArrayList<>();
    private EditText customMinutesInput;
    private TextView customUnitLabel;
    private TextView setCustomBtn;
    private TextView configHintView;
    private TextView testPingBtn;

    private float density;
    private boolean isDark;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        density = getResources().getDisplayMetrics().density;
        db = TaskDbHelper.getInstance(this);
        timeFmt = new SimpleDateFormat("HH:mm", Locale.getDefault());
        isDark = Prefs.isDarkMode(this);

        buildUi();
        applyTheme();
        refreshDataAndSchedule();
        requestNotificationPermissionIfNeeded();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshListOnly();
    }

    private void buildUi() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setLayoutParams(new ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 1. Top App Bar (Deep Indigo #051230 with White text)
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(DEEP_INDIGO);
        topBar.setPadding(dp(16), dp(12), dp(14), dp(12));

        LinearLayout brandCol = new LinearLayout(this);
        brandCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams brandLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        brandCol.setLayoutParams(brandLp);

        TextView titleView = new TextView(this);
        titleView.setText("Notifi");
        titleView.setTextColor(PURE_WHITE);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        brandCol.addView(titleView);

        pendingSummaryView = new TextView(this);
        pendingSummaryView.setTextColor(LIGHT_SUB_TOP);
        pendingSummaryView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        brandCol.addView(pendingSummaryView);

        topBar.addView(brandCol);

        themeToggleBtn = new TextView(this);
        themeToggleBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        themeToggleBtn.setTypeface(Typeface.DEFAULT_BOLD);
        themeToggleBtn.setTextColor(PURE_WHITE);
        themeToggleBtn.setPadding(dp(10), dp(6), dp(10), dp(6));
        themeToggleBtn.setBackground(pillDrawable(0x22FFFFFF, 0x44FFFFFF, 1));
        themeToggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                isDark = !isDark;
                Prefs.setDarkMode(MainActivity.this, isDark);
                applyTheme();
                adapter.notifyDataSetChanged();
            }
        });
        LinearLayout.LayoutParams themeLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        themeLp.rightMargin = dp(8);
        topBar.addView(themeToggleBtn, themeLp);

        statusPillBtn = new TextView(this);
        statusPillBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        statusPillBtn.setTypeface(Typeface.DEFAULT_BOLD);
        statusPillBtn.setPadding(dp(11), dp(6), dp(11), dp(6));
        statusPillBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                triggerTestPing();
            }
        });
        topBar.addView(statusPillBtn);

        rootLayout.addView(topBar, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 2. Task List Area + Floating '+' Button
        listHost = new FrameLayout(this);
        LinearLayout.LayoutParams hostLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        listHost.setLayoutParams(hostLp);

        listView = new ListView(this);
        listView.setDivider(null);
        listView.setDividerHeight(0);
        listView.setClipToPadding(false);
        listView.setPadding(dp(12), dp(12), dp(12), dp(84));
        adapter = new TaskAdapter();
        listView.setAdapter(adapter);
        listHost.addView(listView, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        emptyView = new TextView(this);
        emptyView.setText("No tasks yet.\nTap + to add your first task.");
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        emptyView.setPadding(dp(24), dp(24), dp(24), dp(24));
        listHost.addView(emptyView, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TextView fab = new TextView(this);
        fab.setText("+");
        fab.setContentDescription("Add task");
        fab.setGravity(Gravity.CENTER);
        fab.setTextColor(NEAR_BLACK);
        fab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
        fab.setTypeface(Typeface.DEFAULT_BOLD);
        fab.setBackground(roundedRect(JASPER_RED, 0, 0, dp(16)));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            fab.setElevation(dp(6));
        }
        fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddTaskDialog();
            }
        });
        FrameLayout.LayoutParams fabLp = new FrameLayout.LayoutParams(dp(56), dp(56));
        fabLp.gravity = Gravity.BOTTOM | Gravity.RIGHT;
        fabLp.rightMargin = dp(16);
        fabLp.bottomMargin = dp(16);
        listHost.addView(fab, fabLp);

        rootLayout.addView(listHost);

        // 3. Bottom Notification Configuration Bar
        configDivider = new View(this);
        rootLayout.addView(configDivider, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(2)));

        configBar = new LinearLayout(this);
        configBar.setOrientation(LinearLayout.VERTICAL);
        configBar.setPadding(dp(14), dp(10), dp(14), dp(12));

        // Top config row: notify_every: [30m]  [ON]
        LinearLayout cfgTop = new LinearLayout(this);
        cfgTop.setOrientation(LinearLayout.HORIZONTAL);
        cfgTop.setGravity(Gravity.CENTER_VERTICAL);

        configLabelView = new TextView(this);
        configLabelView.setText("notify_every:");
        configLabelView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        configLabelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        cfgTop.addView(configLabelView);

        intervalBadgeView = new TextView(this);
        intervalBadgeView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        intervalBadgeView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        intervalBadgeView.setTextColor(NEAR_BLACK);
        intervalBadgeView.setBackground(roundedRect(JASPER_RED, 0, 0, dp(6)));
        intervalBadgeView.setPadding(dp(8), dp(2), dp(8), dp(2));
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        badgeLp.leftMargin = dp(8);
        cfgTop.addView(intervalBadgeView, badgeLp);

        View spacer = new View(this);
        cfgTop.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        notifyToggleBtn = new TextView(this);
        notifyToggleBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        notifyToggleBtn.setTypeface(Typeface.DEFAULT_BOLD);
        notifyToggleBtn.setPadding(dp(12), dp(5), dp(12), dp(5));
        notifyToggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean next = !Prefs.isNotifyEnabled(MainActivity.this);
                Prefs.setNotifyEnabled(MainActivity.this, next);
                if (next) requestNotificationPermissionIfNeeded();
                refreshConfigAndSchedule();
            }
        });
        cfgTop.addView(notifyToggleBtn);
        configBar.addView(cfgTop);

        // Middle config row: [15m] [30m] [1h] [2h]   [30] min [Set]
        LinearLayout cfgControls = new LinearLayout(this);
        cfgControls.setOrientation(LinearLayout.HORIZONTAL);
        cfgControls.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams ctrlLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ctrlLp.topMargin = dp(8);

        presetChips.clear();
        for (final int mins : PRESET_MINUTES) {
            TextView chip = new TextView(this);
            chip.setText(Prefs.formatInterval(mins));
            chip.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            chip.setPadding(dp(9), dp(6), dp(9), dp(6));
            chip.setTag(mins);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.setIntervalMinutes(MainActivity.this, mins);
                    refreshConfigAndSchedule();
                }
            });
            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            chipLp.rightMargin = dp(6);
            cfgControls.addView(chip, chipLp);
            presetChips.add(chip);
        }

        View ctrlSpacer = new View(this);
        cfgControls.addView(ctrlSpacer, new LinearLayout.LayoutParams(0, 1, 1f));

        customMinutesInput = new EditText(this);
        customMinutesInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        customMinutesInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        customMinutesInput.setSingleLine(true);
        customMinutesInput.setGravity(Gravity.CENTER);
        customMinutesInput.setTypeface(Typeface.MONOSPACE);
        customMinutesInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        customMinutesInput.setPadding(dp(6), dp(4), dp(6), dp(4));
        customMinutesInput.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    applyCustomMinutes();
                    return true;
                }
                return false;
            }
        });
        cfgControls.addView(customMinutesInput, new LinearLayout.LayoutParams(dp(48), ViewGroup.LayoutParams.WRAP_CONTENT));

        customUnitLabel = new TextView(this);
        customUnitLabel.setText("m");
        customUnitLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        customUnitLabel.setPadding(dp(4), 0, dp(6), 0);
        cfgControls.addView(customUnitLabel);

        setCustomBtn = new TextView(this);
        setCustomBtn.setText("Set");
        setCustomBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        setCustomBtn.setTypeface(Typeface.DEFAULT_BOLD);
        setCustomBtn.setPadding(dp(8), dp(5), dp(8), dp(5));
        setCustomBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyCustomMinutes();
            }
        });
        cfgControls.addView(setCustomBtn);

        configBar.addView(cfgControls, ctrlLp);

        // Bottom config row: hint + Test Ping
        LinearLayout cfgBottom = new LinearLayout(this);
        cfgBottom.setOrientation(LinearLayout.HORIZONTAL);
        cfgBottom.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams botLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        botLp.topMargin = dp(8);

        configHintView = new TextView(this);
        configHintView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        cfgBottom.addView(configHintView, new LinearLayout.LayoutParams(
            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        testPingBtn = new TextView(this);
        testPingBtn.setText("Test Ping");
        testPingBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        testPingBtn.setTypeface(Typeface.DEFAULT_BOLD);
        testPingBtn.setPadding(dp(9), dp(4), dp(9), dp(4));
        testPingBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                triggerTestPing();
            }
        });
        cfgBottom.addView(testPingBtn);
        configBar.addView(cfgBottom, botLp);

        rootLayout.addView(configBar, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(rootLayout);
    }

    private void applyTheme() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(0xFF030C22);
        }

        int bg = isDark ? DARK_BG : LIGHT_BG;
        int border = isDark ? DARK_BORDER : LIGHT_BORDER;
        int text = isDark ? PURE_WHITE : DEEP_INDIGO;
        int muted = isDark ? DARK_MUTED : LIGHT_MUTED;
        int cfgBg = isDark ? DARK_CONFIG_BG : LIGHT_CARD;
        int inputBg = isDark ? DARK_BG : 0xFFF0F4FB;

        rootLayout.setBackgroundColor(bg);
        listHost.setBackgroundColor(bg);
        emptyView.setTextColor(muted);

        themeToggleBtn.setText(isDark ? "Dark" : "Light");
        configDivider.setBackgroundColor(border);
        configBar.setBackgroundColor(cfgBg);
        configLabelView.setTextColor(text);
        customMinutesInput.setTextColor(text);
        customMinutesInput.setBackground(roundedRect(inputBg, border, dp(1), dp(6)));
        customUnitLabel.setTextColor(muted);
        setCustomBtn.setTextColor(text);
        setCustomBtn.setBackground(roundedRect(inputBg, border, dp(1), dp(6)));
        configHintView.setTextColor(muted);
        testPingBtn.setTextColor(text);
        testPingBtn.setBackground(roundedRect(0x00000000, BENZOL_GREEN, dp(1), dp(6)));

        updateConfigViews();
    }

    private void refreshDataAndSchedule() {
        refreshListOnly();
        ReminderScheduler.scheduleOrCancel(this);
    }

    private void refreshConfigAndSchedule() {
        updateConfigViews();
        ReminderScheduler.scheduleOrCancel(this);
    }

    private void refreshListOnly() {
        tasks.clear();
        tasks.addAll(db.getAllTasks());
        adapter.notifyDataSetChanged();
        emptyView.setVisibility(tasks.isEmpty() ? View.VISIBLE : View.GONE);
        updateConfigViews();
    }

    private void updateConfigViews() {
        int pending = db.getPendingCount();
        int mins = Prefs.getIntervalMinutes(this);
        boolean enabled = Prefs.isNotifyEnabled(this);
        String intervalText = Prefs.formatInterval(mins);

        pendingSummaryView.setText(pending == 1 ? "1 task pending" : pending + " tasks pending");
        intervalBadgeView.setText(intervalText);

        String currentInput = customMinutesInput.getText().toString().trim();
        String expectedInput = String.valueOf(mins);
        if (!expectedInput.equals(currentInput) && !customMinutesInput.hasFocus()) {
            customMinutesInput.setText(expectedInput);
        }

        if (!enabled) {
            statusPillBtn.setText("Off");
            statusPillBtn.setTextColor(PURE_WHITE);
            statusPillBtn.setBackground(pillDrawable(0xFF1B2C59, 0, 0));

            notifyToggleBtn.setText("OFF");
            notifyToggleBtn.setTextColor(isDark ? PURE_WHITE : DEEP_INDIGO);
            notifyToggleBtn.setBackground(pillDrawable(isDark ? DARK_OFF_BG : LIGHT_OFF_BG, 0, 0));

            configHintView.setText("Reminders disabled");
        } else if (pending == 0) {
            statusPillBtn.setText("Every " + intervalText + " · Paused");
            statusPillBtn.setTextColor(PURE_WHITE);
            statusPillBtn.setBackground(pillDrawable(0xFF1B2C59, 0, 0));

            notifyToggleBtn.setText("ON");
            notifyToggleBtn.setTextColor(NEAR_BLACK);
            notifyToggleBtn.setBackground(pillDrawable(BENZOL_GREEN, 0, 0));

            configHintView.setText("Auto-paused (0 pending tasks)");
        } else {
            statusPillBtn.setText("Every " + intervalText + " · Active");
            statusPillBtn.setTextColor(NEAR_BLACK);
            statusPillBtn.setBackground(pillDrawable(BENZOL_GREEN, 0, 0));

            notifyToggleBtn.setText("ON");
            notifyToggleBtn.setTextColor(NEAR_BLACK);
            notifyToggleBtn.setBackground(pillDrawable(BENZOL_GREEN, 0, 0));

            configHintView.setText("Notifies every " + intervalText + " while pending > 0");
        }

        int chipBg = isDark ? DARK_BG : 0xFFF0F4FB;
        int chipBorder = isDark ? DARK_BORDER : LIGHT_BORDER;
        int chipText = isDark ? PURE_WHITE : DEEP_INDIGO;

        for (TextView chip : presetChips) {
            int val = (Integer) chip.getTag();
            boolean active = val == mins;
            if (active) {
                chip.setTextColor(NEAR_BLACK);
                chip.setBackground(roundedRect(BENZOL_GREEN, BENZOL_GREEN, dp(1), dp(8)));
            } else {
                chip.setTextColor(chipText);
                chip.setBackground(roundedRect(chipBg, chipBorder, dp(1), dp(8)));
            }
        }
    }

    private void applyCustomMinutes() {
        String raw = customMinutesInput.getText().toString().trim();
        int parsed = Prefs.DEFAULT_INTERVAL_MINUTES;
        try {
            if (!raw.isEmpty()) parsed = Integer.parseInt(raw);
        } catch (NumberFormatException ignored) {
            parsed = Prefs.DEFAULT_INTERVAL_MINUTES;
        }
        int clamped = Prefs.clampInterval(parsed);
        Prefs.setIntervalMinutes(this, clamped);
        customMinutesInput.clearFocus();
        customMinutesInput.setText(String.valueOf(clamped));
        refreshConfigAndSchedule();
        Toast.makeText(this, "notify_every: " + Prefs.formatInterval(clamped), Toast.LENGTH_SHORT).show();
    }

    private void showAddTaskDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(14), dp(20), dp(4));

        final EditText titleEt = new EditText(this);
        titleEt.setHint("Task to check...");
        titleEt.setSingleLine(true);
        box.addView(titleEt);

        final EditText noteEt = new EditText(this);
        noteEt.setHint("Optional short note");
        LinearLayout.LayoutParams noteLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        noteLp.topMargin = dp(8);
        box.addView(noteEt, noteLp);

        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("Add Task");
        b.setView(box);
        b.setNegativeButton("Cancel", null);
        b.setPositiveButton("Add", null);

        final AlertDialog dlg = b.create();
        dlg.setOnShowListener(dialog -> {
            Button ok = dlg.getButton(AlertDialog.BUTTON_POSITIVE);
            ok.setTextColor(JASPER_RED);
            ok.setOnClickListener(v -> {
                String t = titleEt.getText().toString().trim();
                if (TextUtils.isEmpty(t)) {
                    titleEt.setError("Enter a task");
                    return;
                }
                String n = noteEt.getText().toString().trim();
                db.insertTask(t, n);
                dlg.dismiss();
                requestNotificationPermissionIfNeeded();
                refreshDataAndSchedule();
            });
        });
        dlg.show();
    }

    private void triggerTestPing() {
        requestNotificationPermissionIfNeeded();
        ReminderScheduler.showNotification(this, true);
        Toast.makeText(this, "Notification sent", Toast.LENGTH_SHORT).show();
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQ_POST_NOTIFICATIONS
                );
            }
        }
    }

    private int dp(int value) {
        return Math.round(value * density);
    }

    private GradientDrawable roundedRect(int fill, int strokeColor, int strokePx, float radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadius(radiusPx);
        if (strokePx > 0) {
            d.setStroke(strokePx, strokeColor);
        }
        return d;
    }

    private GradientDrawable pillDrawable(int fill, int strokeColor, int strokePx) {
        return roundedRect(fill, strokeColor, strokePx, dp(999));
    }

    private final class TaskAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return tasks.size();
        }

        @Override
        public TaskItem getItem(int position) {
            return tasks.get(position);
        }

        @Override
        public long getItemId(int position) {
            return tasks.get(position).id;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ViewHolder h;
            if (convertView == null) {
                LinearLayout wrapper = new LinearLayout(MainActivity.this);
                wrapper.setOrientation(LinearLayout.VERTICAL);
                wrapper.setPadding(0, 0, 0, dp(8));

                LinearLayout card = new LinearLayout(MainActivity.this);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.TOP);
                card.setPadding(dp(12), dp(12), dp(8), dp(12));

                TextView check = new TextView(MainActivity.this);
                check.setGravity(Gravity.CENTER);
                check.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                check.setTypeface(Typeface.DEFAULT_BOLD);
                LinearLayout.LayoutParams chkLp = new LinearLayout.LayoutParams(dp(24), dp(24));
                chkLp.topMargin = dp(1);
                chkLp.rightMargin = dp(10);
                card.addView(check, chkLp);

                LinearLayout col = new LinearLayout(MainActivity.this);
                col.setOrientation(LinearLayout.VERTICAL);
                TextView title = new TextView(MainActivity.this);
                title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                title.setTypeface(Typeface.DEFAULT_BOLD);
                col.addView(title);

                TextView meta = new TextView(MainActivity.this);
                meta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                LinearLayout.LayoutParams metaLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                metaLp.topMargin = dp(3);
                col.addView(meta, metaLp);

                card.addView(col, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView del = new TextView(MainActivity.this);
                del.setText("×");
                del.setContentDescription("Delete task");
                del.setGravity(Gravity.CENTER);
                del.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
                del.setPadding(dp(8), dp(2), dp(8), dp(2));
                card.addView(del);

                wrapper.addView(card, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                h = new ViewHolder(card, check, title, meta, del);
                wrapper.setTag(h);
                convertView = wrapper;
            } else {
                h = (ViewHolder) convertView.getTag();
            }

            final TaskItem item = getItem(position);
            int cardBg = isDark ? DARK_CARD : LIGHT_CARD;
            int cardBorder = item.done ? 0x6600978D : (isDark ? DARK_BORDER : LIGHT_BORDER);
            int titleColor = isDark ? PURE_WHITE : DEEP_INDIGO;
            int mutedColor = isDark ? DARK_MUTED : LIGHT_MUTED;

            h.card.setBackground(roundedRect(cardBg, cardBorder, dp(1), dp(12)));
            h.card.setAlpha(item.done ? 0.68f : 1.0f);

            if (item.done) {
                h.check.setText("✓");
                h.check.setTextColor(NEAR_BLACK);
                h.check.setBackground(roundedRect(BENZOL_GREEN, BENZOL_GREEN, dp(2), dp(6)));
                h.title.setPaintFlags(h.title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                h.title.setTextColor(mutedColor);
            } else {
                h.check.setText("");
                h.check.setBackground(roundedRect(0x00000000, BENZOL_GREEN, dp(2), dp(6)));
                h.title.setPaintFlags(h.title.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
                h.title.setTextColor(titleColor);
            }

            h.title.setText(item.title);
            String timeStr = timeFmt.format(new Date(item.createdAt));
            if (item.note != null && !item.note.isEmpty()) {
                h.meta.setText(item.note + " · " + timeStr);
            } else {
                h.meta.setText("Added " + timeStr);
            }
            h.meta.setTextColor(mutedColor);
            h.del.setTextColor(mutedColor);

            View.OnClickListener toggleListener = new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    db.setDone(item.id, !item.done);
                    refreshDataAndSchedule();
                }
            };
            h.check.setOnClickListener(toggleListener);
            h.card.setOnClickListener(toggleListener);

            h.del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    db.deleteTask(item.id);
                    refreshDataAndSchedule();
                }
            });

            return convertView;
        }
    }

    private static final class ViewHolder {
        final LinearLayout card;
        final TextView check;
        final TextView title;
        final TextView meta;
        final TextView del;

        ViewHolder(LinearLayout card, TextView check, TextView title, TextView meta, TextView del) {
            this.card = card;
            this.check = check;
            this.title = title;
            this.meta = meta;
            this.del = del;
        }
    }
}
