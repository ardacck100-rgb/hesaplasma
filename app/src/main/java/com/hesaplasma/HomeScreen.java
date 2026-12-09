package com.hesaplasma;

import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

final class HomeScreen extends Screen {
    @Override
    View build() {
        FrameLayout frame = new FrameLayout(a);
        LinearLayout page = ui.page();
        TextView title = ui.text("Hesaplaşma", 32, ui.ink, true);
        page.addView(title, ui.lp(Ui.W, Ui.W, 4, 24, 4, 20));
        if (a.store.groups.isEmpty()) {
            page.addView(ui.empty(R.drawable.ic_people, "Henüz grup yok", "Tatil, ev ya da akşam yemeği… Bir grup kur, harcamaları ekle, kim kime ne ödeyecek görelim."));
            page.addView(ui.primary("Grup oluştur", R.drawable.ic_add, this::create), ui.lp(Ui.M, Ui.W, 0, 8, 0, 0));
        }
        for (Group g : a.store.groups) page.addView(groupCard(g), ui.lp(Ui.M, Ui.W, 0, 0, 0, 12));
        frame.addView(scroll(page));
        if (!a.store.groups.isEmpty()) frame.addView(ui.fab("Yeni grup", this::create));
        return frame;
    }

    private void create() {
        a.go(new GroupEditScreen(null, a.store));
    }

    private View groupCard(Group g) {
        LinearLayout card = ui.card();
        card.setBackground(ui.ripple(ui.round(ui.card, 20), 20));
        ui.pad(card, 18, 18, 18, 18);
        card.addView(ui.oneLine(ui.text(g.name, 20, ui.ink, true)));
        card.addView(ui.text("Toplam " + Money.tl(g.total()), 15, ui.sub, false), ui.lp(Ui.W, Ui.W, 0, 2, 0, 14));

        LinearLayout bottom = ui.row();
        List<Person> people = g.active();
        int shown = people.size() > 5 ? 4 : people.size();
        for (int i = 0; i < shown; i++) addAvatar(bottom, ui.avatar(people.get(i), 34), i);
        if (people.size() > shown) addAvatar(bottom, ui.circle("+" + (people.size() - shown), 0xFF6B7280, 34), shown);
        bottom.addView(new View(a), ui.fill());
        int open = Ledger.settle(g).size();
        String status = g.expenses.isEmpty() ? "Harcama yok" : open == 0 ? "Herkes ödeşti" : open + " ödeme bekliyor";
        bottom.addView(ui.text(status, 15, open > 0 ? ui.accent : ui.sub, true));
        card.addView(bottom);
        return ui.press(card, () -> a.go(new GroupScreen(g.id, GroupScreen.EXPENSES)));
    }

    /** Üst üste binen avatarlar; kart rengindeki halka aralarını ayırır. */
    private void addAvatar(LinearLayout row, TextView avatar, int i) {
        FrameLayout ring = new FrameLayout(a);
        ring.setBackground(ui.round(ui.card, 19));
        ring.addView(avatar, ui.at(34, 34, 0, 2));
        LinearLayout.LayoutParams p = ui.lp(38, 38);
        p.leftMargin = i == 0 ? -ui.dp(2) : -ui.dp(10);
        row.addView(ring, p);
    }
}
