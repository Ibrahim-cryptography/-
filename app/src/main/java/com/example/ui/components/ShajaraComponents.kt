package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Person2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.FamilyTree
import com.example.data.Gender
import com.example.data.TreeInvite
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.FemaleGarnetCircle
import com.example.ui.theme.FemaleRingRose
import com.example.ui.theme.MaleNavyCircle
import com.example.ui.theme.MaleRingEmerald
import com.example.ui.theme.NightNavy
import com.example.ui.theme.PureWhite

enum class ShajaraTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HOME("الرئيسية", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NEWS("الأخبار", Icons.Filled.Campaign, Icons.Outlined.Campaign, "nav_news"),
    TREES("أشجاري", Icons.Filled.AccountTree, Icons.Outlined.AccountTree, "nav_trees"),
    SETTINGS("الإعدادات", Icons.Filled.Tune, Icons.Outlined.Tune, "nav_settings"),
}

@Composable
fun FloatingBottomNavBar(
    selectedTab: ShajaraTab,
    onSelectTab: (ShajaraTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(36.dp),
                    ambientColor = NightNavy.copy(alpha = 0.14f),
                    spotColor = NightNavy.copy(alpha = 0.18f),
                ),
            shape = RoundedCornerShape(36.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShajaraTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val containerColor by animateColorAsState(
                        targetValue = if (isSelected) NightNavy else Color.Transparent,
                        animationSpec = spring(),
                        label = "nav_pill_bg",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = spring(),
                        label = "nav_pill_fg",
                    )
                    Row(
                        modifier = Modifier
                            .testTag(tab.testTag)
                            .clip(RoundedCornerShape(28.dp))
                            .background(containerColor)
                            .clickable { onSelectTab(tab) }
                            .height(48.dp)
                            .padding(horizontal = if (isSelected) 18.dp else 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = contentColor,
                            modifier = Modifier.size(22.dp),
                        )
                        if (isSelected) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MemberAvatarCircle(
    gender: Gender,
    size: Dp = 44.dp,
    ringWidth: Dp = 2.dp,
    alive: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val fill = if (gender == Gender.MALE) MaleNavyCircle else FemaleGarnetCircle
    val ring = if (!alive) Color(0xFF8A8E94) else if (gender == Gender.MALE) MaleRingEmerald else FemaleRingRose
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(ringWidth, ring, CircleShape)
            .padding(ringWidth + 1.dp)
            .clip(CircleShape)
            .background(fill),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (gender == Gender.MALE) Icons.Filled.Person else Icons.Filled.Person2,
            contentDescription = if (gender == Gender.MALE) "ذكر" else "أنثى",
            tint = PureWhite.copy(alpha = if (alive) 0.96f else 0.72f),
            modifier = Modifier.size(size * 0.56f),
        )
    }
}

@Composable
fun ConcentricRingsBackground(
    color: Color = PureWhite.copy(alpha = 0.08f),
    centerFractionX: Float = 0.22f,
    centerFractionY: Float = 0.12f,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width * centerFractionX, size.height * centerFractionY)
        listOf(70f, 130f, 195f, 265f, 340f).forEach { r ->
            drawCircle(
                color = color,
                radius = r * (size.minDimension / 420f).coerceAtLeast(0.75f),
                center = center,
                style = Stroke(width = 1.6f),
            )
        }
    }
}

fun shareText(context: Context, text: String, chooserTitle: String = "مشاركة") {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareInviteSheet(
    tree: FamilyTree,
    invites: List<TreeInvite>,
    isOwner: Boolean,
    isBusy: Boolean,
    onCreateInvite: (role: String, maxUses: Long) -> Unit,
    onToggleInvite: (code: String, active: Boolean) -> Unit,
    onCopyMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var role by remember { mutableStateOf("editor") }
    val treeInvites = remember(invites, tree.id) { invites.filter { it.treeId == tree.id } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "دعوة ومشاركة «${tree.name}»",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "أرسل رمز الدعوة لأفراد أسرتك لينضموا إلى الشجرة ويساهموا في تحديث الأنساب والأخبار.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedButton(
                onClick = {
                    val shareBody = buildString {
                        append("أدعوك للاطلاع على شجرة عائلة «${tree.name}» في تطبيق شجرة.\n")
                        append("عدد الأفراد: ${tree.memberCount} | الأجيال: ${tree.generationCount}")
                        treeInvites.firstOrNull { it.active }?.let { active ->
                            append("\nرمز الانضمام للمساهمة: ${active.id}")
                        }
                    }
                    shareText(context, shareBody, "مشاركة شجرة العائلة")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("share_tree_summary_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("مشاركة ملخص الشجرة")
            }

            if (isOwner) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "إنشاء رمز دعوة جديد",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = role == "editor",
                                onClick = { role = "editor" },
                                label = { Text("مساهم (يضيف ويعدّل)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NightNavy,
                                    selectedLabelColor = PureWhite,
                                ),
                            )
                            FilterChip(
                                selected = role == "viewer",
                                onClick = { role = "viewer" },
                                label = { Text("مشاهد فقط") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NightNavy,
                                    selectedLabelColor = PureWhite,
                                ),
                            )
                        }
                        Button(
                            onClick = { onCreateInvite(role, 25L) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("create_invite_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                        ) {
                            Text("إنشاء رمز دعوة", color = PureWhite)
                        }
                    }
                }
            }

            if (treeInvites.isNotEmpty()) {
                Text("رموز الدعوة النشطة", style = MaterialTheme.typography.titleSmall)
                treeInvites.take(4).forEach { invite ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = invite.id,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        letterSpacing = 1.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = if (invite.active) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "${if (invite.role == "editor") "مساهم" else "مشاهد"} • استُخدم ${invite.usesCount}/${invite.maxUses}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    copyToClipboard(context, "رمز الدعوة", invite.id)
                                    onCopyMessage("تم نسخ رمز الدعوة: ${invite.id}")
                                },
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "نسخ الرمز")
                            }
                            IconButton(
                                onClick = {
                                    shareText(
                                        context,
                                        "انضم إلى شجرة عائلة «${tree.name}» في تطبيق شجرة باستخدام رمز الدعوة: ${invite.id}",
                                        "إرسال دعوة عائلية",
                                    )
                                },
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "إرسال الدعوة")
                            }
                            if (isOwner) {
                                Switch(
                                    checked = invite.active,
                                    onCheckedChange = { onToggleInvite(invite.id, it) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun JoinTreeDialog(
    isBusy: Boolean,
    onJoin: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var code by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("الانضمام إلى شجرة عائلة", style = MaterialTheme.typography.titleLarge)
                Text(
                    "أدخل رمز الدعوة الذي وصلك من أحد أفراد العائلة (مثال: SHJ-8K4M2P).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().take(20) },
                    label = { Text("رمز الدعوة") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_code_input"),
                    shape = RoundedCornerShape(14.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = { onJoin(code.trim()) },
                        enabled = !isBusy && code.trim().length >= 4,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("confirm_join_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NightNavy),
                    ) {
                        Text("انضمام", color = PureWhite)
                    }
                }
            }
        }
    }
}

@Composable
fun GoldDotBadge(
    color: Color = AntiqueGoldLight,
    size: Dp = 8.dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
    )
}
