package com.hesaplasma;

import android.app.AlertDialog;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Grup oluşturma ve düzenleme. Değişiklikler Kaydet'e basılana kadar gruba yazılmaz. */
final class GroupEditScreen extends Screen {
    private static final class Member {
        final String id; // null: henüz eklenmemiş yeni kişi
        String name;
        final int color;

        Member(String id, String name, int color) {
            this.id = id;
            this.name = name;
            this.color = color;
        }
    }

    private final String groupId;
    private final List<Member> members = new ArrayList<>();
    private String name = "", pending = "";
    private int nextColor;
    private boolean changed;

    private LinearLayout list;
    private TextView error;
    private EditText addField;

    GroupEditScreen(String groupId, Store store) {
        this.groupId = groupId;
        if (groupId != null) {
            Group g = store.group(groupId);
            name = g.name;
            nextColor = g.nextColor;
            for (Person p : g.active()) members.add(new Member(p.id, p.name, p.color));
        }
    }

    @Override
    View build() {
        LinearLayout col = ui.col();
        col.addView(ui.topBar(groupId == null ? "Yeni grup" : "Grubu düzenle", R.drawable.ic_close, "Kapat", a::back));
        LinearLayout page = ui.page();
        ui.pad(page, 16, 4, 16, 24);

        page.addView(ui.label("Grup adı"), ui.lp(Ui.W, Ui.W, 4, 8, 4, 8));
        EditText nameField = ui.input("Örneğin Bodrum Tatili", 40);
        nameField.setText(name);
        Ui.onText(nameField, s -> {
            name = s;
            changed = true;
        });
        page.addView(nameField, ui.lp(Ui.M, Ui.W));

        page.addView(ui.label("Katılımcılar"));
        LinearLayout addRow = ui.row();
        addField = ui.input("İsim ekle", 30);
        addField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        addField.setText(pending);
        addField.setImeOptions(EditorInfo.IME_ACTION_DONE);
        Ui.onText(addField, s -> pending = s);
        addField.setOnEditorActionListener((v, id, ev) -> {
            add();
            return true; // klavye açık kalsın, arka arkaya isim yazılabilsin
        });
        addRow.addView(addField, ui.fill());
        addRow.addView(ui.soft("Ekle", 0, this::add), ui.lp(Ui.W, 56, 8, 0, 0, 0));
        page.addView(addRow);
        list = ui.card();
        page.addView(list, ui.lp(Ui.M, Ui.W, 0, 12, 0, 0));
        fillList();

        if (groupId != null) {
            page.addView(ui.button("Grubu sil", R.drawable.ic_delete, ui.card, ui.neg, this::deleteGroup), ui.lp(Ui.M, Ui.W, 0, 32, 0, 0));
        }
        col.addView(scroll(page), ui.fillHeight());

        LinearLayout foot = ui.col();
        ui.pad(foot, 16, 8, 16, 16);
        error = ui.text("", 15, ui.neg, true);
        error.setVisibility(View.GONE);
        error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        foot.addView(error, ui.lp(Ui.M, Ui.W, 4, 0, 4, 8));
        foot.addView(ui.primary(groupId == null ? "Grubu oluştur" : "Kaydet", 0, this::save));
        col.addView(foot);
        if (groupId == null && name.isEmpty()) a.showKeyboard(nameField);
        return col;
    }

    private void fillList() {
        list.removeAllViews();
        list.setVisibility(members.isEmpty() ? View.GONE : View.VISIBLE);
        for (Member m : members) {
            if (list.getChildCount() > 0) list.addView(ui.divider(68));
            LinearLayout row = ui.row();
            row.setMinimumHeight(ui.dp(64));
            ui.pad(row, 14, 0, 6, 0);
            row.setBackground(ui.ripple(null, 0));
            row.addView(ui.avatar(new Person(m.name, m.color), 40));
            TextView t = ui.oneLine(ui.text(m.name, 17, ui.ink, false));
            ui.pad(t, 14, 0, 8, 0);
            row.addView(t, ui.fill());
            row.addView(ui.iconButton(R.drawable.ic_edit, m.name + " adını değiştir", ui.sub, () -> rename(m)));
            row.addView(ui.iconButton(R.drawable.ic_delete, m.name + " kişisini sil", ui.sub, () -> remove(m)));
            list.addView(row);
        }
    }

    private void showError(String s) {
        error.setText(s);
        error.setVisibility(s.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private boolean taken(String n, Member except) {
        for (Member m : members) if (m != except && same(m.name, n)) return true;
        return false;
    }

    private static boolean same(String x, String y) {
        return x.toLowerCase(Money.TR).equals(y.toLowerCase(Money.TR));
    }

    private boolean add() {
        String n = pending.trim();
        if (n.isEmpty()) return true;
        if (taken(n, null)) {
            showError(n + " zaten listede. Aynı isimde ikinci kişi için soyadının baş harfini ekle.");
            return false;
        }
        members.add(new Member(null, n, nextColor++));
        changed = true;
        addField.setText("");
        showError("");
        fillList();
        return true;
    }

    private void rename(Member m) {
        EditText e = ui.input("İsim", 30);
        e.setText(m.name);
        e.selectAll();
        FrameLayout box = new FrameLayout(a);
        box.addView(e, ui.at(Ui.M, Ui.W, 0, 20));
        new AlertDialog.Builder(a).setTitle("Adı değiştir").setView(box)
                .setPositiveButton("Tamam", (d, w) -> {
                    String n = e.getText().toString().trim();
                    if (n.isEmpty()) return;
                    if (taken(n, m)) {
                        showError(n + " zaten listede.");
                        return;
                    }
                    m.name = n;
                    changed = true;
                    showError("");
                    fillList();
                }).setNegativeButton("Vazgeç", null).show();
    }

    private void remove(Member m) {
        if (m.id != null) {
            long balance = Ledger.balances(a.store.group(groupId)).get(m.id);
            if (balance != 0) {
                ui.alert(m.name + " silinemiyor", m.name + (balance > 0 ? " gruptan " + Money.tl(balance) + " alacaklı." : " gruba " + Money.tl(-balance) + " borçlu.")
                        + " Önce Hesaplaş ekranında hesabını kapat, sonra sil.");
                return;
            }
        }
        members.remove(m);
        changed = true;
        fillList();
    }

    private void save() {
        if (!add()) return;
        String n = name.trim();
        if (n.isEmpty()) {
            showError("Gruba bir ad ver.");
            return;
        }
        if (members.size() < 2) {
            showError("En az 2 katılımcı ekle.");
            return;
        }
        Group g = groupId == null ? new Group(n) : a.store.group(groupId);
        g.name = n;
        for (Person p : new ArrayList<>(g.people)) {
            Member m = find(p.id);
            if (m != null) p.name = m.name;
            else if (!p.gone && g.hasHistory(p.id)) p.gone = true; // geçmiş harcamalarda adı kalsın
            else if (!p.gone) g.people.remove(p);
        }
        for (Member m : members) {
            if (m.id != null) continue;
            Person old = null;
            for (Person p : g.people) if (p.gone && same(p.name, m.name)) old = p;
            if (old != null) {
                old.gone = false; // gruptan ayrılan kişi geri döndü
            } else {
                Person p = new Person(m.name, m.color);
                g.people.add(p);
            }
        }
        g.nextColor = nextColor;
        if (groupId == null) {
            a.store.groups.add(0, g);
            a.save();
            a.replace(new GroupScreen(g.id, GroupScreen.EXPENSES));
        } else {
            a.save();
            a.pop();
        }
    }

    private Member find(String id) {
        for (Member m : members) if (id.equals(m.id)) return m;
        return null;
    }

    private void deleteGroup() {
        Group g = a.store.group(groupId);
        ui.confirm("Grup silinsin mi?", "“" + g.name + "” ve içindeki " + g.expenses.size() + " harcama kalıcı olarak silinecek.", "Sil", () -> {
            a.store.groups.remove(g);
            a.save();
            a.home();
        });
    }

    @Override
    boolean onBack() {
        if (!changed) return false;
        ui.confirm("Kaydetmeden çıkılsın mı?", "Yaptığın değişiklikler kaybolacak.", "Çık", a::pop);
        return true;
    }
}
