package com.domainradar.app;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String[][] HEADINGS = {
            {"Domain Radar", "اسقاطات اليوم"},
            {"البحث", "فحص الاسم + السعر + التقييم"},
            {"اقتراحات", "من كلمة إلى أسماء .com متاحة"},
            {"محفظتي", "دوميناتك وتواريخ الانتهاء"},
            {"تنبيهات", "فحص تلقائي كل 6 ساعات"}
    };

    private android.view.View appbar;
    private TextView title;
    private TextView subtitle;
    private ImageButton action;
    private ImageButton planButton;
    private ImageButton accountButton;
    private BottomNavigationView nav;

    private Fragment current;

    /** About and the subscription screen sit over the tabs instead of taking a tab of their own. */
    private Fragment overlay;
    private String overlayTag;
    private boolean overlayOpen;

    @Override
    protected void attachBaseContext(Context base) {
        Configuration c = new Configuration(base.getResources().getConfiguration());
        c.setLocale(new Locale("ar"));
        super.attachBaseContext(base.createConfigurationContext(c));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        appbar = findViewById(R.id.appbar);
        title = findViewById(R.id.title);
        subtitle = findViewById(R.id.subtitle);
        action = findViewById(R.id.appbarAction);
        planButton = findViewById(R.id.appbarPlan);
        accountButton = findViewById(R.id.appbarAccount);
        nav = findViewById(R.id.nav);

        // Stamps the trial start the first time the app ever opens on this phone.
        new Entitlement(this).trialStart();

        // A signed in account brings its own premium state; with no network the cached value
        // from the last run is used, and the app works exactly as before when signed out.
        Cloud.refresh(this, null);

        nav.setOnItemSelectedListener(item -> {
            int index = indexOf(item.getItemId());
            if (index >= 0) {
                closeOverlay();
                show(index);
            }
            return true;
        });

        action.setOnClickListener(v -> {
            if (overlayOpen) closeOverlay();
            else openAbout();
        });

        planButton.setOnClickListener(v -> {
            if (overlayOpen && "plan".equals(overlayTag)) closeOverlay();
            else openPlan();
        });

        accountButton.setOnClickListener(v -> {
            if (overlayOpen && "account".equals(overlayTag)) closeOverlay();
            else openAccount();
        });

        show(0);
        AlertWorker.schedule(this);
        askNotificationPermission();
    }

    private int indexOf(int id) {
        if (id == R.id.tab_drops) return 0;
        if (id == R.id.tab_search) return 1;
        if (id == R.id.tab_suggest) return 2;
        if (id == R.id.tab_portfolio) return 3;
        if (id == R.id.tab_alerts) return 4;
        return -1;
    }

    private Fragment create(int index) {
        switch (index) {
            case 0:
                return new DropsFragment();
            case 1:
                return new SearchFragment();
            case 2:
                return new SuggestFragment();
            case 3:
                return new PortfolioFragment();
            default:
                return new AlertsFragment();
        }
    }

    private void show(int index) {
        try {
            String tag = "tab" + index;
            FragmentManager fm = getSupportFragmentManager();
            Fragment f = fm.findFragmentByTag(tag);
            FragmentTransaction tx = fm.beginTransaction();
            if (f == null) {
                f = create(index);
                tx.add(R.id.container, f, tag);
            }
            if (current != null && current != f) tx.hide(current);
            tx.show(f);
            tx.commitAllowingStateLoss();
            current = f;
            applyHeading(index);
        } catch (Throwable t) {
            // A broken screen must not take the whole app down.
            android.util.Log.e("DomainRadar", "tab failed", t);
            Ui.toast(this, "تعذر فتح القسم: " + Safe.describe(t).split("\n")[0]);
        }
    }

    private void applyHeading(int index) {
        if (index < 0 || index >= HEADINGS.length) return;
        title.setText(HEADINGS[index][0]);
        subtitle.setText(HEADINGS[index][1]);
    }

    /** Subscription screen: trial days, what the full version unlocks, license key. */
    public void openPlan() {
        try {
            FragmentManager fm = getSupportFragmentManager();
            Fragment f = fm.findFragmentByTag("plan");
            if (f == null) f = new SubscriptionFragment();
            openOverlay("plan", f, "الاشتراك", "التجربة والنسخة الكاملة", false);
        } catch (Throwable t) {
            Ui.toast(this, "تعذر فتح شاشة الاشتراك");
        }
    }

    /** Account screen: sign up, sign in, and the premium state that follows the account. */
    public void openAccount() {
        try {
            FragmentManager fm = getSupportFragmentManager();
            Fragment f = fm.findFragmentByTag("account");
            if (f == null) f = new AccountFragment();
            openOverlay("account", f, "الحساب", "تسجيل ودخول ومزامنة", false);
        } catch (Throwable t) {
            Ui.toast(this, "تعذر فتح شاشة الحساب");
        }
    }

    private void openAbout() {
        try {
            FragmentManager fm = getSupportFragmentManager();
            Fragment f = fm.findFragmentByTag("about");
            if (f == null) f = new AboutFragment();
            openOverlay("about", f, "About", "Domain Radar · Developer & contact", true);
        } catch (Throwable t) {
            Ui.toast(this, "تعذر فتح About");
        }
    }

    private void openOverlay(String tag, Fragment f, String heading, String sub, boolean ltr) {
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction tx = fm.beginTransaction();
        Fragment existing = fm.findFragmentByTag(tag);
        Fragment target = existing != null ? existing : f;
        if (existing == null) tx.add(R.id.container, target, tag);
        if (overlayOpen && overlay != null && overlay != target) tx.hide(overlay);
        if (current != null) tx.hide(current);
        tx.show(target);
        tx.commitAllowingStateLoss();

        overlay = target;
        overlayTag = tag;
        overlayOpen = true;
        appbar.setLayoutDirection(ltr ? android.view.View.LAYOUT_DIRECTION_LTR
                : android.view.View.LAYOUT_DIRECTION_RTL);
        title.setText(heading);
        subtitle.setText(sub);
        action.setImageResource(R.drawable.ic_back);
    }

    private void closeOverlay() {
        if (!overlayOpen || overlay == null) return;
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction tx = fm.beginTransaction();
        tx.hide(overlay);
        if (current != null) tx.show(current);
        tx.commitAllowingStateLoss();
        overlayOpen = false;
        overlay = null;
        overlayTag = null;
        appbar.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
        action.setImageResource(R.drawable.ic_info);
        applyHeading(selectedIndex());
    }

    private int selectedIndex() {
        try {
            for (int i = 0; i < HEADINGS.length; i++) {
                int id = nav.getMenu().getItem(i).getItemId();
                if (id == nav.getSelectedItemId()) return i;
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    @Override
    public void onBackPressed() {
        if (overlayOpen) {
            closeOverlay();
            return;
        }
        super.onBackPressed();
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33) return;
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 41);
        }
    }
}
