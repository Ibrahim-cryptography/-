package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.data.attemptAutoSignIn
import com.example.data.getLastEmail
import com.example.data.mapFirebaseAuthError
import com.example.data.onGoogleSignInClicked
import com.example.data.reloadCurrentUser
import com.example.data.saveLastEmail
import com.example.data.sendPasswordResetEmail
import com.example.data.sendVerificationEmail
import com.example.data.signInWithEmail
import com.example.data.signUpWithEmail
import com.example.data.validateEmailAddress
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.AntiqueGoldSoft
import com.example.ui.theme.NightNavy
import com.example.ui.theme.NightNavyDeep
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSignup by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(getLastEmail(context)) }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isEmailLoading by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var showForgotDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope,
        )
    }

    val isBusy = isEmailLoading || isGoogleLoading

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AuthHeroHeader(
                title = "شجرة",
                subtitle = "احفظ أنساب عائلتك وتاريخها في مكان واحد أنيق وآمن",
            )

            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Segmented tabs: Login / Sign up
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AuthTabButton(
                                label = "تسجيل الدخول",
                                selected = !isSignup,
                                modifier = Modifier.weight(1f).testTag("auth_tab_login"),
                                onClick = {
                                    isSignup = false
                                    errorMessage = null
                                    infoMessage = null
                                },
                            )
                            AuthTabButton(
                                label = "إنشاء حساب",
                                selected = isSignup,
                                modifier = Modifier.weight(1f).testTag("auth_tab_signup"),
                                onClick = {
                                    isSignup = true
                                    errorMessage = null
                                    infoMessage = null
                                },
                            )
                        }

                        if (isSignup) {
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text("الاسم الكامل") },
                                placeholder = { Text("مثال: إبراهيم محمد") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("auth_name_input"),
                                shape = RoundedCornerShape(14.dp),
                            )
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("البريد الإلكتروني") },
                                placeholder = { Text("name@gmail.com") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth().testTag("auth_email_input"),
                                shape = RoundedCornerShape(14.dp),
                            )
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("كلمة المرور") },
                                placeholder = { Text(if (isSignup) "6 أحرف على الأقل" else "••••••••") },
                                singleLine = true,
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    IconButton(
                                        onClick = { showPassword = !showPassword },
                                        modifier = Modifier.testTag("auth_password_toggle"),
                                    ) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = if (showPassword) "إخفاء كلمة المرور" else "إظهار كلمة المرور",
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("auth_password_input"),
                                shape = RoundedCornerShape(14.dp),
                            )
                        }

                        if (!isSignup) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                TextButton(
                                    onClick = { showForgotDialog = true },
                                    modifier = Modifier.align(Alignment.CenterEnd).testTag("auth_forgot_button"),
                                ) {
                                    Text(
                                        text = "نسيت كلمة المرور؟",
                                        color = AntiqueGold,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        }

                        if (errorMessage != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(10.dp),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        if (infoMessage != null) {
                            Surface(
                                color = AntiqueGoldSoft,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = infoMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NightNavy,
                                    modifier = Modifier.padding(10.dp),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        Button(
                            onClick = {
                                errorMessage = null
                                infoMessage = null
                                val cleanName = fullName.trim()
                                if (isSignup && cleanName.isEmpty()) {
                                    errorMessage = "الرجاء إدخال الاسم الكامل"
                                    return@Button
                                }
                                val emailCheck = validateEmailAddress(email)
                                if (!emailCheck.ok) {
                                    errorMessage = emailCheck.error
                                    return@Button
                                }
                                if (password.length < 6) {
                                    errorMessage = "كلمة المرور يجب أن تكون 6 أحرف على الأقل"
                                    return@Button
                                }
                                saveLastEmail(context, emailCheck.email)
                                isEmailLoading = true
                                scope.launch {
                                    try {
                                        if (isSignup) {
                                            val newUser = signUpWithEmail(cleanName, emailCheck.email, password)
                                            runCatching { sendVerificationEmail(newUser) }
                                                .onFailure { mailErr ->
                                                    infoMessage = "أُنشئ الحساب، لكن تعذر إرسال رابط التفعيل: ${mapFirebaseAuthError(mailErr)}"
                                                }
                                        } else {
                                            signInWithEmail(emailCheck.email, password)
                                        }
                                        isEmailLoading = false
                                        onAuthSuccess()
                                    } catch (err: Exception) {
                                        isEmailLoading = false
                                        errorMessage = mapFirebaseAuthError(err)
                                    }
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("email_auth_submit_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                        ) {
                            if (isEmailLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = PureWhite,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text(
                                    text = if (isSignup) "إنشاء حساب جديد" else "دخول بالبريد الإلكتروني",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f))
                            Text(
                                text = "أو",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f))
                        }

                        OutlinedButton(
                            onClick = {
                                errorMessage = null
                                infoMessage = null
                                isGoogleLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isGoogleLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isGoogleLoading = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        isGoogleLoading = false
                                    },
                                )
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("google_sign_in_button"),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            if (isGoogleLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text(
                                    text = "المتابعة بحساب جوجل",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                AuthFeatureRow(
                    icon = Icons.Filled.CloudDone,
                    title = "نسخ احتياطي سحابي فوري",
                    subtitle = "تحفظ بياناتك تلقائياً في السحابة مع إمكانية التصدير والاستعادة في أي وقت.",
                )
                AuthFeatureRow(
                    icon = Icons.Filled.GroupAdd,
                    title = "دعوة ومشاركة العائلة",
                    subtitle = "أرسل رمز دعوة لأقاربك للانضمام والمساهمة في بناء الشجرة ونشر الأخبار.",
                )
                AuthFeatureRow(
                    icon = Icons.Filled.AccountTree,
                    title = "سعة لمئات الأفراد دون قيود",
                    subtitle = "تصفح الأنساب والفروع الكبيرة بسلاسة مع بحث فوري وإحصاءات شاملة.",
                )

                Text(
                    text = "تُسجَّل بيانات شجرتك بأمان وخصوصية تامة ولا يطّلع عليها إلا من تدعوه من أفراد عائلتك.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                )
            }
        }
    }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            initialEmail = email,
            onDismiss = { showForgotDialog = false },
        )
    }
}

@Composable
fun VerifyEmailScreen(
    email: String,
    onVerified: () -> Unit,
    onSignOut: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var resending by remember { mutableStateOf(false) }
    var cooldown by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(cooldown) {
        if (cooldown > 0) {
            delay(1000)
            cooldown--
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AuthHeroHeader(
                title = "تأكيد البريد",
                subtitle = "تحقق من بريدك الإلكتروني لتفعيل حسابك والدخول إلى شجرة",
            )

            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(AntiqueGoldSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MarkEmailRead,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Text(
                            text = "اضغط على رابط التفعيل في رسالتك",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "أرسلنا رابط تحقق (وليس رمزا رقميا) إلى هذا البريد:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = email,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                        Text(
                            text = "إذا لم تجد الرسالة في الوارد، افتح مجلد الرسائل غير المرغوب فيها (Spam) أو أعد الإرسال.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )

                        if (errorMessage != null) {
                            Text(
                                text = errorMessage.orEmpty(),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                            )
                        }
                        if (infoMessage != null) {
                            Text(
                                text = infoMessage.orEmpty(),
                                color = AntiqueGold,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                            )
                        }

                        Button(
                            onClick = {
                                errorMessage = null
                                infoMessage = null
                                checking = true
                                scope.launch {
                                    try {
                                        val refreshed = reloadCurrentUser()
                                        if (refreshed?.isEmailVerified == true) {
                                            onVerified()
                                        } else {
                                            errorMessage = "لم يتم تفعيل البريد بعد. افتح الرسالة واضغط على رابط التفعيل أولا."
                                        }
                                    } catch (err: Exception) {
                                        errorMessage = mapFirebaseAuthError(err)
                                    } finally {
                                        checking = false
                                    }
                                }
                            },
                            enabled = !checking,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("verify_check_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                        ) {
                            if (checking) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                            } else {
                                Text("لقد فعّلت البريد، تحقق الآن", color = PureWhite, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                errorMessage = null
                                infoMessage = null
                                resending = true
                                scope.launch {
                                    try {
                                        sendVerificationEmail()
                                        infoMessage = "تم إعادة إرسال رابط التفعيل إلى بريدك"
                                        cooldown = 30
                                    } catch (err: Exception) {
                                        errorMessage = mapFirebaseAuthError(err)
                                    } finally {
                                        resending = false
                                    }
                                }
                            },
                            enabled = !resending && cooldown == 0,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("verify_resend_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(
                                text = if (cooldown > 0) "إعادة الإرسال بعد $cooldown ثانية" else "إعادة إرسال رابط التحقق",
                            )
                        }

                        TextButton(
                            onClick = onSignOut,
                            modifier = Modifier.fillMaxWidth().testTag("verify_logout_button"),
                        ) {
                            Text("تسجيل الخروج أو تغيير البريد")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf(initialEmail.ifBlank { getLastEmail(context) }) }
    var sentEmail by remember { mutableStateOf<String?>(null) }
    var isSending by remember { mutableStateOf(false) }
    var cooldown by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(cooldown) {
        if (cooldown > 0) {
            delay(1000)
            cooldown--
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("استعادة كلمة المرور", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (sentEmail == null) {
                    Text(
                        text = "أدخل بريدك الإلكتروني المسجل وسنرسل لك رابط استعادة آمن لاختيار كلمة مرور جديدة.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("البريد الإلكتروني") },
                            placeholder = { Text("name@gmail.com") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth().testTag("forgot_email_input"),
                            shape = RoundedCornerShape(14.dp),
                        )
                    }
                } else {
                    Text(
                        text = "تم إرسال رابط الاستعادة (وليس رمزا رقميا). تحقق من صندوق الوارد أو مجلد الرسائل غير المرغوب فيها (Spam):",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = sentEmail.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
                if (errorMessage != null) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            if (sentEmail == null) {
                Button(
                    onClick = {
                        errorMessage = null
                        val check = validateEmailAddress(email)
                        if (!check.ok) {
                            errorMessage = check.error
                            return@Button
                        }
                        isSending = true
                        scope.launch {
                            try {
                                saveLastEmail(context, check.email)
                                sendPasswordResetEmail(check.email)
                                sentEmail = check.email
                                cooldown = 30
                            } catch (err: Exception) {
                                errorMessage = mapFirebaseAuthError(err)
                            } finally {
                                isSending = false
                            }
                        }
                    },
                    enabled = !isSending,
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                    modifier = Modifier.testTag("forgot_send_button"),
                ) {
                    Text(if (isSending) "جارٍ الإرسال..." else "إرسال رابط الاستعادة", color = PureWhite)
                }
            } else {
                TextButton(
                    onClick = {
                        val target = sentEmail ?: return@TextButton
                        errorMessage = null
                        isSending = true
                        scope.launch {
                            try {
                                sendPasswordResetEmail(target)
                                cooldown = 30
                            } catch (err: Exception) {
                                errorMessage = mapFirebaseAuthError(err)
                            } finally {
                                isSending = false
                            }
                        }
                    },
                    enabled = !isSending && cooldown == 0,
                ) {
                    Text(if (cooldown > 0) "إعادة الإرسال بعد $cooldown ث" else "إعادة إرسال الرابط")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (sentEmail == null) "إلغاء" else "إغلاق")
            }
        },
    )
}

@Composable
private fun AuthHeroHeader(
    title: String,
    subtitle: String,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_skyline_1798260088466)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(290.dp)
            .clip(RoundedCornerShape(bottomStart = 42.dp, bottomEnd = 42.dp))
            .background(NightNavy),
    ) {
        AsyncImage(
            model = R.drawable.img_hero_skyline_1798260088466,
            contentDescription = "خلفية تراثية ليلية",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            NightNavyDeep.copy(alpha = 0.45f),
                            NightNavy.copy(alpha = 0.55f),
                            NightNavyDeep.copy(alpha = 0.90f),
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 28.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(NightNavyDeep.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.AccountTree,
                    contentDescription = "شعار شجرة",
                    tint = AntiqueGoldLight,
                    modifier = Modifier.size(38.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = PureWhite,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = PureWhite.copy(alpha = 0.86f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun AuthTabButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .height(42.dp)
            .clickable { onClick() },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = NightNavy,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
