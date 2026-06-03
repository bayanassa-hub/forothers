package com.example.forothers.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import com.example.forothers.utils.AppDialog;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.forothers.DonationDetailActivity;
import com.example.forothers.R;
import com.example.forothers.adapters.DonationAdapter;
import com.example.forothers.data.AppwriteCallback;
import com.example.forothers.data.AppwriteManager;
import com.example.forothers.models.Donation;

import java.util.List;

/**
 * الصفحة الرئيسية - تعرض جميع التبرعات المتاحة في قائمة RecyclerView
 */
public class HomeFragment extends Fragment {

    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private LinearLayout layoutEmpty;
    private DonationAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // ربط العناصر المرئية
        recyclerView = view.findViewById(R.id.recyclerDonations);
        progressBar  = view.findViewById(R.id.progressBar);
        layoutEmpty  = view.findViewById(R.id.layoutEmpty);

        // إعداد RecyclerView بتخطيط عمودي
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        // إنشاء المُحوِّل مع معالج الضغط على التبرع
        adapter = new DonationAdapter(getContext(), donation -> {
            // فتح شاشة تفاصيل التبرع عند الضغط عليه
            Intent intent = new Intent(getActivity(), DonationDetailActivity.class);
            intent.putExtra("donation", donation); // تمرير كائن التبرع
            startActivity(intent);
        });
        recyclerView.setAdapter(adapter);

        // تحميل التبرعات من Appwrite
        loadDonations();
    }

    // دالة تحميل التبرعات من السحابة
    private void loadDonations() {
        // إظهار مؤشر التحميل
        progressBar.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
        layoutEmpty.setVisibility(View.GONE);

        AppwriteManager.getDonations(new AppwriteCallback<List<Donation>>() {
            @Override
            public void onSuccess(List<Donation> result) {
                // التحقق أن الـ Fragment ما زال نشطاً قبل تحديث الواجهة
                if (!isAdded() || getView() == null) return;

                progressBar.setVisibility(View.GONE);

                if (result.isEmpty()) {
                    // عرض رسالة "لا توجد تبرعات"
                    layoutEmpty.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                } else {
                    // عرض قائمة التبرعات
                    adapter.setDonations(result);
                    recyclerView.setVisibility(View.VISIBLE);
                    layoutEmpty.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);
                layoutEmpty.setVisibility(View.VISIBLE);
                AppDialog.showError(requireContext(), message);
            }
        });
    }

    // إعادة تحميل التبرعات عند العودة للصفحة
    @Override
    public void onResume() {
        super.onResume();
        loadDonations();
    }
}
