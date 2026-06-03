package com.example.forothers.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.example.forothers.R;
import com.example.forothers.data.AppwriteManager;
import com.example.forothers.models.Donation;

import java.util.ArrayList;
import java.util.List;

/**
 * مُحوِّل قائمة التبرعات لـ RecyclerView
 * يعرض كل تبرع في بطاقة جميلة مع صورته وتفاصيله
 */
public class DonationAdapter extends RecyclerView.Adapter<DonationAdapter.ViewHolder> {

    private final Context context;
    private List<Donation> donations = new ArrayList<>();
    private OnItemClickListener listener;

    // واجهة الضغط على بطاقة التبرع
    public interface OnItemClickListener {
        void onItemClick(Donation donation);
    }

    public DonationAdapter(Context context, OnItemClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    // تحديث قائمة التبرعات وإعادة رسم القائمة
    public void setDonations(List<Donation> newDonations) {
        this.donations = newDonations;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // تضخيم (inflate) تصميم عنصر التبرع
        View view = LayoutInflater.from(context).inflate(R.layout.item_donation, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Donation donation = donations.get(position);

        // عرض عنوان التبرع
        holder.tvTitle.setText(donation.getTitle());

        // عرض الفئة
        holder.tvCategory.setText("📦 " + donation.getCategory());

        // عرض المدينة
        holder.tvCity.setText("📍 " + donation.getCity());

        // عرض التاريخ (أول 10 أحرف من ISO timestamp)
        String date = donation.getCreatedAt();
        if (date != null && date.length() >= 10) {
            holder.tvDate.setText(date.substring(0, 10));
        }

        // تطبيق لون وشكل شارة الحالة
        if (donation.isAvailable()) {
            holder.tvStatus.setText("✅ متاح");
            holder.tvStatus.setTextColor(context.getResources().getColor(R.color.colorAvailable, null));
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_available);
        } else {
            holder.tvStatus.setText("❌ مأخوذ");
            holder.tvStatus.setTextColor(context.getResources().getColor(R.color.colorTaken, null));
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_taken);
        }

        // تحميل صورة التبرع باستخدام Glide
        String imageUrl = AppwriteManager.getImageUrl(donation.getImageId());
        Glide.with(context)
                .load(imageUrl)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_report_image)
                .transition(DrawableTransitionOptions.withCrossFade())
                .centerCrop()
                .into(holder.ivDonation);

        // معالجة الضغط على البطاقة
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(donation);
            }
        });
    }

    @Override
    public int getItemCount() {
        return donations.size();
    }

    // حامل العناصر المرئية لكل بطاقة تبرع
    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivDonation;
        TextView tvTitle, tvCategory, tvCity, tvDate, tvStatus;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivDonation = itemView.findViewById(R.id.ivDonation);
            tvTitle    = itemView.findViewById(R.id.tvTitle);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvCity     = itemView.findViewById(R.id.tvCity);
            tvDate     = itemView.findViewById(R.id.tvDate);
            tvStatus   = itemView.findViewById(R.id.tvStatus);
        }
    }
}
