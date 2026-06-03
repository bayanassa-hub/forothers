package com.example.forothers;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import com.example.forothers.data.AppwriteCallback;
import com.example.forothers.data.AppwriteManager;
import com.example.forothers.utils.AppDialog;
import com.example.forothers.utils.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

/**
 * شاشة المصادقة: تسجيل الدخول وإنشاء حساب جديد
 * تتيح التبديل بين نموذجي تسجيل الدخول والتسجيل
 */
public class AuthActivity extends BaseActivity {

    // عناصر التبديل بين التسجيل والدخول
    private MaterialButton btnTabLogin, btnTabRegister;
    private LinearLayout layoutLogin, layoutRegister;

    // حقول تسجيل الدخول
    private TextInputEditText etLoginEmail, etLoginPassword;

    // حقول إنشاء الحساب
    private TextInputEditText etRegName, etRegEmail, etRegPassword, etRegPhone, etRegCity;

    // أزرار الإرسال
    private MaterialButton btnLogin, btnRegister;

    // مؤشر التحميل
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth);

        // ربط العناصر المرئية
        btnTabLogin    = findViewById(R.id.btnTabLogin);
        btnTabRegister = findViewById(R.id.btnTabRegister);
        layoutLogin    = findViewById(R.id.layoutLogin);
        layoutRegister = findViewById(R.id.layoutRegister);
        etLoginEmail   = findViewById(R.id.etLoginEmail);
        etLoginPassword = findViewById(R.id.etLoginPassword);
        etRegName      = findViewById(R.id.etRegName);
        etRegEmail     = findViewById(R.id.etRegEmail);
        etRegPassword  = findViewById(R.id.etRegPassword);
        etRegPhone     = findViewById(R.id.etRegPhone);
        etRegCity      = findViewById(R.id.etRegCity);
        btnLogin       = findViewById(R.id.btnLogin);
        btnRegister    = findViewById(R.id.btnRegister);
        progressBar    = findViewById(R.id.progressBar);

        // زر التبديل إلى تسجيل الدخول
        btnTabLogin.setOnClickListener(v -> switchToLogin());

        // زر التبديل إلى إنشاء الحساب
        btnTabRegister.setOnClickListener(v -> switchToRegister());

        // تسجيل الدخول
        btnLogin.setOnClickListener(v -> performLogin());

        // إنشاء حساب جديد
        btnRegister.setOnClickListener(v -> performRegister());
    }

    // التبديل إلى نموذج تسجيل الدخول
    private void switchToLogin() {
        layoutLogin.setVisibility(View.VISIBLE);
        layoutRegister.setVisibility(View.GONE);
        // تمييز زر تسجيل الدخول كمحدد
        btnTabLogin.setBackgroundColor(getResources().getColor(R.color.colorPrimary, null));
        btnTabLogin.setTextColor(getResources().getColor(R.color.colorWhite, null));
        btnTabRegister.setBackgroundColor(getResources().getColor(R.color.colorTransparent, null));
        btnTabRegister.setTextColor(getResources().getColor(R.color.colorTextSecondary, null));
    }

    // التبديل إلى نموذج إنشاء الحساب
    private void switchToRegister() {
        layoutLogin.setVisibility(View.GONE);
        layoutRegister.setVisibility(View.VISIBLE);
        // تمييز زر التسجيل كمحدد
        btnTabRegister.setBackgroundColor(getResources().getColor(R.color.colorPrimary, null));
        btnTabRegister.setTextColor(getResources().getColor(R.color.colorWhite, null));
        btnTabLogin.setBackgroundColor(getResources().getColor(R.color.colorTransparent, null));
        btnTabLogin.setTextColor(getResources().getColor(R.color.colorTextSecondary, null));
    }

    // تنفيذ تسجيل الدخول
    private void performLogin() {
        String email    = getText(etLoginEmail);
        String password = getText(etLoginPassword);

        // التحقق من ملء الحقول
        if (email.isEmpty() || password.isEmpty()) {
            AppDialog.showWarning(this, getString(R.string.error_fill_all));
            return;
        }

        setFormEnabled(false);
        progressBar.setVisibility(View.VISIBLE);

        AppwriteManager.login(email, password, new AppwriteCallback<String>() {
            @Override
            public void onSuccess(String userId) {
                // جلب بيانات المستخدم من قاعدة البيانات لحفظها محلياً
                AppwriteManager.getUserProfile(userId, new AppwriteCallback<com.example.forothers.models.User>() {
                    @Override
                    public void onSuccess(com.example.forothers.models.User user) {
                        progressBar.setVisibility(View.GONE);
                        setFormEnabled(true);
                        // حفظ الجلسة محلياً — إذا كان الاسم فارغاً نستخدم البريد بديلاً
                        String displayName = (user.getName() == null || user.getName().isEmpty())
                                ? email : user.getName();
                        SessionManager.saveSession(AuthActivity.this,
                                user.getId(), displayName,
                                user.getPhone(), user.getCity(), user.getEmail().isEmpty() ? email : user.getEmail());
                        // إذا كانت بيانات المستخدم كاملة نعرض ترحيب، وإلا ندخل مباشرة
                        if (!user.getName().isEmpty()) {
                            AppDialog.showWithAction(AuthActivity.this,
                                    getString(R.string.success_login),
                                    AppDialog.DialogType.SUCCESS, "دخول", () -> goToMain());
                        } else {
                            goToMain();
                        }
                    }

                    @Override
                    public void onError(String message) {
                        // هذا لن يُستدعى بعد الآن للـ 404 (يُعالَج بكائن فارغ)
                        progressBar.setVisibility(View.GONE);
                        setFormEnabled(true);
                        SessionManager.saveSession(AuthActivity.this, userId, email, "", "", email);
                        goToMain();
                    }
                });
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                setFormEnabled(true);
                AppDialog.showError(AuthActivity.this, message);
            }
        });
    }

    // تنفيذ التسجيل وإنشاء حساب جديد
    private void performRegister() {
        String name     = getText(etRegName);
        String email    = getText(etRegEmail);
        String password = getText(etRegPassword);
        String phone    = getText(etRegPhone);
        String city     = getText(etRegCity);

        // التحقق من ملء جميع الحقول
        if (name.isEmpty() || email.isEmpty() || password.isEmpty()
                || phone.isEmpty() || city.isEmpty()) {
            AppDialog.showWarning(this, getString(R.string.error_fill_all));
            return;
        }

        setFormEnabled(false);
        progressBar.setVisibility(View.VISIBLE);

        AppwriteManager.register(email, password, name, phone, city,
                new AppwriteCallback<String>() {
                    @Override
                    public void onSuccess(String userId) {
                        progressBar.setVisibility(View.GONE);
                        setFormEnabled(true);
                        // حفظ الجلسة محلياً بعد التسجيل الناجح
                        SessionManager.saveSession(AuthActivity.this, userId, name, phone, city, email);
                        AppDialog.showWithAction(AuthActivity.this,
                                getString(R.string.success_register),
                                AppDialog.DialogType.SUCCESS, "ابدأ", () -> goToMain());
                    }

                    @Override
                    public void onError(String message) {
                        progressBar.setVisibility(View.GONE);
                        setFormEnabled(true);
                        AppDialog.showError(AuthActivity.this, message);
                    }
                });
    }

    // الانتقال للشاشة الرئيسية وإغلاق شاشة المصادقة
    private void goToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }

    // تفعيل أو تعطيل النموذج أثناء العمليات
    private void setFormEnabled(boolean enabled) {
        btnLogin.setEnabled(enabled);
        btnRegister.setEnabled(enabled);
        btnTabLogin.setEnabled(enabled);
        btnTabRegister.setEnabled(enabled);
    }

    // قراءة النص من حقل الإدخال مع إزالة المسافات
    private String getText(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }
}
