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
    private BottomNavigationView nav;

    private Fragment current;
    private Fragment about;
    private boolean aboutOpen;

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
        nav = findViewById(R.id.nav);

        nav.setOnItemSelectedListener(item -> {
            int index = indexOf(item.getItemId());
            if (index >= 0) {
                closeAbout();
                show(index);
            }
            return true;
        });

        action.setOnClickListener(v -> {
            if (aboutOpen) closeAbout();
            else openAbout();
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
        title.setText(HEADINGS[index][0]);
        subtitle.setText(HEADINGS[index][1]);
    }

    private void openAbout() {
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction tx = fm.beginTransaction();
        about = fm.findFragmentByTag("about");
        if (about == null) {
            about = new AboutFragment();
            tx.add(R.id.container, about, "about");
        }
        if (current != null) tx.hide(current);
        tx.show(about);
        tx.commitAllowingStateLoss();
        aboutOpen = true;
        // About is an English screen, so the app bar follows it left-to-right.
        appbar.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_LTR);
        title.setText("About");
        subtitle.setText("Domain Radar · Developer & contact");
        action.setImageResource(R.drawable.ic_back);
    }

    private void closeAbout() {
        if (!aboutOpen || about == null) return;
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction tx = fm.beginTransaction();
        tx.hide(about);
        if (current != null) tx.show(current);
        tx.commitAllowingStateLoss();
        aboutOpen = false;
        appbar.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
        action.setImageResource(R.drawable.ic_info);
        int index = 0;
        for (int i = 0; i < 5; i++) {
            int id = nav.getMenu().getItem(i).getItemId();
            if (id == nav.getSelectedItemId()) {
                index = i;
                break;
            }
        }
        applyHeading(index);
    }

    @Override
    public void onBackPressed() {
        if (aboutOpen) {
            closeAbout();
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
