package com.example.forothers.models;

import java.io.Serializable;

/**
 * نموذج بيانات المستخدم
 */
public class User implements Serializable {

    private String id;       // معرف المستخدم من Appwrite Auth
    private String name;     // الاسم الكامل
    private String phone;    // رقم الهاتف
    private String city;     // المدينة
    private String email;    // البريد الإلكتروني

    // مُنشئ فارغ (مطلوب لـ Appwrite)
    public User() {
    }

    // مُنشئ بجميع الحقول
    public User(String id, String name, String phone, String city, String email) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.city = city;
        this.email = email;
    }

    // ====== Getters & Setters ======

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    // أول حرف من الاسم لعرضه كـ avatar
    public String getInitial() {
        if (name != null && !name.isEmpty()) {
            return String.valueOf(name.charAt(0));
        }
        return "؟";
    }
}
