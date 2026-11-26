package com.controlefinanceiro.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.text.method.DigitsKeyListener;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.NumberFormat;
import java.util.*;

public class MainActivity extends Activity {
    static final String[] CATS = {"Alimentação", "Moradia", "Transporte", "Educação", "Empréstimo", "Saúde", "Lazer", "Outros"};
    static final String[] MESES = {"Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho", "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"};
    static final int GREEN = 0xFF2E7D32, DARK = 0xFF1B5E20, RED = 0xFFC62828, BG = 0xFFF4F6F5, TXT = 0xFF1B1B1B, GRAY = 0xFF6B7280;

    SharedPreferences sp;
    JSONObject db;
    Calendar cal = Calendar.getInstance();
    NumberFormat money = NumberFormat.getCurrencyInstance(new Locale("pt", "BR"));
    LinearLayout content, nav;
    TextView title;
    boolean navOpen = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("fin", 0);
        try { db = new JSONObject(sp.getString("db", "{}")); } catch (Exception e) { db = new JSONObject(); }
        cal.set(Calendar.DAY_OF_MONTH, 1);
        buildUi();
        render();
    }

    // ---------- Valor: aceita 2120,92 | 2.120,92 | 2120.92 | 2120 | 2.120 ----------
    static Double parse(String s) {
        s = s.replaceAll("[^0-9.,]", "");
        if (s.isEmpty()) return null;
        int c = s.lastIndexOf(','), p = s.lastIndexOf('.');
        String in = s, dec = "";
        if (c >= 0 && p >= 0) {
            int sep = Math.max(c, p);
            in = s.substring(0, sep); dec = s.substring(sep + 1);
        } else if (c >= 0) {
            if (count(s, ',') == 1) { in = s.substring(0, c); dec = s.substring(c + 1); }
        } else if (p >= 0) {
            String after = s.substring(p + 1);
            if (count(s, '.') == 1 && (after.length() != 3 || s.startsWith("0."))) {
                in = s.substring(0, p); dec = after;
            }
        }
        in = in.replaceAll("[.,]", ""); dec = dec.replaceAll("[.,]", "");
        if (in.isEmpty()) in = "0";
        try { return Double.parseDouble(in + (dec.isEmpty() ? "" : "." + dec)); } catch (Exception e) { return null; }
    }

    static int count(String s, char ch) {
        int n = 0;
        for (char x : s.toCharArray()) if (x == ch) n++;
        return n;
    }

    // ---------- Dados ----------
    static void put(JSONObject o, String k, Object v) { try { o.put(k, v); } catch (Exception e) { } }
    void save() { sp.edit().putString("db", db.toString()).apply(); }
    String key() { return cal.get(Calendar.YEAR) + "-" + (cal.get(Calendar.MONTH) + 1); }
    String label() { return MESES[cal.get(Calendar.MONTH)] + " " + cal.get(Calendar.YEAR); }

    JSONObject month() {
        JSONObject m = db.optJSONObject(key());
        if (m == null) { m = new JSONObject(); put(m, "items", new JSONArray()); put(db, key(), m); }
        return m;
    }

    // ---------- Helpers de UI ----------
    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    TextView tv(String t, int sp, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(sp); v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    GradientDrawable shape(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(radius));
        return g;
    }

    Button btn(String t, int color) {
        Button b = new Button(this);
        b.setText(t); b.setAllCaps(false); b.setTextColor(0xFFFFFFFF); b.setTextSize(16);
        b.setBackground(shape(color, 12));
        return b;
    }

    LinearLayout row(String left, String right, int rightColor) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(6), 0, dp(6));
        TextView l = tv(left, 16, TXT, false);
        r.addView(l, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(tv(right, 16, rightColor, true));
        return r;
    }

    LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(shape(0xFFFFFFFF, 14));
        c.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(dp(12), dp(6), dp(12), dp(6));
        c.setLayoutParams(lp);
        return c;
    }

    void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        LinearLayout header = new LinearLayout(this);
        header.setBackgroundColor(GREEN);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(36), dp(16), dp(12));
        title = tv("", 22, 0xFFFFFFFF, true);
        title.setOnClickListener(v -> { navOpen = !navOpen; nav.setVisibility(navOpen ? View.VISIBLE : View.GONE); });
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView info = tv("!", 20, 0xFFFFFFFF, true);
        info.setGravity(Gravity.CENTER);
        info.setBackground(shape(0x33FFFFFF, 20));
        info.setOnClickListener(v -> showStats());
        header.addView(info, new LinearLayout.LayoutParams(dp(40), dp(40)));
        root.addView(header, new LinearLayout.LayoutParams(-1, -2));

        nav = new LinearLayout(this);
        nav.setBackgroundColor(DARK);
        nav.setGravity(Gravity.CENTER);
        nav.setVisibility(View.GONE);
        String[] names = {"‹ Anterior", "Hoje", "Próximo ›"};
        for (int i = 0; i < 3; i++) {
            final int d = i - 1;
            TextView t = tv(names[i], 16, 0xFFFFFFFF, true);
            t.setPadding(dp(20), dp(10), dp(20), dp(10));
            t.setOnClickListener(v -> {
                if (d == 0) { cal = Calendar.getInstance(); cal.set(Calendar.DAY_OF_MONTH, 1); }
                else cal.add(Calendar.MONTH, d);
                render();
            });
            nav.addView(t);
        }
        root.addView(nav, new LinearLayout.LayoutParams(-1, -2));

        ScrollView sv = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, dp(6), 0, dp(12));
        sv.addView(content);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        Button add = btn("+ Adicionar gasto", GREEN);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(dp(12), dp(6), dp(12), dp(12));
        add.setOnClickListener(v -> expenseDialog());
        root.addView(add, lp);
        setContentView(root);
    }

    // ---------- Tela ----------
    void render() {
        title.setText(label() + "  ▾");
        JSONObject m = month();
        JSONArray items = m.optJSONArray("items");
        boolean hasSal = m.has("salary");
        double sal = m.optDouble("salary", 0), total = 0;
        for (int i = 0; i < items.length(); i++) total += items.optJSONObject(i).optDouble("v");

        content.removeAllViews();
        LinearLayout c = card();
        if (!hasSal) {
            Button b = btn("Adicionar salário", GREEN);
            b.setOnClickListener(v -> salaryDialog());
            c.addView(b);
        } else {
            LinearLayout r = row("Salário", money.format(sal), GREEN);
            r.setOnClickListener(v -> salaryDialog());
            c.addView(r);
        }
        c.addView(row("Gastos", money.format(total), RED));
        if (hasSal) c.addView(row("Saldo", money.format(sal - total), sal - total >= 0 ? GREEN : RED));
        content.addView(c);

        if (items.length() == 0) {
            TextView e = tv("Nenhum gasto neste mês.", 15, GRAY, false);
            e.setGravity(Gravity.CENTER);
            e.setPadding(0, dp(24), 0, 0);
            content.addView(e);
            return;
        }
        for (String cat : CATS) {
            double sub = 0;
            List<Integer> idx = new ArrayList<>();
            for (int i = 0; i < items.length(); i++) {
                JSONObject it = items.optJSONObject(i);
                if (cat.equals(it.optString("c"))) { idx.add(i); sub += it.optDouble("v"); }
            }
            if (idx.isEmpty()) continue;
            LinearLayout sec = card();
            LinearLayout h = row(cat, money.format(sub), GREEN);
            ((TextView) h.getChildAt(0)).setTypeface(Typeface.DEFAULT_BOLD);
            sec.addView(h);
            for (int i : idx) {
                final int pos = i;
                JSONObject it = items.optJSONObject(i);
                String d = it.optString("d");
                LinearLayout r = row(d.isEmpty() ? cat : d, money.format(it.optDouble("v")), TXT);
                ((TextView) r.getChildAt(0)).setTextColor(GRAY);
                r.setOnLongClickListener(v -> {
                    new AlertDialog.Builder(this).setTitle("Excluir este gasto?")
                        .setPositiveButton("Excluir", (dl, w) -> { items.remove(pos); save(); render(); })
                        .setNegativeButton("Cancelar", null).show();
                    return true;
                });
                sec.addView(r);
            }
            content.addView(sec);
        }
        TextView hint = tv("Segure um gasto para excluir", 12, GRAY, false);
        hint.setGravity(Gravity.CENTER);
        content.addView(hint);
    }

    EditText input(String hint, boolean number) {
        EditText e = new EditText(this);
        e.setHint(hint);
        if (number) {
            e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            e.setKeyListener(DigitsKeyListener.getInstance("0123456789.,"));
        }
        return e;
    }

    LinearLayout box() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(20), dp(8), dp(20), 0);
        return l;
    }

    void salaryDialog() {
        JSONObject m = month();
        boolean has = m.has("salary");
        LinearLayout l = box();
        EditText e = input("Ex.: 3.500,00", true);
        if (has) e.setText(String.format(new Locale("pt", "BR"), "%.2f", m.optDouble("salary")));
        l.addView(e);
        AlertDialog.Builder b = new AlertDialog.Builder(this).setTitle("Salário de " + label()).setView(l)
            .setPositiveButton("Salvar", (d, w) -> {
                Double v = parse(e.getText().toString());
                if (v == null) { Toast.makeText(this, "Valor inválido", Toast.LENGTH_SHORT).show(); return; }
                put(m, "salary", v); save(); render();
            }).setNegativeButton("Cancelar", null);
        if (has) b.setNeutralButton("Remover", (d, w) -> { m.remove("salary"); save(); render(); });
        b.show();
    }

    void expenseDialog() {
        LinearLayout l = box();
        EditText desc = input("Descrição (opcional)", false);
        EditText val = input("Valor (ex.: 2.120,92)", true);
        Spinner sp = new Spinner(this);
        sp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, CATS));
        l.addView(desc); l.addView(val); l.addView(sp);
        new AlertDialog.Builder(this).setTitle("Novo gasto").setView(l)
            .setPositiveButton("Adicionar", (d, w) -> {
                Double v = parse(val.getText().toString());
                if (v == null) { Toast.makeText(this, "Valor inválido", Toast.LENGTH_SHORT).show(); return; }
                JSONObject it = new JSONObject();
                put(it, "d", desc.getText().toString().trim());
                put(it, "v", v);
                put(it, "c", CATS[sp.getSelectedItemPosition()]);
                month().optJSONArray("items").put(it);
                save(); render();
            }).setNegativeButton("Cancelar", null).show();
    }

    void showStats() {
        JSONArray items = month().optJSONArray("items");
        double[] sums = new double[CATS.length];
        double total = 0;
        for (int i = 0; i < items.length(); i++) {
            JSONObject it = items.optJSONObject(i);
            for (int k = 0; k < CATS.length; k++)
                if (CATS[k].equals(it.optString("c"))) sums[k] += it.optDouble("v");
            total += it.optDouble("v");
        }
        AlertDialog.Builder b = new AlertDialog.Builder(this).setTitle("Gastos por categoria")
            .setPositiveButton("Fechar", null);
        if (total <= 0) { b.setMessage("Nenhum gasto em " + label() + "."); b.show(); return; }
        LinearLayout l = box();
        Integer[] order = new Integer[CATS.length];
        for (int i = 0; i < order.length; i++) order[i] = i;
        final double[] s = sums;
        Arrays.sort(order, (a, c) -> Double.compare(s[c], s[a]));
        for (int k : order) {
            if (sums[k] <= 0) continue;
            double pct = sums[k] * 100 / total;
            l.addView(row(CATS[k], String.format(new Locale("pt", "BR"), "%.1f%%", pct), TXT));
            ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            pb.setMax(1000); pb.setProgress((int) (pct * 10));
            l.addView(pb);
        }
        b.setView(l).show();
    }
}
