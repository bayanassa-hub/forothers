package com.example.forothers.utils;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.forothers.R;

/**
 * مساعد لعرض رسائل وسط الشاشة بدلاً من Toast أو Snackbar
 * يدعم: رسائل النجاح، الخطأ، والتحميل
 */
public class AppDialog {

    // ====== رسالة النجاح (خضراء) ======
    public static void showSuccess(Context context, String message) {
        show(context, message, DialogType.SUCCESS, null);
    }

    // ====== رسالة الخطأ (حمراء) ======
    public static void showError(Context context, String message) {
        show(context, message, DialogType.ERROR, null);
    }

    // ====== رسالة تحذير / تنبيه (برتقالية) ======
    public static void showWarning(Context context, String message) {
        show(context, message, DialogType.WARNING, null);
    }

    // ====== رسالة بزر تأكيد مخصص ======
    public static void showWithAction(Context context, String message,
                                      DialogType type, String btnLabel,
                                      Runnable onConfirm) {
        show(context, message, type, onConfirm == null ? null : new ActionInfo(btnLabel, onConfirm));
    }

    // --- دالة البناء الداخلية ---
    private static void show(Context context, String message,
                             DialogType type, ActionInfo action) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        // نضع layout وسط الشاشة
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_message, null);
        dialog.setContentView(view);

        // خلفية شفافة حتى تظهر زوايا الـ Card
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            // حجم الـ dialog
            WindowManager.LayoutParams params = dialog.getWindow().getAttributes();
            params.width  = (int) (context.getResources().getDisplayMetrics().widthPixels * 0.85f);
            params.height = WindowManager.LayoutParams.WRAP_CONTENT;
            params.gravity = Gravity.CENTER;
            dialog.getWindow().setAttributes(params);
        }

        // الأيقونة والرسالة
        ImageView ivIcon   = view.findViewById(R.id.dlg_icon);
        TextView  tvMsg    = view.findViewById(R.id.dlg_message);
        Button    btnClose = view.findViewById(R.id.dlg_btn_close);
        Button    btnAct   = view.findViewById(R.id.dlg_btn_action);

        tvMsg.setText(message);

        switch (type) {
            case SUCCESS:
                ivIcon.setImageResource(R.drawable.ic_dlg_success);
                ivIcon.setColorFilter(context.getResources().getColor(R.color.colorPrimary, null));
                btnClose.setTextColor(context.getResources().getColor(R.color.colorPrimary, null));
                break;
            case ERROR:
                ivIcon.setImageResource(R.drawable.ic_dlg_error);
                ivIcon.setColorFilter(Color.parseColor("#C62828"));
                btnClose.setTextColor(Color.parseColor("#C62828"));
                break;
            case WARNING:
                ivIcon.setImageResource(R.drawable.ic_dlg_warning);
                ivIcon.setColorFilter(Color.parseColor("#F57C00"));
                btnClose.setTextColor(Color.parseColor("#F57C00"));
                break;
        }

        // زر الإغلاق دائماً موجود
        btnClose.setOnClickListener(v -> dialog.dismiss());

        // زر الإجراء الاختياري
        if (action != null) {
            btnAct.setVisibility(View.VISIBLE);
            btnAct.setText(action.label);
            btnAct.setOnClickListener(v -> {
                dialog.dismiss();
                action.runnable.run();
            });
        } else {
            btnAct.setVisibility(View.GONE);
        }

        dialog.show();
    }

    // أنواع الرسائل
    public enum DialogType {
        SUCCESS, ERROR, WARNING
    }

    // معلومات الزر الإضافي
    private static class ActionInfo {
        final String label;
        final Runnable runnable;
        ActionInfo(String label, Runnable runnable) {
            this.label    = label;
            this.runnable = runnable;
        }
    }
}
