package com.domainradar.app;

import android.content.Context;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Detail sheet for one name: registry status, other extensions, registrar links. */
public class Detail {

    public static void show(final Context ctx, final String domain, final String extra) {
        final Context c = ctx;
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(c, 14);
        root.setPadding(p, p, p, p);

        final TextView info = new TextView(c);
        info.setTextSize(14);
        info.setText((extra == null || extra.isEmpty() ? "" : extra + "\n\n") + "جارٍ فحص التسجيل...");
        root.addView(info);

        final TextView priceLine = new TextView(c);
        priceLine.setTextSize(13);
        priceLine.setPadding(0, Ui.dp(c, 8), 0, Ui.dp(c, 6));
        root.addView(priceLine);

        for (final Registrars.Reg r : Registrars.ALL) {
            Button b = new Button(c);
            b.setText("افتح " + r.name);
            b.setAllCaps(false);
            b.setOnClickListener(v -> Ui.open(c, r.url(domain)));
            root.addView(b);
        }

        ScrollView sv = new ScrollView(c);
        sv.addView(root);

        new androidx.appcompat.app.AlertDialog.Builder(c)
                .setTitle(domain)
                .setView(sv)
                .setNegativeButton("إغلاق", null)
                .show();

        Ui.io(() -> {
            Prices.load();
            final Rdap.R r = Rdap.check(domain);
            final Rdap.Multi multi = Rdap.otherTlds(domain);
            final java.util.List<Buyers.Site> sites = Buyers.find(domain, multi.taken, 3);
            final String priceLineText = Prices.summary(domain);
            Ui.main(() -> {
                StringBuilder sb = new StringBuilder();
                if (extra != null && !extra.isEmpty()) sb.append(extra).append("\n\n");
                sb.append("الحالة: ").append(r.label());
                if (r.taken() && r.expires != null) sb.append("\nينتهي: ").append(Ui.shortDate(r.expires));
                if (r.taken() && r.registrar != null) sb.append("\nالمسجل: ").append(r.registrar);
                if (r.state == Rdap.UNKNOWN && r.error != null) sb.append("\n(").append(r.error).append(")");
                sb.append("\n\nامتدادات أخرى بنفس الاسم: ").append(multi.summary());
                if (!sites.isEmpty()) {
                    sb.append("\n\nإشارات المشتري:\n");
                    for (Buyers.Site s : sites) {
                        sb.append("• .").append(s.tld).append(" — ");
                        if (s.parked) {
                            sb.append("معروض للبيع (مش شركة تشغيل)");
                        } else if (s.title == null || s.title.isEmpty()) {
                            sb.append("موقع شغّال بدون عنوان واضح");
                        } else {
                            sb.append(s.title);
                        }
                        sb.append("\n");
                    }
                    sb.append("\nوجود شركة على امتداد آخر إشارة قوية، لكن القرار يحتاج تتأكد من حجم الشركة بنفسك.");
                }
                info.setText(sb.toString());
                priceLine.setText(priceLineText.isEmpty() ? "" : priceLineText + "  (سنة أولى)");
            });
        });
    }
}
