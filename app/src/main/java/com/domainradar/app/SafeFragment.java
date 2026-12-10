package com.domainradar.app;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * Base for every screen: if building or binding the screen throws, the app shows the error text
 * in place of the screen instead of dying.
 */
public abstract class SafeFragment extends Fragment {

    private boolean failed;

    protected abstract View buildView(LayoutInflater inflater, ViewGroup container);

    protected void bind(@NonNull View v) {
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        try {
            return buildView(inflater, container);
        } catch (Throwable t) {
            failed = true;
            return Safe.errorView(inflater.getContext(), t);
        }
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        if (failed) return;
        try {
            bind(v);
        } catch (Throwable t) {
            Safe.attach(v, t);
        }
    }
}
