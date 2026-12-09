package com.hesaplasma;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Insets;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import java.util.ArrayList;
import java.util.Locale;

/** Tek etkinlik; ekranlar bir yığında tutulur. */
public final class MainActivity extends Activity {
    Store store;
    Ui ui;
    private ArrayList<Screen> stack;
    private FrameLayout root;
    private View snack;
    private Object backCallback;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        // Telefonun dili ne olursa olsun tarih seçici ve sistem düğmeleri Türkçe olsun.
        Locale.setDefault(Money.TR);
        Configuration c = new Configuration();
        c.setLocale(Money.TR);
        applyOverrideConfiguration(c);
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        store = Store.get(this);
        ui = new Ui(this);
        root = new FrameLayout(this);
        root.setBackgroundColor(ui.bg);
        root.setOnApplyWindowInsetsListener((v, in) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(i.left, i.top, i.right, i.bottom);
            } else {
                v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(),
                        in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
            }
            return in;
        });
        setContentView(root);

        // Tema değişimi ve ekran döndürmede yarım kalmış girişler korunur.
        stack = (ArrayList<Screen>) getLastNonConfigurationInstance();
        if (stack == null) {
            stack = new ArrayList<>();
            stack.add(new HomeScreen());
            String groupId = saved == null ? null : saved.getString("group");
            if (groupId != null && store.group(groupId) != null) stack.add(new GroupScreen(groupId, saved.getInt("tab")));
        }
        render();
        if (store.loadFailed) {
            store.loadFailed = false;
            ui.alert("Kayıtlar okunamadı", "Kayıt dosyası bozulmuş. Eski dosya silinmedi, telefonda ayrı bir yedek olarak saklanıyor.");
        }
    }

    @Override
    public Object onRetainNonConfigurationInstance() {
        return stack;
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        for (Screen s : stack) {
            if (s instanceof GroupScreen) {
                out.putString("group", ((GroupScreen) s).groupId);
                out.putInt("tab", ((GroupScreen) s).tab);
            }
        }
    }

    // ---- gezinme ----

    void go(Screen s) {
        stack.add(s);
        render();
    }

    /** Üstteki ekranı yenisiyle değiştirir. */
    void replace(Screen s) {
        stack.remove(stack.size() - 1);
        go(s);
    }

    void pop() {
        stack.remove(stack.size() - 1);
        render();
    }

    void home() {
        stack.subList(1, stack.size()).clear();
        render();
    }

    void back() {
        Screen top = stack.get(stack.size() - 1);
        if (stack.size() > 1 && !top.onBack()) pop();
    }

    void render() {
        hideKeyboard();
        dismissSnack();
        Screen s = stack.get(stack.size() - 1);
        s.attach(this);
        root.removeAllViews();
        root.addView(s.build(), new FrameLayout.LayoutParams(Ui.M, Ui.M));
        if (Build.VERSION.SDK_INT >= 33) updateBackCallback();
    }

    private void updateBackCallback() {
        boolean want = stack.size() > 1;
        OnBackInvokedDispatcher d = getOnBackInvokedDispatcher();
        if (want && backCallback == null) {
            OnBackInvokedCallback c = this::back;
            d.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, c);
            backCallback = c;
        } else if (!want && backCallback != null) {
            d.unregisterOnBackInvokedCallback((OnBackInvokedCallback) backCallback);
            backCallback = null;
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() { // Android 12 ve öncesi
        if (stack.size() > 1) back();
        else super.onBackPressed();
    }

    // ---- ortak ----

    void save() {
        if (!store.save()) Toast.makeText(this, "Kaydedilemedi. Telefonda boş yer olduğundan emin ol.", Toast.LENGTH_LONG).show();
    }

    void showKeyboard(View v) {
        v.requestFocus();
        v.postDelayed(() -> getSystemService(InputMethodManager.class).showSoftInput(v, 0), 150);
    }

    void hideKeyboard() {
        View f = getCurrentFocus();
        if (f == null) return;
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(f.getWindowToken(), 0);
        f.clearFocus();
    }

    /** Altta kısa süre görünen bildirim; action null değilse yanında düğmesi olur. */
    void snack(String message, String action, Runnable r) {
        dismissSnack();
        LinearLayout bar = ui.row();
        bar.setBackground(ui.round(ui.ink, 16));
        bar.setElevation(ui.dp(8));
        bar.setMinimumHeight(ui.dp(56));
        ui.pad(bar, 18, 4, 6, 4);
        TextView t = ui.text(message, 15, ui.bg, false);
        bar.addView(t, ui.fill());
        if (action != null) {
            TextView b = ui.text(action, 15, ui.accentSoft, true);
            b.setGravity(Gravity.CENTER);
            b.setMinHeight(ui.dp(48));
            ui.pad(b, 14, 0, 14, 0);
            bar.addView(ui.press(b, () -> {
                dismissSnack();
                r.run();
            }));
        }
        FrameLayout.LayoutParams p = ui.at(Ui.M, Ui.W, Gravity.BOTTOM, 16);
        p.bottomMargin = ui.dp(176); // sekme çubuğu ve "+" düğmesinin üstü
        root.addView(bar, p);
        bar.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        snack = bar;
        bar.postDelayed(() -> {
            if (snack == bar) dismissSnack();
        }, 6000);
    }

    private void dismissSnack() {
        if (snack != null) root.removeView(snack);
        snack = null;
    }
}
