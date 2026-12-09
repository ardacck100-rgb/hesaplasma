package com.hesaplasma;

import android.view.View;
import android.widget.ScrollView;

/** Durumu alanlarında tutar, görünümü her build() çağrısında baştan kurar. */
abstract class Screen {
    MainActivity a;
    Ui ui;
    int scrollY;

    void attach(MainActivity a) {
        this.a = a;
        this.ui = a.ui;
    }

    abstract View build();

    /** Geri hareketini kendisi ele aldıysa true döner. */
    boolean onBack() {
        return false;
    }

    /** Ekran yeniden kurulunca kaldığı yerden devam eden kaydırma alanı. */
    ScrollView scroll(View content) {
        ScrollView s = new ScrollView(a);
        s.setFillViewport(true);
        s.setClipToPadding(false);
        s.addView(content);
        int y = scrollY;
        s.post(() -> {
            s.scrollTo(0, y);
            s.setOnScrollChangeListener((v, x, now, ox, old) -> scrollY = now);
        });
        return s;
    }
}
