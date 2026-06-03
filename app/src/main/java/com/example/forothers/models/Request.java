package com.example.forothers.models;

import java.io.Serializable;

/**
 * نموذج بيانات طلب التواصل
 * يُستخدم عندما يريد شخص التواصل مع المتبرع للحصول على شيء
 */
public class Request implements Serializable {

    private String id;               // معرف الطلب
    private String donationId;       // معرف التبرع المطلوب
    private String donorId;          // معرف المتبرع (صاحب الشيء)
    private String requesterId;      // معرف الشخص الطالب
    private String requesterName;    // اسم الشخص الطالب
    private String requesterPhone;   // هاتف الشخص الطالب
    private String message;          // رسالة الطلب
    private String status;           // الحالة: معلق، مقبول، مرفوض

    // مُنشئ فارغ
    public Request() {
    }

    // مُنشئ بجميع الحقول
    public Request(String id, String donationId, String donorId,
                   String requesterId, String requesterName,
                   String requesterPhone, String message, String status) {
        this.id = id;
        this.donationId = donationId;
        this.donorId = donorId;
        this.requesterId = requesterId;
        this.requesterName = requesterName;
        this.requesterPhone = requesterPhone;
        this.message = message;
        this.status = status;
    }

    // ====== Getters & Setters ======

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDonationId() { return donationId; }
    public void setDonationId(String donationId) { this.donationId = donationId; }

    public String getDonorId() { return donorId; }
    public void setDonorId(String donorId) { this.donorId = donorId; }

    public String getRequesterId() { return requesterId; }
    public void setRequesterId(String requesterId) { this.requesterId = requesterId; }

    public String getRequesterName() { return requesterName; }
    public void setRequesterName(String requesterName) { this.requesterName = requesterName; }

    public String getRequesterPhone() { return requesterPhone; }
    public void setRequesterPhone(String requesterPhone) { this.requesterPhone = requesterPhone; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
