package com.domainradar.app;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;

/**
 * Email and password sign in, backed by Firebase Auth.
 *
 * Nothing here is required to use the app: the phone keeps working signed out. An account only
 * adds identity, the premium state that follows the account, and portfolio sync.
 */
public class Account {

    public interface Done {
        void onDone(boolean ok, String message);
    }

    private final FirebaseAuth auth;

    public Account() {
        this.auth = FirebaseAuth.getInstance();
    }

    public FirebaseUser user() {
        return auth.getCurrentUser();
    }

    public boolean signedIn() {
        return user() != null;
    }

    public String uid() {
        FirebaseUser u = user();
        return u == null ? "" : u.getUid();
    }

    public String email() {
        FirebaseUser u = user();
        if (u == null) return "";
        String e = u.getEmail();
        return e == null ? "" : e;
    }

    public void register(String mail, String password, Done done) {
        start(mail, password, true, done);
    }

    public void login(String mail, String password, Done done) {
        start(mail, password, false, done);
    }

    private void start(String mail, String password, final boolean create, Done done) {
        final Done d = done;
        if (mail == null || mail.trim().isEmpty() || password == null || password.isEmpty()) {
            d.onDone(false, "اكتب الإيميل والباسورد.");
            return;
        }
        OnCompleteListener<AuthResult> listener = t -> {
            if (t.isSuccessful()) {
                d.onDone(true, create ? "تم إنشاء الحساب." : "تم الدخول.");
            } else {
                d.onDone(false, text(t.getException()));
            }
        };
        if (create) {
            auth.createUserWithEmailAndPassword(mail.trim(), password).addOnCompleteListener(listener);
        } else {
            auth.signInWithEmailAndPassword(mail.trim(), password).addOnCompleteListener(listener);
        }
    }

    public boolean verified() {
        FirebaseUser u = user();
        return u != null && u.isEmailVerified();
    }

    /** Sends the verification mail. Nothing privileged works until the address is confirmed. */
    public void sendVerification(Done done) {
        final FirebaseUser u = user();
        if (u == null) {
            done.onDone(false, "مش مسجل دخول.");
            return;
        }
        u.sendEmailVerification().addOnCompleteListener(t -> done.onDone(t.isSuccessful(),
                t.isSuccessful()
                        ? "بعتنا رسالة تحقق على " + u.getEmail() + ". افتحها ودوس الرابط."
                        : "مش قادر أبعت رسالة التحقق دلوقتي. جرب تاني."));
    }

    /** Re-reads the account from the server, so a freshly confirmed address is seen. */
    public void reload(Done done) {
        final FirebaseUser u = user();
        if (u == null) {
            done.onDone(false, "مش مسجل دخول.");
            return;
        }
        u.reload().addOnCompleteListener(t -> {
            if (!t.isSuccessful()) {
                done.onDone(false, "مش قادر أتأكد دلوقتي. جرب تاني.");
                return;
            }
            u.getIdToken(true).addOnCompleteListener(t2 -> {
                boolean ok = u.isEmailVerified();
                done.onDone(ok, ok ? "الإيميل اتأكد. الحساب جاهز."
                        : "لسه الإيميل مش متأكد. افتح الرسالة ودوس الرابط الأول.");
            });
        });
    }

    public void logout() {
        auth.signOut();
    }

    /** Firebase error codes turned into something the user can act on. */
    static String text(Exception e) {
        if (e == null) return "حصل خطأ. جرب تاني.";
        if (e instanceof FirebaseNetworkException) {
            return "مفيش إنترنت. جرب تاني لما الشبكة ترجع.";
        }
        if (e instanceof FirebaseAuthWeakPasswordException) {
            return "الباسورد ضعيف: خليه 6 حروف أو أكتر.";
        }
        if (e instanceof FirebaseAuthUserCollisionException) {
            return "الإيميل ده معمول بيه حساب قبل كده. اعمل دخول بدل التسجيل.";
        }
        if (e instanceof FirebaseAuthInvalidUserException) {
            return "مفيش حساب بالإيميل ده. اعمل حساب جديد الأول.";
        }
        if (e instanceof FirebaseAuthInvalidCredentialsException) {
            String code = ((FirebaseAuthInvalidCredentialsException) e).getErrorCode();
            if (code != null && code.toLowerCase().contains("email")) {
                return "الإيميل مش مكتوب صح.";
            }
            return "الباسورد غلط.";
        }
        String m = e.getMessage();
        return "تعذر: " + (m == null ? e.getClass().getSimpleName() : m);
    }
}
