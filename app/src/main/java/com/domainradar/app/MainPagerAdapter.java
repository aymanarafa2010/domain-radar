package com.domainradar.app;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class MainPagerAdapter extends FragmentStateAdapter {

    public MainPagerAdapter(FragmentActivity activity) {
        super(activity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0:
                return new DropsFragment();
            case 1:
                return new RegisterFragment();
            case 2:
                return new AppraiseFragment();
            case 3:
                return new SuggestFragment();
            case 4:
                return new PortfolioFragment();
            default:
                return new AlertsFragment();
        }
    }

    @Override
    public int getItemCount() {
        return 6;
    }
}
