package com.example.forothers;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.bumptech.glide.Glide;
import com.example.forothers.data.AppwriteCallback;
import com.example.forothers.data.AppwriteManager;
import com.example.forothers.models.Donation;
import com.example.forothers.models.Request;
import com.example.forothers.utils.AppDialog;
import com.example.forothers.utils.SessionManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

/**
 * شاشة تفاصيل التبرع
 * - تعرض كامل معلومات التبرع
 * - تُخفي زر الاتصال وزر الطلب عن صاحب التبرع نفسه
 * - تزيد عداد المشاهدات عند فتح الشاشة من شخص آخر
 */
public class DonationDetailActivity extends BaseActivity {

    private ImageView ivDonationImage;
    private TextView tvTitle, tvCategory, tvStatus, tvCity, tvDate;
    private TextView tvDonorName, tvDonorPhone, tvDescription, tvViewCount;
    private MaterialButton btnCall, btnSendRequest, btnDelete;

    // التبرع المعروض
    private Donation donation;
    // هل المستخدم الحالي هو صاحب التبرع؟
    private boolean isOwner = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_donation_detail);

        // ربط العناصر المرئية
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        ivDonationImage = findViewById(R.id.ivDonationImage);
        tvTitle         = findViewById(R.id.tvTitle);
        tvCategory      = findViewById(R.id.tvCategory);
        tvStatus        = findViewById(R.id.tvStatus);
        tvCity          = findViewById(R.id.tvCity);
        tvDate          = findViewById(R.id.tvDate);
        tvViewCount     = findViewById(R.id.tvViewCount);
        tvDonorName     = findViewById(R.id.tvDonorName);
        tvDonorPhone    = findViewById(R.id.tvDonorPhone);
        tvDescription   = findViewById(R.id.tvDescription);
        btnCall         = findViewById(R.id.btnCall);
        btnSendRequest  = findViewById(R.id.btnSendRequest);
        btnDelete       = findViewById(R.id.btnDelete);

        // إعداد زر الرجوع
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // استلام بيانات التبرع من Intent
        donation = (Donation) getIntent().getSerializableExtra("donation");
        if (donation == null) {
            AppDialog.showError(this, "خطأ في تحميل التبرع");
            finish();
            return;
        }

        // التحقق إذا كان المستخدم الحالي هو صاحب التبرع
        String currentUserId = SessionManager.getUserId(this);
        isOwner = currentUserId.equals(donation.getUserId());

        // عرض البيانات
        displayDonation();

        // إعداد الأزرار
        setupButtons();

        // زيادة عداد المشاهدات فقط إذا لم يكن صاحب التبرع هو من يشاهده
        if (!isOwner) {
            AppwriteManager.incrementViewCount(donation.getId(), donation.getViewCount());
            // تحديث العداد المعروض محلياً فوراً دون انتظار الخادم
            updateViewCountDisplay(donation.getViewCount() + 1);
        }
    }

    // عرض بيانات التبرع على الشاشة
    private void displayDonation() {
        // تحميل الصورة بـ Glide
        String imageUrl = AppwriteManager.getImageUrl(donation.getImageId());
        Glide.with(this)
                .load(imageUrl)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_report_image)
                .centerCrop()
                .into(ivDonationImage);

        // عرض النصوص
        tvTitle.setText(donation.getTitle());
        tvCategory.setText("📦 " + donation.getCategory());
        tvCity.setText("📍 " + donation.getCity());
        tvDescription.setText(donation.getDescription());
        tvDonorName.setText("👤 " + donation.getUserName());
        tvDonorPhone.setText("📱 " + donation.getUserPhone());

        // عرض التاريخ
        String date = donation.getCreatedAt();
        if (date != null && date.length() >= 10) {
            tvDate.setText("🗓 " + date.substring(0, 10));
        }

        // عرض عدد المشاهدات الحالي
        updateViewCountDisplay(donation.getViewCount());

        // ضبط شارة الحالة
        if (donation.isAvailable()) {
            tvStatus.setText("✅ متاح");
            tvStatus.setTextColor(getResources().getColor(R.color.colorAvailable, null));
            tvStatus.setBackgroundResource(R.drawable.bg_status_available);
        } else {
            tvStatus.setText("❌ مأخوذ");
            tvStatus.setTextColor(getResources().getColor(R.color.colorTaken, null));
            tvStatus.setBackgroundResource(R.drawable.bg_status_taken);
        }

        // ====== منطق إظهار/إخفاء الأزرار حسب هوية المستخدم ======
        if (isOwner) {
            // صاحب التبرع: يرى زر الحذف فقط — لا يتصل بنفسه ولا يرسل طلباً لنفسه
            btnDelete.setVisibility(View.VISIBLE);
            btnCall.setVisibility(View.GONE);
            btnSendRequest.setVisibility(View.GONE);
        } else {
            // زائر: يرى زر الاتصال وزر إرسال طلب فقط — لا يحذف تبرع شخص آخر
            btnDelete.setVisibility(View.GONE);
            btnCall.setVisibility(View.VISIBLE);
            btnSendRequest.setVisibility(View.VISIBLE);
        }
    }

    // تحديث نص عداد المشاهدات
    private void updateViewCountDisplay(int count) {
        if (count == 0) {
            tvViewCount.setText("👁 لا توجد مشاهدات");
        } else {
            tvViewCount.setText("👁 " + count + (count == 1 ? " مشاهدة" : " مشاهدة"));
        }
    }

    // إعداد معالجات الأزرار
    private void setupButtons() {
        // زر الاتصال: يفتح تطبيق الهاتف
        btnCall.setOnClickListener(v -> {
            String phone = donation.getUserPhone();
            if (!phone.isEmpty()) {
                Intent callIntent = new Intent(Intent.ACTION_DIAL,
                        Uri.parse("tel:" + phone));
                startActivity(callIntent);
            }
        });

        // زر إرسال طلب: يعرض حوار لكتابة رسالة
        btnSendRequest.setOnClickListener(v -> showSendRequestDialog());

        // زر الحذف: يعرض حوار تأكيد
        btnDelete.setOnClickListener(v -> confirmDelete());
    }

    // عرض حوار إرسال طلب التواصل
    private void showSendRequestDialog() {
        EditText inputMessage = new EditText(this);
        inputMessage.setHint(getString(R.string.write_message));
        inputMessage.setMinLines(3);
        inputMessage.setPadding(40, 20, 40, 20);

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.send_request))
                .setView(inputMessage)
                .setPositiveButton(getString(R.string.send), (dialog, which) -> {
                    String message = inputMessage.getText().toString().trim();
                    if (message.isEmpty()) {
                        AppDialog.showWarning(DonationDetailActivity.this, "يرجى كتابة رسالة للمتبرع");
                        return;
                    }
                    sendContactRequest(message);
                })
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
    }

    // إرسال طلب التواصل إلى Appwrite
    private void sendContactRequest(String message) {
        String currentUserId   = SessionManager.getUserId(this);
        String currentUserName = SessionManager.getUserName(this);
        String currentPhone    = SessionManager.getUserPhone(this);

        Request request = new Request(
                "",
                donation.getId(),
                donation.getUserId(),
                currentUserId,
                currentUserName,
                currentPhone,
                message,
                "معلق"
        );

        btnSendRequest.setEnabled(false);

        AppwriteManager.sendRequest(request, new AppwriteCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean result) {
                btnSendRequest.setEnabled(true);
                AppDialog.showSuccess(DonationDetailActivity.this,
                        getString(R.string.success_request));
            }

            @Override
            public void onError(String msg) {
                btnSendRequest.setEnabled(true);
                AppDialog.showError(DonationDetailActivity.this, msg);
            }
        });
    }

    // تأكيد حذف التبرع
    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.delete_donation))
                .setMessage(getString(R.string.delete_confirm))
                .setPositiveButton(getString(R.string.delete), (dialog, which) -> deleteDonation())
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
    }

    // حذف التبرع من Appwrite
    private void deleteDonation() {
        btnDelete.setEnabled(false);

        AppwriteManager.deleteDonation(donation.getId(), new AppwriteCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean result) {
                AppDialog.showWithAction(DonationDetailActivity.this,
                        getString(R.string.success_deleted),
                        AppDialog.DialogType.SUCCESS, "حسناً", () -> finish());
            }

            @Override
            public void onError(String message) {
                btnDelete.setEnabled(true);
                AppDialog.showError(DonationDetailActivity.this, message);
            }
        });
    }
}
