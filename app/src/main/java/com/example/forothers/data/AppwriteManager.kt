package com.example.forothers.data

import android.content.Context
import com.example.forothers.constants.AppwriteConfig
import com.example.forothers.models.Donation
import com.example.forothers.models.Request
import com.example.forothers.models.User
import io.appwrite.Client
import io.appwrite.ID
import io.appwrite.Permission
import io.appwrite.Query
import io.appwrite.Role
import io.appwrite.exceptions.AppwriteException
import io.appwrite.models.InputFile
import io.appwrite.services.Account
import io.appwrite.services.Databases
import io.appwrite.services.Storage
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ====== واجهة نتائج العمليات ======
// تُستخدم من Java للتعامل مع نتائج عمليات Appwrite
interface AppwriteCallback<T> {
    fun onSuccess(result: T)
    fun onError(message: String)
}

/**
 * مدير Appwrite - نقطة الوصول الوحيدة لجميع عمليات السحابة
 * يتضمن: المصادقة، قاعدة البيانات، وتخزين الصور
 */
object AppwriteManager {

    // نطاق التنفيذ غير المتزامن (يعمل على خيط الـ IO)
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private lateinit var client: Client
    private lateinit var account: Account
    private lateinit var databases: Databases
    private lateinit var storage: Storage

    // تهيئة الاتصال بـ Appwrite - يُستدعى مرة واحدة عند بدء التطبيق
    @JvmStatic
    fun init(context: Context) {
        client = Client(context.applicationContext)
            .setProject(AppwriteConfig.APPWRITE_PROJECT_ID)
            .setEndpoint(AppwriteConfig.APPWRITE_PUBLIC_ENDPOINT)
        account = Account(client)
        databases = Databases(client)
        storage = Storage(client)
    }

    // ============================
    // ====== المصادقة (Auth) ======
    // ============================

    // تسجيل مستخدم جديد وحفظ بياناته
    @JvmStatic
    fun register(email: String, password: String, name: String,
                 phone: String, city: String, callback: AppwriteCallback<String>) {
        scope.launch {
            try {
                // إنشاء الحساب في Appwrite Auth
                val user = account.create(
                    userId = ID.unique(),
                    email = email,
                    password = password,
                    name = name
                )
                // تسجيل الدخول تلقائياً بعد إنشاء الحساب
                account.createEmailPasswordSession(email, password)

                // حفظ بيانات المستخدم الإضافية في قاعدة البيانات
                val userObj = User(user.id, name, phone, city, email)
                try {
                    saveUserProfileInternal(userObj)
                } catch (_: Exception) { /* يُتجاهل إذا فشل الحفظ الجانبي */ }

                withContext(Dispatchers.Main) { callback.onSuccess(user.id) }
            } catch (e: AppwriteException) {
                withContext(Dispatchers.Main) { callback.onError(translateError(e)) }
            }
        }
    }

    // تسجيل الدخول بالبريد وكلمة المرور
    @JvmStatic
    fun login(email: String, password: String, callback: AppwriteCallback<String>) {
        scope.launch {
            try {
                val session = account.createEmailPasswordSession(email, password)
                withContext(Dispatchers.Main) { callback.onSuccess(session.userId) }
            } catch (e: AppwriteException) {
                withContext(Dispatchers.Main) { callback.onError(translateError(e)) }
            }
        }
    }

    // تسجيل الخروج وحذف الجلسة الحالية
    @JvmStatic
    fun logout(callback: AppwriteCallback<Boolean>) {
        scope.launch {
            try {
                account.deleteSession("current")
                withContext(Dispatchers.Main) { callback.onSuccess(true) }
            } catch (e: AppwriteException) {
                withContext(Dispatchers.Main) { callback.onError(translateError(e)) }
            }
        }
    }

    // التحقق من وجود جلسة نشطة (هل المستخدم مسجل دخول؟)
    @JvmStatic
    fun checkSession(callback: AppwriteCallback<String>) {
        scope.launch {
            try {
                val user = account.get()
                withContext(Dispatchers.Main) { callback.onSuccess(user.id) }
            } catch (e: AppwriteException) {
                withContext(Dispatchers.Main) { callback.onError("غير مسجل دخول") }
            }
        }
    }

    // ===================================
    // ====== المستخدمون (Users) ======
    // ===================================

    // حفظ بيانات المستخدم في مجموعة users
    @JvmStatic
    fun saveUserProfile(user: User, callback: AppwriteCallback<Boolean>) {
        scope.launch {
            try {
                saveUserProfileInternal(user)
                withContext(Dispatchers.Main) { callback.onSuccess(true) }
            } catch (e: AppwriteException) {
                withContext(Dispatchers.Main) { callback.onError(translateError(e)) }
            }
        }
    }

    // دالة داخلية لحفظ بيانات المستخدم (بدون callback)
    private suspend fun saveUserProfileInternal(user: User) {
        val data = mapOf(
            "userId" to user.id,
            "name" to user.name,
            "phone" to user.phone,
            "city" to user.city,
            "email" to user.email
        )
        databases.createDocument(
            databaseId = AppwriteConfig.DATABASE_ID,
            collectionId = AppwriteConfig.USERS_COLLECTION,
            documentId = user.id,
            data = data,
            permissions = listOf(
                Permission.read(Role.any()),
                Permission.update(Role.user(user.id)),
                Permission.delete(Role.user(user.id))
            )
        )
    }

    // جلب بيانات مستخدم بواسطة معرفه
    // إذا لم تُوجد الوثيقة (404) نُعيد كائن فارغ بدلاً من خطأ،
    // لأن المستخدم قد يكون سجّل للتو ولم تُحفظ بياناته بعد
    @JvmStatic
    fun getUserProfile(userId: String, callback: AppwriteCallback<User>) {
        scope.launch {
            try {
                val doc = databases.getDocument(
                    databaseId = AppwriteConfig.DATABASE_ID,
                    collectionId = AppwriteConfig.USERS_COLLECTION,
                    documentId = userId
                )
                val d = doc.data
                val user = User(
                    doc.id,
                    d["name"] as? String ?: "",
                    d["phone"] as? String ?: "",
                    d["city"] as? String ?: "",
                    d["email"] as? String ?: ""
                )
                withContext(Dispatchers.Main) { callback.onSuccess(user) }
            } catch (e: AppwriteException) {
                if (e.code == 404) {
                    // البيانات غير موجودة في قاعدة البيانات بعد — نُعيد كائناً فارغاً بصمت
                    val emptyUser = User(userId, "", "", "", "")
                    withContext(Dispatchers.Main) { callback.onSuccess(emptyUser) }
                } else {
                    withContext(Dispatchers.Main) { callback.onError(translateError(e)) }
                }
            }
        }
    }

    // ===================================
    // ====== التبرعات (Donations) ======
    // ===================================

    // إضافة تبرع جديد مع رفع صورته إلى السحابة
    @JvmStatic
    fun addDonation(donation: Donation, imageBytes: ByteArray,
                    fileName: String, callback: AppwriteCallback<Donation>) {
        scope.launch {
            try {
                // الخطوة 1: رفع الصورة إلى Appwrite Storage
                Log.d("AppwriteManager", "جارٍ رفع الصورة إلى bucket: ${AppwriteConfig.STORAGE_BUCKET_ID}")
                val uploadedFile = try {
                    storage.createFile(
                        bucketId = AppwriteConfig.STORAGE_BUCKET_ID,
                        fileId = ID.unique(),
                        file = InputFile.fromBytes(imageBytes, fileName, "image/jpeg"),
                        permissions = listOf(Permission.read(Role.any()))
                    )
                } catch (e: AppwriteException) {
                    Log.e("AppwriteManager", "فشل رفع الصورة — code=${e.code} type=${e.type} msg=${e.message}")
                    withContext(Dispatchers.Main) { callback.onError(translateError(e)) }
                    return@launch
                }
                Log.d("AppwriteManager", "تم رفع الصورة: ${uploadedFile.id}")

                // الخطوة 2: حفظ بيانات التبرع مع معرف الصورة
                Log.d("AppwriteManager", "جارٍ حفظ التبرع في DB: ${AppwriteConfig.DATABASE_ID}/${AppwriteConfig.DONATIONS_COLLECTION}")
                val data = mapOf<String, Any>(
                    "userId" to donation.userId,
                    "userName" to donation.userName,
                    "userPhone" to donation.userPhone,
                    "title" to donation.title,
                    "description" to donation.description,
                    "category" to donation.category,
                    "imageId" to uploadedFile.id,
                    "status" to "متاح",
                    "city" to donation.city
                )
                val doc = databases.createDocument(
                    databaseId = AppwriteConfig.DATABASE_ID,
                    collectionId = AppwriteConfig.DONATIONS_COLLECTION,
                    documentId = ID.unique(),
                    data = data,
                    permissions = listOf(
                        Permission.read(Role.any()),
                        Permission.update(Role.user(donation.userId)),
                        Permission.delete(Role.user(donation.userId))
                    )
                )

                // تحديث الكائن بالبيانات المُعادة من Appwrite
                donation.id = doc.id
                donation.imageId = uploadedFile.id
                donation.status = "متاح"
                donation.createdAt = doc.createdAt

                Log.d("AppwriteManager", "تم حفظ التبرع: ${doc.id}")
                withContext(Dispatchers.Main) { callback.onSuccess(donation) }
            } catch (e: AppwriteException) {
                Log.e("AppwriteManager", "خطأ عام في addDonation — code=${e.code} type=${e.type} msg=${e.message}")
                withContext(Dispatchers.Main) { callback.onError(translateError(e)) }
            }
        }
    }

    // جلب جميع التبرعات مرتبة من الأحدث للأقدم
    @JvmStatic
    fun getDonations(callback: AppwriteCallback<List<Donation>>) {
        scope.launch {
            try {
                val result = databases.listDocuments(
                    databaseId = AppwriteConfig.DATABASE_ID,
                    collectionId = AppwriteConfig.DONATIONS_COLLECTION,
                    queries = listOf(Query.orderDesc("\$createdAt"), Query.limit(50))
                )
                val donations = result.documents.map { documentToDonation(it) }
                withContext(Dispatchers.Main) { callback.onSuccess(donations) }
            } catch (e: AppwriteException) {
                withContext(Dispatchers.Main) { callback.onError(translateError(e)) }
            }
        }
    }

    // جلب تبرعات مستخدم معين فقط
    @JvmStatic
    fun getMyDonations(userId: String, callback: AppwriteCallback<List<Donation>>) {
        scope.launch {
            try {
                val result = databases.listDocuments(
                    databaseId = AppwriteConfig.DATABASE_ID,
                    collectionId = AppwriteConfig.DONATIONS_COLLECTION,
                    queries = listOf(
                        Query.equal("userId", listOf(userId)),
                        Query.orderDesc("\$createdAt")
                    )
                )
                val donations = result.documents.map { documentToDonation(it) }
                withContext(Dispatchers.Main) { callback.onSuccess(donations) }
            } catch (e: AppwriteException) {
                withContext(Dispatchers.Main) { callback.onError(translateError(e)) }
            }
        }
    }

    // حذف تبرع بواسطة معرفه
    @JvmStatic
    fun deleteDonation(donationId: String, callback: AppwriteCallback<Boolean>) {
        scope.launch {
            try {
                databases.deleteDocument(
                    databaseId = AppwriteConfig.DATABASE_ID,
                    collectionId = AppwriteConfig.DONATIONS_COLLECTION,
                    documentId = donationId
                )
                withContext(Dispatchers.Main) { callback.onSuccess(true) }
            } catch (e: AppwriteException) {
                withContext(Dispatchers.Main) { callback.onError(translateError(e)) }
            }
        }
    }

    // ===================================
    // ====== الطلبات (Requests) ======
    // ===================================

    // إرسال طلب تواصل للمتبرع
    @JvmStatic
    fun sendRequest(request: Request, callback: AppwriteCallback<Boolean>) {
        scope.launch {
            try {
                val data = mapOf(
                    "donationId" to request.donationId,
                    "donorId" to request.donorId,
                    "requesterId" to request.requesterId,
                    "requesterName" to request.requesterName,
                    "requesterPhone" to request.requesterPhone,
                    "message" to request.message,
                    "status" to "معلق"
                )
                databases.createDocument(
                    databaseId = AppwriteConfig.DATABASE_ID,
                    collectionId = AppwriteConfig.REQUESTS_COLLECTION,
                    documentId = ID.unique(),
                    data = data,
                    permissions = listOf(
                        Permission.read(Role.user(request.donorId)),
                        Permission.read(Role.user(request.requesterId)),
                        Permission.delete(Role.user(request.requesterId))
                    )
                )
                withContext(Dispatchers.Main) { callback.onSuccess(true) }
            } catch (e: AppwriteException) {
                withContext(Dispatchers.Main) { callback.onError(translateError(e)) }
            }
        }
    }

    // ===================================
    // ====== التخزين (Storage) ======
    // ===================================

    // بناء رابط عرض الصورة مباشرة (بدون استدعاء API)
    @JvmStatic
    fun getImageUrl(fileId: String): String {
        return "${AppwriteConfig.APPWRITE_PUBLIC_ENDPOINT}/storage/buckets/" +
                "${AppwriteConfig.STORAGE_BUCKET_ID}/files/$fileId/view" +
                "?project=${AppwriteConfig.APPWRITE_PROJECT_ID}"
    }

    // ===================================
    // ====== دوال مساعدة خاصة ======
    // ===================================

    // تحويل وثيقة Appwrite إلى كائن Donation
    private fun documentToDonation(doc: io.appwrite.models.Document<Map<String, Any>>): Donation {
        val d = doc.data
        val donation = Donation(
            doc.id,
            d["userId"] as? String ?: "",
            d["userName"] as? String ?: "",
            d["userPhone"] as? String ?: "",
            d["title"] as? String ?: "",
            d["description"] as? String ?: "",
            d["category"] as? String ?: "",
            d["imageId"] as? String ?: "",
            d["status"] as? String ?: "متاح",
            d["city"] as? String ?: "",
            doc.createdAt
        )
        // قراءة عدد المشاهدات — قد يكون Int أو Long حسب Appwrite
        donation.viewCount = when (val v = d["viewCount"]) {
            is Int  -> v
            is Long -> v.toInt()
            else    -> 0
        }
        return donation
    }

    // زيادة عدد مشاهدات التبرع بمقدار 1
    // يُستدعى عند فتح شاشة التفاصيل من شخص آخر غير صاحب التبرع
    @JvmStatic
    fun incrementViewCount(donationId: String, currentCount: Int) {
        scope.launch {
            try {
                databases.updateDocument(
                    databaseId   = AppwriteConfig.DATABASE_ID,
                    collectionId = AppwriteConfig.DONATIONS_COLLECTION,
                    documentId   = donationId,
                    data         = mapOf("viewCount" to (currentCount + 1))
                )
                Log.d("AppwriteManager", "تم تحديث عدد المشاهدات: ${currentCount + 1}")
            } catch (e: AppwriteException) {
                Log.e("AppwriteManager", "فشل تحديث المشاهدات: ${e.message}")
            }
        }
    }

    // ترجمة رسائل خطأ Appwrite إلى العربية مع سياق أوضح
    private fun translateError(e: AppwriteException): String {
        val msg = e.message ?: ""
        val type = e.type ?: ""
        return when {
            msg.contains("Invalid email") ->
                "البريد الإلكتروني غير صالح"
            msg.contains("password") && msg.contains("least") ->
                "كلمة المرور يجب أن تكون 8 أحرف على الأقل"
            msg.contains("already") || e.code == 409 ->
                "الحساب موجود مسبقاً، جرّب تسجيل الدخول"
            msg.contains("Invalid credentials") ->
                "البريد أو كلمة المرور غير صحيحة"
            e.code == 401 && msg.contains("No permissions") ->
                "ليس لديك صلاحية لإجراء هذه العملية"
            msg.contains("missing scope") || type.contains("unauthorized") || e.code == 401 ->
                "يرجى تسجيل الدخول أولاً"
            // 404 في سياق Storage = الـ bucket غير موجود
            (e.code == 404) && (msg.contains("bucket") || msg.contains("storage")) ->
                "مخزن الصور غير موجود — يرجى إنشاء bucket باسم \"donation-images\" في Appwrite Console"
            // 404 قاعدة البيانات غير موجودة
            (e.code == 404) && (msg.contains("database") || type.contains("database_not_found")) ->
                "⚠️ قاعدة البيانات \"bayandb\" غير موجودة\nيرجى إنشاؤها من Appwrite Console ثم إضافة مجموعات: users، donations، requests"
            // 404 مجموعة غير موجودة
            (e.code == 404) && (msg.contains("collection") || type.contains("collection_not_found")) ->
                "⚠️ المجموعة غير موجودة في قاعدة البيانات\nيرجى إنشاء مجموعات: users، donations، requests في Appwrite Console"
            // 404 bucket غير موجود
            (e.code == 404) && (msg.contains("bucket") || msg.contains("storage")) ->
                "⚠️ مخزن الصور غير موجود\nيرجى التحقق من إعداد Storage في Appwrite Console"
            // 404 عام
            e.code == 404 ->
                "⚠️ العنصر غير موجود (404) — تأكد من إعداد Appwrite Console"
            msg.contains("network") || msg.contains("Unable to resolve") ||
            msg.contains("timeout") || msg.contains("SocketTimeout") ->
                "تعذّر الاتصال بالإنترنت، تحقق من الشبكة"
            else -> if (msg.isNotEmpty()) msg else "حدث خطأ غير متوقع (${e.code})"
        }
    }
}
