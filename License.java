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
    static final int VER = 4;
    static final long GRACE_MS = 72L * 3600 * 1000; // a license needs a successful server check at least every 3 days

    static SharedPreferences sp(Context c) { return c.getSharedPreferences("lic", Context.MODE_PRIVATE); }

    static String deviceId(Context c) {
        SharedPreferences s = sp(c);
        String id = s.getString("id", null);
        if (id == null) {
            id = Device.hw(c);
            if (id == null) {
                String hex = "0123456789abcdef";
                Random r = new java.security.SecureRandom();
                StringBuilder b = new StringBuilder();
                for (int i = 0; i < 24; i++) b.append(hex.charAt(r.nextInt(16)));
                id = b.toString();
            }
            s.edit().putString("id", id).putLong("firstSeen", System.currentTimeMillis()).apply();
        }
        return id;
    }

    static String cleanCode(String s) {
        return s == null ? "" : s.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
    }

    /** Server time estimate: device clock corrected by the offset measured at the last server contact. */
    static long now(Context c) { return System.currentTimeMillis() + sp(c).getLong("skew", 0); }

    static String http(Context c, String method, String path, String body) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(DB + path).openConnection();
        h.setConnectTimeout(15000);
        h.setReadTimeout(20000);
        if (method.equals("PATCH")) {
            h.setRequestMethod("POST");
            h.setRequestProperty("X-HTTP-Method-Override", "PATCH");
        } else {
            h.setRequestMethod(method);
        }
        if (body != null) {
            h.setDoOutput(true);
            h.setRequestProperty("Content-Type", "application/json");
            OutputStream o = h.getOutputStream();
            o.write(body.getBytes("UTF-8"));
            o.close();
        }
        int code = h.getResponseCode();
        long sd = h.getDate();
        if (sd > 0 && c != null) {
            long dev = System.currentTimeMillis();
            sp(c).edit().putLong("skew", sd - dev).putLong("verifiedAt", sd).putLong("maxDev", dev).apply();
        }
        InputStream in = code >= 400 ? h.getErrorStream() : h.getInputStream();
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

    /** True if the device clock was moved back since the last server contact. */
    static boolean clockTampered(Context c) {
        long dev = System.currentTimeMillis();
        SharedPreferences s = sp(c);
        long max = s.getLong("maxDev", 0);
        if (dev > max) s.edit().putLong("maxDev", dev).apply();
        return dev < max - 10L * 60 * 1000;
    }

    /** True if a code was activated and is not known to be expired or revoked, and the server confirmed it recently. */
    static boolean licensed(Context c) {
        SharedPreferences s = sp(c);
        if (!Integrity.ok(c)) return false;
        String code = s.getString("code", "");
        if (code.length() == 0) return false;
        if (s.getBoolean("revoked", false)) return false;
        if (clockTampered(c)) return false;
        long n = now(c);
        if (n - s.getLong("verifiedAt", 0) > GRACE_MS) return false;
        return s.getLong("expiresAt", 0) > n;
    }

    /** Trial alerts need the server to know this device (so clearing app data does not restart the trial). */
    static boolean canRing(Context c) {
        if (!Integrity.ok(c)) return false;
        if (licensed(c)) return true;
        SharedPreferences s = sp(c);
        return s.getBoolean("reg", false) && !s.getBoolean("trialEnded", false);
    }

    /** 0 = trial, 1 = needs a code, 2 = active, 3 = not the original app. */
    static int state(Context c) {
        if (!Integrity.ok(c)) return 3;
        if (licensed(c)) return 2;
        if (trialEnded(c) || sp(c).getString("code", "").length() > 0) return 1;
        return 0;
    }

    static String statusText(Context c) {
        SharedPreferences s = sp(c);
        if (!Integrity.ok(c)) return "النسخة دي مش الأصلية أو اتعدّلت. نزّل التطبيق من صفحة الإصدارات الرسمية.";
        if (licensed(c)) {
            long d = (s.getLong("expiresAt", 0) - now(c)) / 86400000L;
            return "الاشتراك مفعّل (" + s.getString("type", "") + ") - باقي " + d + " يوم";
        }
        if (s.getString("code", "").length() > 0) {
            if (s.getBoolean("revoked", false)) return "الكود ده اتلغى. اطلب كود جديد.";
            if (clockTampered(c)) return "ساعة الموبايل متغيّرة. صحّحها واتصل بالنت عشان الاشتراك يرجع.";
            if (now(c) - s.getLong("verifiedAt", 0) > GRACE_MS && s.getLong("expiresAt", 0) > now(c)) return "لازم اتصال بالنت عشان نتأكد من الاشتراك (كل 3 أيام).";
            return "الاشتراك خلص. اطلب كود جديد.";
        }
        if (trialEnded(c)) return "التجربة المجانية خلصت (انتهت بأول تنبيه). فعّل كود عشان التنبيهات ترجع.";
        if (!s.getBoolean("reg", false)) return "جاري تسجيل الجهاز... محتاج اتصال بالنت لأول مرة.";
        return "تجربة مجانية: شغالة لحد أول تنبيه حقيقي.";
    }

    static int daysLeftPercent(Context c) {
        SharedPreferences s = sp(c);
        long a = s.getLong("actAt", 0), e = s.getLong("expiresAt", 0), n = now(c);
        if (e <= a) return 0;
        return (int) Math.max(0, Math.min(100, (e - n) * 100 / (e - a)));
    }

    /** Called when the first real alert is about to ring. Tries to tell the server first. */
    static void consumeTrial(Context c) {
        SharedPreferences s = sp(c);
        if (s.getBoolean("trialEnded", false)) return;
        long t = now(c);
        s.edit().putBoolean("trialEnded", true).putLong("firstAlertAt", t).apply();
        try {
            JSONObject d = new JSONObject();
            d.put("trialEnded", true);
            d.put("firstAlertAt", t);
            d.put("lastSeen", t);
            http(c, "PATCH", "/devices/" + deviceId(c) + ".json", d.toString());
        } catch (Exception e) { /* sync() retries on the next cycle */ }
    }

    /** Pushes device state and re-checks the code. Safe on a background thread; failures keep the cached state. */
    static void sync(Context c) {
        if (!Integrity.ok(c)) return;
        try {
            SharedPreferences s = sp(c);
            String id = deviceId(c);
            String r = http(c, "GET", "/devices/" + id + ".json", null).trim();
            long t = now(c);
            JSONObject d = new JSONObject();
            if (r.equals("null")) {
                d.put("firstSeen", t);
                d.put("lastSeen", t);
                d.put("trialEnded", s.getBoolean("trialEnded", false));
                if (s.getLong("firstAlertAt", 0) > 0) d.put("firstAlertAt", s.getLong("firstAlertAt", 0));
                String code = s.getString("code", "");
                if (code.length() > 0) d.put("code", code);
                d.put("model", (Build.MANUFACTURER + " " + Build.MODEL).trim());
                d.put("ver", String.valueOf(VER));
                http(c, "PUT", "/devices/" + id + ".json", d.toString());
                s.edit().putBoolean("reg", true).apply();
            } else {
                JSONObject o = new JSONObject(r);
                SharedPreferences.Editor ed = s.edit();
                boolean serverEnded = o.optBoolean("trialEnded", false);
                if (serverEnded) {
                    ed.putBoolean("trialEnded", true);
                    if (o.optLong("firstAlertAt", 0) > 0) ed.putLong("firstAlertAt", o.optLong("firstAlertAt", 0));
                }
                String sc = o.optString("code", "");
                if (s.getString("code", "").length() == 0 && sc.length() > 0) ed.putString("code", sc); // restore after reinstall
                ed.putBoolean("reg", true).apply();
                d.put("lastSeen", t);
                if (s.getBoolean("trialEnded", false) && !serverEnded) {
                    d.put("trialEnded", true);
                    d.put("firstAlertAt", s.getLong("firstAlertAt", t));
                }
                String code = s.getString("code", "");
                if (code.length() > 0 && !code.equals(sc)) d.put("code", code);
                d.put("model", (Build.MANUFACTURER + " " + Build.MODEL).trim());
                d.put("ver", String.valueOf(VER));
                http(c, "PATCH", "/devices/" + id + ".json", d.toString());
            }
            String code = s.getString("code", "");
            if (code.length() > 0) recheck(c, code);
        } catch (Exception e) { /* offline or rejected: keep cached state */ }
    }

    static void recheck(Context c, String code) throws Exception {
        SharedPreferences s = sp(c);
        String r = http(c, "GET", "/codes/" + code + ".json", null).trim();
        SharedPreferences.Editor ed = s.edit();
        if (r.equals("null")) {
            ed.putBoolean("revoked", true);
        } else {
            JSONObject o = new JSONObject(r);
            ed.putBoolean("revoked", o.optBoolean("revoked", false));
            ed.putLong("expiresAt", o.optLong("expiresAt", 0));
            if (o.optLong("usedAt", 0) > 0) ed.putLong("actAt", o.optLong("usedAt", 0));
            ed.putString("type", "half".equals(o.optString("type")) ? "نص موسم" : "موسم كامل");
            String by = o.optString("usedBy", "");
            if (!by.equals(deviceId(c))) ed.putBoolean("revoked", true); // unbound or bound to another device
        }
        ed.apply();
    }

    /** Returns null on success, or an error message. Network call, run off the UI thread. */
    static String activate(Context c, String raw) {
        if (!Integrity.ok(c)) return "النسخة دي مش الأصلية";
        String code = cleanCode(raw);
        if (code.length() != 12) return "الكود لازم يكون 12 حرف/رقم";
        try {
            String id = deviceId(c);
            sync(c);
            String r = http(c, "GET", "/codes/" + code + ".json", null).trim();
            if (r.equals("null")) return "الكود غلط";
            JSONObject o = new JSONObject(r);
            if (o.optBoolean("revoked", false)) return "الكود ده اتلغى";
            if (o.optLong("expiresAt", 0) <= now(c)) return "الكود ده انتهت صلاحيته";
            String by = o.optString("usedBy", "");
            if (by.length() > 0 && !by.equals(id)) return "الكود ده مستخدم على جهاز تاني";
            if (by.length() == 0) {
                http(c, "PUT", "/codes/" + code + "/usedBy.json", JSONObject.quote(id));
                http(c, "PUT", "/codes/" + code + "/usedAt.json", String.valueOf(now(c)));
            }
            sp(c).edit().putString("code", code).putLong("actAt", o.optLong("usedAt", now(c))).apply();
            recheck(c, code);
            sync(c);
            return null;
        } catch (Exception e) {
            return "مفيش اتصال أو حصل خطأ، جرّب تاني (" + e.getMessage() + ")";
        }
    }
}
