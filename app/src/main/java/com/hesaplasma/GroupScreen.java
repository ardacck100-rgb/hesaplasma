package com.hesaplasma;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Grup ekranı: Harcamalar / Bakiyeler / Hesaplaş sekmeleri. */
final class GroupScreen extends Screen {
    static final int EXPENSES = 0, BALANCES = 1, SETTLE = 2;

    final String groupId;
    int tab;
    private Group g;

    GroupScreen(String groupId, int tab) {
        this.groupId = groupId;
        this.tab = tab;
    }

    @Override
    View build() {
        g = a.store.group(groupId);
        LinearLayout col = ui.col();
        LinearLayout bar = ui.topBar(g.name, R.drawable.ic_back, "Geri", a::back);
        bar.addView(ui.iconButton(R.drawable.ic_people, "Grubu ve kişileri düzenle", ui.ink, () -> a.go(new GroupEditScreen(groupId, a.store))));
        col.addView(bar);

        LinearLayout page = ui.page();
        if (tab == EXPENSES) expenses(page);
        else if (tab == BALANCES) balances(page);
        else settle(page);
        FrameLayout body = new FrameLayout(a);
        body.addView(scroll(page));
        body.addView(ui.fab("Harcama ekle", () -> a.go(new ExpenseScreen(g, null))));
        col.addView(body, ui.fillHeight());

        col.addView(ui.divider(0));
        LinearLayout tabs = ui.row();
        tabs.addView(tabItem(EXPENSES, R.drawable.ic_receipt, "Harcamalar"), ui.fill());
        tabs.addView(tabItem(BALANCES, R.drawable.ic_bars, "Bakiyeler"), ui.fill());
        tabs.addView(tabItem(SETTLE, R.drawable.ic_swap, "Hesaplaş"), ui.fill());
        col.addView(tabs);
        return col;
    }

    private View tabItem(int index, int icon, String label) {
        boolean on = tab == index;
        LinearLayout l = ui.col();
        l.setGravity(Gravity.CENTER);
        l.setMinimumHeight(ui.dp(72));
        l.setBackground(ui.ripple(null, 20));
        ImageView i = ui.icon(icon, on ? ui.accent : ui.sub, 24);
        ui.pad(i, 18, 4, 18, 4);
        if (on) i.setBackground(ui.round(ui.accentSoft, 16));
        l.addView(i, ui.lp(60, 32));
        TextView t = ui.text(label, 13, on ? ui.accent : ui.sub, true);
        l.addView(t, ui.lp(Ui.W, Ui.W, 0, 4, 0, 0));
        l.setSelected(on);
        return ui.press(l, () -> {
            if (tab == index) return;
            tab = index;
            scrollY = 0;
            a.render();
        });
    }

    private String name(String id) {
        return g.person(id).name;
    }

    // ---- Harcamalar ----

    private void expenses(LinearLayout page) {
        if (g.expenses.isEmpty()) {
            page.addView(ui.empty(R.drawable.ic_receipt, "Henüz harcama yok", "Sağ alttaki + düğmesiyle ilk harcamayı ekle."));
            return;
        }
        page.addView(total(), ui.lp(Ui.M, Ui.W, 0, 4, 0, 0));
        List<Expense> list = new ArrayList<>(g.expenses);
        Collections.reverse(list); // aynı gün içinde son eklenen üstte
        list.sort((x, y) -> Long.compare(y.day, x.day));
        LinearLayout card = null;
        long day = Long.MIN_VALUE;
        for (Expense e : list) {
            if (card == null || e.day != day) {
                day = e.day;
                page.addView(ui.label(Ui.date(day)));
                card = ui.card();
                page.addView(card, ui.lp(Ui.M, Ui.W));
            } else {
                card.addView(ui.divider(74));
            }
            card.addView(expenseRow(e));
        }
    }

    private View total() {
        LinearLayout c = ui.card();
        ui.pad(c, 20, 18, 20, 18);
        c.addView(ui.text("Toplam harcama", 15, ui.sub, false));
        c.addView(ui.amount(Money.tl(g.total()), 30, ui.ink));
        return c;
    }

    private View expenseRow(Expense e) {
        LinearLayout row = ui.row();
        row.setMinimumHeight(ui.dp(76));
        ui.pad(row, 16, 12, 16, 12);
        row.setBackground(ui.ripple(null, 0));
        Person payer = g.person(e.payer);
        row.addView(ui.avatar(payer, 44));
        LinearLayout mid = ui.col();
        ui.pad(mid, 14, 0, 10, 0);
        TextView title = ui.text(e.title, 17, ui.ink, true);
        title.setMaxLines(2);
        mid.addView(title);
        int n = e.parts.size();
        String who = n == 1 ? name(e.parts.keySet().iterator().next()) + " için" : n + " kişi";
        mid.addView(ui.text(payer.name + " ödedi · " + who, 14, ui.sub, false));
        row.addView(mid, ui.fill());
        row.addView(ui.amount(Money.tl(e.amount), 16, ui.ink));
        return ui.press(row, () -> a.go(new ExpenseScreen(g, e)));
    }

    // ---- Bakiyeler ----

    private void balances(LinearLayout page) {
        Map<String, Long> all = Ledger.balances(g);
        long max = 1;
        for (long v : all.values()) max = Math.max(max, Math.abs(v));
        page.addView(total(), ui.lp(Ui.M, Ui.W, 0, 4, 0, 12));
        LinearLayout card = ui.card();
        page.addView(card);
        for (Person p : g.people) {
            long v = all.get(p.id);
            if (p.gone && v == 0) continue;
            if (card.getChildCount() > 0) card.addView(ui.divider(74));
            int color = v > 0 ? ui.pos : v < 0 ? ui.neg : ui.sub;
            LinearLayout row = ui.row();
            ui.pad(row, 16, 16, 16, 16);
            row.addView(ui.avatar(p, 44));
            LinearLayout mid = ui.col();
            ui.pad(mid, 14, 0, 0, 0);
            LinearLayout line = ui.row();
            line.addView(ui.oneLine(ui.text(p.name + (p.gone ? " (ayrıldı)" : ""), 17, ui.ink, true)), ui.fill());
            line.addView(ui.amount(Money.signed(v), 18, color), ui.lp(Ui.W, Ui.W, 10, 0, 0, 0));
            mid.addView(line);
            mid.addView(ui.text(v > 0 ? "Alacaklı" : v < 0 ? "Borçlu" : "Ödeşti", 14, color, false));
            mid.addView(ui.balanceBar((float) v / max), ui.lp(Ui.M, 6, 0, 8, 0, 0));
            row.addView(mid, ui.fill());
            card.addView(row);
        }
    }

    // ---- Hesaplaş ----

    private void settle(LinearLayout page) {
        List<Transfer> list = Ledger.settle(g);
        if (g.expenses.isEmpty() && g.payments.isEmpty()) {
            page.addView(ui.empty(R.drawable.ic_swap, "Hesaplaşacak bir şey yok", "Harcama ekleyince kim kime ne ödeyecek burada görünür."));
            return;
        }
        if (list.isEmpty()) {
            page.addView(ui.empty(R.drawable.ic_check, "Herkes ödeşti", "Grupta borç kalmadı."));
        } else {
            page.addView(ui.label(list.size() == 1 ? "1 ödemeyle hesap kapanıyor" : list.size() + " ödemeyle hesap kapanıyor"), ui.lp(Ui.W, Ui.W, 4, 8, 4, 12));
            for (Transfer t : list) page.addView(transferCard(t), ui.lp(Ui.M, Ui.W, 0, 0, 0, 12));
        }
        page.addView(ui.primary("WhatsApp'ta paylaş", R.drawable.ic_send, this::whatsapp), ui.lp(Ui.M, Ui.W, 0, 8, 0, 10));
        page.addView(ui.soft("Kopyala", R.drawable.ic_copy, this::copy), ui.lp(Ui.M, Ui.W));

        if (g.payments.isEmpty()) return;
        page.addView(ui.label("Yapılan ödemeler"));
        LinearLayout card = ui.card();
        page.addView(card);
        for (int i = g.payments.size() - 1; i >= 0; i--) {
            if (card.getChildCount() > 0) card.addView(ui.divider(16));
            card.addView(paymentRow(g.payments.get(i)));
        }
    }

    private View transferCard(Transfer t) {
        LinearLayout card = ui.card();
        ui.pad(card, 18, 18, 18, 14);
        LinearLayout who = ui.row();
        addPerson(who, g.person(t.from));
        who.addView(ui.icon(R.drawable.ic_arrow, ui.sub, 22), ui.lp(22, 22, 10, 0, 10, 0));
        addPerson(who, g.person(t.to));
        card.addView(who);
        LinearLayout bottom = ui.row();
        bottom.addView(ui.amount(Money.tl(t.amount), 24, ui.ink), ui.fill());
        bottom.addView(ui.soft("Ödendi", R.drawable.ic_check, () -> paid(t)));
        card.addView(bottom, ui.lp(Ui.M, Ui.W, 0, 12, 0, 0));
        return card;
    }

    private void addPerson(LinearLayout row, Person p) {
        row.addView(ui.avatar(p, 36));
        TextView t = ui.oneLine(ui.text(p.name, 17, ui.ink, true));
        // İki uzun isim yan yana sığmazsa ikisi de eşit kısalsın.
        t.setMaxWidth((a.getResources().getDisplayMetrics().widthPixels - ui.dp(16 * 2 + 18 * 2 + 36 * 2 + 42 + 16)) / 2);
        row.addView(t, ui.lp(Ui.W, Ui.W, 8, 0, 0, 0));
    }

    private void paid(Transfer t) {
        Payment p = new Payment();
        p.from = t.from;
        p.to = t.to;
        p.amount = t.amount;
        p.day = LocalDate.now().toEpochDay();
        g.payments.add(p);
        a.save();
        a.render();
        a.snack(name(t.from) + " → " + name(t.to) + " ödemesi kaydedildi", "Geri al", () -> {
            g.payments.remove(p);
            a.save();
            a.render();
        });
    }

    private View paymentRow(Payment p) {
        LinearLayout row = ui.row();
        row.setMinimumHeight(ui.dp(68));
        ui.pad(row, 18, 8, 6, 8);
        LinearLayout mid = ui.col();
        mid.addView(ui.oneLine(ui.text(name(p.from) + " → " + name(p.to), 16, ui.ink, true)));
        mid.addView(ui.text(Ui.date(p.day), 14, ui.sub, false));
        row.addView(mid, ui.fill());
        row.addView(ui.amount(Money.tl(p.amount), 16, ui.pos), ui.lp(Ui.W, Ui.W, 10, 0, 4, 0));
        row.addView(ui.iconButton(R.drawable.ic_delete, "Ödemeyi sil", ui.sub, () ->
                ui.confirm("Ödeme silinsin mi?", name(p.from) + " → " + name(p.to) + ", " + Money.tl(p.amount) + ". Borç yeniden listeye eklenecek.", "Sil", () -> {
                    g.payments.remove(p);
                    a.save();
                    a.render();
                })));
        return row;
    }

    private void whatsapp() {
        Uri link = Uri.parse("https://wa.me/?text=" + Uri.encode(Ledger.summary(g)));
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, link));
        } catch (ActivityNotFoundException e) {
            copy();
            a.snack("WhatsApp açılamadı, metin kopyalandı", null, null);
        }
    }

    private void copy() {
        a.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Hesaplaşma", Ledger.summary(g)));
        a.snack("Özet kopyalandı", null, null);
    }
}
