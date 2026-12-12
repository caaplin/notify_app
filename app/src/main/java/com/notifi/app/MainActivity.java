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
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public final class MainActivity extends Activity {
    private static final int BLACK = 0xFF000000;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int[] PRESET_MINUTES = {10, 30, 60};
    private static final int REQ_POST_NOTIFICATIONS = 4001;

    private TaskDbHelper db;
    private final List<TaskItem> tasks = new ArrayList<>();
    private TaskAdapter adapter;
    private float density;
    private boolean isInverted;

    private LinearLayout rootLayout;
    private LinearLayout topBar;
    private View topDivider;
    private TextView appTitleView;
    private TextView appSubView;
    private TextView invBtn;
    private TextView statusPillBtn;

    private FrameLayout listHost;
    private LinearLayout pingWrapper;
    private LinearLayout pingBlock;
    private TextView pingHeadLeft;
    private TextView pingHeadRight;
    private TextView pingSubView;
    private LinearLayout snoozeRow;
    private TextView snooze10Btn;
    private TextView snooze30Btn;

    private ListView listView;
    private TextView emptyView;
    private TextView fabBtn;

    private View bottomDivider;
    private LinearLayout configBar;
    private TextView configLabelView;
    private TextView valBoxView;
    private TextView onOffBtn;
    private final List<TextView> presetChips = new ArrayList<>();
    private TextView testBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        density = getResources().getDisplayMetrics().density;
        db = TaskDbHelper.getInstance(this);
        isInverted = Prefs.isDarkMode(this);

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

        // 1. Top Bar
        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(12), dp(12), dp(12), dp(12));

        LinearLayout brandCol = new LinearLayout(this);
        brandCol.setOrientation(LinearLayout.VERTICAL);
        brandCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        appTitleView = new TextView(this);
        appTitleView.setText("NOTIFI");
        appTitleView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        appTitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        brandCol.addView(appTitleView);

        appSubView = new TextView(this);
        appSubView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        appSubView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        brandCol.addView(appSubView);
        topBar.addView(brandCol);

        invBtn = new TextView(this);
        invBtn.setText("INV");
        invBtn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        invBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        invBtn.setPadding(dp(9), dp(5), dp(9), dp(5));
        invBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                isInverted = !isInverted;
                Prefs.setDarkMode(MainActivity.this, isInverted);
                applyTheme();
                adapter.notifyDataSetChanged();
            }
        });
        LinearLayout.LayoutParams invLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        invLp.rightMargin = dp(6);
        topBar.addView(invBtn, invLp);

        statusPillBtn = new TextView(this);
        statusPillBtn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        statusPillBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        statusPillBtn.setPadding(dp(9), dp(5), dp(9), dp(5));
        statusPillBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                triggerTestPing();
            }
        });
        topBar.addView(statusPillBtn);

        rootLayout.addView(topBar, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        topDivider = new View(this);
        rootLayout.addView(topDivider, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

        // 2. Next Ping Block + Cue List + Square '+' FAB
        listHost = new FrameLayout(this);
        rootLayout.addView(listHost, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout centerCol = new LinearLayout(this);
        centerCol.setOrientation(LinearLayout.VERTICAL);

        // Next Ping + Snooze Block (Iteration 3)
        pingWrapper = new LinearLayout(this);
        pingWrapper.setOrientation(LinearLayout.VERTICAL);
        pingWrapper.setPadding(dp(12), dp(12), dp(12), dp(6));

        pingBlock = new LinearLayout(this);
        pingBlock.setOrientation(LinearLayout.VERTICAL);
        pingBlock.setPadding(dp(12), dp(10), dp(12), dp(10));

        LinearLayout pingHead = new LinearLayout(this);
        pingHead.setOrientation(LinearLayout.HORIZONTAL);
        pingHeadLeft = new TextView(this);
        pingHeadLeft.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        pingHeadLeft.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        pingHead.addView(pingHeadLeft, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        pingHeadRight = new TextView(this);
        pingHeadRight.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        pingHeadRight.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        pingHead.addView(pingHeadRight);
        pingBlock.addView(pingHead);

        pingSubView = new TextView(this);
        pingSubView.setTypeface(Typeface.MONOSPACE);
        pingSubView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        LinearLayout.LayoutParams pSubLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pSubLp.topMargin = dp(4);
        pingBlock.addView(pingSubView, pSubLp);

        snoozeRow = new LinearLayout(this);
        snoozeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams sRowLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sRowLp.topMargin = dp(8);

        snooze10Btn = new TextView(this);
        snooze10Btn.setText("SNOOZE +10M");
        snooze10Btn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        snooze10Btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        snooze10Btn.setPadding(dp(9), dp(5), dp(9), dp(5));
        snooze10Btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ReminderScheduler.snooze(MainActivity.this, 10);
                updateViews();
            }
        });
        LinearLayout.LayoutParams s10Lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        s10Lp.rightMargin = dp(8);
        snoozeRow.addView(snooze10Btn, s10Lp);

        snooze30Btn = new TextView(this);
        snooze30Btn.setText("SNOOZE +30M");
        snooze30Btn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        snooze30Btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        snooze30Btn.setPadding(dp(9), dp(5), dp(9), dp(5));
        snooze30Btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ReminderScheduler.snooze(MainActivity.this, 30);
                updateViews();
            }
        });
        snoozeRow.addView(snooze30Btn);
        pingBlock.addView(snoozeRow, sRowLp);

        pingWrapper.addView(pingBlock);
        centerCol.addView(pingWrapper);

        // Cue List + Empty Box
        FrameLayout listInner = new FrameLayout(this);
        listView = new ListView(this);
        listView.setDivider(null);
        listView.setDividerHeight(0);
        listView.setClipToPadding(false);
        listView.setPadding(dp(12), dp(6), dp(12), dp(80));
        adapter = new TaskAdapter();
        listView.setAdapter(adapter);
        listInner.addView(listView, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        emptyView = new TextView(this);
        emptyView.setText("LIST EMPTY // TAP + TO CAPTURE CUE");
        emptyView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        emptyView.setPadding(dp(16), dp(24), dp(16), dp(24));
        FrameLayout.LayoutParams empLp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        empLp.leftMargin = dp(12);
        empLp.rightMargin = dp(12);
        empLp.topMargin = dp(10);
        listInner.addView(emptyView, empLp);

        centerCol.addView(listInner, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        listHost.addView(centerCol, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Flat Square '+' FAB (0dp corners, 0dp shadow)
        fabBtn = new TextView(this);
        fabBtn.setText("+");
        fabBtn.setContentDescription("Add cue");
        fabBtn.setGravity(Gravity.CENTER);
        fabBtn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        fabBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
        fabBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showQuickAddDialog();
            }
        });
        FrameLayout.LayoutParams fabLp = new FrameLayout.LayoutParams(dp(54), dp(54));
        fabLp.gravity = Gravity.BOTTOM | Gravity.END;
        fabLp.rightMargin = dp(14);
        fabLp.bottomMargin = dp(14);
        listHost.addView(fabBtn, fabLp);

        // 3. Bottom Notification Config Bar
        bottomDivider = new View(this);
        rootLayout.addView(bottomDivider, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

        configBar = new LinearLayout(this);
        configBar.setOrientation(LinearLayout.VERTICAL);
        configBar.setPadding(dp(12), dp(10), dp(12), dp(12));

        LinearLayout cfgTop = new LinearLayout(this);
        cfgTop.setOrientation(LinearLayout.HORIZONTAL);
        cfgTop.setGravity(Gravity.CENTER_VERTICAL);

        configLabelView = new TextView(this);
        configLabelView.setText("NOTIFY_EVERY:");
        configLabelView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        configLabelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        cfgTop.addView(configLabelView);

        valBoxView = new TextView(this);
        valBoxView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        valBoxView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        valBoxView.setPadding(dp(7), dp(2), dp(7), dp(2));
        LinearLayout.LayoutParams vbLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vbLp.leftMargin = dp(6);
        cfgTop.addView(valBoxView, vbLp);

        cfgTop.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        onOffBtn = new TextView(this);
        onOffBtn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        onOffBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        onOffBtn.setPadding(dp(11), dp(4), dp(11), dp(4));
        onOffBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean next = !Prefs.isNotifyEnabled(MainActivity.this);
                Prefs.setNotifyEnabled(MainActivity.this, next);
                if (next) requestNotificationPermissionIfNeeded();
                ReminderScheduler.scheduleOrCancel(MainActivity.this);
                updateViews();
            }
        });
        cfgTop.addView(onOffBtn);
        configBar.addView(cfgTop);

        LinearLayout cfgBot = new LinearLayout(this);
        cfgBot.setOrientation(LinearLayout.HORIZONTAL);
        cfgBot.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams botLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        botLp.topMargin = dp(8);

        presetChips.clear();
        for (final int mins : PRESET_MINUTES) {
            TextView chip = new TextView(this);
            chip.setText(Prefs.formatInterval(mins));
            chip.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            chip.setPadding(dp(9), dp(5), dp(9), dp(5));
            chip.setTag(mins);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.setIntervalMinutes(MainActivity.this, mins);
                    ReminderScheduler.scheduleOrCancel(MainActivity.this);
                    updateViews();
                }
            });
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cLp.rightMargin = dp(6);
            cfgBot.addView(chip, cLp);
            presetChips.add(chip);
        }

        cfgBot.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        testBtn = new TextView(this);
        testBtn.setText("TEST PING");
        testBtn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        testBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        testBtn.setPadding(dp(9), dp(5), dp(9), dp(5));
        testBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                triggerTestPing();
            }
        });
        cfgBot.addView(testBtn);
        configBar.addView(cfgBot, botLp);

        rootLayout.addView(configBar, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(rootLayout);
    }

    private void applyTheme() {
        int bg = isInverted ? BLACK : WHITE;
        int fg = isInverted ? WHITE : BLACK;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(BLACK);
        }

        rootLayout.setBackgroundColor(bg);
        topBar.setBackgroundColor(bg);
        topDivider.setBackgroundColor(fg);
        appTitleView.setTextColor(fg);
        appSubView.setTextColor(fg);
        invBtn.setTextColor(fg);
        invBtn.setBackground(flatBox(bg, fg, dp(2)));

        listHost.setBackgroundColor(bg);
        pingBlock.setBackground(flatBox(fg, fg, dp(2)));
        pingHeadLeft.setTextColor(bg);
        pingHeadRight.setTextColor(bg);
        pingSubView.setTextColor(bg);
        snooze10Btn.setTextColor(fg);
        snooze10Btn.setBackground(flatBox(bg, bg, dp(2)));
        snooze30Btn.setTextColor(fg);
        snooze30Btn.setBackground(flatBox(bg, bg, dp(2)));

        emptyView.setTextColor(fg);
        emptyView.setBackground(dashedBox(bg, fg, dp(2)));

        fabBtn.setTextColor(bg);
        fabBtn.setBackground(flatBox(fg, fg, dp(3)));

        bottomDivider.setBackgroundColor(fg);
        configBar.setBackgroundColor(bg);
        configLabelView.setTextColor(fg);
        valBoxView.setTextColor(bg);
        valBoxView.setBackground(flatBox(fg, fg, dp(2)));
        testBtn.setTextColor(fg);
        testBtn.setBackground(flatBox(bg, fg, dp(2)));

        updateViews();
    }

    private void refreshDataAndSchedule() {
        refreshListOnly();
        ReminderScheduler.scheduleOrCancel(this);
    }

    private void refreshListOnly() {
        tasks.clear();
        tasks.addAll(db.getAllTasks());
        adapter.notifyDataSetChanged();
        emptyView.setVisibility(tasks.isEmpty() ? View.VISIBLE : View.GONE);
        updateViews();
    }

    private void updateViews() {
        int bg = isInverted ? BLACK : WHITE;
        int fg = isInverted ? WHITE : BLACK;

        int pending = db.getPendingCount();
        TaskItem first = db.getFirstPendingTask();
        int mins = Prefs.getIntervalMinutes(this);
        boolean enabled = Prefs.isNotifyEnabled(this);
        String snooze = Prefs.getSnoozeLabel(this);
        String iv = Prefs.formatInterval(mins);

        valBoxView.setText(iv);

        if (!enabled) {
            appSubView.setText("REMINDERS OFF");
            statusPillBtn.setText("OFF");
            statusPillBtn.setTextColor(fg);
            statusPillBtn.setBackground(flatBox(bg, fg, dp(2)));

            onOffBtn.setText("OFF");
            onOffBtn.setTextColor(fg);
            onOffBtn.setBackground(flatBox(bg, fg, dp(2)));

            pingHeadLeft.setText("NOTIFICATIONS PAUSED");
        } else if (pending == 0) {
            appSubView.setText("0 ACTIVE CUES");
            statusPillBtn.setText(iv + " · IDLE");
            statusPillBtn.setTextColor(fg);
            statusPillBtn.setBackground(flatBox(bg, fg, dp(2)));

            onOffBtn.setText("ON");
            onOffBtn.setTextColor(bg);
            onOffBtn.setBackground(flatBox(fg, fg, dp(2)));

            pingHeadLeft.setText("IDLE // NO PENDING CUES");
        } else {
            appSubView.setText(pending == 1 ? "1 ACTIVE CUE" : pending + " ACTIVE CUES");
            statusPillBtn.setText(iv);
            statusPillBtn.setTextColor(bg);
            statusPillBtn.setBackground(flatBox(fg, fg, dp(2)));

            onOffBtn.setText("ON");
            onOffBtn.setTextColor(bg);
            onOffBtn.setBackground(flatBox(fg, fg, dp(2)));

            pingHeadLeft.setText(TextUtils.isEmpty(snooze) ? ("NEXT PING: " + iv) : ("NEXT PING: " + snooze));
        }

        pingHeadRight.setText(pending + " LEFT");
        pingSubView.setText(first != null ? ("CUE: " + first.title) : "TAP + TO ADD A CUE");
        snoozeRow.setVisibility(enabled && pending > 0 ? View.VISIBLE : View.GONE);

        for (TextView chip : presetChips) {
            boolean active = ((Integer) chip.getTag()) == mins;
            chip.setTextColor(active ? bg : fg);
            chip.setBackground(flatBox(active ? fg : bg, fg, dp(2)));
        }
    }

    private void showQuickAddDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(14), dp(18), dp(4));

        final EditText cueEt = new EditText(this);
        cueEt.setHint("E.G. TURN OFF STOVE");
        cueEt.setSingleLine(true);
        cueEt.setTypeface(Typeface.MONOSPACE);
        box.addView(cueEt);

        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("ADD 1-LINE MEMORY CUE");
        b.setView(box);
        b.setNegativeButton("CANCEL", null);
        b.setPositiveButton("SAVE", null);

        final AlertDialog dlg = b.create();
        dlg.setOnShowListener(dialog -> {
            Button ok = dlg.getButton(AlertDialog.BUTTON_POSITIVE);
            ok.setOnClickListener(v -> {
                String t = cueEt.getText().toString().trim();
                if (TextUtils.isEmpty(t)) {
                    cueEt.setError("ENTER A CUE");
                    return;
                }
                db.insertTask(t);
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

    private GradientDrawable flatBox(int fill, int strokeColor, int strokePx) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setStroke(strokePx, strokeColor);
        return d;
    }

    private GradientDrawable dashedBox(int fill, int strokeColor, int strokePx) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setStroke(strokePx, strokeColor, dp(6), dp(4));
        return d;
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
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setPadding(dp(10), dp(10), dp(10), dp(10));

                TextView check = new TextView(MainActivity.this);
                check.setGravity(Gravity.CENTER);
                check.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                check.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                LinearLayout.LayoutParams chkLp = new LinearLayout.LayoutParams(dp(24), dp(24));
                chkLp.rightMargin = dp(10);
                card.addView(check, chkLp);

                TextView title = new TextView(MainActivity.this);
                title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                title.setTypeface(Typeface.DEFAULT_BOLD);
                card.addView(title, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView del = new TextView(MainActivity.this);
                del.setText("DEL");
                del.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                del.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                del.setPadding(dp(7), dp(3), dp(7), dp(3));
                LinearLayout.LayoutParams delLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                delLp.leftMargin = dp(8);
                card.addView(del, delLp);

                wrapper.addView(card, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                h = new ViewHolder(card, check, title, del);
                wrapper.setTag(h);
                convertView = wrapper;
            } else {
                h = (ViewHolder) convertView.getTag();
            }

            final TaskItem item = getItem(position);
            int bg = isInverted ? BLACK : WHITE;
            int fg = isInverted ? WHITE : BLACK;

            if (item.done) {
                h.card.setBackground(dashedBox(bg, fg, dp(2)));
                h.check.setText("X");
                h.check.setTextColor(bg);
                h.check.setBackground(flatBox(fg, fg, dp(2)));
                h.title.setPaintFlags(h.title.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            } else {
                h.card.setBackground(flatBox(bg, fg, dp(2)));
                h.check.setText("");
                h.check.setTextColor(fg);
                h.check.setBackground(flatBox(bg, fg, dp(2)));
                h.title.setPaintFlags(h.title.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            }

            h.title.setText(item.title);
            h.title.setTextColor(fg);
            h.del.setTextColor(fg);
            h.del.setBackground(flatBox(bg, fg, dp(2)));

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
        final TextView del;

        ViewHolder(LinearLayout card, TextView check, TextView title, TextView del) {
            this.card = card;
            this.check = check;
            this.title = title;
            this.del = del;
        }
    }
}
