package com.personal.forwarder;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AppPickerActivity extends Activity {
    static class Item { String pkg, label; boolean suggested; }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Store.lang(this);
        setTitle(T.t("اختيار التطبيقات", "Choose apps"));
        final Set<String> sel = new HashSet<>(Store.apps(this));
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> ris = pm.queryIntentActivities(main, 0);
        List<Item> items = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo ri : ris) {
            String p = ri.activityInfo.packageName;
            if (p.equals(getPackageName()) || !seen.add(p)) continue;
            Item it = new Item();
            it.pkg = p;
            it.label = String.valueOf(ri.loadLabel(pm));
            it.suggested = p.equals("com.whatsapp") || p.equals("com.whatsapp.w4b");
            items.add(it);
        }
        Collections.sort(items, new Comparator<Item>() {
            public int compare(Item a, Item c) {
                if (a.suggested != c.suggested) return a.suggested ? -1 : 1;
                boolean sa = sel.contains(a.pkg), sc = sel.contains(c.pkg);
                if (sa != sc) return sa ? -1 : 1;
                return a.label.compareToIgnoreCase(c.label);
            }
        });

        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);
        root.setLayoutDirection(T.ar() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        sv.addView(root);
        setContentView(sv);

        TextView h = new TextView(this);
        h.setText(T.t("اختر التطبيقات التي تريد تحويل إشعاراتها إلى تيليغرام. لا شيء مختار افتراضياً. لا تختار تطبيقات البنوك أو مدير كلمات المرور إلا إذا كنت تقبل مرور نصوصها عبر البوت.", "Choose the apps whose notifications you want forwarded to Telegram. Nothing is selected by default. Do not pick banking or password-manager apps unless you accept their text passing through the bot."));
        h.setTextSize(15);
        h.setTextColor(Color.BLACK);
        h.setGravity(Gravity.START);
        h.setPadding(0, 0, 0, pad);
        root.addView(h);

        for (final Item it : items) {
            CheckBox cb = new CheckBox(this);
            cb.setText(it.label + (it.suggested ? T.t("  (مقترح)", "  (suggested)") : ""));
            cb.setTextSize(16);
            cb.setChecked(sel.contains(it.pkg));
            cb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton v, boolean on) {
                    if (on) sel.add(it.pkg); else sel.remove(it.pkg);
                    Store.setApps(AppPickerActivity.this, sel);
                }
            });
            root.addView(cb);
        }
    }
}
