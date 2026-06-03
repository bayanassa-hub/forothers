package com.example.forothers.utils;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * مدير الجلسة - يحفظ بيانات المستخدم محلياً باستخدام SharedPreferences
 * يُستخدم لتجنب استدعاء Appwrite في كل مرة نحتاج بيانات المستخدم
 */
public class SessionManager {

    private static final String PREF_NAME = "BayanDbSession";
    private static final String KEY_USER_ID = "userId";
    private static final String KEY_USER_NAME = "userName";
    private static final String KEY_USER_PHONE = "userPhone";
    private static final String KEY_USER_CITY = "userCity";
    private static final String KEY_USER_EMAIL = "userEmail";
    private static final String KEY_LOGGED_IN = "isLoggedIn";

    // حفظ بيانات المستخدم بعد تسجيل الدخول
    public static void saveSession(Context context, String userId, String name,
                                    String phone, String city, String email) {
        SharedPreferences.Editor editor = getPrefs(context).edit();
        editor.putString(KEY_USER_ID, userId);
        editor.putString(KEY_USER_NAME, name);
        editor.putString(KEY_USER_PHONE, phone);
        editor.putString(KEY_USER_CITY, city);
        editor.putString(KEY_USER_EMAIL, email);
        editor.putBoolean(KEY_LOGGED_IN, true);
        editor.apply();
    }

    // حذف الجلسة عند تسجيل الخروج
    public static void clearSession(Context context) {
        getPrefs(context).edit().clear().apply();
    }

    // التحقق إذا كان المستخدم مسجل دخول
    public static boolean isLoggedIn(Context context) {
        return getPrefs(context).getBoolean(KEY_LOGGED_IN, false);
    }

    // الحصول على معرف المستخدم
    public static String getUserId(Context context) {
        return getPrefs(context).getString(KEY_USER_ID, "");
    }

    // الحصول على اسم المستخدم
    public static String getUserName(Context context) {
        return getPrefs(context).getString(KEY_USER_NAME, "");
    }

    // الحصول على هاتف المستخدم
    public static String getUserPhone(Context context) {
        return getPrefs(context).getString(KEY_USER_PHONE, "");
    }

    // الحصول على مدينة المستخدم
    public static String getUserCity(Context context) {
        return getPrefs(context).getString(KEY_USER_CITY, "");
    }

    // الحصول على البريد الإلكتروني
    public static String getUserEmail(Context context) {
        return getPrefs(context).getString(KEY_USER_EMAIL, "");
    }

    private static SharedPreferences getPrefs(Context context) {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }
}
