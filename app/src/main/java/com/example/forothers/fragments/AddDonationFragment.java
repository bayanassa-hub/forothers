package com.example.forothers.fragments;

import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.forothers.R;
import com.example.forothers.data.AppwriteCallback;
import com.example.forothers.data.AppwriteManager;
import com.example.forothers.models.Donation;
import com.example.forothers.utils.AppDialog;
import com.example.forothers.utils.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * شاشة إضافة تبرع جديد
 * تدعم التقاط صورة بالكاميرا أو اختيارها من المعرض ورفعها إلى السحابة
 */
public class AddDonationFragment extends Fragment {

    private static final String TAG = "AddDonation";

    // عناصر الواجهة
    private FrameLayout frameImage;
    private ImageView ivPreview;
    private LinearLayout layoutImageHint;
    private TextInputEditText etTitle, etDescription, etCity, etPhone;
    private AutoCompleteTextView acCategory;
    private MaterialButton btnCamera, btnGallery, btnPublish;
    private ProgressBar progressBar;

    // URI الصورة المختارة من الكاميرا
    private Uri cameraImageUri;
    // URI الصورة المحددة (من أي مصدر)
    private Uri selectedImageUri;

    // خيط خلفي لقراءة الصورة وإرسالها دون تجميد الواجهة
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();

    // Launcher لالتقاط صورة بالكاميرا
    private ActivityResultLauncher<Uri> cameraLauncher;
    // Launcher لاختيار صورة من المعرض
    private ActivityResultLauncher<String> galleryLauncher;
    // Launcher لطلب إذن الكاميرا
    private ActivityResultLauncher<String> cameraPermissionLauncher;
    // Launcher لطلب إذن الوصول للصور
    private ActivityResultLauncher<String> storagePermissionLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        registerActivityResultLaunchers();
    }

    // تسجيل Launchers نتائج النشاط قبل إنشاء الـ View
    private void registerActivityResultLaunchers() {
        // Launcher الكاميرا: يُعيد true عند نجاح الالتقاط
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (success && cameraImageUri != null) {
                        showImagePreview(cameraImageUri);
                        selectedImageUri = cameraImageUri;
                    }
                }
        );

        // Launcher المعرض: يُعيد URI الصورة المختارة
        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        showImagePreview(uri);
                        selectedImageUri = uri;
                    }
                }
        );

        // Launcher إذن الكاميرا
        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        openCamera();
                    } else {
                        AppDialog.showWarning(requireContext(), "يرجى منح إذن الكاميرا لالتقاط صورة التبرع");
                    }
                }
        );

        // Launcher إذن الوصول للصور
        storagePermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        openGallery();
                    } else {
                        AppDialog.showWarning(requireContext(), "يرجى منح إذن الوصول للصور");
                    }
                }
        );
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_add_donation, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // ربط العناصر المرئية
        frameImage      = view.findViewById(R.id.frameImage);
        ivPreview       = view.findViewById(R.id.ivPreview);
        layoutImageHint = view.findViewById(R.id.layoutImageHint);
        etTitle         = view.findViewById(R.id.etTitle);
        etDescription   = view.findViewById(R.id.etDescription);
        acCategory      = view.findViewById(R.id.acCategory);
        etCity          = view.findViewById(R.id.etCity);
        etPhone         = view.findViewById(R.id.etPhone);
        btnCamera       = view.findViewById(R.id.btnCamera);
        btnGallery      = view.findViewById(R.id.btnGallery);
        btnPublish      = view.findViewById(R.id.btnPublish);
        progressBar     = view.findViewById(R.id.progressBar);

        setupCategoryDropdown();

        frameImage.setOnClickListener(v -> checkAndOpenCamera());
        btnCamera.setOnClickListener(v -> checkAndOpenCamera());
        btnGallery.setOnClickListener(v -> checkAndOpenGallery());
        btnPublish.setOnClickListener(v -> validateAndSubmit());
    }

    // إعداد قائمة منسدلة للفئات
    private void setupCategoryDropdown() {
        String[] categories = getResources().getStringArray(R.array.donation_categories);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                categories
        );
        acCategory.setAdapter(adapter);
    }

    // التحقق من إذن الكاميرا وفتحها
    private void checkAndOpenCamera() {
        if (ContextCompat.checkSelfPermission(requireContext(),
                android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        } else {
            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA);
        }
    }

    // التحقق من إذن المعرض وفتحه
    private void checkAndOpenGallery() {
        String permission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? android.Manifest.permission.READ_MEDIA_IMAGES
                : android.Manifest.permission.READ_EXTERNAL_STORAGE;

        if (ContextCompat.checkSelfPermission(requireContext(), permission)
                == PackageManager.PERMISSION_GRANTED) {
            openGallery();
        } else {
            storagePermissionLauncher.launch(permission);
        }
    }

    // فتح الكاميرا لالتقاط صورة جديدة
    private void openCamera() {
        try {
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            File storageDir  = requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            File imageFile   = File.createTempFile("DONATION_" + timeStamp + "_", ".jpg", storageDir);

            cameraImageUri = FileProvider.getUriForFile(
                    requireContext(),
                    requireContext().getPackageName() + ".fileprovider",
                    imageFile
            );
            cameraLauncher.launch(cameraImageUri);
        } catch (IOException e) {
            Log.e(TAG, "openCamera error", e);
            AppDialog.showError(requireContext(), "خطأ في تحضير الكاميرا: " + e.getMessage());
        }
    }

    // فتح معرض الصور
    private void openGallery() {
        galleryLauncher.launch("image/*");
    }

    // عرض الصورة المختارة في منطقة المعاينة
    private void showImagePreview(Uri uri) {
        Glide.with(this).load(uri).centerCrop().into(ivPreview);
        ivPreview.setVisibility(View.VISIBLE);
        layoutImageHint.setVisibility(View.GONE);
    }

    // التحقق من صحة البيانات ثم البدء بالرفع
    private void validateAndSubmit() {
        String title       = getTextFrom(etTitle);
        String description = getTextFrom(etDescription);
        String category    = acCategory.getText().toString().trim();
        String city        = getTextFrom(etCity);
        String phone       = getTextFrom(etPhone);

        Log.d(TAG, "validateAndSubmit: title=" + title + " image=" + selectedImageUri);

        // التحقق من اختيار صورة
        if (selectedImageUri == null) {
            AppDialog.showWarning(requireContext(), getString(R.string.error_select_image));
            return;
        }

        // التحقق من ملء جميع الحقول
        if (title.isEmpty() || description.isEmpty() || category.isEmpty()
                || city.isEmpty() || phone.isEmpty()) {
            AppDialog.showWarning(requireContext(), getString(R.string.error_fill_all));
            return;
        }

        // إظهار مؤشر التحميل وتعطيل النموذج
        setFormEnabled(false);
        progressBar.setVisibility(View.VISIBLE);

        // بناء كائن التبرع
        Donation donation = new Donation();
        donation.setUserId(SessionManager.getUserId(requireContext()));
        donation.setUserName(SessionManager.getUserName(requireContext()));
        donation.setUserPhone(phone);
        donation.setTitle(title);
        donation.setDescription(description);
        donation.setCategory(category);
        donation.setCity(city);

        // ننقل قراءة الصورة والرفع كلاهما لخيط خلفي
        // حتى لا يتجمد الـ UI أثناء قراءة الملف الكبير
        final Uri imageUri = selectedImageUri;
        ioExecutor.execute(() -> {
            try {
                Log.d(TAG, "قراءة الصورة من: " + imageUri);
                byte[] imageBytes = uriToBytes(imageUri);
                String fileName   = "donation_" + System.currentTimeMillis() + ".jpg";
                Log.d(TAG, "حجم الصورة: " + imageBytes.length + " bytes");

                // رفع التبرع عبر AppwriteManager (يُنفَّذ داخلياً على IO)
                AppwriteManager.addDonation(donation, imageBytes, fileName,
                        new AppwriteCallback<Donation>() {
                            @Override
                            public void onSuccess(Donation result) {
                                Log.d(TAG, "نجح الرفع: " + result.getId());
                                if (!isAdded() || getContext() == null) return;
                                progressBar.setVisibility(View.GONE);
                                setFormEnabled(true);
                                AppDialog.showSuccess(requireContext(),
                                        getString(R.string.success_donation));
                                clearForm();
                            }

                            @Override
                            public void onError(String message) {
                                Log.e(TAG, "فشل الرفع: " + message);
                                if (!isAdded() || getContext() == null) return;
                                progressBar.setVisibility(View.GONE);
                                setFormEnabled(true);
                                AppDialog.showError(requireContext(), message);
                            }
                        });

            } catch (IOException e) {
                Log.e(TAG, "خطأ في قراءة الصورة", e);
                if (!isAdded() || getContext() == null) return;
                requireActivity().runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    setFormEnabled(true);
                    AppDialog.showError(requireContext(),
                            "خطأ في قراءة الصورة: " + e.getMessage());
                });
            }
        });
    }

    // تحويل URI الصورة إلى مصفوفة bytes
    private byte[] uriToBytes(Uri uri) throws IOException {
        InputStream input = requireContext().getContentResolver().openInputStream(uri);
        if (input == null) throw new IOException("تعذّر فتح الصورة");
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = input.read(buffer)) != -1) {
            output.write(buffer, 0, read);
        }
        input.close();
        return output.toByteArray();
    }

    // قراءة النص من حقل الإدخال مع إزالة المسافات
    private String getTextFrom(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }

    // تفعيل أو تعطيل النموذج أثناء الإرسال
    private void setFormEnabled(boolean enabled) {
        if (!isAdded() || getView() == null) return;
        requireActivity().runOnUiThread(() -> {
            btnPublish.setEnabled(enabled);
            btnCamera.setEnabled(enabled);
            btnGallery.setEnabled(enabled);
            etTitle.setEnabled(enabled);
            etDescription.setEnabled(enabled);
            acCategory.setEnabled(enabled);
            etCity.setEnabled(enabled);
            etPhone.setEnabled(enabled);
        });
    }

    // مسح النموذج بعد النشر الناجح
    private void clearForm() {
        if (!isAdded() || getView() == null) return;
        requireActivity().runOnUiThread(() -> {
            etTitle.setText("");
            etDescription.setText("");
            acCategory.setText("");
            etCity.setText("");
            etPhone.setText("");
            selectedImageUri = null;
            cameraImageUri   = null;
            ivPreview.setVisibility(View.GONE);
            layoutImageHint.setVisibility(View.VISIBLE);
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        // إيقاف الخيط الخلفي عند تدمير الـ Fragment
        ioExecutor.shutdownNow();
    }
}
