package com.hesaplasma;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** Para her yerde kuruş cinsinden tamsayıdır; ondalık sayı (double/float) hiç kullanılmaz. */
final class Money {
    static final Locale TR = new Locale("tr", "TR");
    static final long INVALID = -1;

    private Money() {}

    /** 125050 → "1.250,50" */
    static String plain(long kurus) {
        NumberFormat f = NumberFormat.getInstance(TR);
        f.setMinimumFractionDigits(2);
        f.setMaximumFractionDigits(2);
        return f.format(BigDecimal.valueOf(kurus, 2));
    }

    /** 125050 → "1.250,50 ₺" (satır sonunda bölünmeyen boşlukla) */
    static String tl(long kurus) {
        return plain(kurus) + " ₺";
    }

    /** Bakiye gösterimi: "+450,00 ₺" / "−450,00 ₺" / "0,00 ₺" */
    static String signed(long kurus) {
        return (kurus > 0 ? "+" : kurus < 0 ? "−" : "") + tl(Math.abs(kurus));
    }

    /** Giriş alanına yazılacak sade biçim: 125050 → "1250,50", 90000 → "900" */
    static String input(long kurus) {
        long k = kurus % 100;
        return kurus / 100 + (k == 0 ? "" : "," + (k < 10 ? "0" : "") + k);
    }

    /**
     * Türkçe yazılmış tutarı kuruşa çevirir; boş, negatif ya da hatalıysa INVALID döner.
     * Bazı klavyelerde yalnızca nokta bulunduğundan "12.50" da kabul edilir:
     * tek noktadan sonra 1-2 hane varsa kuruş, 3 hane varsa binlik ayracı sayılır.
     */
    static long parse(String s) {
        if (s == null) return INVALID;
        String t = s.replaceAll("[\\s\\u00a0₺]", "");
        String whole = t, frac = "";
        int cut = t.indexOf(',');
        if (cut < 0) {
            int dot = t.lastIndexOf('.');
            if (dot >= 0 && t.indexOf('.') == dot && t.length() - dot - 1 <= 2) cut = dot;
        }
        if (cut >= 0) {
            whole = t.substring(0, cut);
            frac = t.substring(cut + 1);
            if (whole.isEmpty() && !frac.isEmpty()) whole = "0";
        }
        if (!whole.matches("[0-9]+|[0-9]{1,3}(\\.[0-9]{3})+") || !frac.matches("[0-9]{0,2}")) return INVALID;
        String digits = whole.replace(".", "");
        if (digits.length() > 9) return INVALID;
        long kurus = Long.parseLong(digits) * 100;
        if (!frac.isEmpty()) kurus += Integer.parseInt((frac + "0").substring(0, 2));
        return kurus;
    }
}
