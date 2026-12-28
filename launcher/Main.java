package cl.madkoding.minilauncher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Inicio para proyector: una fila grande con lo que mas se usa y debajo el resto.
 * Sin animaciones ni sombras: solo se redibuja al mover el foco o cambiar la hora.
 */
public class Main extends Activity {

    private static final int COLUMNS = 5;

    private static final class Item {
        final String key;
        final String label;
        final Drawable icon;
        final Intent intent;

        Item(String key, String label, Drawable icon, Intent intent) {
            this.key = key;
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

    // Nombres en castellano para las apps de fabrica.
    private static final Map<String, String> NAMES = new java.util.HashMap<>();
    static {
        NAMES.put("com.droidlogic.videoplayer", "Videos");
        NAMES.put("com.droidlogic.FileBrower", "Archivos");
        NAMES.put("com.droidlogic.musicplayer", "Música");
        NAMES.put("com.android.gallery3d", "Fotos");
        NAMES.put("com.htc.htcsettings", "Proyector");
        NAMES.put("com.droidlogic.appinstall", "Instalar APK");
        NAMES.put("com.android.deskclock", "Reloj");
    }

    // Fila principal, en este orden, con su color.
    private static final String[] MAIN_KEYS = {
            "hdmi", "com.google.android.youtube.tv",
            "com.droidlogic.videoplayer", "com.droidlogic.FileBrower"};
    private static final int[] MAIN_COLORS = {0xFF1D4ED8, 0xFFB91C1C, 0xFF6D28D9, 0xFFB45309};

    private LinearLayout rows;
    private final List<View> tiles = new ArrayList<>();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setBackgroundDrawable(new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{0xFF111A2E, 0xFF000000}));

        LinearLayout page = column();
        page.setPadding(dp(44), dp(24), dp(44), dp(16));

        TextClock time = clock("HH:mm", 52);
        time.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        page.addView(time);
        // La fecha va en castellano aunque el sistema este en ingles; se refresca con la hora.
        TextView date = new TextView(this);
        date.setTextColor(0xFF9AA4B8);
        date.setTextSize(18);
        page.addView(date);
        SimpleDateFormat format = new SimpleDateFormat("EEEE d 'de' MMMM", new Locale("es"));
        Runnable showDate = () -> date.setText(format.format(new Date()));
        showDate.run();
        time.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) { showDate.run(); }
        });

        rows = column();
        ScrollView scroll = new ScrollView(this);
        scroll.setSmoothScrollingEnabled(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(rows);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(page);

        // Cargar iconos es lento: solo al arrancar y cuando cambian los paquetes.
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_PACKAGE_ADDED);
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        filter.addAction(Intent.ACTION_PACKAGE_CHANGED);
        filter.addDataScheme("package");
        registerReceiver(packagesChanged, filter);
        reload();
    }

    @Override
    protected void onDestroy() {
        unregisterReceiver(packagesChanged);
        super.onDestroy();
    }

    private final BroadcastReceiver packagesChanged = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            reload();
        }
    };

    @Override
    public void onBackPressed() {
        // La pantalla de inicio no se cierra.
    }

    private void reload() {
        View focused = getCurrentFocus();
        Object selected = focused == null ? null : focused.getTag();

        Map<String, Item> apps = load();
        rows.removeAllViews();
        tiles.clear();

        LinearLayout main = row(dp(16));
        for (int i = 0; i < MAIN_KEYS.length; i++) {
            Item item = apps.remove(MAIN_KEYS[i]);
            if (item != null) main.addView(tile(item, MAIN_COLORS[i], 60, 20), cell(dp(140)));
        }
        rows.addView(main);

        List<Item> rest = new ArrayList<>(apps.values());
        rest.sort((a, b) -> a.label.compareToIgnoreCase(b.label));
        LinearLayout line = null;
        for (int i = 0; i < rest.size(); i++) {
            if (i % COLUMNS == 0) {
                line = row(i == 0 ? dp(12) : 0);
                rows.addView(line);
            }
            line.addView(tile(rest.get(i), 0xFF1B2436, 36, 14), cell(dp(84)));
        }
        // Huecos para que la ultima fila no estire sus casillas.
        for (int i = rest.size(); line != null && i % COLUMNS != 0; i++) {
            line.addView(new View(this), cell(dp(84)));
        }

        View target = tiles.isEmpty() ? null : tiles.get(0);
        for (View view : tiles) {
            if (view.getTag().equals(selected)) target = view;
        }
        if (target != null) target.requestFocus();
    }

    private Map<String, Item> load() {
        PackageManager pm = getPackageManager();
        Map<String, Item> apps = new LinkedHashMap<>();
        apps.put("hdmi", new Item("hdmi", "HDMI", getDrawable(android.R.drawable.ic_menu_slideshow),
                new Intent("com.android.tv.action.VIEW_INPUTS").setClassName(
                        "com.droidlogic.tv.settings", "com.droidlogic.tv.settings.TvSourceActivity")));
        apps.put("ajustes", new Item("ajustes", "Ajustes",
                getDrawable(android.R.drawable.ic_menu_preferences), new Intent(Settings.ACTION_SETTINGS)));

        String[] categories = {Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER};
        for (String category : categories) {
            Intent query = new Intent(Intent.ACTION_MAIN).addCategory(category);
            for (ResolveInfo r : pm.queryIntentActivities(query, 0)) {
                String pkg = r.activityInfo.packageName;
                if (pkg.equals(getPackageName()) || HIDDEN.contains(pkg) || apps.containsKey(pkg)) continue;
                Intent launch = new Intent(Intent.ACTION_MAIN)
                        .addCategory(category)
                        .setClassName(pkg, r.activityInfo.name);
                String label = NAMES.getOrDefault(pkg, r.loadLabel(pm).toString());
                apps.put(pkg, new Item(pkg, label, r.loadIcon(pm), launch));
            }
        }
        return apps;
    }

    private View tile(Item item, int color, int iconDp, int textSp) {
        LinearLayout tile = column();
        tile.setGravity(Gravity.CENTER);
        tile.setTag(item.key);
        tile.setFocusable(true);
        tile.setClickable(true);

        // El foco se marca con un borde blanco grueso y un color mas claro.
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_focused}, card(lighten(color), dp(4)));
        background.addState(new int[]{}, card(color, 0));
        tile.setBackground(background);
        tile.setDefaultFocusHighlightEnabled(false);

        ImageView icon = new ImageView(this);
        icon.setImageDrawable(item.icon);
        // Los dos iconos genericos del sistema son grises y casi no se ven proyectados.
        if (item.key.equals("hdmi") || item.key.equals("ajustes")) icon.setColorFilter(0xFFFFFFFF);
        tile.addView(icon, new LinearLayout.LayoutParams(dp(iconDp), dp(iconDp)));

        TextView label = new TextView(this);
        label.setText(item.label);
        label.setTextColor(0xFFFFFFFF);
        label.setTextSize(textSp);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setPadding(dp(6), dp(6), dp(6), 0);
        tile.addView(label);

        tile.setOnClickListener(v -> open(item.intent));
        tiles.add(tile);
        return tile;
    }

    private GradientDrawable card(int color, int stroke) {
        GradientDrawable card = new GradientDrawable();
        card.setColor(color);
        card.setCornerRadius(dp(14));
        if (stroke > 0) card.setStroke(stroke, 0xFFFFFFFF);
        return card;
    }

    private static int lighten(int color) {
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        return 0xFF000000 | ((r + (255 - r) / 4) << 16) | ((g + (255 - g) / 4) << 8) | (b + (255 - b) / 4);
    }

    private TextClock clock(String format, int sp) {
        TextClock clock = new TextClock(this);
        clock.setFormat12Hour(format);
        clock.setFormat24Hour(format);
        clock.setTextColor(0xFFFFFFFF);
        clock.setTextSize(sp);
        return clock;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout row(int topMargin) {
        LinearLayout row = new LinearLayout(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = topMargin;
        row.setLayoutParams(params);
        return row;
    }

    private LinearLayout.LayoutParams cell(int height) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, height, 1);
        params.setMargins(dp(6), dp(6), dp(6), dp(6));
        return params;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void open(Intent intent) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (RuntimeException e) {
            android.widget.Toast.makeText(this, "No se pudo abrir", android.widget.Toast.LENGTH_SHORT).show();
        }
    }
}
