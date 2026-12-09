package com.hesaplasma;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Bölüşüm, bakiye ve hesaplaşma kuralları. Android'e bağımlı değildir. */
final class Ledger {
    static final long FULL_PERCENT = 10_000; // %100,00

    private Ledger() {}

    /** Eşit böler; artan kuruşları listenin başından itibaren birer birer dağıtır. */
    static long[] equal(long total, int n) {
        long[] out = new long[n];
        for (int i = 0; i < n; i++) out[i] = total / n + (i < total % n ? 1 : 0);
        return out;
    }

    /** Bir harcamada her kişinin payı (kuruş). Payların toplamı her zaman harcama tutarına eşittir. */
    static LinkedHashMap<String, Long> shares(Expense e) {
        LinkedHashMap<String, Long> out = new LinkedHashMap<>();
        if (e.type == Expense.EXACT) {
            out.putAll(e.parts);
            return out;
        }
        if (e.type == Expense.EQUAL) {
            long[] parts = equal(e.amount, e.parts.size());
            int i = 0;
            for (String id : e.parts.keySet()) out.put(id, parts[i++]);
            return out;
        }
        long left = e.amount;
        for (Map.Entry<String, Long> p : e.parts.entrySet()) {
            long share = e.amount * p.getValue() / FULL_PERCENT;
            out.put(p.getKey(), share);
            left -= share;
        }
        // Aşağı yuvarlamadan artan kuruş sayısı, payı olan kişi sayısından her zaman azdır.
        for (Map.Entry<String, Long> p : e.parts.entrySet()) {
            if (left <= 0) break;
            if (p.getValue() == 0) continue;
            out.put(p.getKey(), out.get(p.getKey()) + 1);
            left--;
        }
        return out;
    }

    /** Net bakiye: artı = alacaklı, eksi = borçlu. Toplamı her zaman sıfırdır. */
    static LinkedHashMap<String, Long> balances(Group g) {
        LinkedHashMap<String, Long> b = new LinkedHashMap<>();
        for (Person p : g.people) b.put(p.id, 0L);
        for (Expense e : g.expenses) {
            b.merge(e.payer, e.amount, Long::sum);
            for (Map.Entry<String, Long> s : shares(e).entrySet()) b.merge(s.getKey(), -s.getValue(), Long::sum);
        }
        for (Payment p : g.payments) {
            b.merge(p.from, p.amount, Long::sum);
            b.merge(p.to, -p.amount, Long::sum);
        }
        return b;
    }

    /** En büyük borçluyu en büyük alacaklıyla eşleştirir, herkes sıfırlanana kadar tekrarlar. */
    static List<Transfer> settle(Map<String, Long> balances) {
        LinkedHashMap<String, Long> b = new LinkedHashMap<>(balances);
        List<Transfer> out = new ArrayList<>();
        while (true) {
            String debtor = null, creditor = null;
            for (Map.Entry<String, Long> x : b.entrySet()) {
                long v = x.getValue();
                if (v < 0 && (debtor == null || v < b.get(debtor))) debtor = x.getKey();
                if (v > 0 && (creditor == null || v > b.get(creditor))) creditor = x.getKey();
            }
            if (debtor == null || creditor == null) return out;
            long amount = Math.min(-b.get(debtor), b.get(creditor));
            out.add(new Transfer(debtor, creditor, amount));
            b.merge(debtor, amount, Long::sum);
            b.merge(creditor, -amount, Long::sum);
        }
    }

    static List<Transfer> settle(Group g) {
        return settle(balances(g));
    }

    /** WhatsApp ve pano için düz metin. */
    static String summary(Group g) {
        StringBuilder s = new StringBuilder();
        s.append(g.name).append(" – Hesaplaşma\n");
        s.append("Toplam harcama: ").append(Money.tl(g.total())).append("\n\n");
        List<Transfer> list = settle(g);
        if (list.isEmpty()) {
            s.append("Herkes ödeşti, borç kalmadı.");
        } else {
            s.append("Kim kime ödeyecek?\n");
            for (Transfer t : list) {
                s.append(g.person(t.from).name).append(" → ").append(g.person(t.to).name)
                        .append(": ").append(Money.tl(t.amount)).append('\n');
            }
        }
        return s.toString().trim();
    }
}
