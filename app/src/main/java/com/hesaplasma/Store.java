package com.hesaplasma;

import android.content.Context;
import android.util.AtomicFile;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Bütün gruplar uygulamanın özel klasöründe tek bir JSON dosyasında durur. */
final class Store {
    private static Store instance;

    final List<Group> groups = new ArrayList<>();
    /** Kayıt dosyası okunamadıysa true; bozuk dosya silinmez, kenara ayrılır. */
    boolean loadFailed;
    private final File path;
    private final AtomicFile file;

    static synchronized Store get(Context c) {
        if (instance == null) instance = new Store(c.getApplicationContext());
        return instance;
    }

    private Store(Context c) {
        path = new File(c.getFilesDir(), "gruplar.json");
        file = new AtomicFile(path);
        String text;
        try {
            text = new String(file.readFully(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return; // ilk açılış
        }
        try {
            JSONArray all = new JSONObject(text).getJSONArray("groups");
            for (int i = 0; i < all.length(); i++) groups.add(readGroup(all.getJSONObject(i)));
        } catch (JSONException e) {
            groups.clear();
            loadFailed = true;
            path.renameTo(new File(c.getFilesDir(), "gruplar-bozuk-" + System.currentTimeMillis() + ".json"));
        }
    }

    Group group(String id) {
        for (Group g : groups) if (g.id.equals(id)) return g;
        return null;
    }

    /** AtomicFile sayesinde yazma yarıda kesilirse eski kayıt korunur. */
    boolean save() {
        FileOutputStream out = null;
        try {
            JSONArray all = new JSONArray();
            for (Group g : groups) all.put(write(g));
            byte[] bytes = new JSONObject().put("version", 1).put("groups", all).toString().getBytes(StandardCharsets.UTF_8);
            out = file.startWrite();
            out.write(bytes);
            file.finishWrite(out);
            return true;
        } catch (IOException | JSONException e) {
            if (out != null) file.failWrite(out);
            return false;
        }
    }

    private static JSONObject write(Group g) throws JSONException {
        JSONArray people = new JSONArray(), expenses = new JSONArray(), payments = new JSONArray();
        for (Person p : g.people) {
            people.put(new JSONObject().put("id", p.id).put("name", p.name).put("color", p.color).put("gone", p.gone));
        }
        for (Expense e : g.expenses) {
            JSONArray parts = new JSONArray();
            for (Map.Entry<String, Long> x : e.parts.entrySet()) {
                parts.put(new JSONObject().put("person", x.getKey()).put("value", x.getValue().longValue()));
            }
            expenses.put(new JSONObject().put("id", e.id).put("title", e.title).put("amount", e.amount)
                    .put("payer", e.payer).put("day", e.day).put("type", e.type).put("parts", parts));
        }
        for (Payment p : g.payments) {
            payments.put(new JSONObject().put("id", p.id).put("from", p.from).put("to", p.to)
                    .put("amount", p.amount).put("day", p.day));
        }
        return new JSONObject().put("id", g.id).put("name", g.name).put("nextColor", g.nextColor)
                .put("people", people).put("expenses", expenses).put("payments", payments);
    }

    private static Group readGroup(JSONObject o) throws JSONException {
        Group g = new Group(o.getString("name"));
        g.id = o.getString("id");
        g.nextColor = o.getInt("nextColor");
        JSONArray a = o.getJSONArray("people");
        for (int i = 0; i < a.length(); i++) {
            JSONObject x = a.getJSONObject(i);
            Person p = new Person(x.getString("name"), x.getInt("color"));
            p.id = x.getString("id");
            p.gone = x.getBoolean("gone");
            g.people.add(p);
        }
        a = o.getJSONArray("expenses");
        for (int i = 0; i < a.length(); i++) {
            JSONObject x = a.getJSONObject(i);
            Expense e = new Expense();
            e.id = x.getString("id");
            e.title = x.getString("title");
            e.amount = x.getLong("amount");
            e.payer = x.getString("payer");
            e.day = x.getLong("day");
            e.type = x.getInt("type");
            JSONArray parts = x.getJSONArray("parts");
            for (int j = 0; j < parts.length(); j++) {
                JSONObject y = parts.getJSONObject(j);
                e.parts.put(y.getString("person"), y.getLong("value"));
            }
            g.expenses.add(e);
        }
        a = o.getJSONArray("payments");
        for (int i = 0; i < a.length(); i++) {
            JSONObject x = a.getJSONObject(i);
            Payment p = new Payment();
            p.id = x.getString("id");
            p.from = x.getString("from");
            p.to = x.getString("to");
            p.amount = x.getLong("amount");
            p.day = x.getLong("day");
            g.payments.add(p);
        }
        return g;
    }
}
