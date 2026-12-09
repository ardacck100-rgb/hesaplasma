package com.hesaplasma;

import android.app.DatePickerDialog;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Harcama ekleme ve düzenleme. */
final class ExpenseScreen extends Screen {
    private final String groupId, expenseId;
    private final List<String> personIds = new ArrayList<>();

    private String amount = "", title = "", payer;
    private long day = LocalDate.now().toEpochDay();
    private int type = Expense.EQUAL;
    private final Set<String> selected = new HashSet<>();
    /** Kişi başı tutar ve yüzde alanlarına yazılanlar. [0] boş, [EXACT], [PERCENT] */
    private final List<Map<String, String>> typed = new ArrayList<>();
    /** Kullanıcı elle yazana kadar alanlar eşit bölüşümle kendiliğinden dolar. */
    private final boolean[] touched = new boolean[3];
    private final String initial;

    private Group g;
    private boolean filling;
    private EditText amountField;
    private TextView preview, status, error;
    private LinearLayout payerRow, typeRow, peopleCard;
    private final Map<String, TextView> shareLabels = new HashMap<>();
    private final Map<String, EditText> shareFields = new HashMap<>();

    ExpenseScreen(Group g, Expense e) {
        groupId = g.id;
        expenseId = e == null ? null : e.id;
        for (int i = 0; i < 3; i++) typed.add(new HashMap<>());
        for (Person p : g.people) {
            boolean involved = e != null && (e.payer.equals(p.id) || e.parts.containsKey(p.id));
            if (!p.gone || involved) personIds.add(p.id);
        }
        if (e == null) {
            payer = personIds.get(0);
            selected.addAll(personIds);
        } else {
            amount = Money.input(e.amount);
            title = e.title;
            payer = e.payer;
            day = e.day;
            type = e.type;
            selected.addAll(e.parts.keySet());
            if (type != Expense.EQUAL) {
                touched[type] = true;
                for (Map.Entry<String, Long> x : e.parts.entrySet()) typed.get(type).put(x.getKey(), Money.input(x.getValue()));
            }
        }
        initial = signature();
    }

    private String signature() {
        List<String> who = new ArrayList<>();
        for (String id : personIds) if (selected.contains(id)) who.add(id + "=" + (touched[type] ? typed.get(type).get(id) : ""));
        return amount + "|" + title + "|" + payer + "|" + day + "|" + type + "|" + who;
    }

    @Override
    View build() {
        g = a.store.group(groupId);
        LinearLayout col = ui.col();
        LinearLayout bar = ui.topBar(expenseId == null ? "Yeni harcama" : "Harcamayı düzenle", R.drawable.ic_close, "Kapat", a::back);
        if (expenseId != null) bar.addView(ui.iconButton(R.drawable.ic_delete, "Harcamayı sil", ui.neg, this::delete));
        col.addView(bar);

        LinearLayout page = ui.page();
        ui.pad(page, 16, 4, 16, 24);

        LinearLayout money = ui.row();
        money.setGravity(Gravity.CENTER);
        amountField = ui.number("0,00");
        amountField.setTextSize(44);
        amountField.setBackground(null);
        amountField.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        amountField.setMinWidth(ui.dp(56));
        ui.pad(amountField, 8, 4, 8, 4);
        amountField.setText(amount);
        amountField.setContentDescription("Tutar");
        Ui.onText(amountField, s -> {
            amount = s;
            update();
        });
        money.addView(amountField, ui.lp(Ui.W, Ui.W));
        money.addView(ui.text("₺", 36, ui.sub, false));
        page.addView(money);
        preview = ui.text("", 15, ui.sub, false);
        preview.setGravity(Gravity.CENTER);
        page.addView(preview, ui.lp(Ui.M, Ui.W, 0, 0, 0, 16));

        EditText titleField = ui.input("Ne için? Örneğin akşam yemeği", 60);
        titleField.setText(title);
        Ui.onText(titleField, s -> title = s);
        page.addView(titleField, ui.lp(Ui.M, Ui.W, 0, 0, 0, 10));

        LinearLayout date = ui.row();
        date.setMinimumHeight(ui.dp(56));
        ui.pad(date, 16, 0, 16, 0);
        date.setBackground(ui.ripple(ui.round(ui.field, 16), 16));
        date.addView(ui.icon(R.drawable.ic_calendar, ui.sub, 22));
        TextView dateText = ui.text(Ui.date(day), 17, ui.ink, false);
        date.addView(dateText, ui.lp(Ui.W, Ui.W, 12, 0, 0, 0));
        page.addView(ui.press(date, () -> pickDate(dateText)));

        page.addView(ui.label("Kim ödedi?"));
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        payerRow = ui.row();
        hs.addView(payerRow);
        page.addView(hs);

        page.addView(ui.label("Nasıl bölüşülecek?"));
        typeRow = ui.row();
        typeRow.setBackground(ui.round(ui.field, 18));
        ui.pad(typeRow, 4, 4, 4, 4);
        page.addView(typeRow);

        LinearLayout head = ui.row();
        head.addView(ui.label("Kimler arasında?"), ui.lp(Ui.W, Ui.W, 4, 0, 4, 0));
        head.addView(new View(a), ui.fill());
        TextView all = ui.text("Tümünü seç", 15, ui.accent, true);
        all.setGravity(Gravity.CENTER);
        all.setMinHeight(ui.dp(48));
        ui.pad(all, 8, 0, 8, 0);
        head.addView(ui.press(all, () -> {
            selected.addAll(personIds);
            fillPeople();
        }), ui.lp(Ui.W, Ui.W));
        page.addView(head, ui.lp(Ui.M, Ui.W, 0, 12, 0, 0));
        peopleCard = ui.card();
        page.addView(peopleCard);
        status = ui.text("", 15, ui.sub, true);
        page.addView(status, ui.lp(Ui.M, Ui.W, 4, 10, 4, 0));
        col.addView(scroll(page), ui.fillHeight());

        LinearLayout foot = ui.col();
        ui.pad(foot, 16, 8, 16, 16);
        error = ui.text("", 15, ui.neg, true);
        error.setVisibility(View.GONE);
        error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        foot.addView(error, ui.lp(Ui.M, Ui.W, 4, 0, 4, 8));
        foot.addView(ui.primary("Kaydet", 0, this::save));
        col.addView(foot);

        fillPayers();
        fillTypes();
        fillPeople();
        if (expenseId == null && amount.isEmpty()) a.showKeyboard(amountField);
        return col;
    }

    private void pickDate(TextView label) {
        LocalDate d = LocalDate.ofEpochDay(day);
        new DatePickerDialog(a, (v, y, m, dd) -> {
            day = LocalDate.of(y, m + 1, dd).toEpochDay();
            label.setText(Ui.date(day));
        }, d.getYear(), d.getMonthValue() - 1, d.getDayOfMonth()).show();
    }

    private void fillPayers() {
        payerRow.removeAllViews();
        for (String id : personIds) {
            boolean on = id.equals(payer);
            LinearLayout chip = ui.row();
            chip.setMinimumHeight(ui.dp(52));
            ui.pad(chip, 8, 6, 16, 6);
            GradientDrawable back = ui.round(on ? ui.accentSoft : ui.card, 26);
            if (on) back.setStroke(ui.dp(2), ui.accent);
            chip.setBackground(ui.ripple(back, 26));
            chip.setSelected(on);
            chip.addView(ui.avatar(g.person(id), 36));
            chip.addView(ui.text(g.person(id).name, 16, on ? ui.accent : ui.ink, on), ui.lp(Ui.W, Ui.W, 10, 0, 0, 0));
            payerRow.addView(ui.press(chip, () -> {
                payer = id;
                fillPayers();
            }), ui.lp(Ui.W, Ui.W, 0, 0, 8, 0));
        }
    }

    private void fillTypes() {
        typeRow.removeAllViews();
        String[] names = {"Eşit", "Tutar", "Yüzde"};
        for (int i = 0; i < 3; i++) {
            int index = i;
            boolean on = type == i;
            TextView t = ui.text(names[i], 16, on ? ui.onAccent : ui.ink, true);
            t.setGravity(Gravity.CENTER);
            t.setMinHeight(ui.dp(48));
            t.setBackground(ui.ripple(on ? ui.round(ui.accent, 14) : null, 14));
            t.setSelected(on);
            typeRow.addView(ui.press(t, () -> {
                type = index;
                fillTypes();
                fillPeople();
            }), ui.fill());
        }
    }

    private void fillPeople() {
        peopleCard.removeAllViews();
        shareLabels.clear();
        shareFields.clear();
        for (String id : personIds) {
            Person p = g.person(id);
            boolean on = selected.contains(id);
            if (peopleCard.getChildCount() > 0) peopleCard.addView(ui.divider(110));
            LinearLayout row = ui.row();
            row.setMinimumHeight(ui.dp(68));
            ui.pad(row, 16, 6, 12, 6);
            row.setBackground(ui.ripple(null, 0));
            row.addView(tick(on));
            TextView av = ui.avatar(p, 40);
            row.addView(av, ui.lp(40, 40, 12, 0, 14, 0));
            LinearLayout mid = ui.col();
            TextView n = ui.oneLine(ui.text(p.name, 17, on ? ui.ink : ui.sub, false));
            mid.addView(n);
            row.addView(mid, ui.fill());
            if (on) {
                TextView share = ui.amount("", type == Expense.EQUAL ? 16 : 14, ui.sub);
                shareLabels.put(id, share);
                if (type == Expense.EQUAL) row.addView(share, ui.lp(Ui.W, Ui.W, 8, 0, 4, 0));
                if (type == Expense.PERCENT) mid.addView(share);
                if (type != Expense.EQUAL) addShareField(row, id);
            }
            row.setContentDescription(p.name + (on ? ", seçili" : ", seçili değil"));
            peopleCard.addView(ui.press(row, () -> {
                if (!selected.remove(id)) selected.add(id);
                fillPeople();
            }));
        }
        update();
    }

    private View tick(boolean on) {
        ImageView v = ui.icon(R.drawable.ic_check, on ? ui.onAccent : 0, 28);
        ui.pad(v, 4, 4, 4, 4);
        GradientDrawable d = ui.round(on ? ui.accent : 0, 14);
        if (!on) d.setStroke(ui.dp(2), ui.sub);
        v.setBackground(d);
        return v;
    }

    private void addShareField(LinearLayout row, String id) {
        boolean percent = type == Expense.PERCENT;
        EditText f = ui.number("0");
        f.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        f.setMinHeight(ui.dp(52));
        ui.pad(f, 10, 6, 12, 6);
        f.setText(typed.get(type).get(id));
        f.setContentDescription(g.person(id).name + (percent ? " yüzdesi" : " tutarı"));
        int t = type;
        Ui.onText(f, s -> {
            if (filling) return;
            touched[t] = true;
            typed.get(t).put(id, s);
            update();
        });
        TextView sign = ui.text(percent ? "%" : "₺", 17, ui.sub, false);
        if (percent) row.addView(sign, ui.lp(Ui.W, Ui.W, 6, 0, 6, 0));
        row.addView(f, ui.lp(percent ? 92 : 120, Ui.W));
        if (!percent) row.addView(sign, ui.lp(Ui.W, Ui.W, 6, 0, 2, 0));
        shareFields.put(id, f);
    }

    private List<String> chosen() {
        List<String> out = new ArrayList<>();
        for (String id : personIds) if (selected.contains(id)) out.add(id);
        return out;
    }

    /** Alandaki değer; boş alan 0 sayılır. */
    private long value(String id) {
        String s = typed.get(type).get(id);
        return s == null || s.trim().isEmpty() ? 0 : Money.parse(s);
    }

    /** Payları, kalan tutarı ve önizlemeyi ekrandaki girişe göre yeniler. */
    private void update() {
        error.setVisibility(View.GONE);
        long total = Money.parse(amount);
        preview.setText(total > 0 ? Money.tl(total) : amount.isEmpty() ? "Tutarı yaz" : total == 0 ? "Tutar 0'dan büyük olmalı" : "Geçersiz tutar");
        preview.setTextColor(total > 0 || amount.isEmpty() ? ui.sub : ui.neg);
        long safe = Math.max(total, 0);
        List<String> ids = chosen();
        if (ids.isEmpty()) {
            setStatus("En az bir kişi seç", false);
            return;
        }
        if (type == Expense.EQUAL) {
            long[] parts = Ledger.equal(safe, ids.size());
            for (int i = 0; i < parts.length; i++) shareLabels.get(ids.get(i)).setText(Money.tl(parts[i]));
            setStatus("", true);
            return;
        }
        boolean percent = type == Expense.PERCENT;
        long target = percent ? Ledger.FULL_PERCENT : safe;
        if (!touched[type]) {
            filling = true;
            long[] parts = Ledger.equal(target, ids.size());
            for (int i = 0; i < parts.length; i++) {
                String s = target == 0 ? "" : Money.input(parts[i]);
                typed.get(type).put(ids.get(i), s);
                shareFields.get(ids.get(i)).setText(s);
            }
            filling = false;
        }
        long sum = 0;
        Expense draft = new Expense();
        draft.type = type;
        draft.amount = safe;
        for (String id : ids) {
            long v = value(id);
            if (v < 0) {
                setStatus(g.person(id).name + " için yazılan değer geçersiz", false);
                return;
            }
            sum += v;
            draft.parts.put(id, v);
        }
        if (percent) {
            // Toplam %100 değilken kuruş dağıtımı yanıltmasın: yalnızca doğrudan payı göster.
            Map<String, Long> shares = sum == target ? Ledger.shares(draft) : null;
            for (String id : ids) {
                long s = shares != null ? shares.get(id) : safe * draft.parts.get(id) / Ledger.FULL_PERCENT;
                shareLabels.get(id).setText(Money.tl(s));
            }
        }
        long left = target - sum;
        if (left == 0) setStatus(target == 0 ? "" : "Tamamı bölüşüldü", true);
        else setStatus((left > 0 ? "Kalan: " : "Fazla: ") + show(Math.abs(left)), false);
    }

    private String show(long v) {
        return type == Expense.PERCENT ? "%" + Money.input(v) : Money.tl(v);
    }

    private void setStatus(String s, boolean ok) {
        status.setText(s);
        status.setTextColor(ok ? ui.pos : ui.neg);
    }

    private void fail(String message, View focus) {
        error.setText(message);
        error.setVisibility(View.VISIBLE);
        if (focus != null) a.showKeyboard(focus);
    }

    private void save() {
        long total = Money.parse(amount);
        if (amount.trim().isEmpty()) {
            fail("Tutarı yaz.", amountField);
            return;
        }
        if (total <= 0) {
            fail("Geçerli bir tutar yaz, örneğin 1.250,50.", amountField);
            return;
        }
        List<String> ids = chosen();
        if (ids.isEmpty()) {
            fail("Harcamayı bölüşecek en az bir kişi seç.", null);
            return;
        }
        Expense e = expenseId == null ? new Expense() : g.expense(expenseId);
        Map<String, Long> parts = new java.util.LinkedHashMap<>();
        if (type == Expense.EQUAL) {
            for (String id : ids) parts.put(id, 0L);
        } else {
            long target = type == Expense.PERCENT ? Ledger.FULL_PERCENT : total, sum = 0;
            for (String id : ids) {
                long v = value(id);
                if (v < 0) {
                    fail(g.person(id).name + " için yazılan değer geçersiz.", shareFields.get(id));
                    return;
                }
                sum += v;
                if (v > 0) parts.put(id, v);
            }
            if (sum != target) {
                fail((type == Expense.PERCENT ? "Yüzdelerin toplamı %100 olmalı, " : "Kişi tutarlarının toplamı harcamaya eşit olmalı, ")
                        + show(Math.abs(target - sum)) + (sum < target ? " eksik." : " fazla."), null);
                return;
            }
        }
        e.amount = total;
        e.title = title.trim().isEmpty() ? "Harcama" : title.trim();
        e.payer = payer;
        e.day = day;
        e.type = type;
        e.parts.clear();
        e.parts.putAll(parts);
        if (expenseId == null) g.expenses.add(e);
        a.save();
        a.pop();
    }

    private void delete() {
        Expense e = g.expense(expenseId);
        ui.confirm("Harcama silinsin mi?", "“" + e.title + "”, " + Money.tl(e.amount) + ". Bakiyeler yeniden hesaplanacak.", "Sil", () -> {
            g.expenses.remove(e);
            a.save();
            a.pop();
        });
    }

    @Override
    boolean onBack() {
        if (signature().equals(initial)) return false;
        ui.confirm("Kaydetmeden çıkılsın mı?", "Yazdıkların kaybolacak.", "Çık", a::pop);
        return true;
    }
}
