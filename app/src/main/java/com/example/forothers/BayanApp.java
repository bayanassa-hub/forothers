package com.example.forothers;

import android.app.Application;
import android.content.res.Configuration;
import java.util.Locale;

import com.example.forothers.data.AppwriteManager;

/**
 * كلاس التطبيق الرئيسي
 * يُهيئ Appwrite ويضبط اللغة العربية عند بدء التطبيق
 */
public class BayanApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        // تهيئة Appwrite مرة واحدة عند بدء التطبيق
        AppwriteManager.init(this);

        // ضبط اللغة العربية (يفرض اتجاه RTL)
        setArabicLocale();
    }

    // ضبط اللغة العربية لكامل التطبيق
    private void setArabicLocale() {
        Locale arabic = new Locale("ar");
        Locale.setDefault(arabic);
        Configuration config = new Configuration(getResources().getConfiguration());
        config.setLocale(arabic);
        // تطبيق الإعداد على موارد التطبيق
        getResources().updateConfiguration(config, getResources().getDisplayMetrics());
    }
}
