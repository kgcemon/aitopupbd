package com.gamebazar.topup.utilities.common;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import com.gamebazar.topup.activity.purchase.PurchaseActivity;

/** Opening website links the way the site does: product pages in the app, the rest in the browser. */
public final class Links {

    public static final String SITE = "https://gamezobd.com";

    private Links() {
    }

    public static void openBrowser(Context context, String url) {
        if (url == null || url.trim().isEmpty()) return;
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url.trim())));
        } catch (Exception e) {
            Toast.makeText(context, "লিংকটি খোলা যাচ্ছে না", Toast.LENGTH_SHORT).show();
        }
    }

    public static void openProduct(Context context, String slug) {
        Intent intent = new Intent(context, PurchaseActivity.class);
        intent.putExtra(Constants.KEY_SLUG, slug);
        context.startActivity(intent);
    }

    /**
     * Banner / footer link: "/topup/{id}/{slug}" (or the full site URL of one)
     * opens the product screen; another site path or URL opens the browser.
     */
    public static void open(Context context, String link) {
        if (link == null || link.trim().isEmpty()) return;
        String l = link.trim();
        String path = l.startsWith(SITE) ? l.substring(SITE.length()) : l;
        if (path.startsWith("/topup/")) {
            String[] parts = path.split("[?#]")[0].split("/");
            if (parts.length >= 4 && !parts[3].isEmpty()) {
                openProduct(context, parts[3]);
                return;
            }
        }
        openBrowser(context, path.startsWith("/") ? SITE + path : l);
    }

    public static void openWhatsapp(Context context, String number) {
        if (number == null || number.trim().isEmpty()) return;
        openBrowser(context, "https://wa.me/88" + number.trim());
    }
}
