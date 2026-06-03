package com.example.forothers;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

/**
 * نشاط أساسي تمتد منه جميع الأنشطة
 * يضمن تطبيق اللغة العربية واتجاه RTL في كل شاشة
 */
public abstract class BaseActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(Context newBase) {
        // ضبط اللغة العربية قبل إنشاء النشاط
        Locale arabic = new Locale("ar");
        Locale.setDefault(arabic);
        Configuration config = new Configuration(newBase.getResources().getConfiguration());
        config.setLocale(arabic);
        // إنشاء سياق بالإعدادات العربية
        Context arabicContext = newBase.createConfigurationContext(config);
        super.attachBaseContext(arabicContext);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }
}
