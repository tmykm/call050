package jp.local.call050;

import android.app.Activity;
import android.app.role.RoleManager;
import android.content.ActivityNotFoundException;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private static final int REQUEST_SCREENING = 1;
    private static final int PREFIX_INPUT_ID = 0x00050101;
    private static final int TEXT = Color.rgb(24, 37, 37);
    private static final int SECONDARY = Color.rgb(62, 79, 77);
    private static final int ACCENT = Color.rgb(7, 94, 88);
    private static final int PAGE = Color.rgb(246, 249, 248);

    private RoleManager roleManager;
    private TextView status;
    private Button enableButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        roleManager = getSystemService(RoleManager.class);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(PAGE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            scroll.setOnApplyWindowInsetsListener((view, windowInsets) -> {
                Insets safeArea = windowInsets.getInsets(
                        WindowInsets.Type.systemBars()
                                | WindowInsets.Type.displayCutout()
                                | WindowInsets.Type.ime());
                view.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom);
                return WindowInsets.CONSUMED;
            });
        } else {
            scroll.setFitsSystemWindows(true);
        }
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(24), dp(32), dp(24), dp(24));
        page.setFocusableInTouchMode(true);
        scroll.addView(page);
        setContentView(scroll);

        TextView heading = label("050着信フィルター", 28, TEXT);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setAccessibilityHeading(true);
        add(page, heading, 0);
        add(page, label("050と指定した国番号の着信をフィルタリングします。", 16, SECONDARY), 8);

        status = label("", 16, ACCENT);
        status.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(page, status, 28);

        enableButton = actionButton("着信フィルターを有効にする");
        enableButton.setOnClickListener(view -> requestScreening());
        add(page, enableButton, 10);

        TextView action = label("050番号が着信したとき", 18, TEXT);
        action.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        action.setAccessibilityHeading(true);
        add(page, action, 26);

        RadioGroup choices = new RadioGroup(this);
        choices.setOrientation(RadioGroup.VERTICAL);
        int silence = addChoice(choices, "消音する");
        int reject = addChoice(choices, "着信を拒否する");
        int off = addChoice(choices, "何もしない");
        switch (Mode.load(this)) {
            case SILENCE: choices.check(silence); break;
            case REJECT: choices.check(reject); break;
            case OFF: choices.check(off); break;
        }
        choices.setOnCheckedChangeListener((group, checked) -> {
            if (checked == silence) Mode.SILENCE.save(this);
            if (checked == reject) Mode.REJECT.save(this);
            if (checked == off) Mode.OFF.save(this);
        });
        add(page, choices, 6);

        add(page, label("050と日本の国番号付きの＋81 50が対象です。", 14, SECONDARY), 8);
        addInternationalSettings(page);
        add(page, label("連絡先に登録した番号は通常どおり着信します。", 14, SECONDARY), 22);
        add(page, label("このアプリは判定した番号を保存せず、通信や広告も行いません。", 14, SECONDARY), 10);
        updateStatus();
    }

    private void addInternationalSettings(LinearLayout page) {
        TextView title = label("国番号で着信を拒否する", 18, TEXT);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setAccessibilityHeading(true);
        title.setLabelFor(PREFIX_INPUT_ID);
        add(page, title, 26);
        add(page, label("「+1」「+44」のように1行ずつ入力します。空欄で保存すると解除できます。", 14, SECONDARY), 6);

        EditText prefixes = new EditText(this);
        prefixes.setId(PREFIX_INPUT_ID);
        prefixes.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        prefixes.setGravity(Gravity.TOP | Gravity.START);
        prefixes.setMinLines(2);
        prefixes.setMaxLines(5);
        prefixes.setHint("+1");
        prefixes.setTextColor(TEXT);
        prefixes.setText(InternationalPrefixes.load(this));
        add(page, prefixes, 6);

        TextView saved = label(prefixStatus(InternationalPrefixes.load(this)), 14, ACCENT);
        saved.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        add(page, saved, 6);
        Button save = actionButton("拒否する番号を保存");
        save.setOnClickListener(view -> {
            try {
                String normalized = NumberRule.normalizePrefixes(prefixes.getText().toString());
                InternationalPrefixes.save(this, normalized);
                prefixes.setError(null);
                prefixes.setText(normalized);
                saved.setText(prefixStatus(normalized));
                InputMethodManager keyboard = getSystemService(InputMethodManager.class);
                if (keyboard != null) {
                    keyboard.hideSoftInputFromWindow(prefixes.getWindowToken(), 0);
                }
                page.requestFocus();
            } catch (IllegalArgumentException invalidPrefix) {
                prefixes.setError(invalidPrefix.getMessage());
                prefixes.requestFocus();
            }
        });
        add(page, save, 10);
    }

    private String prefixStatus(String prefixes) {
        return prefixes.isEmpty()
                ? "国番号での拒否は無効です。"
                : "拒否する先頭番号　" + prefixes.replace("\n", "、");
    }

    private Button actionButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(15);
        button.setMinHeight(dp(52));
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(12));
        background.setColor(ACCENT);
        button.setBackground(new RippleDrawable(
                ColorStateList.valueOf(0x33FFFFFF), background, null));
        return button;
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    private void requestScreening() {
        try {
            startActivityForResult(
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING),
                    REQUEST_SCREENING);
        } catch (ActivityNotFoundException error) {
            status.setText("この端末では着信フィルターの選択画面を開けませんでした。");
        }
    }

    private void updateStatus() {
        boolean available = roleManager != null
                && roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING);
        boolean active = available && roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING);
        if (!available) {
            status.setText("この端末では着信フィルターを選択できません。");
        } else if (active) {
            status.setText("このアプリが着信フィルターに選択されています。");
        } else {
            status.setText("着信フィルターは未設定です。");
        }
        enableButton.setVisibility(available && !active ? View.VISIBLE : View.GONE);
    }

    private TextView label(String text, int size, int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        view.setTextColor(color);
        view.setLineSpacing(dp(3), 1f);
        return view;
    }

    private int addChoice(RadioGroup group, String text) {
        RadioButton choice = new RadioButton(this);
        choice.setId(View.generateViewId());
        choice.setText(text);
        choice.setTextColor(TEXT);
        choice.setTextSize(16);
        choice.setButtonTintList(ColorStateList.valueOf(ACCENT));
        choice.setMinHeight(dp(50));
        group.addView(choice, new RadioGroup.LayoutParams(-1, -2));
        return choice.getId();
    }

    private void add(LinearLayout layout, View view, int topMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(topMargin);
        layout.addView(view, params);
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }
}
