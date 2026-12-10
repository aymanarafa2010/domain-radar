package com.domainradar.app;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import java.util.List;

/**
 * Detail sheet for one name. Built on our own dialog layout so it always renders on the app
 * surface colour whatever the platform theme does, with the same radius and spacing as the cards.
 */
public class Detail {

    public static void show(final Context ctx, final String domain, final String extra) {
        final Context c = ctx;
        final Dialog dialog = new Dialog(c);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_detail);

        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.dimAmount = 0.7f;
            w.setAttributes(lp);
        }

        final TextView name = dialog.findViewById(R.id.dDomain);
        final TextView status = dialog.findViewById(R.id.dStatus);
        final TextView meta = dialog.findViewById(R.id.dMeta);
        final TextView price = dialog.findViewById(R.id.dPrice);
        final TextView tlds = dialog.findViewById(R.id.dTlds);
        final TextView buyer = dialog.findViewById(R.id.dBuyer);
        LinearLayout regs = dialog.findViewById(R.id.dRegs);

        name.setText(domain);
        meta.setText(extra == null || extra.isEmpty() ? "جارٍ فحص التسجيل..." : extra);
        price.setText("جارٍ قراءة السعر...");
        tlds.setText("جارٍ فحص الامتدادات الأخرى...");
        status.setText("…");
        Pills.apply(status, Pills.AMBER);

        for (int i = 0; i < Registrars.ALL.length; i++) {
            final Registrars.Reg r = Registrars.ALL[i];
            MaterialButton b = new MaterialButton(c);
            b.setText(r.name);
            b.setAllCaps(false);
            b.setTextSize(14);
            b.setTypeface(null, Typeface.BOLD);
            b.setCornerRadius(Ui.dp(c, 12));
            b.setInsetTop(0);
            b.setInsetBottom(0);
            b.setMinimumHeight(Ui.dp(c, 44));
            if (i == 0) {
                b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                        ContextCompat.getColor(c, R.color.accent)));
                b.setTextColor(ContextCompat.getColor(c, R.color.on_accent));
            } else {
                b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.TRANSPARENT));
                b.setStrokeWidth(Ui.dp(c, 1));
                b.setStrokeColor(android.content.res.ColorStateList.valueOf(
                        ContextCompat.getColor(c, R.color.outline)));
                b.setTextColor(ContextCompat.getColor(c, R.color.text));
            }
            b.setOnClickListener(v -> Ui.open(c, r.url(domain)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 44));
            lp.bottomMargin = Ui.dp(c, 8);
            regs.addView(b, lp);
        }

        dialog.findViewById(R.id.dClose).setOnClickListener(v -> dialog.dismiss());
        dialog.show();

        Ui.io(() -> {
            Prices.load();
            final Rdap.R r = Rdap.check(domain);
            final Rdap.Multi multi = Rdap.otherTlds(domain);
            final List<Buyers.Site> sites = Buyers.find(domain, multi.taken, 3);
            final String priceLine = Prices.summary(domain);
            Ui.main(() -> {
                status.setText(r.label());
                Pills.apply(status, r.available() ? Pills.OK : (r.taken() ? Pills.BAD : Pills.AMBER));

                StringBuilder sb = new StringBuilder();
                if (extra != null && !extra.isEmpty()) sb.append(extra).append("\n");
                if (r.taken() && r.expires != null) sb.append("ينتهي: ").append(Ui.shortDate(r.expires));
                if (r.taken() && r.registrar != null) {
                    if (sb.length() > 0) sb.append("\n");
                    sb.append("المسجل: ").append(r.registrar);
                }
                if (r.state == Rdap.UNKNOWN && r.error != null) {
                    if (sb.length() > 0) sb.append("\n");
                    sb.append("(").append(r.error).append(")");
                }
                String metaText = sb.toString().trim();
                meta.setText(metaText);
                meta.setVisibility(metaText.isEmpty() ? View.GONE : View.VISIBLE);

                price.setText(priceLine.isEmpty() ? "السعر غير متاح لهذا الامتداد" : priceLine + "  (سنة أولى)");
                tlds.setText("امتدادات أخرى بنفس الاسم: " + multi.summary());

                if (sites.isEmpty()) {
                    buyer.setVisibility(View.GONE);
                } else {
                    StringBuilder b = new StringBuilder("إشارات المشتري: ");
                    for (Buyers.Site s : sites) {
                        b.append(".").append(s.tld).append(" — ");
                        if (s.parked) {
                            b.append("معروض للبيع");
                        } else if (s.title == null || s.title.isEmpty()) {
                            b.append("موقع شغّال");
                        } else {
                            b.append(s.title);
                        }
                        b.append("  ");
                    }
                    buyer.setText(b.toString().trim());
                    buyer.setVisibility(View.VISIBLE);
                }
            });
        });
    }
}
