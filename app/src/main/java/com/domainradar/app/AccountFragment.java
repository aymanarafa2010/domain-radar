package com.domainradar.app;

import android.net.Uri;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import java.util.List;

/**
 * Sign up, sign in, the account's premium state, and the backup file.
 *
 * Nothing here is required: the app keeps working signed out, on the trial, the free tier and
 * license keys exactly as before.
 */
public class AccountFragment extends SafeFragment {

    private TextView pill;
    private TextView email;
    private TextView note;
    private TextView status;
    private TextView syncStatus;
    private TextView verifyNote;
    private TextView backupStatus;
    private EditText emailInput;
    private EditText passInput;
    private View authBox;
    private View signedBox;
    private View verifyBox;
    private View adminBox;
    private LinearLayout users;

    private final ActivityResultLauncher<String> saveBackup =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"),
                    uri -> {
                        if (uri != null) writeBackup(uri);
                    });

    private final ActivityResultLauncher<String[]> openBackup =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) readBackup(uri);
            });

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
        verifyNote = v.findViewById(R.id.accVerifyNote);
        backupStatus = v.findViewById(R.id.accBackupStatus);
        emailInput = v.findViewById(R.id.accEmailInput);
        passInput = v.findViewById(R.id.accPass);
        authBox = v.findViewById(R.id.accAuthBox);
        signedBox = v.findViewById(R.id.accSignedBox);
        verifyBox = v.findViewById(R.id.accVerifyBox);
        adminBox = v.findViewById(R.id.accAdminBox);
        users = v.findViewById(R.id.accUsers);

        v.findViewById(R.id.accLogin).setOnClickListener(x -> submit(false));
        v.findViewById(R.id.accRegister).setOnClickListener(x -> submit(true));
        v.findViewById(R.id.accLogout).setOnClickListener(x -> logout());
        v.findViewById(R.id.accSync).setOnClickListener(x -> sync());
        v.findViewById(R.id.accRefresh).setOnClickListener(x -> loadUsers());
        v.findViewById(R.id.accResend).setOnClickListener(x -> sendVerification());
        v.findViewById(R.id.accVerifyDone).setOnClickListener(x -> refreshVerification());
        v.findViewById(R.id.accBackup).setOnClickListener(x -> startBackup());
        v.findViewById(R.id.accRestore).setOnClickListener(x -> startRestore());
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
        boolean verified = signed && a.verified();
        Entitlement e = new Entitlement(requireContext());

        authBox.setVisibility(signed ? View.GONE : View.VISIBLE);
        signedBox.setVisibility(signed ? View.VISIBLE : View.GONE);
        verifyBox.setVisibility(signed && !verified ? View.VISIBLE : View.GONE);

        if (signed) {
            email.setText(a.email());
            setPill(verified ? "متصل" : "متصل · مش متأكد", verified);
            if (!verified) {
                verifyNote.setText("الإيميل " + a.email() + " لسه مش متأكد. لحد ما تدوس الرابط اللي في الرسالة، الحساب مش هيتفعّل ومش هتلاقي لوحة الإدارة.");
            }
            note.setText(e.accountPremium()
                    ? "النسخة الكاملة مفعّلة على الحساب ده. أي جهاز تدخل بيه بيتفتح لوحده."
                    : "الحساب متصل. لو دفعت، فعّل حسابك من شاشة الاشتراك وهيتفتح على أي جهاز.");
        } else {
            email.setText("مش مسجل دخول");
            setPill("من غير حساب", false);
            note.setText("الحساب اختياري. التطبيق شغال بنفس القوة من غيره — الحساب بس بيخلي التفعيل والمحفظة يتحفظوا في مكان واحد.");
        }

        adminBox.setVisibility(View.GONE);
        if (verified) {
            try {
                final String uid = a.uid();
                new Cloud().admin(uid, ok -> {
                    if (!isAdded()) return;
                    adminBox.setVisibility(ok ? View.VISIBLE : View.GONE);
                    if (ok && users.getChildCount() == 0) loadUsers();
                });
            } catch (Throwable ignored) {
            }
        }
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
                if (create) sendVerification();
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

    private void sendVerification() {
        Account a = account();
        if (a == null) return;
        try {
            a.sendVerification((ok, msg) -> {
                if (isAdded()) say(msg, ok);
            });
        } catch (Throwable ignored) {
        }
    }

    private void refreshVerification() {
        Account a = account();
        if (a == null) return;
        try {
            a.reload((ok, msg) -> {
                if (!isAdded()) return;
                say(msg, ok);
                render();
            });
        } catch (Throwable ignored) {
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

    // ---- backup file ------------------------------------------------------

    private void startBackup() {
        try {
            saveBackup.launch("domain-radar-backup.json");
        } catch (Throwable t) {
            backupSay("تعذر فتح نافذة الحفظ.", false);
        }
    }

    private void startRestore() {
        try {
            openBackup.launch(new String[]{"application/json", "text/plain", "*/*"});
        } catch (Throwable t) {
            backupSay("تعذر فتح نافذة الاختيار.", false);
        }
    }

    private void writeBackup(Uri uri) {
        try {
            Backup.write(requireContext(), uri, Backup.json(requireContext()));
            backupSay("النسخة اتحفظت. احتفظ بالملف في مكان آمن.", true);
        } catch (Throwable t) {
            backupSay("مقدرتش أحفظ الملف.", false);
        }
    }

    private void readBackup(Uri uri) {
        try {
            String text = Backup.read(requireContext(), uri);
            int added = Backup.restore(requireContext(), text);
            if (added < 0) backupSay("الملف ده مش نسخة احتياطية من Domain Radar.", false);
            else if (added == 0) backupSay("الملف اتقرأ، وكل اللي فيه موجود عندك بالفعل.", true);
            else backupSay("تمت الاستعادة: " + added + " عنصر جديد.", true);
        } catch (Throwable t) {
            backupSay("مقدرتش أقرأ الملف.", false);
        }
    }

    private void backupSay(String text, boolean ok) {
        backupStatus.setVisibility(View.VISIBLE);
        backupStatus.setText(text);
        backupStatus.setTextColor(ContextCompat.getColor(requireContext(),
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
