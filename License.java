package com.abdo.tazkartialert;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONObject;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.Random;

/** Trial + activation-code logic. Talks to Firebase Realtime Database over REST. */
public class License {
    static final String DB = "https://safara-alert-default-rtdb.europe-west1.firebasedatabase.app";
    static final int VER = 3;

    static SharedPreferences sp(Context c) { return c.getSharedPreferences("lic", Context.MODE_PRIVATE); }

    static String deviceId(Context c) {
        SharedPreferences s = sp(c);
        String id = s.getString("id", null);
        if (id == null) {
            String hex = "0123456789abcdef";
            Random r = new java.security.SecureRandom();
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 24; i++) b.append(hex.charAt(r.nextInt(16)));
            id = b.toString();
            s.edit().putString("id", id).putLong("firstSeen", System.currentTimeMillis()).apply();
        }
        return id;
    }

    static String cleanCode(String s) {
        return s == null ? "" : s.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
    }

    static String http(String method, String path, String body) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(DB + path).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        if (method.equals("PATCH")) {
            c.setRequestMethod("POST");
            c.setRequestProperty("X-HTTP-Method-Override", "PATCH");
        } else {
            c.setRequestMethod(method);
        }
        if (body != null) {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            OutputStream o = c.getOutputStream();
            o.write(body.getBytes("UTF-8"));
            o.close();
        }
        int code = c.getResponseCode();
        InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        if (in != null) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
        }
        if (code >= 400) throw new Exception("HTTP " + code);
        return out.toString("UTF-8");
    }

    static boolean trialEnded(Context c) { return sp(c).getBoolean("trialEnded", false); }

    /** True if a code was activated and is not known to be expired or revoked. */
    static boolean licensed(Context c) {
        SharedPreferences s = sp(c);
        String code = s.getString("code", "");
        if (code.length() == 0) return false;
        if (s.getBoolean("revoked", false)) return false;
        return s.getLong("expiresAt", 0) > System.currentTimeMillis();
    }

    static boolean canRing(Context c) { return licensed(c) || !trialEnded(c); }

    static String statusText(Context c) {
        SharedPreferences s = sp(c);
        if (licensed(c)) {
            long d = (s.getLong("expiresAt", 0) - System.currentTimeMillis()) / 86400000L;
            return "الاشتراك مفعّل (" + s.getString("type", "") + ") - باقي " + d + " يوم";
        }
        if (s.getString("code", "").length() > 0) {
            return s.getBoolean("revoked", false) ? "الكود ده اتلغى. اطلب كود جديد." : "الاشتراك خلص. اطلب كود جديد.";
        }
        if (trialEnded(c)) return "التجربة المجانية خلصت (انتهت بأول تنبيه). فعّل كود عشان التنبيهات ترجع.";
        return "تجربة مجانية: شغالة لحد أول تنبيه حقيقي.";
    }

    /** Called when the first real alert rings. */
    static void markTrialEnded(Context c) {
        SharedPreferences s = sp(c);
        if (s.getBoolean("trialEnded", false)) return;
        s.edit().putBoolean("trialEnded", true).putLong("firstAlertAt", System.currentTimeMillis()).apply();
    }

    /** Pushes device state and re-checks the code. Safe to call from a background thread; failures are ignored (cached state is used). */
    static void sync(Context c) {
        try {
            SharedPreferences s = sp(c);
            String id = deviceId(c);
            long now = System.currentTimeMillis();
            JSONObject d = new JSONObject();
            d.put("lastSeen", now);
            d.put("trialEnded", s.getBoolean("trialEnded", false));
            if (s.getLong("firstAlertAt", 0) > 0) d.put("firstAlertAt", s.getLong("firstAlertAt", 0));
            String code = s.getString("code", "");
            if (code.length() > 0) d.put("code", code);
            d.put("model", (Build.MANUFACTURER + " " + Build.MODEL).trim());
            d.put("ver", String.valueOf(VER));
            if (!s.getBoolean("registered", false)) {
                d.put("firstSeen", s.getLong("firstSeen", now));
                http("PUT", "/devices/" + id + ".json", d.toString());
                s.edit().putBoolean("registered", true).apply();
            } else {
                http("PATCH", "/devices/" + id + ".json", d.toString());
            }
            if (code.length() > 0) recheck(c, code);
        } catch (Exception e) { /* offline or rejected: keep cached state */ }
    }

    static void recheck(Context c, String code) throws Exception {
        SharedPreferences s = sp(c);
        String r = http("GET", "/codes/" + code + ".json", null).trim();
        SharedPreferences.Editor ed = s.edit();
        if (r.equals("null")) {
            ed.putBoolean("revoked", true);
        } else {
            JSONObject o = new JSONObject(r);
            ed.putBoolean("revoked", o.optBoolean("revoked", false));
            ed.putLong("expiresAt", o.optLong("expiresAt", 0));
            ed.putString("type", "half".equals(o.optString("type")) ? "نص موسم" : "موسم كامل");
        }
        ed.apply();
    }

    /** Returns null on success, or an error message. Network call, run off the UI thread. */
    static String activate(Context c, String raw) {
        String code = cleanCode(raw);
        if (code.length() != 12) return "الكود لازم يكون 12 حرف/رقم";
        try {
            String id = deviceId(c);
            String r = http("GET", "/codes/" + code + ".json", null).trim();
            if (r.equals("null")) return "الكود غلط";
            JSONObject o = new JSONObject(r);
            if (o.optBoolean("revoked", false)) return "الكود ده اتلغى";
            if (o.optLong("expiresAt", 0) <= System.currentTimeMillis()) return "الكود ده انتهت صلاحيته";
            String by = o.optString("usedBy", "");
            if (by.length() > 0 && !by.equals(id)) return "الكود ده مستخدم على جهاز تاني";
            if (by.length() == 0) {
                http("PUT", "/codes/" + code + "/usedBy.json", JSONObject.quote(id));
                http("PUT", "/codes/" + code + "/usedAt.json", String.valueOf(System.currentTimeMillis()));
            }
            sp(c).edit().putString("code", code).apply();
            recheck(c, code);
            sync(c);
            return null;
        } catch (Exception e) {
            return "مفيش اتصال أو حصل خطأ، جرّب تاني (" + e.getMessage() + ")";
        }
    }
}
