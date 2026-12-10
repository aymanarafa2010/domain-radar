package com.domainradar.app;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;

/** Writes a CSV the phone can open in Excel or Sheets, and hands it to the share sheet. */
public class Export {

    /** Returns the file it wrote, or null when it could not. */
    public static File csv(Context c, String name, String body) {
        try {
            File dir = new File(c.getCacheDir(), "exports");
            if (!dir.exists() && !dir.mkdirs()) return null;
            File f = new File(dir, name);
            FileOutputStream out = new FileOutputStream(f);
            OutputStreamWriter w = new OutputStreamWriter(out, "UTF-8");
            // The BOM is what makes Excel read the Arabic columns as UTF-8.
            w.write('\uFEFF');
            w.write(body);
            w.close();
            return f;
        } catch (Throwable t) {
            return null;
        }
    }

    public static void share(Context c, File f, String title) {
        Uri uri = FileProvider.getUriForFile(c, c.getPackageName() + ".files", f);
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/csv");
        i.putExtra(Intent.EXTRA_STREAM, uri);
        i.putExtra(Intent.EXTRA_SUBJECT, title);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        c.startActivity(Intent.createChooser(i, title));
    }
}
