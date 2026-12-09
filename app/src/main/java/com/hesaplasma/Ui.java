package com.hesaplasma;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.method.DigitsKeyListener;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

/** Ortak görünüm parçaları: renkler, yazılar, kartlar, düğmeler. Ölçüler dp'dir. */
final class Ui {
    static final int M = ViewGroup.LayoutParams.MATCH_PARENT, W = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int[] AVATARS = {
            0xFFC24A1F, 0xFF7446D6, 0xFF0E7C93, 0xFFBE3079, 0xFF35803A,
            0xFF94660A, 0xFF4558CE, 0xFFAD3535, 0xFF0D7A6C, 0xFF7D5A50,
    };

    final Activity a;
    final int bg, card, field, ink, sub, line, accent, onAccent, accentSoft, pos, neg;

    Ui(Activity a) {
        this.a = a;
        bg = a.getColor(R.color.bg);
        card = a.getColor(R.color.card);
        field = a.getColor(R.color.field);
        ink = a.getColor(R.color.ink);
        sub = a.getColor(R.color.sub);
        line = a.getColor(R.color.line);
        accent = a.getColor(R.color.accent);
        onAccent = a.getColor(R.color.on_accent);
        accentSoft = a.getColor(R.color.accent_soft);
        pos = a.getColor(R.color.pos);
        neg = a.getColor(R.color.neg);
    }

    int dp(float v) {
        return Math.round(v * a.getResources().getDisplayMetrics().density);
    }

    private int px(int v) {
        return v > 0 ? dp(v) : v;
    }

    // ---- yerleşim ----

    LinearLayout col() {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout row() {
        LinearLayout l = new LinearLayout(a);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(px(w), px(h));
    }

    LinearLayout.LayoutParams lp(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = lp(w, h);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    /** Satırda kalan genişliği kaplar. */
    LinearLayout.LayoutParams fill() {
        return new LinearLayout.LayoutParams(0, W, 1);
    }

    /** Sütunda kalan yüksekliği kaplar. */
    LinearLayout.LayoutParams fillHeight() {
        return new LinearLayout.LayoutParams(M, 0, 1);
    }

    FrameLayout.LayoutParams at(int w, int h, int gravity, int margin) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(px(w), px(h), gravity);
        int m = dp(margin);
        p.setMargins(m, m, m, m);
        return p;
    }

    void pad(View v, int l, int t, int r, int b) {
        v.setPadding(dp(l), dp(t), dp(r), dp(b));
    }

    /** Kaydırılan sayfa içeriği; altta "+" düğmesinin kapatmaması için boşluk bırakır. */
    LinearLayout page() {
        LinearLayout l = col();
        pad(l, 16, 4, 16, 112);
        return l;
    }

    LinearLayout card() {
        LinearLayout l = col();
        l.setBackground(round(card, 20));
        l.setClipToOutline(true);
        return l;
    }

    View divider(int startInset) {
        View v = new View(a);
        v.setBackgroundColor(line);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(M, Math.max(1, dp(1)));
        p.setMarginStart(dp(startInset));
        v.setLayoutParams(p);
        return v;
    }

    // ---- çizim ----

    GradientDrawable round(int color, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        return g;
    }

    Drawable ripple(Drawable content, float radius) {
        int wave = Color.argb(36, Color.red(ink), Color.green(ink), Color.blue(ink));
        return new RippleDrawable(ColorStateList.valueOf(wave), content, round(Color.WHITE, radius));
    }

    // ---- yazı ve simge ----

    TextView text(CharSequence s, float sp, int color, boolean bold) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    TextView oneLine(TextView t) {
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    /** Tutarlar: eşit genişlikte rakam, tek satır. */
    TextView amount(String s, float sp, int color) {
        TextView t = text(s, sp, color, true);
        t.setFontFeatureSettings("tnum");
        t.setSingleLine(true);
        return t;
    }

    TextView label(String s) {
        TextView t = text(s, 14, sub, true);
        t.setLayoutParams(lp(W, W, 4, 24, 4, 8));
        if (android.os.Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        return t;
    }

    ImageView icon(int res, int color, int size) {
        ImageView v = new ImageView(a);
        v.setImageResource(res);
        v.setImageTintList(ColorStateList.valueOf(color));
        v.setLayoutParams(lp(size, size));
        return v;
    }

    TextView avatar(Person p, int size) {
        String name = p.name.trim();
        String initial = name.isEmpty() ? "?" : name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase(Money.TR);
        TextView t = circle(initial, AVATARS[Math.floorMod(p.color, AVATARS.length)], size);
        if (p.gone) t.setAlpha(.5f);
        return t;
    }

    TextView circle(String s, int color, int size) {
        TextView t = text(s, 10, Color.WHITE, true);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, dp(size) * .42f);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        t.setBackground(g);
        t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        t.setLayoutParams(lp(size, size));
        return t;
    }

    // ---- dokunulabilir parçalar ----

    <T extends View> T press(T v, Runnable r) {
        v.setClickable(true);
        v.setFocusable(true);
        v.setOnClickListener(x -> r.run());
        v.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName("android.widget.Button");
            }
        });
        return v;
    }

    LinearLayout button(String s, int icon, int back, int front, Runnable r) {
        LinearLayout b = row();
        b.setGravity(Gravity.CENTER);
        b.setMinimumHeight(dp(56));
        pad(b, 20, 8, 20, 8);
        b.setBackground(ripple(round(back, 18), 18));
        if (icon != 0) {
            b.addView(icon(icon, front, 22));
            b.addView(new View(a), lp(10, 1));
        }
        b.addView(text(s, 16, front, true));
        return press(b, r);
    }

    LinearLayout primary(String s, int icon, Runnable r) {
        return button(s, icon, accent, onAccent, r);
    }

    LinearLayout soft(String s, int icon, Runnable r) {
        return button(s, icon, accentSoft, accent, r);
    }

    ImageView iconButton(int res, String desc, int color, Runnable r) {
        ImageView v = icon(res, color, 48);
        pad(v, 12, 12, 12, 12);
        v.setBackground(ripple(null, 24));
        v.setContentDescription(desc);
        return press(v, r);
    }

    ImageView fab(String desc, Runnable r) {
        ImageView v = icon(R.drawable.ic_add, onAccent, 64);
        pad(v, 18, 18, 18, 18);
        v.setBackground(ripple(round(accent, 32), 32));
        v.setElevation(dp(6));
        v.setContentDescription(desc);
        v.setLayoutParams(at(64, 64, Gravity.BOTTOM | Gravity.END, 20));
        return press(v, r);
    }

    LinearLayout topBar(String title, int navIcon, String navDesc, Runnable nav) {
        LinearLayout bar = row();
        pad(bar, 4, 6, 8, 6);
        bar.setMinimumHeight(dp(60));
        bar.addView(iconButton(navIcon, navDesc, ink, nav));
        TextView t = oneLine(text(title, 20, ink, true));
        pad(t, 4, 0, 8, 0);
        bar.addView(t, fill());
        return bar;
    }

    LinearLayout empty(int icon, String title, String message) {
        LinearLayout l = col();
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        pad(l, 24, 72, 24, 24);
        ImageView v = icon(icon, accent, 72);
        pad(v, 20, 20, 20, 20);
        v.setBackground(round(accentSoft, 36));
        l.addView(v);
        TextView t = text(title, 20, ink, true);
        t.setGravity(Gravity.CENTER);
        l.addView(t, lp(W, W, 0, 20, 0, 6));
        TextView m = text(message, 16, sub, false);
        m.setGravity(Gravity.CENTER);
        l.addView(m);
        return l;
    }

    // ---- giriş alanları ----

    EditText input(String hint, int maxLength) {
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setHintTextColor(sub);
        e.setTextColor(ink);
        e.setTextSize(17);
        e.setSingleLine(true);
        e.setMinHeight(dp(56));
        pad(e, 16, 10, 16, 10);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
        e.setBackground(fieldBackground());
        return e;
    }

    /** Yalnızca rakam, nokta ve virgül kabul eder; eksi işareti yazılamaz. */
    EditText number(String hint) {
        EditText e = input(hint, 15);
        e.setKeyListener(DigitsKeyListener.getInstance("0123456789.,"));
        e.setRawInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setFontFeatureSettings("tnum");
        return e;
    }

    private Drawable fieldBackground() {
        GradientDrawable on = round(field, 16);
        on.setStroke(dp(2), accent);
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, on);
        s.addState(new int[]{}, round(field, 16));
        return s;
    }

    static void onText(EditText e, Consumer<String> f) {
        e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int i, int n, int m) {}
            @Override public void onTextChanged(CharSequence s, int i, int n, int m) {}
            @Override public void afterTextChanged(Editable s) {
                f.accept(s.toString());
            }
        });
    }

    // ---- diyalog ve tarih ----

    void confirm(String title, String message, String yes, Runnable r) {
        new AlertDialog.Builder(a).setTitle(title).setMessage(message)
                .setPositiveButton(yes, (d, w) -> r.run())
                .setNegativeButton("Vazgeç", null).show();
    }

    void alert(String title, String message) {
        new AlertDialog.Builder(a).setTitle(title).setMessage(message).setPositiveButton("Tamam", null).show();
    }

    static String date(long epochDay) {
        LocalDate d = LocalDate.ofEpochDay(epochDay), today = LocalDate.now();
        if (d.equals(today)) return "Bugün";
        if (d.equals(today.minusDays(1))) return "Dün";
        return d.format(DateTimeFormatter.ofPattern(d.getYear() == today.getYear() ? "d MMMM EEEE" : "d MMMM yyyy", Money.TR));
    }

    /** Ortadan sola (borç) ya da sağa (alacak) uzayan bakiye çubuğu. ratio: -1..1 */
    View balanceBar(float ratio) {
        return new Bar(a, ratio, line, ratio < 0 ? neg : pos, dp(6));
    }

    private static final class Bar extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float ratio;
        private final int track, color, thickness;

        Bar(Context c, float ratio, int track, int color, int thickness) {
            super(c);
            this.ratio = ratio;
            this.track = track;
            this.color = color;
            this.thickness = thickness;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), mid = w / 2, r = thickness / 2f;
            paint.setColor(track);
            c.drawRoundRect(0, 0, w, thickness, r, r, paint);
            if (ratio == 0) return;
            paint.setColor(color);
            float end = mid + ratio * mid;
            c.drawRoundRect(Math.min(mid, end), 0, Math.max(mid, end), thickness, r, r, paint);
        }
    }
}
