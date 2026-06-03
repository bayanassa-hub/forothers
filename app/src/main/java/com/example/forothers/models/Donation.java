package com.example.forothers.models;

import java.io.Serializable;

/**
 * نموذج بيانات التبرع
 */
public class Donation implements Serializable {

    private String id;           // معرف المستند في Appwrite
    private String userId;       // معرف المتبرع
    private String userName;     // اسم المتبرع
    private String userPhone;    // هاتف المتبرع للتواصل
    private String title;        // عنوان التبرع
    private String description;  // وصف تفصيلي
    private String category;     // الفئة (ملابس، أثاث، إلخ)
    private String imageId;      // معرف الصورة في Appwrite Storage
    private String status;       // الحالة: متاح أو مأخوذ
    private String city;         // المدينة
    private String createdAt;    // تاريخ الإنشاء
    private int viewCount;       // عدد مرات المشاهدة

    // مُنشئ فارغ
    public Donation() {
    }

    // مُنشئ بجميع الحقول
    public Donation(String id, String userId, String userName, String userPhone,
                    String title, String description, String category,
                    String imageId, String status, String city, String createdAt) {
        this.id = id;
        this.userId = userId;
        this.userName = userName;
        this.userPhone = userPhone;
        this.title = title;
        this.description = description;
        this.category = category;
        this.imageId = imageId;
        this.status = status;
        this.city = city;
        this.createdAt = createdAt;
        this.viewCount = 0;
    }

    // ====== Getters & Setters ======

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getUserPhone() { return userPhone; }
    public void setUserPhone(String userPhone) { this.userPhone = userPhone; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getImageId() { return imageId; }
    public void setImageId(String imageId) { this.imageId = imageId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public int getViewCount() { return viewCount; }
    public void setViewCount(int viewCount) { this.viewCount = viewCount; }

    // التحقق من أن التبرع متاح
    public boolean isAvailable() {
        return "متاح".equals(status);
    }
}
