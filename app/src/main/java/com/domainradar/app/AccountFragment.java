package com.domainradar.app;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import java.util.List;

/**
 * Sign up, sign in, and the account's premium state. Nothing here is required: the app keeps
 * working signed out, on the trial, the free tier and license keys exactly as before.
 */
public class AccountFragment extends SafeFragment {

    private TextView pill;
    private TextView email;
    private TextView note;
    private TextView status;
    private TextView syncStatus;
    private EditText emailInput;
    private EditText passInput;
    private View authBox;
    private View signedBox;
    private View adminBox;
    private LinearLayout users;

    @Override
    protected View buildView(@NonNull LayoutInflater inflater, ViewGroup container) {
        return inflater.inflate(R.layout.fragment_account, container, false);
    }

    @Override
    protected void bind(@NonNull View v) {
        pill = v.findViewById(R.id.accPill);
        email = v.findViewById(R.id.accEmail);
        note = v.findViewById(R.id.accNote);
        status = v.findViewById(R.id.accStatus);
        syncStatus = v.findViewById(R.id.accSyncStatus);
        emailInput = v.findViewById(R.id.accEmailInput);
        passInput = v.findViewById(R.id.accPass);
        authBox = v.findViewById(R.id.accAuthBox);
        signedBox = v.findViewById(R.id.accSignedBox);
        adminBox = v.findViewById(R.id.accAdminBox);
        users = v.findViewById(R.id.accUsers);

        v.findViewById(R.id.accLogin).setOnClickListener(x -> submit(false));
        v.findViewById(R.id.accRegister).setOnClickListener(x -> submit(true));
        v.findViewById(R.id.accLogout).setOnClickListener(x -> logout());
        v.findViewById(R.id.accSync).setOnClickListener(x -> sync());
        v.findViewById(R.id.accRefresh).setOnClickListener(x -> loadUsers());
        render();
    }

    @Override
    public void onResume() {
        super.onResume();
        try {
            render();
        } catch (Throwable t) {
            Safe.attach(getView(), t);
        }
    }

    private Account account() {
        try {
            return new Account();
        } catch (Throwable t) {
            return null;
        }
    }

    private void render() {
        Account a = account();
        boolean signed = a != null && a.signedIn();
        Entitlement e = new Entitlement(requireContext());

        authBox.setVisibility(signed ? View.GONE : View.VISIBLE);
        signedBox.setVisibility(signed ? View.VISIBLE : View.GONE);

        if (signed) {
            email.setText(a.email());
            setPill("متصل", true);
            note.setText(e.accountPremium()
                    ? "النسخة الكاملة مفعّلة على الحساب ده. أي جهاز تدخل بيه بيتفتح لوحده."
                    : "الحساب متصل. لو دفعت، فعّل حسابك من شاشة الاشتراك وهيتفتح على أي جهاز.");
        } else {
            email.setText("مش مسجل دخول");
            setPill("من غير حساب", false);
            note.setText("الحساب اختياري. التطبيق شغال بنفس القوة من غيره — الحساب بس بيخلي التفعيل والمحفظة يتحفظوا في مكان واحد.");
        }

        boolean admin = signed && Cloud.isAdmin(a.email());
        adminBox.setVisibility(admin ? View.VISIBLE : View.GONE);
        if (admin && users.getChildCount() == 0) loadUsers();
    }

    private void setPill(String text, boolean ok) {
        pill.setText(text);
        pill.setBackgroundResource(ok ? R.drawable.pill_ok : R.drawable.pill_amber);
        pill.setTextColor(ContextCompat.getColor(requireContext(),
                ok ? R.color.accent : R.color.score));
    }

    private void submit(final boolean create) {
        final String mail = emailInput.getText().toString().trim();
        final String pass = passInput.getText().toString();
        say(create ? "بينشئ الحساب..." : "بيدخل...", true);
        Account a = account();
        if (a == null) {
            say("الحساب مش متاح على النسخة دي.", false);
            return;
        }
        Account.Done done = (ok, msg) -> {
            if (!isAdded()) return;
            say(msg, ok);
            if (ok) {
                passInput.setText("");
                afterSignIn();
            }
        };
        try {
            if (create) a.register(mail, pass, done);
            else a.login(mail, pass, done);
        } catch (Throwable t) {
            say("تعذر: " + Safe.describe(t).split("\n")[0], false);
        }
    }

    private void afterSignIn() {
        render();
        sync();
        Cloud.refresh(requireContext(), () -> {
            if (isAdded()) render();
        });
    }

    private void logout() {
        Account a = account();
        if (a != null) a.logout();
        new Entitlement(requireContext()).setAccountPremium(false);
        say("تم تسجيل الخروج.", true);
        render();
    }

    private void sync() {
        Account a = account();
        if (a == null || !a.signedIn()) return;
        syncStatus.setVisibility(View.VISIBLE);
        syncStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.muted));
        syncStatus.setText("بيزامن المحفظة...");
        final List<String> local = new Store(requireContext()).list(Store.PORTFOLIO);
        try {
            new Cloud().syncPortfolio(a.uid(), local, (ok, msg, merged) -> {
                if (!isAdded()) return;
                if (ok && merged != null) new Store(requireContext()).save(Store.PORTFOLIO, merged);
                syncStatus.setText(msg);
                syncStatus.setTextColor(ContextCompat.getColor(requireContext(),
                        ok ? R.color.accent : R.color.warn));
            });
        } catch (Throwable t) {
            syncStatus.setText("المزامنة مش متاحة: " + Safe.describe(t).split("\n")[0]);
            syncStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.warn));
        }
    }

    private void say(String text, boolean ok) {
        status.setVisibility(View.VISIBLE);
        status.setText(text);
        status.setTextColor(ContextCompat.getColor(requireContext(),
                ok ? R.color.accent : R.color.warn));
    }

    // ---- owner only: who is paid -----------------------------------------

    private void loadUsers() {
        users.removeAllViews();
        TextView loading = new TextView(requireContext());
        loading.setText("بيحمّل الحسابات...");
        loading.setTextColor(ContextCompat.getColor(requireContext(), R.color.muted));
        users.addView(loading);
        try {
            new Cloud().users(list -> {
                if (!isAdded()) return;
                users.removeAllViews();
                if (list.isEmpty()) {
                    TextView empty = new TextView(requireContext());
                    empty.setText("مفيش حسابات لسه.");
                    empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.muted));
                    users.addView(empty);
                    return;
                }
                for (String[] u : list) users.addView(userRow(u));
            });
        } catch (Throwable t) {
            users.removeAllViews();
            TextView err = new TextView(requireContext());
            err.setText("تعذر تحميل الحسابات: " + Safe.describe(t).split("\n")[0]);
            err.setTextColor(ContextCompat.getColor(requireContext(), R.color.warn));
            users.addView(err);
        }
    }

    private View userRow(final String[] u) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int pad = Ui.dp(requireContext(), 8);
        row.setPadding(0, pad, 0, pad);

        TextView label = new TextView(requireContext());
        String who = u[1].isEmpty() ? u[0] : u[1];
        label.setText(who + (u[2].equals("1") ? " · مفعّل" : " · مش مفعّل"));
        label.setTextSize(13);
        label.setTextColor(ContextCompat.getColor(requireContext(),
                u[2].equals("1") ? R.color.accent : R.color.text));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(label, lp);

        com.google.android.material.button.MaterialButton b =
                new com.google.android.material.button.MaterialButton(requireContext(), null,
                        com.google.android.material.R.attr.materialButtonOutlinedStyle);
        b.setText(u[2].equals("1") ? "إلغاء" : "تفعيل");
        b.setTextSize(12);
        b.setMinWidth(Ui.dp(requireContext(), 76));
        b.setOnClickListener(x -> toggle(u[0], !u[2].equals("1")));
        row.addView(b);
        return row;
    }

    private void toggle(final String uid, final boolean on) {
        try {
            new Cloud().setPremium(uid, on, on ? "manual" : "", (ok, msg) -> {
                if (!isAdded()) return;
                Ui.toast(requireContext(), msg);
                loadUsers();
            });
        } catch (Throwable t) {
            Ui.toast(requireContext(), "التعديل فشل");
        }
    }
}
