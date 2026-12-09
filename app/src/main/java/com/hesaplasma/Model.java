package com.hesaplasma;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;

final class Model {
    private Model() {}

    static String newId() {
        return UUID.randomUUID().toString();
    }
}

final class Person {
    String id = Model.newId();
    String name;
    int color;
    /** Gruptan çıkarıldı ama geçmiş harcamalarda adı geçiyor; yeni harcamalarda listelenmez. */
    boolean gone;

    Person(String name, int color) {
        this.name = name;
        this.color = color;
    }
}

final class Expense {
    static final int EQUAL = 0, EXACT = 1, PERCENT = 2;

    String id = Model.newId();
    String title;
    long amount;
    String payer;
    /** LocalDate.toEpochDay() */
    long day;
    int type = EQUAL;
    /** kişi id → EQUAL: 0, EXACT: kuruş, PERCENT: yüzde × 100 (%33,33 → 3333) */
    final LinkedHashMap<String, Long> parts = new LinkedHashMap<>();
}

final class Payment {
    String id = Model.newId();
    String from, to;
    long amount;
    long day;
}

final class Transfer {
    final String from, to;
    final long amount;

    Transfer(String from, String to, long amount) {
        this.from = from;
        this.to = to;
        this.amount = amount;
    }
}

final class Group {
    String id = Model.newId();
    String name;
    int nextColor;
    final List<Person> people = new ArrayList<>();
    final List<Expense> expenses = new ArrayList<>();
    final List<Payment> payments = new ArrayList<>();

    Group(String name) {
        this.name = name;
    }

    Person addPerson(String name) {
        Person p = new Person(name, nextColor++);
        people.add(p);
        return p;
    }

    Person person(String id) {
        for (Person p : people) if (p.id.equals(id)) return p;
        return null;
    }

    Expense expense(String id) {
        for (Expense e : expenses) if (e.id.equals(id)) return e;
        return null;
    }

    List<Person> active() {
        List<Person> out = new ArrayList<>();
        for (Person p : people) if (!p.gone) out.add(p);
        return out;
    }

    /** Kişi herhangi bir harcama ya da ödemede geçiyor mu? */
    boolean hasHistory(String personId) {
        for (Expense e : expenses) if (e.payer.equals(personId) || e.parts.containsKey(personId)) return true;
        for (Payment p : payments) if (p.from.equals(personId) || p.to.equals(personId)) return true;
        return false;
    }

    long total() {
        long t = 0;
        for (Expense e : expenses) t += e.amount;
        return t;
    }
}
