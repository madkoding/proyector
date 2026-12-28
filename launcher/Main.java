package cl.madkoding.minilauncher;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Cuadricula con las apps instaladas, mas HDMI y Ajustes. */
public class Main extends Activity {

    private static final class Item {
        final String label;
        final Drawable icon;
        final Intent intent;

        Item(String label, Drawable icon, Intent intent) {
            this.label = label;
            this.icon = icon;
            this.intent = intent;
        }
    }

    // Ajustes ya tiene su entrada fija; los otros son launchers de fabrica.
    private static final List<String> HIDDEN = java.util.Arrays.asList(
            "com.android.tv.settings",
            "com.jm.jmlauncher",
            "com.htc.htclauncherhighenglishd08");

    private final List<Item> items = new ArrayList<>();
    private GridView grid;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        grid = new GridView(this);
        grid.setNumColumns(5);
        grid.setPadding(48, 48, 48, 48);
        grid.setVerticalSpacing(24);
        GradientDrawable highlight = new GradientDrawable();
        highlight.setColor(0xFF333333);
        highlight.setStroke(4, 0xFFFFFFFF);
        highlight.setCornerRadius(12);
        grid.setSelector(highlight);
        grid.setOnItemClickListener((parent, view, pos, id) -> open(items.get(pos).intent));
        setContentView(grid);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Se recarga al volver para reflejar apps instaladas o borradas.
        int selected = grid.getSelectedItemPosition();
        load();
        grid.setAdapter(adapter);
        grid.requestFocus();
        grid.setSelection(Math.max(selected, 0));
    }

    @Override
    public void onBackPressed() {
        // La pantalla de inicio no se cierra.
    }

    private void load() {
        PackageManager pm = getPackageManager();
        Map<String, Item> apps = new LinkedHashMap<>();
        String[] categories = {Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER};
        for (String category : categories) {
            Intent query = new Intent(Intent.ACTION_MAIN).addCategory(category);
            for (ResolveInfo r : pm.queryIntentActivities(query, 0)) {
                String pkg = r.activityInfo.packageName;
                if (pkg.equals(getPackageName()) || HIDDEN.contains(pkg) || apps.containsKey(pkg)) continue;
                Intent launch = new Intent(Intent.ACTION_MAIN)
                        .addCategory(category)
                        .setClassName(pkg, r.activityInfo.name);
                apps.put(pkg, new Item(r.loadLabel(pm).toString(), r.loadIcon(pm), launch));
            }
        }
        items.clear();
        items.addAll(apps.values());
        items.sort((a, b) -> a.label.compareToIgnoreCase(b.label));
        items.add(0, new Item("HDMI", getDrawable(android.R.drawable.ic_menu_slideshow),
                new Intent("com.android.tv.action.VIEW_INPUTS").setClassName(
                        "com.droidlogic.tv.settings", "com.droidlogic.tv.settings.TvSourceActivity")));
        items.add(1, new Item("Ajustes", getDrawable(android.R.drawable.ic_menu_preferences),
                new Intent(Settings.ACTION_SETTINGS)));
    }

    private void open(Intent intent) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            android.widget.Toast.makeText(this, "No se pudo abrir", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private final BaseAdapter adapter = new BaseAdapter() {
        @Override public int getCount() { return items.size(); }
        @Override public Object getItem(int pos) { return items.get(pos); }
        @Override public long getItemId(int pos) { return pos; }

        @Override
        public View getView(int pos, View reuse, ViewGroup parent) {
            TextView view = (TextView) reuse;
            if (view == null) {
                view = new TextView(Main.this);
                view.setGravity(Gravity.CENTER);
                view.setTextColor(0xFFFFFFFF);
                view.setTextSize(16);
                view.setSingleLine(true);
                view.setPadding(8, 16, 8, 16);
            }
            Item item = items.get(pos);
            item.icon.setBounds(0, 0, 96, 96);
            view.setCompoundDrawables(null, item.icon, null, null);
            view.setText(item.label);
            return view;
        }
    };
}
