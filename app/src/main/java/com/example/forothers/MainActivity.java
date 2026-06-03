package com.example.forothers;

import android.content.Intent;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.forothers.data.AppwriteCallback;
import com.example.forothers.data.AppwriteManager;
import com.example.forothers.fragments.AddDonationFragment;
import com.example.forothers.fragments.HomeFragment;
import com.example.forothers.fragments.ProfileFragment;
import com.example.forothers.models.User;
import com.example.forothers.utils.SessionManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * النشاط الرئيس
 * يحتوي على شريط التنقل السفلي ويدير التبديل بين الـ Fragments الثلاثة
 */
public class MainActivity extends BaseActivity {

    private MaterialToolbar toolbar;
    private BottomNavigationView bottomNav;

    // الـ Fragments الثلاثة
    private HomeFragment homeFragment;
    private AddDonationFragment addDonationFragment;
    private ProfileFragment profileFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // نضع layout هنا دائماً حتى لا يبقى النشاط بدون view
        setContentView(R.layout.activity_main);

        // إذا كانت الجلسة المحلية محفوظة ندخل مباشرة
        if (SessionManager.isLoggedIn(MainActivity.this)) {
            setupMainUI();
        } else {
            // لا توجد جلسة محلية - نتحقق من الخادم
            checkServerSession();
        }
    }

    // التحقق من وجود جلسة نشطة على خادم Appwrite
    private void checkServerSession() {
        AppwriteManager.checkSession(new AppwriteCallback<String>() {
            @Override
            public void onSuccess(String userId) {
                // توجد جلسة - نجلب بيانات المستخدم من قاعدة البيانات
                AppwriteManager.getUserProfile(userId, new AppwriteCallback<User>() {
                    @Override
                    public void onSuccess(User user) {
                        // نحفظ الجلسة محلياً — حتى لو كان الكائن فارغاً (لم يُسجَّل في users)
                        SessionManager.saveSession(
                                MainActivity.this,
                                userId,
                                user.getName().isEmpty() ? "" : user.getName(),
                                user.getPhone(),
                                user.getCity(),
                                user.getEmail().isEmpty() ? "" : user.getEmail()
                        );
                        runOnUiThread(() -> setupMainUI());
                    }

                    @Override
                    public void onError(String message) {
                        // فشل جلب البيانات - نوجّه لشاشة الدخول
                        runOnUiThread(() -> goToAuth());
                    }
                });
            }

            @Override
            public void onError(String message) {
                // لا توجد جلسة - نوجّه لشاشة الدخول
                runOnUiThread(() -> goToAuth());
            }
        });
    }

    // إعداد الواجهة الرئيسة بعد التحقق من الجلسة
    private void setupMainUI() {
        toolbar   = findViewById(R.id.toolbar);
        bottomNav = findViewById(R.id.bottom_nav);

        // إنشاء الـ Fragments
        homeFragment        = new HomeFragment();
        addDonationFragment = new AddDonationFragment();
        profileFragment     = new ProfileFragment();

        // عرض الصفحة الرئيسة عند البدء
        showFragment(homeFragment, getString(R.string.app_name));

        // التنقل بين الصفحات عبر شريط التنقل السفلي
        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                showFragment(homeFragment, getString(R.string.home));
                return true;
            } else if (itemId == R.id.nav_add) {
                showFragment(addDonationFragment, getString(R.string.add_donation));
                return true;
            } else if (itemId == R.id.nav_profile) {
                showFragment(profileFragment, getString(R.string.my_profile));
                return true;
            }
            return false;
        });
    }

    // عرض Fragment معين وتحديث عنوان الـ Toolbar
    private void showFragment(Fragment fragment, String title) {
        FragmentManager manager = getSupportFragmentManager();
        FragmentTransaction transaction = manager.beginTransaction();

        // إخفاء جميع الـ Fragments الحالية
        for (Fragment f : manager.getFragments()) {
            transaction.hide(f);
        }

        // إضافة Fragment إذا لم يكن موجوداً، أو إظهاره إن كان مضافاً
        if (!fragment.isAdded()) {
            transaction.add(R.id.fragment_container, fragment);
        } else {
            transaction.show(fragment);
        }

        transaction.commit();

        // تحديث عنوان الـ Toolbar
        if (toolbar != null) {
            toolbar.setTitle(title);
        }
    }

    // الانتقال لشاشة تسجيل الدخول وإغلاق هذه الشاشة
    private void goToAuth() {
        Intent intent = new Intent(MainActivity.this, AuthActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
