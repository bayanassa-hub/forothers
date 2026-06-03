package com.example.forothers.constants;

/**
 * ثوابت إعداد Appwrite للمشروع BayanDb
 * يجب إنشاء قاعدة البيانات والمجموعات في Appwrite Console قبل تشغيل التطبيق
 */
public final class AppwriteConfig {

    // معرف المشروع
    public static final String APPWRITE_PROJECT_ID = "690734e3002406dd3f95";
    // اسم المشروع
    public static final String APPWRITE_PROJECT_NAME = "BayanDb";
    // رابط الخادم
    public static final String APPWRITE_PUBLIC_ENDPOINT = "https://fra.cloud.appwrite.io/v1";

    // ====== قاعدة البيانات ======
    // أنشئ قاعدة بيانات باسم "BayanDb" ومعرف "bayandb" في Appwrite Console
    public static final String DATABASE_ID = "bayandb";

    // ====== المجموعات (Collections) ======
    // مجموعة المستخدمين - الحقول: userId, name, phone, city, email
    public static final String USERS_COLLECTION = "users";
    // مجموعة التبرعات - الحقول: userId, userName, userPhone, title, description, category, imageId, status, city
    public static final String DONATIONS_COLLECTION = "donations";
    // مجموعة الطلبات - الحقول: donationId, donorId, requesterId, requesterName, requesterPhone, message, status
    public static final String REQUESTS_COLLECTION = "requests";

    // ====== مخزن الصور ======
    // الـ bucket الموجود في المشروع (تم تحديث اسمه إلى donation-images)
    public static final String STORAGE_BUCKET_ID = "69107bf600164e91d769";

    private AppwriteConfig() {
    }
}
