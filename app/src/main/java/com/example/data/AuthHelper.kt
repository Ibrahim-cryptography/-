package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_PREFS_NAME = "shajara_auth_prefs"
private const val KEY_LAST_EMAIL = "last_email"

private val EMAIL_TYPOS = mapOf(
    "gmil.com" to "gmail.com",
    "gmial.com" to "gmail.com",
    "gmai.com" to "gmail.com",
    "gmail.co" to "gmail.com",
    "gmail.con" to "gmail.com",
    "gamil.com" to "gmail.com",
    "hotmal.com" to "hotmail.com",
    "hotmial.com" to "hotmail.com",
    "hotmail.co" to "hotmail.com",
    "yaho.com" to "yahoo.com",
    "yahooo.com" to "yahoo.com",
    "yahoo.co" to "yahoo.com",
    "outlok.com" to "outlook.com",
    "icloud.co" to "icloud.com",
    "icloud.con" to "icloud.com",
)

private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

data class EmailValidationResult(
    val ok: Boolean,
    val email: String = "",
    val error: String = "",
)

fun validateEmailAddress(raw: String): EmailValidationResult {
    val email = raw.trim().lowercase()
    if (email.isEmpty()) return EmailValidationResult(false, error = "الرجاء إدخال البريد الإلكتروني")
    if (email.any { it.isWhitespace() }) return EmailValidationResult(false, error = "البريد الإلكتروني لا يجب أن يحتوي على مسافات")
    if (!EMAIL_REGEX.matches(email)) {
        return EmailValidationResult(false, error = "صيغة البريد غير صحيحة (مثال: name@gmail.com)")
    }
    val parts = email.split("@")
    val domain = parts.getOrNull(1).orEmpty()
    if (domain.startsWith(".") || domain.endsWith(".") || domain.contains("..")) {
        return EmailValidationResult(false, error = "نطاق البريد الإلكتروني غير صالح")
    }
    val suggested = EMAIL_TYPOS[domain]
    if (suggested != null) {
        return EmailValidationResult(
            false,
            error = "هل تقصد ${parts[0]}@$suggested؟ تأكد من كتابة البريد بشكل صحيح.",
        )
    }
    return EmailValidationResult(true, email = email)
}

fun saveLastEmail(context: Context, email: String) {
    val clean = email.trim()
    if (clean.isEmpty()) return
    runCatching {
        context.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_EMAIL, clean)
            .apply()
    }
}

fun getLastEmail(context: Context): String {
    return runCatching {
        context.getSharedPreferences(AUTH_PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_EMAIL, "")
            .orEmpty()
    }.getOrDefault("")
}

fun needsEmailVerification(user: FirebaseUser?): Boolean {
    if (user == null) return false
    val usesPassword = user.providerData.any { it.providerId == "password" }
    return usesPassword && !user.isEmailVerified
}

fun mapFirebaseAuthError(err: Throwable?): String {
    val code = (err as? FirebaseAuthException)?.errorCode
    return when (code) {
        "ERROR_INVALID_CREDENTIAL",
        "ERROR_WRONG_PASSWORD",
        "ERROR_USER_NOT_FOUND",
        -> "البريد الإلكتروني أو كلمة المرور غير صحيحة"
        "ERROR_EMAIL_ALREADY_IN_USE" -> "هذا البريد الإلكتروني مسجل مسبقا، يمكنك تسجيل الدخول"
        "ERROR_WEAK_PASSWORD" -> "كلمة المرور يجب أن تكون 6 أحرف على الأقل"
        "ERROR_INVALID_EMAIL" -> "صيغة البريد الإلكتروني غير صحيحة"
        "ERROR_OPERATION_NOT_ALLOWED" -> "فعّل خيار Email/Password من إعدادات تسجيل الدخول في فايربيس"
        "ERROR_TOO_MANY_REQUESTS" -> "محاولات كثيرة، انتظر قليلا ثم أعد المحاولة"
        "ERROR_NETWORK_REQUEST_FAILED" -> "تحقق من اتصال الإنترنت ثم أعد المحاولة"
        else -> err?.localizedMessage ?: "تعذر إتمام العملية"
    }
}

suspend fun signInWithEmail(email: String, password: String): FirebaseUser {
    Firebase.auth.setLanguageCode("ar")
    val result = Firebase.auth.signInWithEmailAndPassword(email.trim(), password).await()
    return result.user ?: error("تعذر تسجيل الدخول")
}

suspend fun signUpWithEmail(displayName: String, email: String, password: String): FirebaseUser {
    Firebase.auth.setLanguageCode("ar")
    val result = Firebase.auth.createUserWithEmailAndPassword(email.trim(), password).await()
    val user = result.user ?: error("تعذر إنشاء الحساب")
    val cleanName = displayName.trim()
    if (cleanName.isNotEmpty()) {
        runCatching {
            val req = UserProfileChangeRequest.Builder().setDisplayName(cleanName).build()
            user.updateProfile(req).await()
        }
    }
    return user
}

suspend fun sendVerificationEmail(user: FirebaseUser? = Firebase.auth.currentUser) {
    Firebase.auth.setLanguageCode("ar")
    val target = user ?: error("لا يوجد مستخدم مسجل حاليا")
    target.sendEmailVerification().await()
}

suspend fun reloadCurrentUser(): FirebaseUser? {
    val user = Firebase.auth.currentUser ?: return null
    user.reload().await()
    return Firebase.auth.currentUser
}

suspend fun sendPasswordResetEmail(email: String) {
    Firebase.auth.setLanguageCode("ar")
    Firebase.auth.sendPasswordResetEmail(email.trim()).await()
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun resolveWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (runCatching { FirebaseApp.getApps(context).isEmpty() }.getOrDefault(true)) {
        onUnauthenticated()
        return
    }
    if (runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("تعذر تشغيل تسجيل الدخول بدون نافذة نشطة")
        return
    }
    if (runCatching { FirebaseApp.getApps(context).isEmpty() }.getOrDefault(true)) {
        onAuthError("إعدادات السحابة غير مكتملة (google-services.json)")
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
        onAuthError("إعدادات Google Sign-In غير مكتملة (default_web_client_id)")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("نوع بيانات الاعتماد غير متوقع")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "تعذر تسجيل الدخول باستخدام Google")
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                runCatching { Firebase.auth.signOut() }
                onSignOutComplete()
            }
        }
    }
}
