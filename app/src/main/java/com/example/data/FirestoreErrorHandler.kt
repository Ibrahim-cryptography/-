package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?,
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun Throwable.toArabicFriendlyError(): String {
    val msg = (this.message ?: "").lowercase()
    return when {
        "permission_denied" in msg || "missing or insufficient permissions" in msg ->
            "لا تملك صلاحية تنفيذ هذا الإجراء. تأكد من تسجيل الدخول أو الانضمام للشجرة."
        "not_found" in msg ->
            "العنصر المطلوب غير موجود أو تم حذفه."
        "unavailable" in msg || "offline" in msg ->
            "لا يوجد اتصال بالإنترنت حالياً. تم حفظ التغييرات مؤقتاً للمزامنة لاحقاً."
        "quota" in msg ->
            "تم بلوغ الحد اليومي لعمليات السحابة. يرجى المحاولة غداً."
        else -> this.localizedMessage ?: "حدث خطأ غير متوقع، يرجى المحاولة مجدداً."
    }
}
