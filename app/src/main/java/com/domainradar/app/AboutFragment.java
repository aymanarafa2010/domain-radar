package com.domainradar.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/** About: the developer behind the app, experience and a tappable contact address. */
public class AboutFragment extends Fragment {

    private static final String EMAIL = "ayman.arafa2010@gmail.com";
    private static final String FACEBOOK = "https://www.facebook.com/zizo.love2";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_about, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        v.findViewById(R.id.contactCard).setOnClickListener(x -> {
            try {
                Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + EMAIL));
                i.putExtra(Intent.EXTRA_SUBJECT, "Domain Radar");
                startActivity(i);
            } catch (Exception e) {
                Ui.toast(requireContext(), EMAIL);
            }
        });

        v.findViewById(R.id.facebookCard).setOnClickListener(x -> {
            // facebook.com links are claimed by the Facebook app, so this opens the app when
            // it is installed and the browser when it is not.
            Ui.open(requireContext(), FACEBOOK);
        });

        TextView version = v.findViewById(R.id.version);
        try {
            String name = requireContext().getPackageManager()
                    .getPackageInfo(requireContext().getPackageName(), 0).versionName;
            version.setText("Version " + name);
        } catch (Exception ignored) {
            version.setText("Version 1.1");
        }
    }
}
