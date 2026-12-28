package com.chiefbyad.onconsole;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.GridLayout;
import android.widget.EditText;
import android.text.Editable;
import android.text.TextWatcher;
import android.graphics.drawable.GradientDrawable;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.util.Collections;
import java.util.Comparator;
import java.io.FileWriter;
import java.security.MessageDigest;
import android.graphics.BitmapFactory;
import java.util.zip.ZipFile;
import java.util.Enumeration;

public class MainActivity extends Activity {
    private static final int GREEN = Color.WHITE;
    private static final int CARD = Color.rgb(28, 30, 48);
    private static final int CARD_FOCUS = Color.rgb(91, 52, 168);
    private static final int PURPLE = Color.rgb(139, 92, 246);
    private TextView log;
    private ScrollView scroll;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<Button> buttons = new ArrayList<>();
    private TextView clockView;
    private CloudView cloudView;
    private LinearLayout rootView;
    private boolean purpleTheme = false;
    private EditText searchView;
    private View gridScrollView;
    private View favLabelView;
    private boolean resultMode = false;
    private String pendingAction = "";
    private Button lastFocused = null;
    private boolean screenTestMode = false;
    private long lastStickMove = 0;
    private LinearLayout favRow;
    private android.widget.HorizontalScrollView favScroll;
    private LinearLayout categoryRow;
    private String category = "All";
    private List<File> gamesCache = null;
    private List<File> savesCache = null;
    private long savesCacheTime = 0;
    private long gamesCacheTime = 0;
    private boolean chiefModeCancelled = false;
    private long pendingTime = 0;

    static class CloudView extends View {
        boolean blink = false;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        CloudView(android.content.Context c) { super(c); }
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            float cx = w * 0.52f, cy = h * 0.52f, s = Math.min(w, h);
            p.setColor(PURPLE);
            canvas.drawCircle(cx - s*0.28f, cy + s*0.05f, s*0.20f, p);
            canvas.drawCircle(cx - s*0.10f, cy - s*0.12f, s*0.25f, p);
            canvas.drawCircle(cx + s*0.16f, cy - s*0.08f, s*0.23f, p);
            canvas.drawCircle(cx + s*0.32f, cy + s*0.06f, s*0.18f, p);
            canvas.drawRoundRect(cx - s*0.42f, cy - s*0.02f, cx + s*0.45f, cy + s*0.24f, s*0.18f, s*0.18f, p);
            p.setColor(Color.WHITE);
            if (blink) { p.setStrokeWidth(s*0.03f); canvas.drawLine(cx-s*0.05f, cy+s*0.05f, cx+s*0.09f, cy+s*0.05f, p); canvas.drawLine(cx+s*0.17f, cy+s*0.05f, cx+s*0.31f, cy+s*0.05f, p); } else { canvas.drawCircle(cx + s*0.02f, cy + s*0.05f, s*0.075f, p); canvas.drawCircle(cx + s*0.24f, cy + s*0.05f, s*0.075f, p); }
        }
    }

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        rootView = root;
        purpleTheme = getSharedPreferences("chief", MODE_PRIVATE).getBoolean("purple", false);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(purpleTheme ? Color.rgb(38, 18, 66) : Color.rgb(13, 14, 26));
        root.setPadding(24, 16, 24, 16);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        CloudView cloud = new CloudView(this);
        cloudView = cloud;
        cloud.setLayoutParams(new LinearLayout.LayoutParams(110, 72));
        header.addView(cloud);
        TextView title = text("Chief36S On-Console\n70 tools for your R36S", 21);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title);
        clockView = text("", 17);
        clockView.setGravity(Gravity.RIGHT);
        clockView.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        header.addView(clockView);
        root.addView(header);
        updateClock();

        EditText search = new EditText(this);
        searchView = search;
        search.setHint("Search tools or game name...");
        search.setTextColor(Color.WHITE); search.setHintTextColor(Color.rgb(150,150,180));
        search.setBackground(cardBg(Color.rgb(20,22,38), 16));
        search.setPadding(18, 8, 18, 8);
        search.setFocusable(false); search.setFocusableInTouchMode(true);
        root.addView(search);
        TextView favLabel = text("Favorites \u2605 (X on a card = favorite)   Scroll \u25BC for more", 14);
        root.addView(favLabel);
        favLabelView = favLabel;
        favRow = new LinearLayout(this);
        favRow.setOrientation(LinearLayout.HORIZONTAL);
        favScroll = new android.widget.HorizontalScrollView(this);
        favScroll.addView(favRow);
        root.addView(favScroll);
        categoryRow = new LinearLayout(this);
        categoryRow.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(categoryRow);
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);
        ScrollView gridScroll = new ScrollView(this);
        gridScroll.addView(grid);
        gridScroll.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 2.2f));
        root.addView(gridScroll);
        gridScrollView = gridScroll;
        addCard(grid, R.drawable.ic_play, "Chief Mode\nStart tools", v -> fakeJailbreak());
        addCard(grid, R.drawable.ic_info, "System\nBattery + RAM", v -> run(this::systemInfo));
        addCard(grid, R.drawable.ic_storage, "Storage\nFree space", v -> run(this::storageScan));
        addCard(grid, R.drawable.ic_backup, "Backup Saves\nZip backup", v -> run(this::backupSaves));
        addCard(grid, R.drawable.ic_boxart, "Boxarts\nCheck covers", v -> run(this::boxartCheck));
        addCard(grid, R.drawable.ic_copy, "Duplicates\nFind copies", v -> run(this::duplicates));
        addCard(grid, R.drawable.ic_terminal, "ADB\nDeveloper", v -> adbMenu());
        addCard(grid, R.drawable.ic_lock, "Permission\nAll files", v -> storagePermission());
        addCard(grid, R.drawable.ic_games, "Games\nYour library", v -> run(this::gamesOverview));
        addCard(grid, R.drawable.ic_star, "Largest Games\nBig files", v -> run(this::largestGames));
        addCard(grid, R.drawable.ic_clock, "Recent Saves\nLatest saves", v -> run(this::recentSaves));
        addCard(grid, R.drawable.ic_folder, "Empty Folders\nClean check", v -> run(this::emptyFolders));
        addCard(grid, R.drawable.ic_list, "Gamelist Check\nXML files", v -> run(this::gamelistCheck));
        addCard(grid, R.drawable.ic_gear, "Settings\nAndroid", v -> openSettings(Settings.ACTION_SETTINGS));
        addCard(grid, R.drawable.ic_wifi, "Wi-Fi Settings\nNetwork", v -> openSettings(Settings.ACTION_WIFI_SETTINGS));
        addCard(grid, R.drawable.ic_gamepad, "Button Test\nPress buttons", v -> buttonTest());
        addCard(grid, R.drawable.ic_screen, "Screen Test\nColors", v -> screenTest());
        addCard(grid, R.drawable.ic_export, "Export Report\nSave txt", v -> run(this::exportReport));
        addCard(grid, R.drawable.ic_cache, "Clear App Cache\nOnly this app", v -> run(this::clearCache));
        addCard(grid, R.drawable.ic_info, "Doctor Report\nFull check", v -> run(this::doctorReport));
        addCard(grid, R.drawable.ic_list, "Fix Names\nPreview / apply", v -> run(() -> fixNames(confirm("fixnames"))));
        addCard(grid, R.drawable.ic_folder, "Sort ROMs\nPreview / apply", v -> run(() -> sortRoms(confirm("sort"))));
        addCard(grid, R.drawable.ic_folder, "Wrong Folder\nCheck systems", v -> run(this::wrongFolder));
        addCard(grid, R.drawable.ic_cache, "Clean Junk\nPreview / apply", v -> run(() -> cleanJunk(confirm("junk"))));
        addCard(grid, R.drawable.ic_storage, "BIOS Check\nKnown files", v -> run(this::biosCheck));
        addCard(grid, R.drawable.ic_copy, "Orphan Saves\nNo game found", v -> run(this::orphanSaves));
        addCard(grid, R.drawable.ic_boxart, "Cover Quality\nImage size", v -> run(this::coverQuality));
        addCard(grid, R.drawable.ic_games, "Game File Check\nBroken files", v -> run(this::gameFileCheck));
        addCard(grid, R.drawable.ic_list, "Repair Gamelists\nPreview / apply", v -> run(() -> repairGamelists(confirm("gamelist"))));
        addCard(grid, R.drawable.ic_backup, "Verify Backup\nLatest zip", v -> run(this::verifyBackup));
        addCard(grid, R.drawable.ic_backup, "Restore Saves\nTo safe folder", v -> run(() -> restoreSaves(confirm("restore"))));
        addCard(grid, R.drawable.ic_storage, "Storage Forecast\nSpace left", v -> run(this::storageForecast));
        addCard(grid, R.drawable.ic_star, "Card Speed Test\n16 MB test", v -> run(this::speedTest));
        addCard(grid, R.drawable.ic_folder, "Make Folders\nSystem folders", v -> run(() -> makeFolders(confirm("folders"))));
        addCard(grid, R.drawable.ic_games, "Find Game\nUse search bar", v -> run(this::findGame));
        addCard(grid, R.drawable.ic_clock, "Recently Added\nNewest games", v -> run(this::recentlyAdded));
        addCard(grid, R.drawable.ic_export, "Export Games\nCSV + HTML", v -> run(this::exportGames));
        addCard(grid, R.drawable.ic_backup, "Save Manager\nAll saves", v -> run(this::saveManager));
        addCard(grid, R.drawable.ic_copy, "Duplicate Saves\nSame content", v -> run(this::duplicateSaves));
        addCard(grid, R.drawable.ic_star, "Card Health\nScore /100", v -> run(this::cardHealth));
        addCard(grid, R.drawable.ic_backup, "Install New Games\nFrom Downloads", v -> run(() -> installNewGames(confirm("install"))));
        addCard(grid, R.drawable.ic_copy, "Remove Duplicates\nPreview / apply", v -> run(() -> removeDuplicates(confirm("rmdup"))));
        addCard(grid, R.drawable.ic_list, "Wishlist Check\nwishlist.txt", v -> run(this::wishlistCheck));
        addCard(grid, R.drawable.ic_folder, "Music Folder\nMake music/", v -> run(() -> makeMusic(confirm("music"))));
        addCard(grid, R.drawable.ic_folder, "Ports / Tools\nList folders", v -> run(this::portsTools));
        addCard(grid, R.drawable.ic_list, "Verify Gamelists\nXML + files", v -> run(this::verifyGamelists));
        addCard(grid, R.drawable.ic_games, "Games Chart\nPer system", v -> run(this::gamesChart));
        addCard(grid, R.drawable.ic_screen, "Boot Logo Check\nlogo.bmp", v -> run(this::bootLogoCheck));
        addCard(grid, R.drawable.ic_boxart, "Missing Covers List\nExport txt", v -> run(this::missingCoversExport));
        addCard(grid, R.drawable.ic_export, "Import Settings\nFrom Documents", v -> run(() -> importSettings(confirm("import"))));
        addCard(grid, R.drawable.ic_games, "Apps List\nInstalled apps", v -> run(this::appsList));
        addCard(grid, R.drawable.ic_clock, "Recent Tools\nLast used", v -> print(recentTools()));
        addCard(grid, R.drawable.ic_copy, "Duplicate Covers\nPreview only", v -> run(this::duplicateCovers));
        addCard(grid, R.drawable.ic_screen, "Theme Folders\nList themes", v -> run(this::themeFolders));
        addCard(grid, R.drawable.ic_info, "ChiefOS Files\nLoading/screensaver", v -> run(this::chiefosFiles));
        addCard(grid, R.drawable.ic_cache, "Cleanup Empty\nPreview / apply", v -> run(() -> cleanupEmpty(confirm("cleanup"))));
        addCard(grid, R.drawable.ic_export, "Export Settings\nFavorites+theme", v -> run(this::exportSettings));
        addCard(grid, R.drawable.ic_star, "Random Game\nPick for me", v -> run(this::randomGame));
        addCard(grid, R.drawable.ic_backup, "Backup Save States\nStates only zip", v -> run(this::backupSaveStates));
        addCard(grid, R.drawable.ic_cache, "Clear Cover Cache\nPreview / apply", v -> run(() -> clearCoverCache(confirm("covercache"))));
        addCard(grid, R.drawable.ic_storage, "Backup Age\nLatest backup", v -> run(this::backupAge));
        addCard(grid, R.drawable.ic_clock, "Save Age\nOldest saves", v -> run(this::saveAge));
        addCard(grid, R.drawable.ic_folder, "Open Backups\nDocuments folder", v -> openFolder("backups"));
        addCard(grid, R.drawable.ic_folder, "Open Downloads\nDownloads folder", v -> openFolder("downloads"));
        addCard(grid, R.drawable.ic_games, "System Folders\nCount per folder", v -> run(this::systemFolders));
        addCard(grid, R.drawable.ic_games, "Biggest Systems\nSize per system", v -> run(this::biggestSystems));
        addCard(grid, R.drawable.ic_export, "Export Doctor\nDoctor to txt", v -> run(this::exportDoctor));
        addCard(grid, R.drawable.ic_info, "Help / Controls\nHow it works", v -> print(helpText()));
        addCard(grid, R.drawable.ic_screen, "Theme\nDark / Purple", v -> toggleTheme());
        addCard(grid, R.drawable.ic_info, "About\nVersion " + appVersion(), v -> print("Chief36S On-Console v" + appVersion() + "\nMade by ChiefByAD\nTools run on your R36S.\nNothing is deleted automatically."));

        refreshFavorites();
        for (String cat : new String[]{"All", "Games", "Saves", "Fix", "System"}) {
            Button chip = new Button(this);
            chip.setText(cat); chip.setTextColor(Color.WHITE); chip.setTextSize(13); chip.setAllCaps(false);
            chip.setBackground(cardBg(cat.equals("All") ? CARD_FOCUS : CARD, 16));
            chip.setFocusable(true);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
            clp.setMargins(4, 2, 4, 6); chip.setLayoutParams(clp);
            chip.setOnClickListener(v -> {
                category = cat;
                for (int i = 0; i < categoryRow.getChildCount(); i++)
                    categoryRow.getChildAt(i).setBackground(cardBg(categoryRow.getChildAt(i) == chip ? CARD_FOCUS : CARD, 16));
                applyFilter();
            });
            categoryRow.addView(chip);
        }
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence c, int a, int b, int d) {}
            public void onTextChanged(CharSequence c, int a, int b, int d) { applyFilter(); }
            public void afterTextChanged(Editable e) {}
        });
        log = text("Ready. D-pad to choose, A to open. Nothing is deleted.", 17);
        log.setBackground(cardBg(Color.rgb(20, 22, 38), 18));
        log.setPadding(18, 14, 18, 14);
        log.setLineSpacing(4, 1.15f);
        scroll = new ScrollView(this);
        scroll.addView(log);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 0.75f));
        root.addView(scroll);
        scroll.getViewTreeObserver().addOnScrollChangedListener(() -> {
            if (!resultMode || log == null) return;
            int max = Math.max(1, log.getHeight() - scroll.getHeight());
            int pct = Math.min(100, Math.max(0, scroll.getScrollY() * 100 / max));
            if (clockView != null) clockView.setText(pct + "% scrolled");
        });
        setContentView(root);
        if (!buttons.isEmpty()) buttons.get(0).requestFocus();
        boolean firstRun = getSharedPreferences("chief", MODE_PRIVATE).getBoolean("firstRun", true);
        if (firstRun) {
            getSharedPreferences("chief", MODE_PRIVATE).edit().putBoolean("firstRun", false).apply();
            print("Welcome to Chief36S On-Console v" + appVersion()
                + "\n\n1. Press B\n2. Open Permission, allow All Files Access\n3. Try Doctor Report or Card Health"
                + "\n\nD-pad/Stick = choose, A = open, X = favorite, L/R = page.\nCategories on top: Games / Saves / Fix / System.\nHelp / Controls card explains everything.");
        }
    }

    private String categoryOf(String title) {
        if (title.matches(".*(Save|Backup|Restore|Wishlist).*")) return "Saves";
        if (title.matches(".*(Fix|Sort|Clean|Repair|Remove|Duplicate|Wrong|Orphan|Missing|Verify|Cleanup|Install|Make|Music).*")) return "Fix";
        if (title.matches(".*(System|Storage|Settings|ADB|Permission|Button|Screen|Theme|About|Apps|Chief|Recent Tools|Speed|Health|Doctor|BIOS|Boot|ChiefOS).*")) return "System";
        return "Games";
    }
    private void applyFilter() {
        String q = searchView == null ? "" : searchView.getText().toString().toLowerCase(Locale.US);
        for (Button btn : buttons) {
            String title = cardTitle(btn);
            boolean show = (category.equals("All") || categoryOf(title).equals(category) || title.equals("Find Game"))
                && (btn.getText().toString().toLowerCase(Locale.US).contains(q) || title.equals("Find Game"));
            btn.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        View cur = getCurrentFocus();
        if (cur != null && cur.getVisibility() != View.VISIBLE)
            for (Button btn : buttons) if (btn.getVisibility() == View.VISIBLE) { btn.requestFocus(); break; }
    }
    private String appVersion() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; }
        catch (Exception e) { return "?"; }
    }
    private GradientDrawable cardBg(int color, int radius) { return cardBg(color, radius, false); }
    private GradientDrawable cardBg(int color, int radius, boolean focused) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(radius);
        d.setStroke(focused ? 5 : 2, focused ? Color.WHITE : Color.rgb(58, 52, 96));
        return d;
    }
    private void exitResultMode() {
        resultMode = false;
        screenTestMode = false;
        if (gridScrollView != null) gridScrollView.setVisibility(View.VISIBLE);
        if (searchView != null) searchView.setVisibility(View.VISIBLE);
        if (favLabelView != null) favLabelView.setVisibility(View.VISIBLE);
        if (favScroll != null) favScroll.setVisibility(View.VISIBLE);
        if (categoryRow != null) categoryRow.setVisibility(View.VISIBLE);
        if (scroll != null) scroll.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 0.75f));
        log.setBackground(cardBg(Color.rgb(20, 22, 38), 18));
        log.setTextColor(Color.WHITE);
        log.setText("Ready. D-pad to choose, A to open. Nothing is deleted automatically.");
        updateClock();
        if (lastFocused != null && lastFocused.getVisibility() == View.VISIBLE) lastFocused.requestFocus();
        else if (!buttons.isEmpty()) buttons.get(0).requestFocus();
    }
    @Override public boolean dispatchGenericMotionEvent(android.view.MotionEvent event) {
        float x = event.getAxisValue(android.view.MotionEvent.AXIS_X);
        float y = event.getAxisValue(android.view.MotionEvent.AXIS_Y);
        float hatX = event.getAxisValue(android.view.MotionEvent.AXIS_HAT_X);
        float hatY = event.getAxisValue(android.view.MotionEvent.AXIS_HAT_Y);
        float rz = event.getAxisValue(android.view.MotionEvent.AXIS_RZ);
        float z = event.getAxisValue(android.view.MotionEvent.AXIS_Z);
        if (Math.abs(z) > Math.abs(x)) x = z;
        if (Math.abs(rz) > Math.abs(y)) y = rz;
        if (Math.abs(hatX) > Math.abs(x)) x = hatX;
        if (Math.abs(hatY) > Math.abs(y)) y = hatY;
        if (resultMode && scroll != null) {
            if (Math.abs(y) > 0.35f) {
                long now2 = System.currentTimeMillis();
                if (now2 - lastStickMove < 120) return true;
                lastStickMove = now2;
                scroll.smoothScrollBy(0, (int) (y * 300)); return true;
            }
            return super.dispatchGenericMotionEvent(event);
        }
        // Grid: stick moves focus like D-pad, with debounce so it does not fly.
        long now = System.currentTimeMillis();
        if (now - lastStickMove < 260) return super.dispatchGenericMotionEvent(event);
        int delta = 0;
        if (Math.abs(y) > 0.55f && Math.abs(y) >= Math.abs(x)) delta = y > 0 ? 4 : -4;
        else if (Math.abs(x) > 0.55f) delta = x > 0 ? 1 : -1;
        if (delta != 0) {
            List<Button> visible = new ArrayList<>();
            for (Button btn : buttons) if (btn.getVisibility() == View.VISIBLE) visible.add(btn);
            int idx = visible.indexOf(getCurrentFocus());
            if (idx < 0) idx = 0;
            int next = Math.max(0, Math.min(visible.size() - 1, idx + delta));
            if (!visible.isEmpty()) { visible.get(next).requestFocus(); lastStickMove = now; return true; }
        }
        return super.dispatchGenericMotionEvent(event);
    }
    private java.util.Set<String> favorites() {
        return new HashSet<>(getSharedPreferences("chief", MODE_PRIVATE).getStringSet("favorites", new HashSet<>()));
    }
    private String cardTitle(Button b) { return b.getText().toString().split("\n")[0]; }
    private void toggleFavorite() {
        View f = getCurrentFocus();
        if (!(f instanceof Button)) return;
        String title = cardTitle((Button) f).replace("\u2605 ", "");
        java.util.Set<String> favs = favorites();
        if (favs.contains(title)) favs.remove(title); else favs.add(title);
        getSharedPreferences("chief", MODE_PRIVATE).edit().putStringSet("favorites", favs).apply();
        refreshFavorites();
        blinkCloud();
    }
    private void refreshFavorites() {
        if (favRow == null) return;
        favRow.removeAllViews();
        java.util.Set<String> favs = favorites();
        for (Button b : buttons) {
            if (!favs.contains(cardTitle(b))) continue;
            Button chip = new Button(this);
            chip.setText("\u2605 " + cardTitle(b));
            chip.setTextColor(Color.WHITE); chip.setTextSize(14); chip.setAllCaps(false);
            chip.setBackground(cardBg(CARD_FOCUS, 18));
            chip.setFocusable(true);
            chip.setOnClickListener(v -> b.performClick());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(4, 2, 4, 6); chip.setLayoutParams(lp);
            favRow.addView(chip);
        }
        if (favRow.getChildCount() == 0) {
            TextView none = text("No favorites yet. Focus a card, press X.", 13);
            favRow.addView(none);
        }
    }
    private void blinkCloud() {
        if (cloudView == null) return;
        cloudView.blink = true; cloudView.invalidate();
        ui.postDelayed(() -> { cloudView.blink = false; cloudView.invalidate(); }, 220);
        ui.postDelayed(() -> { cloudView.blink = true; cloudView.invalidate(); }, 380);
        ui.postDelayed(() -> { cloudView.blink = false; cloudView.invalidate(); }, 560);
    }
    private void toggleTheme() {
        purpleTheme = !purpleTheme;
        getSharedPreferences("chief", MODE_PRIVATE).edit().putBoolean("purple", purpleTheme).apply();
        rootView.setBackgroundColor(purpleTheme ? Color.rgb(38, 18, 66) : Color.rgb(13, 14, 26));
        android.widget.Toast.makeText(this, purpleTheme ? "Purple theme on" : "Dark theme on", android.widget.Toast.LENGTH_SHORT).show();
    }
    private void updateClock() {
        Intent bat = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level = bat == null ? -1 : bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = bat == null ? 100 : Math.max(1, bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
        String time = new SimpleDateFormat("EEE dd MMM  HH:mm", Locale.US).format(new Date());
        int status = bat == null ? -1 : bat.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL;
        if (clockView != null && !resultMode) clockView.setText(time + "   " + (level < 0 ? "" : (level * 100 / scale) + "%" + (charging ? " \u26A1" : "")));
        ui.postDelayed(this::updateClock, 30000);
    }
    private void addCard(GridLayout grid, int iconRes, String label, View.OnClickListener click) {
        Button btn = new Button(this);
        android.text.SpannableString span = new android.text.SpannableString(label);
        int nl = label.indexOf('\n');
        if (nl >= 0) {
            span.setSpan(new android.text.style.RelativeSizeSpan(0.72f), nl + 1, label.length(), 0);
            span.setSpan(new android.text.style.ForegroundColorSpan(Color.rgb(180, 180, 215)), nl + 1, label.length(), 0);
        }
        btn.setText(span);
        android.graphics.drawable.Drawable icon = getResources().getDrawable(iconRes);
        int iconSize = (int) (42 * getResources().getDisplayMetrics().density);
        icon.setBounds(0, 0, iconSize, iconSize);
        btn.setCompoundDrawables(null, icon, null, null);
        btn.setCompoundDrawablePadding(6);
        btn.setTextColor(Color.WHITE); btn.setTextSize(14);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setAllCaps(false);
        btn.setBackground(cardBg(CARD, 22));
        btn.setFocusable(true); btn.setOnClickListener(v -> {
            blinkCloud();
            String savedRecent = getSharedPreferences("chief", MODE_PRIVATE).getString("recentList", "");
            java.util.List<String> recent = new ArrayList<>();
            if (!savedRecent.isEmpty()) for (String r : savedRecent.split("\n")) recent.add(r);
            String title = label.split("\n")[0];
            recent.remove(title); recent.add(0, title);
            while (recent.size() > 8) recent.remove(recent.size() - 1);
            getSharedPreferences("chief", MODE_PRIVATE).edit().putString("recentList", String.join("\n", recent)).apply();
            click.onClick(v);
        });
        btn.setOnFocusChangeListener((v, f) -> { if (f) lastFocused = btn; btn.setBackground(cardBg(f ? CARD_FOCUS : CARD, 22, f)); btn.setScaleX(f ? 1.04f : 1f); btn.setScaleY(f ? 1.04f : 1f); });
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = 0; lp.height = (int) (104 * getResources().getDisplayMetrics().density);
        lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        lp.rowSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        lp.setMargins(6, 6, 6, 6);
        btn.setLayoutParams(lp);
        grid.addView(btn); buttons.add(btn);
    }

    private TextView text(String s, int sp) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextColor(GREEN); t.setTextSize(sp);
        t.setTypeface(Typeface.DEFAULT);
        t.setPadding(4, 6, 4, 10);
        return t;
    }
    private int buttonTestBCount = 0;
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (e.getAction() == KeyEvent.ACTION_DOWN) {
            int code = e.getKeyCode();
            if (buttonTestMode) {
                if (code == KeyEvent.KEYCODE_BUTTON_B) {
                    buttonTestBCount++;
                    if (buttonTestBCount >= 3) {
                        buttonTestMode = false; buttonTestBCount = 0;
                        print("Button Test stopped.\nD-pad to choose, A to open.");
                        return true;
                    }
                } else buttonTestBCount = 0;
                print("Button Test\nKey code: " + code + "\nName: " + KeyEvent.keyCodeToString(code)
                    + "\nPress B 3 times in a row to stop.");
                return true;
            }
            if (screenTestMode && code == KeyEvent.KEYCODE_BUTTON_A) { screenTest(); return true; }
            if (resultMode && code == KeyEvent.KEYCODE_BUTTON_B) { if (busy) return true; chiefModeCancelled = true; exitResultMode(); return true; }
            if (resultMode) {
                int page = Math.max(200, scroll.getHeight() - 80);
                if (code == KeyEvent.KEYCODE_DPAD_DOWN) { scroll.smoothScrollBy(0, 220); return true; }
                if (code == KeyEvent.KEYCODE_DPAD_UP) { scroll.smoothScrollBy(0, -220); return true; }
                if (code == KeyEvent.KEYCODE_DPAD_RIGHT || code == KeyEvent.KEYCODE_BUTTON_R1) { scroll.smoothScrollBy(0, page); return true; }
                if (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_BUTTON_L1) { scroll.smoothScrollBy(0, -page); return true; }
                if (code == KeyEvent.KEYCODE_BUTTON_X) { scroll.smoothScrollTo(0, 0); return true; }
                if (code == KeyEvent.KEYCODE_BUTTON_Y) { scroll.fullScroll(View.FOCUS_DOWN); return true; }
                if (code == KeyEvent.KEYCODE_BUTTON_A) { scroll.smoothScrollBy(0, page); return true; }
            }
            if (!resultMode && code == KeyEvent.KEYCODE_BUTTON_X) { toggleFavorite(); return true; }
            if (!resultMode && (code == KeyEvent.KEYCODE_BUTTON_R1 || code == KeyEvent.KEYCODE_BUTTON_L1)) {
                if (gridScrollView instanceof ScrollView)
                    ((ScrollView) gridScrollView).smoothScrollBy(0, code == KeyEvent.KEYCODE_BUTTON_R1 ? 320 : -320);
                return true;
            }
            if (code == KeyEvent.KEYCODE_BUTTON_A || code == KeyEvent.KEYCODE_ENTER) {
                View f = getCurrentFocus();
                if (f instanceof Button) { ((Button) f).performClick(); return true; }
            }
            if (!resultMode && (code == KeyEvent.KEYCODE_BUTTON_L2 || code == KeyEvent.KEYCODE_BUTTON_R2)) {
                List<Button> visible = new ArrayList<>();
                for (Button btn : buttons) if (btn.getVisibility() == View.VISIBLE) visible.add(btn);
                if (!visible.isEmpty())
                    (code == KeyEvent.KEYCODE_BUTTON_L2 ? visible.get(0) : visible.get(visible.size() - 1)).requestFocus();
                return true;
            }
            if (code == KeyEvent.KEYCODE_BUTTON_B) return true;
        }
        return super.dispatchKeyEvent(e);
    }
    private interface Job { String run() throws Exception; }
    private volatile boolean busy = false;
    private void run(Job job) {
        if (busy) { print("Still working on the last tool.\nWait for it to finish first."); return; }
        busy = true;
        print("Working");
        final int[] dots = {0};
        Runnable tick = new Runnable() {
            public void run() {
                if (!busy) return;
                dots[0] = (dots[0] + 1) % 4;
                StringBuilder sb = new StringBuilder("Working");
                for (int i = 0; i < dots[0]; i++) sb.append(".");
                log.setText(sb.toString());
                ui.postDelayed(this, 400);
            }
        };
        ui.postDelayed(tick, 400);
        worker.execute(() -> {
            String out;
            try { out = job.run(); } catch (Exception e) { out = "ERROR: " + e.getMessage(); }
            String result = out;
            ui.post(() -> { busy = false; print(result); });
        });
    }
    private void print(String s) {
        // Result = fullscreen. Grid/search hidden, B goes back.
        log.setBackground(cardBg(Color.rgb(20, 22, 38), 18));
        log.setTextColor(Color.WHITE);
        log.setText(s + "\n\n[B] Back   [D-pad/Stick] Scroll   [L/R] Page   [X] Top   [Y] Bottom");
        resultMode = true;
        if (gridScrollView != null) gridScrollView.setVisibility(View.GONE);
        if (searchView != null) searchView.setVisibility(View.GONE);
        if (favLabelView != null) favLabelView.setVisibility(View.GONE);
        if (favScroll != null) favScroll.setVisibility(View.GONE);
        if (categoryRow != null) categoryRow.setVisibility(View.GONE);
        if (scroll != null) {
            scroll.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));
            scroll.setFocusable(true);
            scroll.post(() -> scroll.scrollTo(0, 0));
        }
    }
    private void fakeJailbreak() {
        chiefModeCancelled = false;
        String[] lines = {
            "Chief36S On-Console",
            "Checking andr36oid...",
            "Loading Chief...",
            "Preparing tools...",
            "Saves, boxarts and storage ready",
            "Chief Mode ready. Nothing was changed."
        };
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            int idx = i;
            ui.postDelayed(() -> { if (chiefModeCancelled) return; sb.append(lines[idx]).append("\n"); print(sb.toString()); }, idx * 350L);
        }
    }
    private String gb(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1048576) return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        if (bytes < 1073741824L) return String.format(Locale.US, "%.1f MB", bytes / 1048576.0);
        return String.format(Locale.US, "%.2f GB", bytes / 1073741824.0);
    }
    private String systemInfo() {
        Intent bat = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level = bat == null ? -1 : bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = bat == null ? 100 : Math.max(1, bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        ((ActivityManager) getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mi);
        StatFs st = new StatFs(Environment.getDataDirectory().getPath());
        return "Model: " + Build.MODEL + "\nAndroid: " + Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ")"
            + "\nBattery: " + (level < 0 ? "?" : (level * 100 / scale) + "%")
            + "\nRAM free/total: " + gb(mi.availMem) + " / " + gb(mi.totalMem)
            + "\nInternal free/total: " + gb(st.getAvailableBytes()) + " / " + gb(st.getTotalBytes())
            + "\nBattery temp: " + (bat == null ? "?" : (bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0) + " C")
            + "\nADB enabled setting: " + Settings.Global.getInt(getContentResolver(), Settings.Global.ADB_ENABLED, 0);
    }
    private List<File> roots() {
        // Only real storage roots, never their parent (/storage) as well:
        // scanning both counted every game/save two or three times.
        List<File> candidates = new ArrayList<>();
        candidates.add(Environment.getExternalStorageDirectory());
        candidates.add(new File("/roms2"));
        File storage = new File("/storage");
        File[] kids = storage.listFiles();
        if (kids != null) for (File k : kids) {
            String n = k.getName().toLowerCase(Locale.US);
            if (k.isDirectory() && !n.equals("emulated") && !n.equals("self")) candidates.add(k);
        }
        List<File> out = new ArrayList<>();
        List<String> kept = new ArrayList<>();
        for (File f : candidates) {
            try {
                if (!f.exists() || !f.isDirectory()) continue;
                String p = f.getCanonicalPath();
                boolean covered = false;
                for (String q : kept) if (p.equals(q) || p.startsWith(q + "/")) { covered = true; break; }
                if (!covered) { kept.add(p); out.add(new File(p)); }
            } catch (IOException ignored) {}
        }
        return out;
    }
    private List<File> dedupe(List<File> in) {
        List<File> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (File f : in) {
            try { if (seen.add(f.getCanonicalPath())) out.add(f); }
            catch (IOException e) { if (seen.add(f.getAbsolutePath())) out.add(f); }
        }
        return out;
    }
    private String storageScan() {
        StringBuilder sb = new StringBuilder("Storage roots:\n");
        for (File f : roots()) {
            try {
                StatFs st = new StatFs(f.getPath());
                sb.append(f.getPath()).append("\n free ").append(gb(st.getAvailableBytes()))
                  .append(" / ").append(gb(st.getTotalBytes())).append("\n");
            } catch (Exception e) { sb.append(f.getPath()).append(" (no access)\n"); }
        }
        sb.append("\nTop folders:\n");
        for (File root : roots()) {
            File[] kids = root.listFiles();
            if (kids == null) continue;
            int shown = 0;
            for (File k : kids) if (k.isDirectory() && shown++ < 25) sb.append(" ").append(k.getName()).append("\n");
            break;
        }
        return sb.toString();
    }
    private void collect(File f, int depth, List<File> out, Set<String> exts) {
        if (f == null || depth > 7 || out.size() > 20000) return;
        if (f.isDirectory()) {
            String n = f.getName().toLowerCase(Locale.US);
            if (n.equals("android") || n.equals("chief36s-backup")) return;
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) collect(k, depth + 1, out, exts);
        } else {
            String n = f.getName().toLowerCase(Locale.US);
            for (String e : exts) if (n.endsWith(e)) { out.add(f); return; }
        }
    }
    private String backupSaves() throws Exception {
        List<File> saves = allSaves();
        if (saves.isEmpty()) return "No save files found.\nTip: grant Storage Permission (option 8), then retry.";
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Chief36S-Backup");
        if (!dir.exists() && !dir.mkdirs()) return "Could not create backup folder:\n" + dir.getAbsolutePath()
            + "\nTip: grant Storage Permission first.";
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
        File zip = new File(dir, "saves-" + stamp + ".zip");
        int count = 0; long bytes = 0;
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(zip))) {
            Set<String> names = new HashSet<>();
            byte[] buf = new byte[65536];
            for (File f : saves) {
                String name = f.getParentFile() == null ? f.getName() : f.getParentFile().getName() + "/" + f.getName();
                if (!names.add(name)) name = count + "-" + name;
                z.putNextEntry(new ZipEntry(name));
                try (FileInputStream in = new FileInputStream(f)) {
                    int n; while ((n = in.read(buf)) > 0) { z.write(buf, 0, n); bytes += n; }
                }
                z.closeEntry(); count++;
            }
        } catch (Exception e) {
            // Never leave a half-written zip that looks like a good backup.
            zip.delete();
            throw e;
        }
        if (!zip.exists() || zip.length() == 0) { zip.delete(); return "Backup failed: zip was empty. Nothing kept."; }
        // Manifest next to zip for verify
        try (FileWriter w = new FileWriter(new File(dir, zip.getName() + ".manifest.txt"))) {
            w.write("files=" + count + "\nbytes=" + bytes + "\n");
            for (File f : saves) w.write(f.getAbsolutePath() + "|" + f.length() + "\n");
        } catch (Exception ignored) {}
        return "Backup done.\nFiles: " + count + "\nSize: " + gb(bytes) + " (zip " + gb(zip.length()) + ")\nSaved:\n" + zip.getAbsolutePath();
    }
    private String boxartCheck() {
        List<File> games = allGames();
        int withArt = 0; List<String> missing = new ArrayList<>();
        for (File game : games) {
            String base = game.getName().replaceFirst("\\.[^.]+$", "");
            File parent = game.getParentFile();
            boolean found = false;
            String[] dirs = {"images", "media/images", "boxart", "covers", ".images"};
            String[] exts = {".png", ".jpg", ".jpeg", ".webp"};
            outer:
            for (String d : dirs) for (String e : exts) {
                if (new File(parent, d + "/" + base + e).exists()) { found = true; break outer; }
            }
            if (found) withArt++; else if (missing.size() < 20) missing.add(game.getName());
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Games found: ").append(games.size()).append("\nWith boxart: ").append(withArt)
          .append("\nMissing: ").append(games.size() - withArt).append("\n");
        for (String m : missing) sb.append(" - ").append(m).append("\n");
        if (games.isEmpty()) sb.append("Tip: grant Storage Permission (option 8).");
        return sb.toString();
    }
    private String duplicates() {
        Set<String> exts = new HashSet<>();
        String[] g = {".gba", ".gbc", ".gb", ".nes", ".smc", ".sfc", ".n64", ".z64", ".nds", ".md", ".gen", ".iso", ".chd", ".pbp", ".cso", ".zip", ".7z"};
        for (String e : g) exts.add(e);
        List<File> files = new ArrayList<>();
        for (File r : roots()) collect(r, 0, files, exts);
        files = dedupe(files);
        Map<String, List<File>> byKey = new HashMap<>();
        for (File f : files) {
            String key = f.getName().toLowerCase(Locale.US) + "|" + f.length();
            byKey.computeIfAbsent(key, k -> new ArrayList<>()).add(f);
        }
        StringBuilder sb = new StringBuilder("Duplicate name+size groups:\n");
        int groups = 0;
        for (List<File> group : byKey.values()) {
            if (group.size() < 2) continue;
            groups++;
            if (groups <= 15) {
                sb.append("\n").append(group.get(0).getName()).append(" (").append(gb(group.get(0).length())).append(")\n");
                for (File f : group) sb.append(" ").append(f.getAbsolutePath()).append("\n");
            }
        }
        if (groups == 0) sb.append("None found in ").append(files.size()).append(" game files.");
        sb.append("\nNothing deleted. Check before removing.");
        return sb.toString();
    }

    private List<File> allGames() {
        if (gamesCache != null && System.currentTimeMillis() - gamesCacheTime < 60000)
            return new ArrayList<>(gamesCache);
        Set<String> exts = new HashSet<>();
        String[] g = {".gba", ".gbc", ".gb", ".nes", ".smc", ".sfc", ".n64", ".z64", ".nds", ".md", ".gen", ".cue", ".iso", ".chd", ".pbp", ".cso", ".zip", ".7z"};
        for (String e : g) exts.add(e);
        List<File> files = new ArrayList<>();
        for (File r : roots()) collect(r, 0, files, exts);
        gamesCache = dedupe(files);
        gamesCacheTime = System.currentTimeMillis();
        return new ArrayList<>(gamesCache);
    }
    private List<File> allSaves() {
        if (savesCache != null && System.currentTimeMillis() - savesCacheTime < 60000)
            return new ArrayList<>(savesCache);
        Set<String> exts = new HashSet<>();
        String[] list = {".sav",".srm",".state",".ss0",".ss1",".ss2",".ss3",".mcr",".mem",".dsv",".eep",".sra",".fla",".rtc",".state1"};
        for (String e : list) exts.add(e);
        List<File> saves = new ArrayList<>();
        for (File r : roots()) collect(r, 0, saves, exts);
        savesCache = dedupe(saves);
        savesCacheTime = System.currentTimeMillis();
        return new ArrayList<>(savesCache);
    }
    private String gamesOverview() {
        List<File> games = allGames();
        Map<String,Integer> byExt = new HashMap<>();
        long total = 0;
        for (File f : games) {
            total += f.length();
            String n = f.getName().toLowerCase(Locale.US);
            int i = n.lastIndexOf('.');
            String ext = i >= 0 ? n.substring(i) : "?";
            byExt.put(ext, byExt.getOrDefault(ext, 0) + 1);
        }
        List<Map.Entry<String,Integer>> entries = new ArrayList<>(byExt.entrySet());
        Collections.sort(entries, (a,b) -> b.getValue() - a.getValue());
        StringBuilder sb = new StringBuilder("Games: " + games.size() + "\nTotal size: " + gb(total) + "\n\n");
        for (Map.Entry<String,Integer> e : entries) sb.append(e.getKey()).append("  ").append(e.getValue()).append("\n");
        if (games.isEmpty()) sb.append("No games found. Grant Permission first.");
        return sb.toString();
    }
    private String largestGames() {
        List<File> games = allGames();
        Collections.sort(games, (a,b) -> Long.compare(b.length(), a.length()));
        StringBuilder sb = new StringBuilder("Largest games:\n");
        for (int i = 0; i < Math.min(15, games.size()); i++) {
            File f = games.get(i);
            sb.append(i+1).append(". ").append(f.getName()).append("\n   ").append(gb(f.length())).append("\n");
        }
        if (games.isEmpty()) sb.append("No games found.");
        return sb.toString();
    }
    private String recentSaves() {
        List<File> saves = allSaves();
        Collections.sort(saves, (a,b) -> Long.compare(b.lastModified(), a.lastModified()));
        SimpleDateFormat fmt = new SimpleDateFormat("dd MMM HH:mm", Locale.US);
        StringBuilder sb = new StringBuilder("Recent saves: " + saves.size() + "\n\n");
        for (int i = 0; i < Math.min(15, saves.size()); i++) {
            File f = saves.get(i);
            sb.append(fmt.format(new Date(f.lastModified()))).append("  ").append(f.getName()).append("\n");
        }
        if (saves.isEmpty()) sb.append("No saves found.");
        return sb.toString();
    }
    private void collectDirs(File f, int depth, List<File> out) {
        if (f == null || depth > 6 || out.size() > 5000 || !f.isDirectory()) return;
        if (f.getName().equalsIgnoreCase("android")) return;
        out.add(f);
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) if (k.isDirectory()) collectDirs(k, depth+1, out);
    }
    private String emptyFolders() {
        List<File> dirs = new ArrayList<>();
        for (File r : roots()) collectDirs(r, 0, dirs);
        dirs = dedupe(dirs);
        StringBuilder sb = new StringBuilder("Empty folders:\n");
        int count = 0;
        for (File d : dirs) {
            File[] kids = d.listFiles();
            if (kids != null && kids.length == 0) {
                count++;
                if (count <= 25) sb.append(" ").append(d.getAbsolutePath()).append("\n");
            }
        }
        sb.append("\nTotal empty: ").append(count).append("\nNothing deleted.");
        return sb.toString();
    }
    private String gamelistCheck() {
        Set<String> exts = new HashSet<>(); exts.add("gamelist.xml");
        List<File> lists = new ArrayList<>();
        // collect() matches suffix, gamelist.xml works as suffix
        for (File r : roots()) collect(r, 0, lists, exts);
        lists = dedupe(lists);
        StringBuilder sb = new StringBuilder("gamelist.xml files: " + lists.size() + "\n\n");
        for (File f : lists) sb.append(f.getAbsolutePath()).append("\n ").append(gb(f.length())).append("\n");
        if (lists.isEmpty()) sb.append("None found. Boxart Check still works by folder scan.");
        return sb.toString();
    }
    private String exportReport() throws Exception {
        String report = "Chief36S On-Console Report\n" + new Date() + "\n\n" + systemInfo() + "\n\n" + storageScan() + "\n\n" + gamesOverview() + "\n\n" + boxartCheck();
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Chief36S-Backup");
        if (!dir.exists() && !dir.mkdirs()) return "Could not create folder:\n" + dir.getAbsolutePath() + "\nGrant Permission first.";
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
        File out = new File(dir, "report-" + stamp + ".txt");
        try (FileWriter w = new FileWriter(out)) { w.write(report); }
        return "Report saved:\n" + out.getAbsolutePath();
    }
    private String clearCache() {
        long freed = 0;
        File[] dirs = {getCacheDir(), getExternalCacheDir()};
        for (File d : dirs) freed += deleteChildren(d);
        return "App cache cleared.\nFreed about: " + gb(freed) + "\nOnly this app cache, no games/saves.";
    }
    private long deleteChildren(File f) {
        if (f == null || !f.exists()) return 0;
        long total = 0;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) {
            if (k.isDirectory()) total += deleteChildren(k);
            total += k.length();
            k.delete();
        }
        return total;
    }
    private void openSettings(String action) {
        try { startActivity(new Intent(action)); }
        catch (Exception e) { print("Could not open that settings screen."); }
    }
    private void buttonTest() {
        buttonTestBCount = 0;
        print("Button Test\nPress buttons and D-pad.\nLast button shows here.\nPress B 3 times in a row to stop.");
        buttonTestMode = true;
    }
    private boolean buttonTestMode = false;
    private int screenTestStep = 0;
    private void screenTest() {
        int[] colors = {Color.RED, Color.GREEN, Color.BLUE, Color.WHITE, Color.BLACK, Color.rgb(139,92,246)};
        String[] names = {"RED", "GREEN", "BLUE", "WHITE", "BLACK", "CHIEF PURPLE"};
        int i = screenTestStep++ % colors.length;
        screenTestMode = true;
        resultMode = true;
        if (gridScrollView != null) gridScrollView.setVisibility(View.GONE);
        if (searchView != null) searchView.setVisibility(View.GONE);
        if (favLabelView != null) favLabelView.setVisibility(View.GONE);
        if (favScroll != null) favScroll.setVisibility(View.GONE);
        if (scroll != null) scroll.setLayoutParams(new LinearLayout.LayoutParams(-1, 0, 1f));
        log.setBackgroundColor(colors[i]);
        log.setTextColor(i == 3 ? Color.BLACK : Color.WHITE);
        log.setText("Screen Test: " + names[i] + "\n[A] Next color   [B] Back\nCheck dead pixels / spots.");
    }


    private boolean confirm(String action) {
        long now = System.currentTimeMillis();
        if (pendingAction.equals(action) && now - pendingTime < 180000) { pendingAction = ""; gamesCache = null; return true; }
        pendingAction = action; pendingTime = now; return false;
    }
    private String cleanName(String name) {
        String n = name.replaceAll("\\([^)]*\\)", "").replaceAll("\\[[^]]*\\]", "");
        n = n.replaceAll("[._]+", " ").replaceAll("\\s+", " ").trim();
        return n;
    }
    private String fixNames(boolean apply) {
        List<File> games = allGames();
        StringBuilder sb = new StringBuilder(apply ? "Renaming (game + save + cover together):\n"
            : "Preview only. Press B, tap Fix Names again within 3 min to apply.\nSave/cover with same name move along.\n\n");
        int planned = 0, done = 0, skipped = 0;
        for (File f : games) {
            String name = f.getName(); int dot = name.lastIndexOf('.');
            if (dot < 0) continue;
            String stem = name.substring(0, dot), ext = name.substring(dot);
            String clean = cleanName(stem);
            if (clean.equals(stem) || clean.isEmpty()) continue;
            planned++;
            if (planned <= 25) sb.append(name).append("\n -> ").append(clean).append(ext).append("\n");
            if (!apply) continue;
            File parent = f.getParentFile();
            File dest = new File(parent, clean + ext);
            if (dest.exists() || !f.renameTo(dest)) { skipped++; continue; }
            done++;
            // companions with same stem: saves, cue/bin, cover
            String[] compExts = {".sav", ".srm", ".state", ".state1", ".rtc", ".dsv", ".mcr", ".cue", ".bin"};
            for (String ce : compExts) {
                File comp = new File(parent, stem + ce);
                File compDest = new File(parent, clean + ce);
                if (comp.exists() && !compDest.exists()) comp.renameTo(compDest);
            }
            // Update FILE reference inside renamed .cue so PSX game still loads.
            File cue = new File(parent, clean + ".cue");
            if (cue.exists()) {
                try {
                    String text = new String(java.nio.file.Files.readAllBytes(cue.toPath()), "UTF-8");
                    String updated = text.replace(stem + ".bin", clean + ".bin");
                    if (!updated.equals(text)) try (FileWriter w = new FileWriter(cue)) { w.write(updated); }
                } catch (Exception ignored) {}
            }
            for (String ce : new String[]{".png", ".jpg", ".jpeg", ".webp"}) {
                File cover = new File(parent, "images/" + stem + ce);
                File coverDest = new File(parent, "images/" + clean + ce);
                if (cover.exists() && !coverDest.exists()) cover.renameTo(coverDest);
            }
        }
        sb.append(apply ? "\nRenamed: " + done + "  Skipped (exists/failed): " + skipped
                        : "\nNames to fix: " + planned);
        return sb.toString();
    }
    private String systemForExt(String ext) {
        switch (ext) {
            case ".gba": return "gba"; case ".gbc": case ".gb": return "gbc";
            case ".nes": return "nes"; case ".smc": case ".sfc": return "snes";
            case ".n64": case ".z64": return "n64"; case ".nds": return "nds";
            case ".md": case ".gen": return "megadrive"; case ".cue": return "psx"; case ".iso": case ".chd": case ".pbp": case ".cso": return "psp";
            default: return null;
        }
    }
    private boolean isSystemFolder(String name) {
        String n = name.toLowerCase(Locale.US);
        return n.equals("gba")||n.equals("gbc")||n.equals("gb")||n.equals("nes")||n.equals("snes")
            ||n.equals("n64")||n.equals("nds")||n.equals("megadrive")||n.equals("genesis")
            ||n.equals("psx")||n.equals("psp")||n.equals("ports")||n.equals("tools");
    }
    private File gamesRoot() {
        for (File r : roots()) {
            File[] kids = r.listFiles();
            if (kids != null) for (File k : kids) if (k.isDirectory() && isSystemFolder(k.getName())) return r;
        }
        return roots().isEmpty() ? Environment.getExternalStorageDirectory() : roots().get(0);
    }
    private boolean moveFile(File src, File dest) {
        if (dest.exists()) return false;
        if (src.renameTo(dest)) return true;
        // Cross-card move: copy then delete, only delete after full copy.
        try (FileInputStream in = new FileInputStream(src); FileOutputStream out = new FileOutputStream(dest)) {
            byte[] buf = new byte[65536]; int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        } catch (Exception e) { dest.delete(); return false; }
        if (dest.length() != src.length()) { dest.delete(); return false; }
        return src.delete();
    }
    private String sortRoms(boolean apply) {
        File root = gamesRoot(); List<File> games = allGames();
        StringBuilder sb = new StringBuilder(apply ? "Moving:\n" : "Preview only. Press B, tap Sort ROMs again within 3 min to apply.\n\n");
        int planned = 0, done = 0, skipped = 0;
        for (File f : games) {
            String n = f.getName().toLowerCase(Locale.US); int dot = n.lastIndexOf('.');
            if (dot < 0) continue;
            String sys = systemForExt(n.substring(dot));
            if (sys == null) continue;
            String parentName = f.getParentFile() == null ? "" : f.getParentFile().getName().toLowerCase(Locale.US);
            if (parentName.equals(sys)) continue;
            // .iso/.chd in psx folder is probably PSX, not PSP: leave it.
            if (sys.equals("psp") && parentName.equals("psx")) continue;
            planned++;
            if (planned <= 25) sb.append(f.getName()).append(" -> ").append(sys).append("/\n");
            if (apply) {
                File destDir = new File(root, sys);
                destDir.mkdirs();
                if (moveFile(f, new File(destDir, f.getName()))) done++; else skipped++;
            }
        }
        sb.append(apply ? "\nMoved: " + done + "  Skipped: " + skipped : "\nTo sort: " + planned);
        return sb.toString();
    }
    private String wrongFolder() {
        StringBuilder sb = new StringBuilder("Wrong folder check:\n"); int bad = 0;
        for (File f : allGames()) {
            String n = f.getName().toLowerCase(Locale.US); int dot = n.lastIndexOf('.');
            if (dot < 0 || f.getParentFile() == null) continue;
            String sys = systemForExt(n.substring(dot));
            String parent = f.getParentFile().getName().toLowerCase(Locale.US);
            if (sys != null && !parent.equals(sys) && isSystemFolder(parent)) {
                bad++; if (bad <= 25) sb.append(f.getName()).append(" in ").append(parent).append(", belongs ").append(sys).append("\n");
            }
        }
        sb.append("\nWrong: ").append(bad);
        return sb.toString();
    }
    private String cleanJunk(boolean apply) {
        Set<String> junk = new HashSet<>(); junk.add(".ds_store"); junk.add("thumbs.db"); junk.add("desktop.ini");
        List<File> found = new ArrayList<>();
        for (File r : roots()) collect(r, 0, found, junk);
        found = dedupe(found);
        int deleted = 0;
        if (apply) for (File f : found) if (f.delete()) deleted++;
        return apply ? "Deleted junk files: " + deleted + " / " + found.size()
                     : "Junk found: " + found.size() + "\nPress B, tap Clean Junk again within 3 min to delete.";
    }
    private String biosCheck() {
        String[] known = {"scph1001.bin","scph5501.bin","scph7001.bin","gba_bios.bin","bios7.bin","bios9.bin","firmware.bin","dc_boot.bin","dc_flash.bin"};
        Set<String> names = new HashSet<>();
        List<File> all = new ArrayList<>(); Set<String> exts = new HashSet<>(); exts.add(".bin");
        for (File r : roots()) collect(r, 0, all, exts);
        for (File f : dedupe(all)) names.add(f.getName().toLowerCase(Locale.US));
        StringBuilder sb = new StringBuilder("BIOS check:\n");
        for (String k : known) sb.append(names.contains(k) ? "[OK] " : "[--] ").append(k).append("\n");
        return sb.toString();
    }
    private String orphanSaves() {
        Set<String> gameStems = new HashSet<>();
        for (File g : allGames()) gameStems.add(g.getName().replaceFirst("\\.[^.]+$", "").toLowerCase(Locale.US));
        List<File> saves = allSaves();
        StringBuilder sb = new StringBuilder("Orphan saves:\n"); int count = 0;
        for (File f : saves) {
            String stem = f.getName().replaceFirst("\\.[^.]+$", "").toLowerCase(Locale.US);
            if (!gameStems.contains(stem)) { count++; if (count <= 25) sb.append(f.getName()).append("\n"); }
        }
        sb.append("\nOrphans: ").append(count).append(" / ").append(saves.size());
        return sb.toString();
    }
    private String coverQuality() {
        Set<String> exts = new HashSet<>(); exts.add(".png"); exts.add(".jpg"); exts.add(".jpeg");
        List<File> imgs = new ArrayList<>();
        for (File r : roots()) collect(r, 0, imgs, exts);
        imgs = dedupe(imgs);
        int small = 0, ok = 0, covers = 0;
        for (File f : imgs) {
            if (!f.getAbsolutePath().toLowerCase(Locale.US).contains("image")) continue;
            covers++;
            BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            if (o.outWidth < 200 || o.outHeight < 200) small++; else ok++;
        }
        return "Cover quality:\nGood size: " + ok + "\nSmall/low: " + small + "\nCovers checked: " + covers;
    }
    private String gameFileCheck() {
        StringBuilder sb = new StringBuilder("Game file check:\n"); int bad = 0;
        for (File f : allGames()) {
            if (f.length() == 0) { bad++; sb.append("Empty: ").append(f.getName()).append("\n"); }
            if (f.getName().toLowerCase(Locale.US).endsWith(".cue")) {
                String bin = f.getName().replaceFirst("(?i)\\.cue$", ".bin");
                if (!new File(f.getParentFile(), bin).exists()) { bad++; sb.append("CUE missing BIN: ").append(f.getName()).append("\n"); }
            }
        }
        sb.append("\nProblems: ").append(bad);
        return sb.toString();
    }
    private String repairGamelists(boolean apply) throws Exception {
        File root = gamesRoot(); int folders = 0, entries = 0;
        StringBuilder sb = new StringBuilder(apply ? "Writing gamelist.xml:\n" : "Preview only. Press B, tap Repair Gamelists again within 3 min to apply.\n\n");
        File[] dirs = root.listFiles();
        if (dirs != null) for (File dir : dirs) {
            if (!dir.isDirectory() || !isSystemFolder(dir.getName())) continue;
            File[] games = dir.listFiles();
            if (games == null) continue;
            StringBuilder xml = new StringBuilder("<?xml version=\"1.0\"?>\n<gameList>\n");
            int count = 0;
            for (File g : games) {
                if (g.isDirectory()) continue;
                String n = g.getName().toLowerCase(Locale.US); int dot = n.lastIndexOf('.');
                if (dot < 0 || systemForExt(n.substring(dot)) == null) continue;
                String stem = g.getName().substring(0, dot);
                xml.append(" <game><path>./").append(escapeXml(g.getName())).append("</path><name>")
                   .append(escapeXml(cleanName(stem))).append("</name>");
                for (String ce : new String[]{".png", ".jpg", ".jpeg", ".webp"}) {
                    File img = new File(dir, "images/" + stem + ce);
                    if (img.exists()) { xml.append("<image>./images/").append(escapeXml(stem)).append(ce).append("</image>"); break; }
                }
                xml.append("</game>\n"); count++;
            }
            xml.append("</gameList>\n");
            if (count > 0) {
                folders++; entries += count;
                sb.append(dir.getName()).append(": ").append(count).append(" games\n");
                if (apply) {
                    File gl = new File(dir, "gamelist.xml");
                    if (gl.exists()) {
                        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
                        File bak = new File(dir, "gamelist.xml." + stamp + ".bak");
                        gl.renameTo(bak);
                    }
                    try (FileWriter w = new FileWriter(gl)) { w.write(xml.toString()); }
                }
            }
        }
        sb.append("\nFolders: ").append(folders).append("  Entries: ").append(entries);
        return sb.toString();
    }
    private String escapeXml(String s) { return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;"); }
    private File latestBackup() {
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Chief36S-Backup");
        File[] files = dir.listFiles((d, n) -> n.toLowerCase(Locale.US).endsWith(".zip"));
        if (files == null || files.length == 0) return null;
        File latest = files[0];
        for (File f : files) if (f.lastModified() > latest.lastModified()) latest = f;
        return latest;
    }
    private String verifyBackup() throws Exception {
        File zip = latestBackup();
        if (zip == null) return "No backup zip found in Documents/Chief36S-Backup.";
        int count = 0; long bytes = 0;
        try (ZipFile z = new ZipFile(zip)) {
            Enumeration<? extends ZipEntry> e = z.entries();
            byte[] buf = new byte[65536];
            while (e.hasMoreElements()) {
                ZipEntry entry = e.nextElement(); count++;
                try (java.io.InputStream in = z.getInputStream(entry)) {
                    int n; while ((n = in.read(buf)) > 0) bytes += n;
                }
            }
        }
        return "Backup OK:\n" + zip.getName() + "\nFiles: " + count + "\nUnpacked: " + gb(bytes);
    }
    private String restoreSaves(boolean apply) throws Exception {
        File zip = latestBackup();
        if (zip == null) return "No backup zip found.";
        if (!apply) return "Latest backup: " + zip.getName() + "\nPress B, tap Restore Saves again within 3 min.\nRestores to Documents/Chief36S-Restored (safe, no overwrite).";
        File outDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Chief36S-Restored");
        outDir.mkdirs(); int count = 0;
        try (ZipFile z = new ZipFile(zip)) {
            Enumeration<? extends ZipEntry> e = z.entries(); byte[] buf = new byte[65536];
            while (e.hasMoreElements()) {
                ZipEntry entry = e.nextElement();
                if (entry.isDirectory()) continue;
                File out = new File(outDir, entry.getName());
                if (!out.getCanonicalPath().startsWith(outDir.getCanonicalPath() + File.separator)) continue;
                out.getParentFile().mkdirs();
                try (java.io.InputStream in = z.getInputStream(entry); FileOutputStream fos = new FileOutputStream(out)) {
                    int n; while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                }
                count++;
            }
        }
        return "Restored " + count + " files to:\n" + outDir.getAbsolutePath();
    }
    private String storageForecast() {
        StatFs st = new StatFs(gamesRoot().getPath());
        List<File> games = allGames(); long total = 0;
        for (File f : games) total += f.length();
        long avg = games.isEmpty() ? 0 : total / games.size();
        long canFit = avg == 0 ? 0 : st.getAvailableBytes() / avg;
        return "Free: " + gb(st.getAvailableBytes()) + "\nGames size: " + gb(total)
            + "\nAverage game: " + gb(avg) + "\nAbout " + canFit + " more average games fit.";
    }
    private String speedTest() throws Exception {
        File tmp = new File(gamesRoot(), ".chief-speedtest.bin");
        byte[] buf = new byte[1024 * 1024];
        long start = System.currentTimeMillis();
        try (FileOutputStream out = new FileOutputStream(tmp)) { for (int i = 0; i < 16; i++) out.write(buf); }
        long writeMs = Math.max(1, System.currentTimeMillis() - start);
        start = System.currentTimeMillis();
        try (FileInputStream in = new FileInputStream(tmp)) { while (in.read(buf) > 0) {} }
        long readMs = Math.max(1, System.currentTimeMillis() - start);
        tmp.delete();
        return "Speed test 16 MB on " + tmp.getParent() + ":\nWrite: " + String.format(Locale.US, "%.1f MB/s", 16000.0 / writeMs)
            + "\nRead: " + String.format(Locale.US, "%.1f MB/s", 16000.0 / readMs);
    }
    private String makeFolders(boolean apply) {
        String[] systems = {"gba","gbc","nes","snes","n64","nds","megadrive","psx","psp","ports","tools","images"};
        File root = gamesRoot(); int made = 0;
        for (String sys : systems) {
            File dir = new File(root, sys);
            if (!dir.exists()) { if (apply) { if (dir.mkdirs()) made++; } else made++; }
        }
        return apply ? "Folders made: " + made + " in " + root.getAbsolutePath()
                     : "Missing folders: " + made + "\nPress B, tap Make Folders again within 3 min to create.";
    }
    private String findGame() {
        String q = searchView == null ? "" : searchView.getText().toString().toLowerCase(Locale.US).trim();
        if (q.isEmpty()) return "Type a game name in the search bar first, then tap Find Game.";
        StringBuilder sb = new StringBuilder("Results for \"" + q + "\":\n"); int count = 0;
        for (File f : allGames()) if (f.getName().toLowerCase(Locale.US).contains(q)) {
            count++; if (count <= 25) sb.append(f.getName()).append("\n ").append(f.getAbsolutePath()).append("\n");
        }
        sb.append("\nFound: ").append(count);
        return sb.toString();
    }
    private String recentlyAdded() {
        List<File> games = allGames();
        Collections.sort(games, (a,b) -> Long.compare(b.lastModified(), a.lastModified()));
        SimpleDateFormat fmt = new SimpleDateFormat("dd MMM yyyy", Locale.US);
        StringBuilder sb = new StringBuilder("Recently added:\n");
        for (int i = 0; i < Math.min(15, games.size()); i++) {
            File f = games.get(i);
            sb.append(fmt.format(new Date(f.lastModified()))).append("  ").append(f.getName()).append("\n");
        }
        return sb.toString();
    }
    private String exportGames() throws Exception {
        List<File> games = allGames();
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Chief36S-Backup");
        if (!dir.exists() && !dir.mkdirs()) return "Could not create folder:\n" + dir.getAbsolutePath() + "\nGrant Permission first.";
        File csv = new File(dir, "games.csv"); File html = new File(dir, "games.html");
        try (FileWriter w = new FileWriter(csv)) {
            w.write("name,size_mb,path\n");
            for (File f : games) w.write("\"" + f.getName().replace("\"","") + "\"," + (f.length()/1048576) + ",\"" + f.getAbsolutePath() + "\"\n");
        }
        try (FileWriter w = new FileWriter(html)) {
            w.write("<html><body style='background:#0d0e1a;color:white;font-family:sans-serif'><h1>Chief36S Games (" + games.size() + ")</h1><ul>");
            for (File f : games) w.write("<li>" + escapeXml(f.getName()) + "</li>");
            w.write("</ul></body></html>");
        }
        return "Exported " + games.size() + " games:\n" + csv.getAbsolutePath() + "\n" + html.getAbsolutePath();
    }
    private String saveManager() {
        List<File> saves = allSaves();
        long total = 0; for (File f : saves) total += f.length();
        StringBuilder sb = new StringBuilder("Saves: " + saves.size() + "  Size: " + gb(total) + "\n\n");
        for (int i = 0; i < Math.min(25, saves.size()); i++) sb.append(saves.get(i).getName()).append("\n");
        sb.append("\nUse Backup Saves to zip them.");
        return sb.toString();
    }
    private String duplicateSaves() throws Exception {
        Set<String> exts = new HashSet<>(); String[] list = {".sav",".srm",".state",".dsv",".mcr"};
        for (String e : list) exts.add(e);
        List<File> saves = new ArrayList<>();
        for (File r : roots()) collect(r, 0, saves, exts);
        saves = dedupe(saves);
        Map<String,List<File>> byHash = new HashMap<>();
        for (File f : saves) {
            if (f.length() == 0) continue;
            MessageDigest md = MessageDigest.getInstance("MD5");
            try (FileInputStream in = new FileInputStream(f)) {
                byte[] buf = new byte[65536]; int n;
                while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            }
            StringBuilder hex = new StringBuilder();
            for (byte b : md.digest()) hex.append(String.format("%02x", b));
            byHash.computeIfAbsent(hex.toString(), k -> new ArrayList<>()).add(f);
        }
        StringBuilder sb = new StringBuilder("Duplicate saves (same content):\n"); int groups = 0;
        for (List<File> group : byHash.values()) if (group.size() > 1) {
            groups++;
            if (groups <= 15) for (File f : group) sb.append(f.getName()).append("\n");
        }
        sb.append("\nGroups: ").append(groups).append("\nNothing deleted.");
        return sb.toString();
    }
    private String doctorReport() throws Exception {
        return "DOCTOR REPORT\n\n" + systemInfo() + "\n\n" + gamesOverview() + "\n\n" + boxartCheck()
            + "\n\n" + biosCheck() + "\n\n" + orphanSaves() + "\n\n" + gameFileCheck();
    }


    private String cardHealth() throws Exception {
        List<File> games = allGames();
        StatFs st = new StatFs(gamesRoot().getPath());
        double freePct = st.getTotalBytes() == 0 ? 0 : 100.0 * st.getAvailableBytes() / st.getTotalBytes();
        int score = 100; StringBuilder notes = new StringBuilder();
        if (freePct < 5) { score -= 25; notes.append("- Card almost full\n"); }
        else if (freePct < 15) { score -= 10; notes.append("- Card getting full\n"); }
        if (games.isEmpty()) { score -= 30; notes.append("- No games found (Permission?)\n"); }
        String box = boxartCheck();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Missing: (\\d+)").matcher(box);
        int missing = m.find() ? Integer.parseInt(m.group(1)) : 0;
        if (!games.isEmpty() && missing > games.size() / 2) { score -= 15; notes.append("- Many covers missing\n"); }
        else if (missing > 0) { score -= 5; notes.append("- Some covers missing\n"); }
        String orphans = orphanSaves();
        java.util.regex.Matcher om = java.util.regex.Pattern.compile("Orphans: (\\d+)").matcher(orphans);
        if (om.find() && Integer.parseInt(om.group(1)) > 0) { score -= 5; notes.append("- Orphan saves found\n"); }
        File zip = latestBackup();
        if (zip == null) { score -= 15; notes.append("- No save backup yet\n"); }
        else if (System.currentTimeMillis() - zip.lastModified() > 30L * 24 * 3600 * 1000) { score -= 5; notes.append("- Backup older than 30 days\n"); }
        if (score < 0) score = 0;
        return "CARD HEALTH: " + score + "/100\n\nFree: " + String.format(Locale.US, "%.0f%%", freePct)
            + " (" + gb(st.getAvailableBytes()) + ")\nGames: " + games.size()
            + "\nCovers missing: " + missing
            + "\nLast backup: " + (zip == null ? "none" : zip.getName())
            + "\n\n" + (notes.length() == 0 ? "All good. Chief approves." : notes.toString());
    }
    private String installNewGames(boolean apply) {
        File downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        List<File> found = new ArrayList<>();
        Set<String> exts = new HashSet<>();
        String[] g = {".gba", ".gbc", ".gb", ".nes", ".smc", ".sfc", ".n64", ".z64", ".nds", ".md", ".gen", ".cue", ".iso", ".chd", ".pbp", ".cso"};
        for (String e : g) exts.add(e);
        if (downloads.exists()) collect(downloads, 0, found, exts);
        File root = gamesRoot();
        StringBuilder sb = new StringBuilder(apply ? "Installing:\n" : "Preview only. Press B, tap Install New Games again within 3 min.\n\n");
        int planned = 0, done = 0, skipped = 0;
        for (File f : found) {
            String n = f.getName().toLowerCase(Locale.US);
            String sys = systemForExt(n.substring(n.lastIndexOf('.')));
            if (sys == null) continue;
            planned++;
            if (planned <= 25) sb.append(f.getName()).append(" -> ").append(sys).append("/\n");
            if (apply) {
                File dir = new File(root, sys); dir.mkdirs();
                if (moveFile(f, new File(dir, f.getName()))) done++; else skipped++;
            }
        }
        if (planned == 0) sb.append("No new games in Downloads.");
        sb.append(apply ? "\nInstalled: " + done + "  Skipped: " + skipped : "\nFound: " + planned);
        return sb.toString();
    }
    private String md5(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[65536]; int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        }
        StringBuilder hex = new StringBuilder();
        for (byte b : md.digest()) hex.append(String.format("%02x", b));
        return hex.toString();
    }
    private String removeDuplicates(boolean apply) throws Exception {
        List<File> games = allGames();
        Map<String, List<File>> byKey = new HashMap<>();
        for (File f : games) byKey.computeIfAbsent(f.getName().toLowerCase(Locale.US) + "|" + f.length(), k -> new ArrayList<>()).add(f);
        StringBuilder sb = new StringBuilder(apply ? "Removing exact copies (hash checked, first kept):\n"
            : "Preview only. Press B, tap Remove Duplicates again within 3 min.\nOnly exact copies (same name+size+hash), first is kept.\n\n");
        int planned = 0, deleted = 0;
        for (List<File> group : byKey.values()) {
            if (group.size() < 2) continue;
            String firstHash = md5(group.get(0));
            for (int i = 1; i < group.size(); i++) {
                if (!md5(group.get(i)).equals(firstHash)) continue;
                planned++;
                if (planned <= 25) sb.append(group.get(i).getAbsolutePath()).append("\n");
                if (apply && group.get(i).delete()) deleted++;
            }
        }
        sb.append(apply ? "\nDeleted: " + deleted : "\nExact duplicates: " + planned);
        return sb.toString();
    }
    private String wishlistCheck() throws Exception {
        File[] spots = {
            new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "wishlist.txt"),
            new File(gamesRoot(), "wishlist.txt"),
            new File(Environment.getExternalStorageDirectory(), "wishlist.txt")};
        File list = null;
        for (File f : spots) if (f.exists()) { list = f; break; }
        if (list == null) return "No wishlist.txt found.\nPut one game name per line in Documents/wishlist.txt";
        List<File> games = allGames();
        StringBuilder have = new StringBuilder(), want = new StringBuilder();
        int haveCount = 0, wantCount = 0;
        for (String line : new String(java.nio.file.Files.readAllBytes(list.toPath()), "UTF-8").split("\n")) {
            String q = line.trim().toLowerCase(Locale.US);
            if (q.isEmpty()) continue;
            boolean found = false;
            for (File g : games) if (g.getName().toLowerCase(Locale.US).contains(q)) { found = true; break; }
            if (found) { haveCount++; have.append("[OK] ").append(line.trim()).append("\n"); }
            else { wantCount++; want.append("[--] ").append(line.trim()).append("\n"); }
        }
        return "Wishlist: " + haveCount + " owned, " + wantCount + " wanted\n\n" + have + want;
    }
    private String makeMusic(boolean apply) {
        File dir = new File(gamesRoot(), "music");
        if (dir.exists()) return "music/ already exists:\n" + dir.getAbsolutePath();
        if (!apply) return "No music folder yet.\nPress B, tap Music Folder again within 3 min to create music/.";
        return dir.mkdirs() ? "Created:\n" + dir.getAbsolutePath() : "Could not create music folder (Permission?)";
    }


    private String portsTools() {
        StringBuilder sb = new StringBuilder();
        for (String name : new String[]{"ports", "tools"}) {
            File dir = new File(gamesRoot(), name);
            File[] kids = dir.listFiles();
            sb.append(name).append("/ ");
            if (kids == null || kids.length == 0) { sb.append("empty or missing\n"); continue; }
            sb.append(kids.length).append(" items:\n");
            java.util.Arrays.sort(kids, (a,b) -> a.getName().compareToIgnoreCase(b.getName()));
            for (File k : kids) if (!k.getName().startsWith("."))
                sb.append(" ").append(k.getName()).append(k.isDirectory() ? " (folder)" : " (file)").append("\n");
        }
        return sb.toString();
    }
    private String verifyGamelists() throws Exception {
        File root = gamesRoot(); int problems = 0;
        StringBuilder sb = new StringBuilder("Verify gamelists:\n");
        File[] dirs = root.listFiles();
        if (dirs != null) for (File dir : dirs) {
            if (!dir.isDirectory() || !isSystemFolder(dir.getName())) continue;
            File gl = new File(dir, "gamelist.xml");
            if (!gl.exists()) { sb.append(dir.getName()).append(": no gamelist.xml\n"); problems++; continue; }
            try {
                javax.xml.parsers.DocumentBuilderFactory f = javax.xml.parsers.DocumentBuilderFactory.newInstance();
                f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
                org.w3c.dom.Document doc = f.newDocumentBuilder().parse(gl);
                org.w3c.dom.NodeList games = doc.getElementsByTagName("game");
                int missing = 0;
                for (int i = 0; i < games.getLength(); i++) {
                    org.w3c.dom.Element e = (org.w3c.dom.Element) games.item(i);
                    String path = e.getElementsByTagName("path").getLength() > 0
                        ? e.getElementsByTagName("path").item(0).getTextContent() : "";
                    String img = e.getElementsByTagName("image").getLength() > 0
                        ? e.getElementsByTagName("image").item(0).getTextContent() : "";
                    if (!path.isEmpty() && !new File(dir, path).exists()) missing++;
                    if (!img.isEmpty() && !new File(dir, img).exists()) missing++;
                }
                sb.append(dir.getName()).append(": ").append(games.getLength()).append(" entries, ")
                  .append(missing).append(" missing files\n");
                problems += missing;
            } catch (Exception e) {
                sb.append(dir.getName()).append(": INVALID XML\n"); problems++;
            }
        }
        sb.append("\nProblems: ").append(problems);
        return sb.toString();
    }
    private String gamesChart() {
        Map<String,Integer> counts = new HashMap<>();
        for (File g : allGames()) {
            String parent = g.getParentFile() == null ? "?" : g.getParentFile().getName().toLowerCase(Locale.US);
            counts.put(parent, counts.getOrDefault(parent, 0) + 1);
        }
        int biggest = 1;
        for (int v : counts.values()) biggest = Math.max(biggest, v);
        List<Map.Entry<String,Integer>> entries = new ArrayList<>(counts.entrySet());
        Collections.sort(entries, (a,b) -> b.getValue() - a.getValue());
        StringBuilder sb = new StringBuilder("Games per system:\n\n");
        for (Map.Entry<String,Integer> e : entries) {
            sb.append(String.format(Locale.US, "%-12s %3d  ", e.getKey(), e.getValue()));
            int bars = Math.max(1, Math.round(24f * e.getValue() / biggest));
            for (int i = 0; i < bars; i++) sb.append("\u2588");
            sb.append("\n");
        }
        if (entries.isEmpty()) sb.append("No games found.");
        return sb.toString();
    }
    private String bootLogoCheck() {
        StringBuilder sb = new StringBuilder("Boot logo check:\n");
        boolean found = false;
        for (File r : roots()) for (String rel : new String[]{"logo.bmp", "BOOT/logo.bmp"}) {
            File f = new File(r, rel);
            if (!f.exists()) continue;
            found = true;
            BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), o);
            sb.append(f.getAbsolutePath()).append("\n ").append(o.outWidth).append("x").append(o.outHeight)
              .append(o.outWidth == 640 && o.outHeight == 480 ? " perfect size\n" : " wrong size, must be 640x480\n");
        }
        if (!found) sb.append("No logo.bmp found on visible storage.\nBoot logo must be 640x480 BMP in BOOT root.");
        return sb.toString();
    }
    private String themeFolders() {
        StringBuilder sb = new StringBuilder("Themes:\n"); boolean found = false;
        for (File r : roots()) for (String rel : new String[]{"themes", "EASYROMS/themes"}) {
            File dir = new File(r, rel);
            if (!dir.isDirectory()) continue;
            found = true;
            File[] kids = dir.listFiles();
            sb.append(dir.getAbsolutePath()).append("\n");
            if (kids != null) for (File k : kids) if (k.isDirectory()) sb.append(" ").append(k.getName()).append("\n");
        }
        if (!found) sb.append("No themes folder found.");
        return sb.toString();
    }
    private String chiefosFiles() {
        String[][] checks = {
            {"Loading image", "launchimages/loading.jpg", "launchimages/loading.png", "launchimages/loading.ascii"},
            {"Screensaver", "screensaver.png", "screensaver.jpg"},
            {"Wallpapers", "themes/es-theme-switch/_art/wallpapers"}};
        StringBuilder sb = new StringBuilder("ChiefOS files:\n");
        for (String[] check : checks) {
            String hit = null;
            for (File r : roots()) for (int i = 1; i < check.length && hit == null; i++) {
                File f = new File(r, check[i]);
                if (f.exists()) hit = f.getAbsolutePath();
            }
            sb.append(check[0]).append(": ").append(hit == null ? "not found" : "found\n " + hit).append("\n");
        }
        return sb.toString();
    }
    private String cleanupEmpty(boolean apply) {
        List<File> dirs = new ArrayList<>();
        for (File r : roots()) collectDirs(r, 0, dirs);
        dirs = dedupe(dirs);
        Collections.sort(dirs, (a,b) -> b.getAbsolutePath().length() - a.getAbsolutePath().length());
        int planned = 0, deleted = 0;
        for (File d : dirs) {
            if (d.equals(gamesRoot()) || isSystemFolder(d.getName())) continue;
            File[] kids = d.listFiles();
            if (kids != null && kids.length == 0) {
                planned++;
                if (apply && d.delete()) deleted++;
            }
        }
        return apply ? "Empty folders deleted: " + deleted + " / " + planned + "\nSystem folders kept."
                     : "Empty folders: " + planned + "\nPress B, tap Cleanup Empty again within 3 min to delete.\nSystem folders are kept.";
    }
    private String exportSettings() throws Exception {
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Chief36S-Backup");
        if (!dir.exists() && !dir.mkdirs()) return "Could not create folder. Grant Permission first.";
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
        File out = new File(dir, "chief36s-onconsole-settings-" + stamp + ".json");
        StringBuilder favs = new StringBuilder();
        for (String f : favorites()) {
            if (favs.length() > 0) favs.append(",");
            favs.append("\"").append(f.replace("\"", "")).append("\"");
        }
        try (FileWriter w = new FileWriter(out)) {
            w.write("{\n  \"app\": \"Chief36S On-Console\",\n  \"version\": \"" + appVersion()
                + "\",\n  \"purpleTheme\": " + purpleTheme + ",\n  \"favorites\": [" + favs + "]\n}\n");
        }
        return "Settings exported:\n" + out.getAbsolutePath();
    }


    private String missingCoversExport() throws Exception {
        Map<String,List<String>> bySystem = new HashMap<>();
        int missing = 0;
        for (File game : allGames()) {
            String base = game.getName().replaceFirst("\\.[^.]+$", "");
            File parent = game.getParentFile();
            boolean found = false;
            for (String d : new String[]{"images","media/images","boxart","covers",".images"})
                for (String e : new String[]{".png",".jpg",".jpeg",".webp"})
                    if (new File(parent, d + "/" + base + e).exists()) found = true;
            if (!found) {
                missing++;
                String sys = parent == null ? "?" : parent.getName();
                bySystem.computeIfAbsent(sys, k -> new ArrayList<>()).add(game.getName());
            }
        }
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Chief36S-Backup");
        if (!dir.exists() && !dir.mkdirs()) return "Could not create folder. Grant Permission first.";
        File out = new File(dir, "missing-covers.txt");
        try (FileWriter w = new FileWriter(out)) {
            w.write("Missing covers: " + missing + "\n\n");
            for (Map.Entry<String,List<String>> e : bySystem.entrySet()) {
                w.write("[" + e.getKey() + "] " + e.getValue().size() + "\n");
                for (String name : e.getValue()) w.write(" " + name + "\n");
                w.write("\n");
            }
        }
        return "Missing covers: " + missing + "\nFull list saved:\n" + out.getAbsolutePath();
    }
    private String importSettings(boolean apply) throws Exception {
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Chief36S-Backup");
        File[] files = dir.listFiles((d, n) -> n.startsWith("chief36s-onconsole-settings") && n.endsWith(".json"));
        if (files == null || files.length == 0) return "No settings export found in Documents/Chief36S-Backup.";
        File latest = files[0];
        for (File f : files) if (f.lastModified() > latest.lastModified()) latest = f;
        String text = new String(java.nio.file.Files.readAllBytes(latest.toPath()), "UTF-8");
        boolean purple = text.contains("\"purpleTheme\": true");
        java.util.Set<String> favs = new HashSet<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"favorites\"\\s*:\\s*\\[([^]]*)]").matcher(text);
        if (m.find()) {
            java.util.regex.Matcher q = java.util.regex.Pattern.compile("\"([^\"]+)\"").matcher(m.group(1));
            while (q.find()) if (q.group(1).length() <= 60) favs.add(q.group(1));
        }
        if (!apply) return "Found: " + latest.getName() + "\nTheme purple: " + purple
            + "\nFavorites: " + favs.size() + "\nPress B, tap Import Settings again within 3 min to apply.";
        getSharedPreferences("chief", MODE_PRIVATE).edit()
            .putBoolean("purple", purple).putStringSet("favorites", favs).apply();
        purpleTheme = purple;
        ui.post(() -> {
            rootView.setBackgroundColor(purpleTheme ? Color.rgb(38, 18, 66) : Color.rgb(13, 14, 26));
            refreshFavorites();
        });
        return "Settings imported.\nTheme purple: " + purple + "\nFavorites: " + favs.size();
    }


    private String recentTools() {
        String saved = getSharedPreferences("chief", MODE_PRIVATE).getString("recentList", "");
        if (saved.isEmpty()) return "No recent tools yet.\nOpen a tool first.";
        StringBuilder sb = new StringBuilder("Recent tools (newest first):\n");
        for (String r : saved.split("\n")) sb.append(" - ").append(r).append("\n");
        return sb.toString();
    }
    private String appsList() {
        java.util.List<android.content.pm.ApplicationInfo> apps =
            getPackageManager().getInstalledApplications(0);
        StringBuilder sb = new StringBuilder("Installed apps: " + apps.size() + "\n\n");
        java.util.List<String> names = new ArrayList<>();
        for (android.content.pm.ApplicationInfo a : apps) {
            if ((a.flags & android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0) continue;
            names.add(getPackageManager().getApplicationLabel(a) + "  (" + a.packageName + ")");
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        for (String n : names) sb.append(n).append("\n");
        sb.append("\nSystem apps hidden. Nothing removed here.");
        return sb.toString();
    }


    private String duplicateCovers() throws Exception {
        Set<String> exts = new HashSet<>(); exts.add(".png"); exts.add(".jpg"); exts.add(".jpeg"); exts.add(".webp");
        List<File> imgs = new ArrayList<>();
        for (File r : roots()) collect(r, 0, imgs, exts);
        imgs = dedupe(imgs);
        Set<String> gameStems = new HashSet<>();
        for (File g : allGames()) gameStems.add(g.getName().replaceFirst("\\.[^.]+$", "").toLowerCase(Locale.US));
        Map<String,List<File>> byHash = new HashMap<>();
        int orphan = 0;
        for (File f : imgs) {
            if (!f.getAbsolutePath().toLowerCase(Locale.US).contains("image")) continue;
            String stem = f.getName().replaceFirst("\\.[^.]+$", "").toLowerCase(Locale.US);
            if (!gameStems.contains(stem)) orphan++;
            if (f.length() == 0) continue;
            byHash.computeIfAbsent(md5(f), k -> new ArrayList<>()).add(f);
        }
        int groups = 0;
        StringBuilder sb = new StringBuilder("Duplicate covers (same image):\n");
        for (List<File> group : byHash.values()) if (group.size() > 1) {
            groups++;
            if (groups <= 10) for (File f : group) sb.append(f.getName()).append("\n");
        }
        sb.append("\nGroups: ").append(groups).append("\nCovers without game: ").append(orphan)
          .append("\nPreview only, nothing deleted.");
        return sb.toString();
    }


    private String randomGame() {
        List<File> games = allGames();
        if (games.isEmpty()) return "No games found. Grant Permission first.";
        File pick = games.get(new java.util.Random().nextInt(games.size()));
        return "Play this:\n\n" + cleanName(pick.getName().replaceFirst("\\.[^.]+$", ""))
            + "\n\n" + pick.getName() + "\n" + gb(pick.length()) + "\n" + pick.getAbsolutePath()
            + "\n\nTap Random Game again for another.";
    }
    private String backupSaveStates() throws Exception {
        List<File> states = new ArrayList<>();
        for (File f : allSaves()) {
            String n = f.getName().toLowerCase(Locale.US);
            if (n.endsWith(".state") || n.contains(".ss") || n.endsWith(".state1")) states.add(f);
        }
        if (states.isEmpty()) return "No save states found (.state/.ss0-.ss3).";
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Chief36S-Backup");
        if (!dir.exists() && !dir.mkdirs()) return "Could not create backup folder. Grant Permission first.";
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
        File zip = new File(dir, "states-" + stamp + ".zip");
        int count = 0;
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(zip))) {
            Set<String> names = new HashSet<>(); byte[] buf = new byte[65536];
            for (File f : states) {
                String name = f.getParentFile() == null ? f.getName() : f.getParentFile().getName() + "/" + f.getName();
                if (!names.add(name)) name = count + "-" + name;
                z.putNextEntry(new ZipEntry(name));
                try (FileInputStream in = new FileInputStream(f)) { int n; while ((n = in.read(buf)) > 0) z.write(buf, 0, n); }
                z.closeEntry(); count++;
            }
        } catch (Exception e) { zip.delete(); throw e; }
        return "Save states backup done.\nFiles: " + count + "\n" + zip.getAbsolutePath();
    }
    private String clearCoverCache(boolean apply) {
        // Only thumbnail/cache-named image folders, never real images/ covers.
        List<File> dirs = new ArrayList<>();
        for (File r : roots()) collectDirs(r, 0, dirs);
        int files = 0; long bytes = 0;
        for (File d : dirs) {
            String n = d.getName().toLowerCase(Locale.US);
            if (!(n.equals(".thumbnails") || n.equals("cover-cache") || n.equals("covers-cache"))) continue;
            File[] kids = d.listFiles();
            if (kids != null) for (File k : kids) if (k.isFile()) {
                files++; bytes += k.length();
                if (apply) k.delete();
            }
        }
        return (apply ? "Cover cache cleared: " : "Cover cache found: ") + files + " files, " + gb(bytes)
            + (apply ? "" : "\nTap again within 3 min to clear. Real covers in images/ are safe.");
    }
    private String backupAge() {
        File zip = latestBackup();
        if (zip == null) return "No backup yet.\nUse Backup Saves first.";
        long days = (System.currentTimeMillis() - zip.lastModified()) / 86400000L;
        String when = new SimpleDateFormat("dd MMM yyyy HH:mm", Locale.US).format(new Date(zip.lastModified()));
        return "Latest backup:\n" + zip.getName() + "\n" + when + "\nAge: " + days + " day(s)\nSize: " + gb(zip.length())
            + (days >= 7 ? "\n\nTip: make a new backup." : "\n\nFresh enough.");
    }
    private String saveAge() {
        List<File> saves = allSaves();
        if (saves.isEmpty()) return "No saves found.";
        Collections.sort(saves, Comparator.comparingLong(File::lastModified));
        SimpleDateFormat fmt = new SimpleDateFormat("dd MMM yyyy", Locale.US);
        StringBuilder sb = new StringBuilder("Oldest saves:\n");
        for (int i = 0; i < Math.min(12, saves.size()); i++) {
            File f = saves.get(i);
            sb.append(fmt.format(new Date(f.lastModified()))).append("  ").append(f.getName()).append("\n");
        }
        File newest = saves.get(saves.size() - 1);
        sb.append("\nNewest: ").append(fmt.format(new Date(newest.lastModified()))).append("  ").append(newest.getName());
        return sb.toString();
    }
    private void openFolder(String which) {
        File dir = which.equals("downloads")
            ? Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            : new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Chief36S-Backup");
        print("Folder:\n" + dir.getAbsolutePath() + "\nOpening file manager...");
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(Uri.fromFile(dir), "resource/folder");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            print("No file manager opened it.\nPath:\n" + dir.getAbsolutePath());
        }
    }
    private String systemFolders() {
        File root = gamesRoot();
        StringBuilder sb = new StringBuilder("System folders in:\n" + root.getAbsolutePath() + "\n\n");
        String[] systems = {"gba","gbc","gb","nes","snes","n64","nds","megadrive","psx","psp","ports","tools","music","images"};
        for (String sys : systems) {
            File dir = new File(root, sys);
            if (!dir.isDirectory()) { sb.append("[--] ").append(sys).append("\n"); continue; }
            File[] kids = dir.listFiles();
            int count = 0; long bytes = 0;
            if (kids != null) for (File k : kids) if (k.isFile()) { count++; bytes += k.length(); }
            sb.append("[OK] ").append(sys).append("  ").append(count).append(" files  ").append(gb(bytes)).append("\n");
        }
        return sb.toString();
    }


    private String biggestSystems() {
        Map<String,long[]> bySys = new HashMap<>();
        for (File f : allGames()) {
            String parent = f.getParentFile() == null ? "?" : f.getParentFile().getName().toLowerCase(Locale.US);
            long[] a = bySys.computeIfAbsent(parent, k -> new long[2]);
            a[0]++; a[1] += f.length();
        }
        List<Map.Entry<String,long[]>> entries = new ArrayList<>(bySys.entrySet());
        entries.sort((a,b) -> Long.compare(b.getValue()[1], a.getValue()[1]));
        StringBuilder sb = new StringBuilder("Biggest systems:\n\n");
        for (Map.Entry<String,long[]> e : entries)
            sb.append(e.getKey()).append("  ").append(e.getValue()[0]).append(" games  ").append(gb(e.getValue()[1])).append("\n");
        if (entries.isEmpty()) sb.append("No games found.");
        return sb.toString();
    }
    private String exportDoctor() throws Exception {
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "Chief36S-Backup");
        if (!dir.exists() && !dir.mkdirs()) return "Could not create folder. Grant Permission first.";
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
        File out = new File(dir, "doctor-" + stamp + ".txt");
        try (FileWriter w = new FileWriter(out)) { w.write("Chief36S On-Console Doctor\n" + new Date() + "\n\n" + doctorReport()); }
        return "Doctor report saved:\n" + out.getAbsolutePath();
    }
    private String helpText() {
        return "Chief36S On-Console v" + appVersion() + "\n\n"
            + "Controls\nD-pad / stick: choose\nA: open tool\nB: back\nX: favorite on/off\nL/R: page in result, scroll grid\nX/Y in result: top / bottom\n\n"
            + "Safety\nDangerous tools preview first.\nTap same tool again within 3 min to apply.\nNothing is deleted automatically.\n\n"
            + "Start\n1. Permission: allow All Files Access\n2. Doctor Report or Card Health\n3. Backup Saves before big changes";
    }

    private void adbMenu() {
        int adb = Settings.Global.getInt(getContentResolver(), Settings.Global.ADB_ENABLED, 0);
        print("ADB setting: " + (adb == 1 ? "ON" : "OFF")
            + "\nOpening Developer Settings...\nFor USB ADB on andr36oid also set USB to Connect to a computer / File transfer."
            + "\nWireless ADB needs Wi-Fi dongle.");
        try { startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)); }
        catch (Exception e) {
            try { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
            catch (Exception ignored) { print("Could not open settings."); }
        }
    }
    private void storagePermission() {
        if (Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageManager()) {
            print("Opening All Files Access permission...");
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } catch (Exception e) {
                try { startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)); }
                catch (Exception ignored) { print("Could not open permission screen."); }
            }
        } else if (Build.VERSION.SDK_INT < 30) {
            print("Asking storage permission...");
            requestPermissions(new String[]{
                android.Manifest.permission.READ_EXTERNAL_STORAGE,
                android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
        } else {
            print("Storage access already granted.");
        }
    }
    protected void onDestroy() { ui.removeCallbacksAndMessages(null); worker.shutdownNow(); super.onDestroy(); }
}
