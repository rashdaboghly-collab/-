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

fun friendlyArabicError(exception: Throwable): String {
    val fsError = generateSequence(exception) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    return when (fsError?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "تعذّر إتمام العملية بسبب صلاحيات الحساب. يرجى تسجيل الدخول مجدداً."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "لا يوجد اتصال بالإنترنت حالياً. تحقق من الشبكة وحاول مرة أخرى."
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            "استغرقت العملية وقتاً طويلاً. يرجى المحاولة مرة أخرى."
        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
            "تم الوصول للحد اليومي للبيانات. حاول مجدداً لاحقاً."
        else -> exception.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "حدث خطأ غير متوقع، يرجى المحاولة مرة أخرى."
    }
}
