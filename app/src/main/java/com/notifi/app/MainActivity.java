package com.notifi.app;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.content.pm.PackageManager;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.BaseAdapter;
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
    private TextView passiveTagView;

    private FrameLayout listHost;
    private ListView listView;
    private TextView emptyView;
    private TextView dollarBtn;
    private TextView plusBtn;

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

        // Minimal Top Bar: NOTIFI + count on left, passive interval tag on right
        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(14), dp(12), dp(14), dp(12));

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

        passiveTagView = new TextView(this);
        passiveTagView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        passiveTagView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        passiveTagView.setPadding(dp(8), dp(4), dp(8), dp(4));
        topBar.addView(passiveTagView);

        rootLayout.addView(topBar, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        topDivider = new View(this);
        rootLayout.addView(topDivider, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

        // Full-Height Cue List + Centered Empty Text + Stacked '$' and '+' Buttons
        listHost = new FrameLayout(this);
        rootLayout.addView(listHost, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        listView = new ListView(this);
        listView.setDivider(null);
        listView.setDividerHeight(0);
        listView.setClipToPadding(false);
        listView.setPadding(dp(12), dp(12), dp(12), dp(140));
        adapter = new TaskAdapter();
        listView.setAdapter(adapter);
        listHost.addView(listView, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        emptyView = new TextView(this);
        emptyView.setText("No tasks for today :)");
        emptyView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        emptyView.setPadding(dp(24), dp(24), dp(24), dp(24));
        listHost.addView(emptyView, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Same-size '$' directly above '+' at bottom-right
        LinearLayout fabStack = new LinearLayout(this);
        fabStack.setOrientation(LinearLayout.VERTICAL);

        dollarBtn = new TextView(this);
        dollarBtn.setText("$");
        dollarBtn.setContentDescription("Open config");
        dollarBtn.setGravity(Gravity.CENTER);
        dollarBtn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        dollarBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        dollarBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showConfigSheet();
            }
        });
        LinearLayout.LayoutParams dollarLp = new LinearLayout.LayoutParams(dp(54), dp(54));
        dollarLp.bottomMargin = dp(10);
        fabStack.addView(dollarBtn, dollarLp);

        plusBtn = new TextView(this);
        plusBtn.setText("+");
        plusBtn.setContentDescription("Add cue");
        plusBtn.setGravity(Gravity.CENTER);
        plusBtn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        plusBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        plusBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showQuickAddSheet();
            }
        });
        fabStack.addView(plusBtn, new LinearLayout.LayoutParams(dp(54), dp(54)));

        FrameLayout.LayoutParams stackLp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stackLp.gravity = Gravity.BOTTOM | Gravity.END;
        stackLp.rightMargin = dp(14);
        stackLp.bottomMargin = dp(14);
        listHost.addView(fabStack, stackLp);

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
        passiveTagView.setTextColor(fg);
        passiveTagView.setBackground(flatBox(bg, fg, dp(2)));

        listHost.setBackgroundColor(bg);
        emptyView.setTextColor(fg);

        dollarBtn.setTextColor(fg);
        dollarBtn.setBackground(flatBox(bg, fg, dp(3)));

        plusBtn.setTextColor(bg);
        plusBtn.setBackground(flatBox(fg, fg, dp(3)));

        updateHeaderStatus();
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
        updateHeaderStatus();
    }

    private void updateHeaderStatus() {
        int pending = db.getPendingCount();
        boolean enabled = Prefs.isNotifyEnabled(this);
        String snooze = Prefs.getSnoozeLabel(this);
        String iv = Prefs.formatInterval(Prefs.getIntervalMinutes(this));

        appSubView.setText(pending == 1 ? "1 ACTIVE CUE" : pending + " ACTIVE CUES");
        if (!enabled) {
            passiveTagView.setText("OFF");
        } else if (!TextUtils.isEmpty(snooze)) {
            passiveTagView.setText("SNZ " + snooze.replace(" SNOOZE", ""));
        } else {
            passiveTagView.setText(iv);
        }
    }

    private Dialog createBottomDialog(View content) {
        Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dlg.setContentView(content);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0x00000000));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0.65f);
        }
        return dlg;
    }

    private void showQuickAddSheet() {
        final int bg = isInverted ? BLACK : WHITE;
        final int fg = isInverted ? WHITE : BLACK;

        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackgroundColor(bg);

        View topBorder = new View(this);
        topBorder.setBackgroundColor(fg);
        sheet.addView(topBorder, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(4)));

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(14), dp(14), dp(14), dp(14));

        TextView label = new TextView(this);
        label.setText("ADD 1-LINE MEMORY CUE");
        label.setTextColor(fg);
        label.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        inner.addView(label);

        final EditText cueEt = new EditText(this);
        cueEt.setHint("E.G. TURN OFF STOVE");
        cueEt.setHintTextColor(isInverted ? 0xFF999999 : 0xFF666666);
        cueEt.setTextColor(fg);
        cueEt.setSingleLine(true);
        cueEt.setTypeface(Typeface.MONOSPACE);
        cueEt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        cueEt.setPadding(dp(10), dp(10), dp(10), dp(10));
        cueEt.setBackground(flatBox(bg, fg, dp(2)));
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        etLp.topMargin = dp(10);
        inner.addView(cueEt, etLp);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.END);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(10);

        TextView cancelBtn = new TextView(this);
        cancelBtn.setText("CANCEL");
        cancelBtn.setTextColor(fg);
        cancelBtn.setBackground(flatBox(bg, fg, dp(2)));
        cancelBtn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        cancelBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        cancelBtn.setPadding(dp(12), dp(8), dp(12), dp(8));
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cLp.rightMargin = dp(8);
        btnRow.addView(cancelBtn, cLp);

        TextView saveBtn = new TextView(this);
        saveBtn.setText("SAVE");
        saveBtn.setTextColor(bg);
        saveBtn.setBackground(flatBox(fg, fg, dp(2)));
        saveBtn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        saveBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        saveBtn.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnRow.addView(saveBtn);

        inner.addView(btnRow, rowLp);
        sheet.addView(inner);

        final Dialog dlg = createBottomDialog(sheet);
        cancelBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        });
        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String t = cueEt.getText().toString().trim();
                if (TextUtils.isEmpty(t)) {
                    cueEt.setError("ENTER A CUE");
                    return;
                }
                db.insertTask(t);
                dlg.dismiss();
                requestNotificationPermissionIfNeeded();
                refreshDataAndSchedule();
            }
        });
        dlg.show();
    }

    private void showConfigSheet() {
        final LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        final Dialog dlg = createBottomDialog(container);
        populateConfigSheet(container, dlg);
        dlg.show();
    }

    private void populateConfigSheet(final LinearLayout container, final Dialog dlg) {
        container.removeAllViews();
        final int bg = isInverted ? BLACK : WHITE;
        final int fg = isInverted ? WHITE : BLACK;
        container.setBackgroundColor(bg);

        View topBorder = new View(this);
        topBorder.setBackgroundColor(fg);
        container.addView(topBorder, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(4)));

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(14), dp(12), dp(14), dp(14));

        // Header: $ CONFIG   [X]
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(0, 0, 0, dp(8));

        TextView headTitle = new TextView(this);
        headTitle.setText("$ CONFIG");
        headTitle.setTextColor(fg);
        headTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        headTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        head.addView(headTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView closeBtn = cfgChip("X", false, bg, fg);
        closeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        });
        head.addView(closeBtn);
        inner.addView(head);
        addDivider(inner, fg, dp(3));

        // Row 1: EVERY -> 10M 30M 1H
        int curMins = Prefs.getIntervalMinutes(this);
        LinearLayout r1 = cfgRow("EVERY", bg, fg);
        for (final int m : PRESET_MINUTES) {
            TextView chip = cfgChip(Prefs.formatInterval(m), curMins == m, bg, fg);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.setIntervalMinutes(MainActivity.this, m);
                    ReminderScheduler.scheduleOrCancel(MainActivity.this);
                    updateHeaderStatus();
                    populateConfigSheet(container, dlg);
                }
            });
            addChipWithGap(r1, chip);
        }
        inner.addView(r1);
        addDivider(inner, fg, dp(2));

        // Row 2: NOTIFY -> ON / OFF
        final boolean enabled = Prefs.isNotifyEnabled(this);
        LinearLayout r2 = cfgRow("NOTIFY", bg, fg);
        TextView toggleBtn = cfgChip(enabled ? "ON" : "OFF", enabled, bg, fg);
        toggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean next = !enabled;
                Prefs.setNotifyEnabled(MainActivity.this, next);
                if (next) requestNotificationPermissionIfNeeded();
                ReminderScheduler.scheduleOrCancel(MainActivity.this);
                updateHeaderStatus();
                populateConfigSheet(container, dlg);
            }
        });
        r2.addView(toggleBtn);
        inner.addView(r2);
        addDivider(inner, fg, dp(2));

        // Row 3: SNOOZE -> +10M / +30M
        String snz = Prefs.getSnoozeLabel(this);
        LinearLayout r3 = cfgRow("SNOOZE", bg, fg);
        for (final int s : new int[]{10, 30}) {
            final String tag = "+" + s + "M SNOOZE";
            TextView snzChip = cfgChip("+" + s + "M", tag.equals(snz), bg, fg);
            snzChip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ReminderScheduler.snooze(MainActivity.this, s);
                    updateHeaderStatus();
                    dlg.dismiss();
                }
            });
            addChipWithGap(r3, snzChip);
        }
        inner.addView(r3);
        addDivider(inner, fg, dp(2));

        // Row 4: INVERT -> W/B / B/W
        LinearLayout r4 = cfgRow("INVERT", bg, fg);
        TextView invChip = cfgChip(isInverted ? "B/W" : "W/B", isInverted, bg, fg);
        invChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                isInverted = !isInverted;
                Prefs.setDarkMode(MainActivity.this, isInverted);
                applyTheme();
                adapter.notifyDataSetChanged();
                populateConfigSheet(container, dlg);
            }
        });
        r4.addView(invChip);
        inner.addView(r4);
        addDivider(inner, fg, dp(2));

        // Row 5: PING -> TEST (30M)
        LinearLayout r5 = cfgRow("PING", bg, fg);
        TextView pingChip = cfgChip("TEST (" + Prefs.formatInterval(curMins) + ")", false, bg, fg);
        pingChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
                requestNotificationPermissionIfNeeded();
                ReminderScheduler.showNotification(MainActivity.this, true);
            }
        });
        r5.addView(pingChip);
        inner.addView(r5);

        container.addView(inner);
    }

    private LinearLayout cfgRow(String labelText, int bg, int fg) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));

        TextView lbl = new TextView(this);
        lbl.setText(labelText);
        lbl.setTextColor(fg);
        lbl.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        row.addView(lbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    private TextView cfgChip(String text, boolean active, int bg, int fg) {
        TextView btn = new TextView(this);
        btn.setText(text);
        btn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        btn.setPadding(dp(9), dp(5), dp(9), dp(5));
        btn.setTextColor(active ? bg : fg);
        btn.setBackground(flatBox(active ? fg : bg, fg, dp(2)));
        return btn;
    }

    private void addChipWithGap(LinearLayout row, View chip) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(6);
        row.addView(chip, lp);
    }

    private void addDivider(LinearLayout parent, int color, int heightPx) {
        View d = new View(this);
        d.setBackgroundColor(color);
        parent.addView(d, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, heightPx));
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
                card.setPadding(dp(10), dp(11), dp(10), dp(11));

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
