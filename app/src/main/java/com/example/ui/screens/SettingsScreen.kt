package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FamilyTree
import com.example.data.Gender
import com.example.data.UserProfile
import com.example.ui.components.ArabicFormatting
import com.example.ui.components.ConcentricRingsBackground
import com.example.ui.components.MemberAvatarCircle
import com.example.ui.theme.GoldCardEnd
import com.example.ui.theme.GoldCardStart
import com.example.ui.theme.NightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SandStone

@Composable
fun SettingsScreen(
    profile: UserProfile?,
    fallbackName: String,
    fallbackEmail: String,
    activeTree: FamilyTree?,
    themeMode: String,
    onEditProfile: () -> Unit,
    onOpenMyTrees: () -> Unit,
    onSyncCloudBackup: () -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: () -> Unit,
    onOpenShareInvite: () -> Unit,
    onCycleThemeMode: () -> Unit,
    onToggleCalendarType: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSignOut: () -> Unit,
) {
    val displayName = profile?.displayName?.ifBlank { fallbackName } ?: fallbackName.ifBlank { "عضو العائلة" }
    val email = profile?.email?.ifBlank { fallbackEmail } ?: fallbackEmail
    val calendarLabel = if (profile?.calendarType == "hijri") "هجري" else "ميلادي"
    val themeLabel = when (themeMode) {
        "dark" -> "داكن"
        "light" -> "فاتح"
        else -> "تلقائي"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 116.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                Text(
                    text = "الإعدادات",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        // Profile Card matching Screenshot 2
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    MemberAvatarCircle(gender = Gender.MALE, size = 76.dp, ringWidth = 2.5.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (!profile?.englishName.isNullOrBlank()) {
                            Text(
                                text = profile?.englishName.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (!profile?.phone.isNullOrBlank()) {
                            Text(
                                text = profile?.phone.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onEditProfile() }
                            .testTag("settings_edit_profile_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "تعديل الملف الشخصي",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Current tree indicator strip matching Screenshot 2
        if (activeTree != null) {
            item {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SandStone.copy(alpha = 0.7f),
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onOpenMyTrees() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.AccountTree, contentDescription = null, tint = Color(0xFF7A5B15), modifier = Modifier.size(20.dp))
                        Text(
                            text = "أنت في شجرة ${activeTree.name}",
                            style = MaterialTheme.typography.titleSmall,
                            color = NightNavy,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = NightNavy.copy(alpha = 0.6f),
                        )
                    }
                }
            }
        }

        // Rich Antique Gold Cloud Backup & Family Sharing Card (replaces upsell paywall!)
        item {
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(GoldCardStart, GoldCardEnd)))
                    .clickable { onSyncCloudBackup() }
                    .testTag("settings_cloud_backup_card"),
            ) {
                ConcentricRingsBackground(
                    color = PureWhite.copy(alpha = 0.14f),
                    centerFractionX = 0.12f,
                    centerFractionY = 0.5f,
                )
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(PureWhite.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.CloudDone, contentDescription = null, tint = PureWhite, modifier = Modifier.size(28.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "النسخ الاحتياطي السحابي",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = activeTree?.lastBackupAt?.let {
                                "آخر نسخ سحابي: ${ArabicFormatting.formatDateTime(it)} • اضغط للتحديث"
                            } ?: "بياناتك محفوظة تلقائياً في السحابة • اضغط للنسخ الفوري",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.9f),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(PureWhite.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Backup & Sharing Actions Group
        item {
            Spacer(Modifier.height(18.dp))
            SectionHeader("النسخ والمشاركة")
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Column {
                    SettingsRowItem(
                        icon = Icons.Filled.CloudDownload,
                        title = "تصدير نسخة احتياطية (JSON)",
                        subtitle = "احفظ نسخة محلية كاملة من شجرتك على جهازك",
                        onClick = onExportJsonBackup,
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp), color = MaterialTheme.colorScheme.outline)
                    SettingsRowItem(
                        icon = Icons.Filled.CloudUpload,
                        title = "استعادة من نسخة احتياطية",
                        subtitle = "استيراد ملف JSON وإنشاء شجرة محفوظة سحابياً",
                        onClick = onImportJsonBackup,
                    )
                    if (activeTree != null) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp), color = MaterialTheme.colorScheme.outline)
                        SettingsRowItem(
                            icon = Icons.Filled.GroupAdd,
                            title = "دعوة أفراد العائلة ومشاركة الشجرة",
                            subtitle = "إدارة رموز الانضمام والمشاركين",
                            onClick = onOpenShareInvite,
                        )
                    }
                }
            }
        }

        // Account Section matching Screenshot 2
        item {
            Spacer(Modifier.height(18.dp))
            SectionHeader("الحساب")
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Column {
                    SettingsRowItem(
                        icon = Icons.Filled.Email,
                        title = "البريد الإلكتروني",
                        subtitle = email.ifBlank { "مربوط بحساب Google" },
                        showArrow = false,
                        onClick = {},
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp), color = MaterialTheme.colorScheme.outline)
                    SettingsRowItem(
                        icon = Icons.AutoMirrored.Filled.Logout,
                        title = "تسجيل الخروج",
                        subtitle = "يمكنك تسجيل الدخول مجدداً لاستعادة كل بياناتك",
                        iconTint = MaterialTheme.colorScheme.error,
                        onClick = onSignOut,
                        testTag = "sign_out_button",
                    )
                }
            }
        }

        // Preferences Section matching Screenshot 2
        item {
            Spacer(Modifier.height(18.dp))
            SectionHeader("التفضيلات")
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Column {
                    SettingsRowItem(
                        icon = Icons.Filled.Language,
                        title = "المظهر والتقويم",
                        subtitle = "العربية • $themeLabel • $calendarLabel",
                        onClick = onCycleThemeMode,
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp), color = MaterialTheme.colorScheme.outline)
                    SettingsRowItem(
                        icon = Icons.Filled.Language,
                        title = "نوع التقويم",
                        subtitle = if (profile?.calendarType == "hijri") "هجري (اضغط للتبديل إلى ميلادي)" else "ميلادي (اضغط للتبديل إلى هجري)",
                        onClick = onToggleCalendarType,
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp), color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("إشعارات العائلة", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "وفيات • مواليد • أعضاء جدد",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = profile?.notificationsEnabled ?: true,
                            onCheckedChange = onToggleNotifications,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
    )
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    showArrow: Boolean = true,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(enabled = showArrow || testTag != null) { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(21.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (showArrow) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
