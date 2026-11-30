package com.abdo.tazkartialert;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;

import java.security.MessageDigest;

/** Checks the app is signed with the original key. A re-signed or repackaged copy fails. */
public class Integrity {
    static final String CERT = "66996daa4949144fb1c035f36fffe063f36a3e0d5624b4b0f7fe49baa02e899c";
    private static int cached = 0;

    @SuppressWarnings("deprecation")
    static boolean ok(Context c) {
        if (cached != 0) return cached == 1;
        boolean good = false;
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNATURES);
            if (pi.signatures != null && pi.signatures.length == 1) {
                Signature s = pi.signatures[0];
                byte[] d = MessageDigest.getInstance("SHA-256").digest(s.toByteArray());
                StringBuilder b = new StringBuilder();
                for (byte x : d) b.append(String.format("%02x", x));
                good = b.toString().equals(CERT);
            }
        } catch (Exception e) { good = false; }
        cached = good ? 1 : 2;
        return good;
    }
}
