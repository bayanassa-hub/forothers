package com.example.forothers.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.example.forothers.utils.AppDialog;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.forothers.AuthActivity;
import com.example.forothers.R;
import com.example.forothers.adapters.DonationAdapter;
import com.example.forothers.data.AppwriteCallback;
import com.example.forothers.data.AppwriteManager;
import com.example.forothers.models.Donation;
import com.example.forothers.utils.SessionManager;
import com.google.android.material.button.MaterialButton;

import java.util.List;

/**
 * شاشة الملف الشخصي
 * تعرض بيانات المستخدم وتبرعاته الخاصة مع إمكانية تسجيل الخروج
 */
public class ProfileFragment extends Fragment {

    private TextView tvInitial, tvName, tvCity, tvPhone, tvEmail, tvNoMyDonations;
    private RecyclerView recyclerMyDonations;
    private ProgressBar progressMyDonations;
    private MaterialButton btnLogout;
    private DonationAdapter myDonationsAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // ربط العناصر المرئية
        tvInitial           = view.findViewById(R.id.tvInitial);
        tvName              = view.findViewById(R.id.tvName);
        tvCity              = view.findViewById(R.id.tvCity);
        tvPhone             = view.findViewById(R.id.tvPhone);
        tvEmail             = view.findViewById(R.id.tvEmail);
        tvNoMyDonations     = view.findViewById(R.id.tvNoMyDonations);
        recyclerMyDonations = view.findViewById(R.id.recyclerMyDonations);
        progressMyDonations = view.findViewById(R.id.progressMyDonations);
        btnLogout           = view.findViewById(R.id.btnLogout);

        // عرض بيانات المستخدم المحفوظة محلياً
        loadUserInfo();

        // إعداد قائمة تبرعاتي
        setupMyDonationsList();

        // تحميل تبرعات المستخدم
        loadMyDonations();

        // معالجة زر تسجيل الخروج
        btnLogout.setOnClickListener(v -> confirmLogout());
    }

    // عرض بيانات المستخدم من الـ SessionManager
    private void loadUserInfo() {
        String name  = SessionManager.getUserName(requireContext());
        String city  = SessionManager.getUserCity(requireContext());
        String phone = SessionManager.getUserPhone(requireContext());
        String email = SessionManager.getUserEmail(requireContext());

        // عرض أول حرف من الاسم في الدائرة
        tvInitial.setText(name.isEmpty() ? "؟" : String.valueOf(name.charAt(0)));
        tvName.setText(name.isEmpty() ? "المستخدم" : name);
        tvCity.setText(city.isEmpty() ? "" : "📍 " + city);
        tvPhone.setText(phone.isEmpty() ? "لا يوجد رقم" : phone);
        tvEmail.setText(email.isEmpty() ? "لا يوجد بريد" : email);
    }

    // إعداد RecyclerView لتبرعات المستخدم
    private void setupMyDonationsList() {
        recyclerMyDonations.setLayoutManager(new LinearLayoutManager(getContext()));
        myDonationsAdapter = new DonationAdapter(getContext(), donation -> {
            // فتح تفاصيل التبرع عند الضغط
            Intent intent = new Intent(getActivity(),
                    com.example.forothers.DonationDetailActivity.class);
            intent.putExtra("donation", donation);
            startActivity(intent);
        });
        recyclerMyDonations.setAdapter(myDonationsAdapter);
    }

    // تحميل تبرعات المستخدم الحالي
    private void loadMyDonations() {
        String userId = SessionManager.getUserId(requireContext());
        if (userId.isEmpty()) return;

        progressMyDonations.setVisibility(View.VISIBLE);
        tvNoMyDonations.setVisibility(View.GONE);

        AppwriteManager.getMyDonations(userId, new AppwriteCallback<List<Donation>>() {
            @Override
            public void onSuccess(List<Donation> result) {
                if (!isAdded()) return;
                progressMyDonations.setVisibility(View.GONE);

                if (result.isEmpty()) {
                    tvNoMyDonations.setVisibility(View.VISIBLE);
                    recyclerMyDonations.setVisibility(View.GONE);
                } else {
                    myDonationsAdapter.setDonations(result);
                    recyclerMyDonations.setVisibility(View.VISIBLE);
                    tvNoMyDonations.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                progressMyDonations.setVisibility(View.GONE);
                AppDialog.showError(requireContext(), message);
            }
        });
    }

    // تأكيد تسجيل الخروج عبر حوار تأكيد
    private void confirmLogout() {
        new AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.logout))
                .setMessage(getString(R.string.logout_confirm))
                .setPositiveButton(getString(R.string.yes), (dialog, which) -> logout())
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
    }

    // تسجيل الخروج من Appwrite ومسح الجلسة المحلية
    private void logout() {
        AppwriteManager.logout(new AppwriteCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean result) {
                if (!isAdded()) return;
                // مسح بيانات الجلسة المحلية
                SessionManager.clearSession(requireContext());
                // الانتقال لشاشة تسجيل الدخول
                Intent intent = new Intent(getActivity(), AuthActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                AppDialog.showError(requireContext(), message);
            }
        });
    }

    // إعادة تحميل البيانات عند العودة للصفحة
    @Override
    public void onResume() {
        super.onResume();
        loadUserInfo();
        loadMyDonations();
    }
}
