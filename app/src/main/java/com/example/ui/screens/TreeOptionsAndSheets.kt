package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.FamilyMember
import com.example.data.FamilyTree
import com.example.data.TreeInvite
import com.example.data.TreeRole
import com.example.data.UserProfile
import com.example.ui.components.ArabicFormatting
import com.example.ui.components.MemberAvatarCircle
import com.example.ui.state.TreeAnalytics
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.ErrorGarnet
import com.example.ui.theme.NightNavy
import com.example.ui.theme.PureWhite

/**
 * Tree Options Bottom Sheet ("خيارات الشجرة", matching Reference Screenshots 2 & 7).
 * 100% FREE including printable PNG poster export!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TreeOptionsSheet(
    tree: FamilyTree,
    currentUserId: String,
    activeInvitesCount: Int,
    onInviteFamily: () -> Unit,
    onOpenMembersList: () -> Unit,
    onOpenPendingInvites: () -> Unit,
    onOpenYourRole: () -> Unit = {},
    onExportPoster: () -> Unit,
    onEditTreeDetails: () -> Unit,
    onOpenRecentChanges: () -> Unit,
    onExpandAll: () -> Unit,
    onExportJsonBackup: () -> Unit,
    onDeleteTree: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val role = tree.roleOf(currentUserId)
    val isOwner = role.isOwner
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("خيارات الشجرة", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }

            // Section: العائلة
            Text("العائلة", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column {
                    OptionRow(Icons.Filled.GroupAdd, "ادعُ عائلتك", "كل من يمكنك دعوته للمساهمة مجاناً", onClick = onInviteFamily)
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline)
                    OptionRow(
                        Icons.Filled.Group,
                        "أعضاء الشجرة",
                        "إدارة المالك والمشرفين والمشاهدين ومواقعهم (${tree.memberUids.size})",
                        onClick = onOpenMembersList,
                    )
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline)
                    OptionRow(
                        Icons.Filled.HourglassEmpty,
                        "بانتظار المراجعة",
                        if (activeInvitesCount > 0) "$activeInvitesCount دعوة نشطة بانتظار القبول" else "لا شيء بانتظار المراجعة",
                        onClick = onOpenPendingInvites,
                    )
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline)
                    OptionRow(
                        Icons.Filled.Security,
                        "صلاحيتك في الشجرة",
                        role.arabicLabel,
                        showArrow = true,
                        onClick = onOpenYourRole,
                    )
                }
            }

            // Highlighted FREE Printable Poster Card ("ملصق الشجرة")
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.2.dp, AntiqueGoldLight.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onExportPoster() },
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(NightNavy),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, tint = AntiqueGoldLight, modifier = Modifier.size(28.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ملصق الشجرة",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "شجرة عائلتك جاهزة للطباعة والمشاركة مجاناً.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Section: الشجرة
            Text("الشجرة", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column {
                    if (role.canEdit) {
                        OptionRow(Icons.Filled.Edit, "إعدادات الشجرة", "تعديل اسم العائلة أو الوصف", onClick = onEditTreeDetails)
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline)
                    }
                    OptionRow(Icons.Filled.History, "آخر التغييرات", "أحدث الإضافات والتعديلات والصلاحيات", onClick = onOpenRecentChanges)
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline)
                    OptionRow(Icons.Filled.UnfoldMore, "توسيع جميع الفروع", "إظهار كل الأجيال في المخطط", onClick = onExpandAll)
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline)
                    OptionRow(Icons.Filled.CloudDownload, "تصدير نسخة احتياطية (JSON)", "حفظ نسخة كاملة على جهازك مجاناً", onClick = onExportJsonBackup)
                    if (isOwner) {
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline)
                        OptionRow(
                            icon = Icons.Filled.DeleteForever,
                            title = "حذف الشجرة",
                            subtitle = "متاح للمالك فقط — يحذف الشجرة نهائياً",
                            isDestructive = true,
                            onClick = { showDeleteConfirm = true },
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && isOwner) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    "حذف شجرة «${tree.name}»؟",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = ErrorGarnet,
                )
            },
            text = {
                Text(
                    "هذا الإجراء متاح لمالك الشجرة فقط ولا يمكن التراجع عنه. ستفقد الوصول إلى الشجرة من قائمة أشجارك.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteTree()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorGarnet),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("حذف نهائياً", color = PureWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("إلغاء")
                }
            },
        )
    }
}

@Composable
private fun OptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    showArrow: Boolean = true,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = showArrow) { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isDestructive) ErrorGarnet.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (isDestructive) ErrorGarnet else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isDestructive) ErrorGarnet else MaterialTheme.colorScheme.onSurface,
            )
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (showArrow) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = if (isDestructive) ErrorGarnet else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun EditTreeDetailsDialog(
    tree: FamilyTree,
    isBusy: Boolean,
    onSave: (name: String, description: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(tree.name) }
    var description by remember { mutableStateOf(tree.description) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("تعديل بيانات الشجرة", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text("اسم الشجرة أو العائلة") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(300) },
                    label = { Text("الوصف أو النبذة / القبيلة والفخذ") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) { Text("إلغاء") }
                    Button(
                        onClick = { onSave(name, description) },
                        enabled = !isBusy && name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text("حفظ", color = PureWhite) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentChangesSheet(
    members: List<FamilyMember>,
    onMemberClick: (FamilyMember) -> Unit,
    onDismiss: () -> Unit,
) {
    val recent = remember(members) { TreeAnalytics.buildRecentChanges(members) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("آخر التغييرات", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            if (recent.isEmpty()) {
                Text("لا توجد تعديلات مسجلة بعد.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(recent, key = { it.id }) { m ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onMemberClick(m) },
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                MemberAvatarCircle(gender = m.genderEnum, size = 38.dp, alive = m.alive)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.fullName.ifBlank { m.name }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        "آخر تحديث: ${ArabicFormatting.formatRelativeTime(m.updatedAt ?: m.createdAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * First Steps Checklist Sheet ("خطواتك الأولى", matching Reference Screenshot 4)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FirstStepsSheet(
    tree: FamilyTree?,
    profile: UserProfile?,
    membersCount: Int,
    invitesCount: Int,
    onAddMember: () -> Unit,
    onInviteFamily: () -> Unit,
    onEditTree: () -> Unit,
    onEditProfile: () -> Unit,
    onDismiss: () -> Unit,
) {
    val hasFiveMembers = membersCount >= 5
    val hasInvite = invitesCount > 0 || (tree?.memberUids?.size ?: 0) > 1
    val hasBranchOrDesc = !tree?.description.isNullOrBlank()
    val hasCompleteProfile = (profile?.completionCount() ?: 0) >= 4
    val doneCount = listOf(hasFiveMembers, hasInvite, hasBranchOrDesc, hasCompleteProfile).count { it }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(64.dp)) {
                        drawCircle(color = AntiqueGoldLight.copy(alpha = 0.2f), style = Stroke(width = 5.dp.toPx()))
                        drawArc(
                            color = AntiqueGoldLight,
                            startAngle = -90f,
                            sweepAngle = 360f * (doneCount / 4f),
                            useCenter = false,
                            style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    Icon(Icons.Filled.Spa, contentDescription = null, tint = AntiqueGoldLight, modifier = Modifier.size(26.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(tree?.name.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("خطواتك الأولى", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold))
                    Text("$doneCount من 4", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
            }

            ChecklistStepRow(
                done = hasFiveMembers,
                title = "أضف 5 من أقاربك",
                subtitle = "في شجرتك ${ArabicFormatting.membersCount(membersCount)}",
                onClick = onAddMember,
            )
            ChecklistStepRow(
                done = hasInvite,
                title = "ادعُ أحد أقاربك",
                subtitle = if (hasInvite) "أُرسلت الدعوة أو انضم أحد أفراد الأسرة." else "شارك رمز الدعوة مع عائلتك مجاناً.",
                onClick = onInviteFamily,
            )
            ChecklistStepRow(
                done = hasBranchOrDesc,
                title = "حدّد القبيلة والفخذ",
                subtitle = if (hasBranchOrDesc) "تم تحديد وصف الشجرة." else "أضف نبذة أو اسم القبيلة والفخذ.",
                onClick = onEditTree,
            )
            ChecklistStepRow(
                done = hasCompleteProfile,
                title = "أضف بياناتك",
                subtitle = profile?.missingFieldsLabel() ?: "أكمل بياناتك الشخصية",
                onClick = onEditProfile,
            )
        }
    }
}

@Composable
private fun ChecklistStepRow(
    done: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (done) AntiqueGoldLight else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Pending Actions Sheet ("ما ينتظرك", matching Reference Screenshot 8)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingActionsSheet(
    activeInvites: List<TreeInvite>,
    newsCount: Int,
    profileMissing: Boolean,
    onOpenInvites: () -> Unit,
    onOpenNews: () -> Unit,
    onEditProfile: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("ما ينتظرك", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
            }

            if (activeInvites.isNotEmpty()) {
                OptionRow(
                    icon = Icons.Filled.Email,
                    title = "${activeInvites.size} دعوة نشطة بانتظار القبول",
                    subtitle = "يمكنك نسخ أو إعادة إرسال الرمز من صفحة «ادعُ عائلتك».",
                    onClick = onOpenInvites,
                )
            }
            if (newsCount > 0) {
                OptionRow(
                    icon = Icons.Filled.AccountTree,
                    title = "أخبار العائلة ($newsCount)",
                    subtitle = "اطلع على آخر المواليد والمناسبات العائلية.",
                    onClick = onOpenNews,
                )
            }
            if (profileMissing) {
                OptionRow(
                    icon = Icons.Filled.Edit,
                    title = "استكمال بياناتك الشخصية",
                    subtitle = "أضف رقم الجوال وتاريخ ومدينة الميلاد.",
                    onClick = onEditProfile,
                )
            }
            if (activeInvites.isEmpty() && newsCount == 0 && !profileMissing) {
                Text(
                    "لا توجد مهام معلقة حالياً — كل شيء محدّث!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        }
    }
}
