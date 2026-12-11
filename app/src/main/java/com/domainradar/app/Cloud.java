package com.domainradar.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * The account side of the data: the premium flag that follows the account, and portfolio sync.
 *
 * The premium flag is the license. It lives on the user's own document and only the project
 * owner's account can write it; the app only ever reads it. Firestore keeps a local cache, so a
 * phone that has signed in once still reads the last known state with no network.
 */
public class Cloud {

    /** Which account is an admin. Resolved from the server, never from a string in the app. */
    public interface Admin {
        void onAdmin(boolean admin);
    }

    public interface Done {
        void onDone(boolean ok, String message);
    }

    public interface Premium {
        void onPremium(boolean premium);
    }

    /** Merged portfolio: local entries plus whatever the account already had. */
    public interface Merge {
        void onMerged(boolean ok, String message, List<String> merged);
    }

    /** One row per account: {uid, email, "1" when premium}. */
    public interface Users {
        void onUsers(List<String[]> users);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final FirebaseFirestore db;

    public Cloud() {
        this.db = FirebaseFirestore.getInstance();
    }

    static void main(Runnable r) {
        MAIN.post(r);
    }

    /**
     * Admin means: a confirmed address, and a document in the admins collection under this UID.
     * That collection can only be written from the project console, so no app and no signup can
     * grant it. The Firestore rules check the same document on every write.
     */
    public void admin(String uid, final Admin cb) {
        if (uid == null || uid.isEmpty()) {
            main(() -> cb.onAdmin(false));
            return;
        }
        db.collection("admins").document(uid).get().addOnCompleteListener(t -> {
            boolean ok = t.isSuccessful() && t.getResult() != null && t.getResult().exists();
            main(() -> cb.onAdmin(ok));
        });
    }

    private DocumentReference userDoc(String uid) {
        return db.collection("users").document(uid);
    }

    /** Reads the account's premium flag, creating the user document on the first sign in. */
    public void premium(String uid, String email, final Premium cb) {
        userDoc(uid).get().addOnCompleteListener(t -> {
            DocumentSnapshot d = t.isSuccessful() ? t.getResult() : null;
            if (d == null) {
                main(() -> cb.onPremium(false));
                return;
            }
            if (!d.exists()) {
                Map<String, Object> m = new HashMap<>();
                m.put("email", email == null ? "" : email);
                m.put("premium", false);
                m.put("created", System.currentTimeMillis());
                userDoc(uid).set(m).addOnCompleteListener(x -> main(() -> cb.onPremium(false)));
                return;
            }
            Boolean p = d.getBoolean("premium");
            final boolean on = p != null && p;
            main(() -> cb.onPremium(on));
        });
    }

    /**
     * Merges the phone's portfolio with the account's copy. Nothing is duplicated: a domain that
     * exists on either side is kept once, and the merged list goes back to the caller to save.
     */
    public void syncPortfolio(String uid, List<String> local, final Merge cb) {
        final CollectionReference col = userDoc(uid).collection("portfolio");
        List<String> base = local == null ? new ArrayList<String>() : local;
        final LinkedHashSet<String> all = new LinkedHashSet<>(base);
        col.get().addOnCompleteListener(t -> {
            if (!t.isSuccessful() || t.getResult() == null) {
                main(() -> cb.onMerged(false, "مش قادر أوصل للسيرفر. المحفظة محفوظة على الجهاز زي ما هي.", null));
                return;
            }
            LinkedHashSet<String> remote = new LinkedHashSet<>();
            for (QueryDocumentSnapshot d : t.getResult()) {
                remote.add(d.getId());
                all.add(d.getId());
            }
            final List<String> merged = new ArrayList<>(all);
            WriteBatch batch = db.batch();
            int added = 0;
            for (String name : merged) {
                if (!remote.contains(name)) {
                    Map<String, Object> m = new HashMap<>();
                    m.put("domain", name);
                    m.put("added", System.currentTimeMillis());
                    batch.set(col.document(name), m);
                    added++;
                }
            }
            final int n = added;
            if (added == 0) {
                main(() -> cb.onMerged(true, "المحفظة متزامنة (" + merged.size() + " دومين).", merged));
                return;
            }
            batch.commit().addOnCompleteListener(x -> main(() -> cb.onMerged(x.isSuccessful(),
                    x.isSuccessful()
                            ? "تم رفع " + n + " دومين للحساب (" + merged.size() + " في المحفظة)."
                            : "الرفع فشل. جرب تاني.",
                    x.isSuccessful() ? merged : null)));
        });
    }

    /** Every account, newest data from the server. Only the owner's account may read this. */
    public void users(final Users cb) {
        db.collection("users").limit(50).get().addOnCompleteListener(t -> {
            final List<String[]> out = new ArrayList<>();
            if (t.isSuccessful() && t.getResult() != null) {
                for (QueryDocumentSnapshot d : t.getResult()) {
                    Boolean p = d.getBoolean("premium");
                    String mail = d.getString("email");
                    out.add(new String[]{d.getId(), mail == null ? "" : mail,
                            (p != null && p) ? "1" : "0"});
                }
            }
            main(() -> cb.onUsers(out));
        });
    }

    /** Owner only, enforced by the Firestore rules: turns a customer's account on or off. */
    public void setPremium(String uid, boolean on, String note, final Done done) {
        Map<String, Object> m = new HashMap<>();
        m.put("premium", on);
        m.put("premiumSince", on ? System.currentTimeMillis() : 0L);
        m.put("premiumNote", note == null ? "" : note);
        userDoc(uid).set(m, SetOptions.merge()).addOnCompleteListener(t -> main(() -> done.onDone(
                t.isSuccessful(),
                t.isSuccessful() ? (on ? "تم تفعيل الحساب." : "تم إلغاء التفعيل.")
                        : "التعديل فشل. اتأكد إنك داخل بحساب المالك.")));
    }

    /**
     * Called on start and after sign in: reads the account's premium flag and caches it on the
     * phone so the app unlocks with no network next time.
     */
    public static void refresh(Context c, final Runnable after) {
        if (c == null) return;
        final Context app = c.getApplicationContext();
        final Account a;
        try {
            a = new Account();
        } catch (Throwable t) {
            return;
        }
        if (!a.signedIn()) return;
        try {
            new Cloud().premium(a.uid(), a.email(), p -> {
                new Entitlement(app).setAccountPremium(p);
                if (after != null) after.run();
            });
        } catch (Throwable ignored) {
        }
    }
}
