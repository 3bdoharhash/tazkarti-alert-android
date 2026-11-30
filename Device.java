package com.abdo.tazkartialert;

import android.content.Context;
import android.provider.Settings;

import java.security.MessageDigest;

/** Stable per-device id: a hash of ANDROID_ID, so a reinstall or cleared app data maps to the same server record. */
public class Device {
    static String hw(Context c) {
        try {
            String a = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ANDROID_ID);
            if (a == null || a.length() < 8 || a.equals("9774d56d682e549c")) return null;
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(("safara|" + a).getBytes("UTF-8"));
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 12; i++) b.append(String.format("%02x", d[i]));
            return b.toString();
        } catch (Exception e) { return null; }
    }
}
