package com.hesaplasma;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Kütüphanesiz test: build.ps1 her derlemede çalıştırır, hata varsa derleme durur. */
public final class LedgerTest {
    private static int failed, passed;

    public static void main(String[] args) {
        scenario();
        payments();
        splits();
        money();
        random();
        System.out.println(passed + " kontrol gecti, " + failed + " hata");
        if (failed > 0) System.exit(1);
    }

    /** A 900 ₺ ödedi (A,B,C eşit), B 300 ₺ ödedi (B,C) → C→A 450, B→A 150 */
    private static void scenario() {
        Group g = scenarioGroup();
        Map<String, Long> b = Ledger.balances(g);
        check("A bakiye", 60000L, b.get("A"));
        check("B bakiye", -15000L, b.get("B"));
        check("C bakiye", -45000L, b.get("C"));
        check("transferler", "C>A:45000 B>A:15000", text(Ledger.settle(g)));
        check("ozet", "Test – Hesaplaşma\nToplam harcama: 1.200,00 ₺\n\nKim kime ödeyecek?\n"
                + "C → A: 450,00 ₺\nB → A: 150,00 ₺", Ledger.summary(g));
    }

    private static void payments() {
        Group g = scenarioGroup();
        pay(g, "C", "A", 45000);
        check("ilk odeme sonrasi", "B>A:15000", text(Ledger.settle(g)));
        pay(g, "B", "A", 15000);
        check("hepsi odendi", "", text(Ledger.settle(g)));
        for (long v : Ledger.balances(g).values()) check("bakiye sifir", 0L, v);
        g.payments.remove(0);
        check("odeme geri alindi", "C>A:45000", text(Ledger.settle(g)));
    }

    private static void splits() {
        check("100,00 / 3", "[3334, 3333, 3333]", Arrays.toString(Ledger.equal(10000, 3)));
        check("0,02 / 3", "[1, 1, 0]", Arrays.toString(Ledger.equal(2, 3)));
        Expense p = expense("A", 1000, Expense.PERCENT);
        p.parts.put("A", 3334L);
        p.parts.put("B", 3333L);
        p.parts.put("C", 3333L);
        check("yuzde", "{A=334, B=333, C=333}", Ledger.shares(p).toString());
        Expense x = expense("A", 1000, Expense.EXACT);
        x.parts.put("A", 250L);
        x.parts.put("B", 750L);
        check("ozel tutar", "{A=250, B=750}", Ledger.shares(x).toString());
    }

    private static void money() {
        check("bicim", "1.250,50 ₺", Money.tl(125050));
        check("arti", "+450,00 ₺", Money.signed(45000));
        check("eksi", "−0,05 ₺", Money.signed(-5));
        check("giris", "1250,05", Money.input(125005));
        Object[][] cases = {
                {"1.250,50", 125050L}, {"1250,5", 125050L}, {"12.50", 1250L}, {"1.250", 125000L},
                {"1.250.000", 125000000L}, {",50", 50L}, {"900", 90000L}, {"12,", 1200L}, {" 1.250,50 ₺", 125050L},
                {"", -1L}, {"-5", -1L}, {"1,234", -1L}, {"1,2,3", -1L}, {"12.5,0", -1L}, {"abc", -1L},
                {".", -1L}, {",", -1L}, {"0", 0L}, {"9999999999", -1L},
        };
        for (Object[] c : cases) check("parse '" + c[0] + "'", c[1], Money.parse((String) c[0]));
        for (long k : new long[]{0, 1, 99, 100, 125050, 99999999999L}) check("gidis-donus", k, Money.parse(Money.input(k)));
    }

    /** Rastgele gruplarda: bakiyeler toplamı 0, transferler herkesi sıfırlıyor, transfer sayısı en fazla kişi-1. */
    private static void random() {
        Random r = new Random(42);
        boolean sumOk = true, zeroOk = true, countOk = true, shareOk = true;
        for (int round = 0; round < 5000; round++) {
            int n = 2 + r.nextInt(9);
            Group g = new Group("R");
            for (int i = 0; i < n; i++) g.addPerson("K" + i).id = "K" + i;
            for (int k = r.nextInt(12); k >= 0; k--) {
                Expense e = expense("K" + r.nextInt(n), 1 + r.nextInt(5_000_000), r.nextInt(3));
                int m = 1 + r.nextInt(n);
                long[] exact = Ledger.equal(e.amount, m), pct = Ledger.equal(Ledger.FULL_PERCENT, m);
                for (int i = 0; i < m; i++) e.parts.put("K" + i, e.type == Expense.EQUAL ? 0 : e.type == Expense.EXACT ? exact[i] : pct[i]);
                long sum = 0;
                for (long v : Ledger.shares(e).values()) sum += v;
                shareOk &= sum == e.amount;
                g.expenses.add(e);
            }
            LinkedHashMap<String, Long> b = Ledger.balances(g);
            long sum = 0;
            for (long v : b.values()) sum += v;
            sumOk &= sum == 0;
            List<Transfer> ts = Ledger.settle(b);
            countOk &= ts.size() <= n - 1;
            for (Transfer t : ts) pay(g, t.from, t.to, t.amount);
            for (long v : Ledger.balances(g).values()) zeroOk &= v == 0;
        }
        check("paylar toplami = tutar", true, shareOk);
        check("bakiye toplami 0", true, sumOk);
        check("transferler sifirliyor", true, zeroOk);
        check("transfer sayisi <= n-1", true, countOk);
    }

    private static Group scenarioGroup() {
        Group g = new Group("Test");
        for (String s : new String[]{"A", "B", "C"}) g.addPerson(s).id = s;
        Expense e = expense("A", 90000, Expense.EQUAL);
        for (String s : new String[]{"A", "B", "C"}) e.parts.put(s, 0L);
        g.expenses.add(e);
        e = expense("B", 30000, Expense.EQUAL);
        for (String s : new String[]{"B", "C"}) e.parts.put(s, 0L);
        g.expenses.add(e);
        return g;
    }

    private static Expense expense(String payer, long amount, int type) {
        Expense e = new Expense();
        e.payer = payer;
        e.amount = amount;
        e.type = type;
        return e;
    }

    private static void pay(Group g, String from, String to, long amount) {
        Payment p = new Payment();
        p.from = from;
        p.to = to;
        p.amount = amount;
        g.payments.add(p);
    }

    private static String text(List<Transfer> list) {
        StringBuilder s = new StringBuilder();
        for (Transfer t : list) s.append(s.length() > 0 ? " " : "").append(t.from).append('>').append(t.to).append(':').append(t.amount);
        return s.toString();
    }

    private static void check(String name, Object expected, Object actual) {
        if (expected.equals(actual)) {
            passed++;
        } else {
            failed++;
            System.out.println("HATA " + name + ": beklenen <" + expected + "> gelen <" + actual + ">");
        }
    }
}
