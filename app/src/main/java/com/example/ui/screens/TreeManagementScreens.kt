package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChangeLogType
import com.example.data.FamilyMember
import com.example.data.FamilyTree
import com.example.data.TreeChangeLog
import com.example.data.TreeCollaborator
import com.example.data.TreeInvite
import com.example.data.TreeRole
import com.example.ui.components.ArabicFormatting
import com.example.ui.components.MemberAvatarCircle
import com.example.ui.components.shareText
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.AntiqueGoldSoft
import com.example.ui.theme.ErrorGarnet
import com.example.ui.theme.MaleRingEmerald
import com.example.ui.theme.NightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SandStone
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// =====================================================================
// 1. Invite Family Screen ("ادعُ عائلتك")
// =====================================================================
@Composable
fun InviteFamilyScreen(
    tree: FamilyTree,
    members: List<FamilyMember>,
    collaborators: List<TreeCollaborator>,
    selfMemberId: String?,
    currentRole: TreeRole,
    isBusy: Boolean,
    onBack: () -> Unit,
    onCreateTargetedInvite: (role: String, targetMemberId: String, targetMemberName: String, onCodeReady: (String) -> Unit) -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val linkedMemberIds = remember(collaborators, members) {
        collaborators.map { it.linkedMemberId }.filter { it.isNotBlank() }.toSet() +
            members.filter { it.linkedUserId.isNotBlank() }.map { it.id }.toSet()
    }
    val livingMembers = remember(members) { members.filter { it.alive } }
    val unjoinedRelatives = remember(livingMembers, linkedMemberIds, selfMemberId) {
        livingMembers.filter { it.id !in linkedMemberIds && it.id != selfMemberId }
            .sortedBy { it.name }
    }
    val joinedCount = (livingMembers.size - unjoinedRelatives.size).coerceAtLeast(1)
    val topNext = unjoinedRelatives.firstOrNull()
    var selectedRole by remember { mutableStateOf("editor") }
    var lastCreatedCode by remember { mutableStateOf<String?>(null) }
    var lastTargetName by remember { mutableStateOf("") }

    fun inviteRelative(target: FamilyMember?) {
        val role = selectedRole
        onCreateTargetedInvite(role, target?.id.orEmpty(), target?.name.orEmpty()) { code ->
            lastCreatedCode = code
            lastTargetName = target?.name.orEmpty()
            val roleArabic = if (role == "editor") "مشرف" else "مشاهد"
            val msg = buildString {
                append("السلام عليكم")
                if (target != null) append(" ${target.name}")
                append("، أدعوك للانضمام إلى شجرة عائلة «${tree.name}» بصلاحية «$roleArabic» عبر تطبيق شجرة.\n")
                append("رمز الدعوة: $code")
            }
            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=${Uri.encode(msg)}"))
            runCatching { context.startActivity(waIntent) }.onFailure {
                shareText(context, msg, "دعوة إلى شجرة ${tree.name}")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        TopManagementBar(title = "ادعُ عائلتك", subtitle = tree.name, onBack = onBack)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                // Progress card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("انضم من الأحياء", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                "$joinedCount من ${livingMembers.size.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = AntiqueGold,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { joinedCount.toFloat() / livingMembers.size.coerceAtLeast(1).toFloat() },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
                            color = AntiqueGold,
                            trackColor = SandStone,
                        )
                    }
                }
            }

            if (currentRole.isOwner) {
                item {
                    // Role picker for generated invites
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("صلاحية المدعو في الشجرة", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = selectedRole == "editor",
                                    onClick = { selectedRole = "editor" },
                                    label = { Text("مشرف (إضافة وتعديل)") },
                                    modifier = Modifier.weight(1f),
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NightNavy, selectedLabelColor = PureWhite),
                                )
                                FilterChip(
                                    selected = selectedRole == "viewer",
                                    onClick = { selectedRole = "viewer" },
                                    label = { Text("مشاهد (عرض فقط)") },
                                    modifier = Modifier.weight(1f),
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = AntiqueGold, selectedLabelColor = PureWhite),
                                )
                            }
                        }
                    }
                }
            }

            if (lastCreatedCode != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaleRingEmerald.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, MaleRingEmerald),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("آخر رمز دعوة تم إنشاؤه", style = MaterialTheme.typography.labelMedium, color = MaleRingEmerald)
                                Text(
                                    "$lastCreatedCode" + if (lastTargetName.isNotBlank()) " • مخصص لـ $lastTargetName" else "",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }
            }

            if (topNext != null && currentRole.isOwner) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = AntiqueGoldSoft,
                        border = BorderStroke(1.4.dp, AntiqueGoldLight),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MemberAvatarCircle(gender = topNext.genderEnum, size = 46.dp, alive = true)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("التالي", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = AntiqueGold)
                                Text(topNext.fullName.ifBlank { topNext.name }, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text("يُربط تلقائياً بموقعه في الشجرة عند الانضمام", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            if (!currentRole.isOwner) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "إنشاء رموز الدعوة متاح لمالك الشجرة فقط. يمكنك مشاركة رابط التطبيق مع عائلتك.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                item {
                    Text(
                        "أقارب غير منضمين بعد (${unjoinedRelatives.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(unjoinedRelatives, key = { it.id }) { relative ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MemberAvatarCircle(gender = relative.genderEnum, size = 40.dp, alive = true)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(relative.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("الجيل ${relative.generation + 1}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(
                                enabled = !isBusy,
                                onClick = { inviteRelative(relative) },
                            ) {
                                Text("دعوة", color = AntiqueGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (currentRole.isOwner) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                Button(
                    onClick = { inviteRelative(topNext) },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NightNavy),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (topNext != null) "ادعُ ${topNext.name} عبر واتساب" else "إنشاء دعوة عامة عبر واتساب",
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

// =====================================================================
// 2. Tree Members & Roles Screen ("أعضاء الشجرة") — Update 5.2 Core!
// =====================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TreeMembersScreen(
    tree: FamilyTree,
    currentUserId: String,
    members: List<FamilyMember>,
    collaborators: List<TreeCollaborator>,
    invites: List<TreeInvite>,
    onBack: () -> Unit,
    onOpenInvite: () -> Unit,
    onOpenRecentChanges: () -> Unit,
    onFocusMember: (String) -> Unit,
    onChangeRole: (targetUserId: String, targetName: String, newRole: TreeRole) -> Unit,
    onLinkPosition: (targetUserId: String, targetName: String, member: FamilyMember) -> Unit,
    onRemoveCollaborator: (targetUserId: String, targetName: String) -> Unit,
    onToggleInvite: (code: String, active: Boolean) -> Unit,
) {
    BackHandler { onBack() }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val isOwner = tree.ownerId == currentUserId
    var selectedTab by remember { mutableStateOf(0) } // 0 = الأعضاء, 1 = الدعوات
    var pickingForCollab by remember { mutableStateOf<TreeCollaborator?>(null) }

    val treeInvites = remember(invites, tree.id) { invites.filter { it.treeId == tree.id } }
    val ownerList = collaborators.filter { it.roleEnum == TreeRole.OWNER }
    val editorList = collaborators.filter { it.roleEnum == TreeRole.EDITOR }
    val viewerList = collaborators.filter { it.roleEnum == TreeRole.VIEWER }
    val membersById = remember(members) { members.associateBy { it.id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        TopManagementBar(
            title = "أعضاء الشجرة",
            subtitle = tree.name,
            onBack = onBack,
            trailing = {
                if (isOwner) {
                    TextButton(onClick = onOpenInvite) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = AntiqueGold)
                        Text("دعوة", color = AntiqueGold, fontWeight = FontWeight.Bold)
                    }
                }
            },
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                // Summary Counts Pill
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RoleStatChip("المالك", ownerList.size.coerceAtLeast(1), AntiqueGold)
                        RoleStatChip("مشرفون", editorList.size, NightNavy)
                        RoleStatChip("مشاهدون", viewerList.size, MaleRingEmerald)
                    }
                }
            }

            item {
                // Tree completion ring + Invite link card
                val joinedRatio = (collaborators.size.toFloat() / members.count { it.alive }.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(54.dp)) {
                                drawCircle(color = AntiqueGoldLight.copy(alpha = 0.22f), style = Stroke(width = 5.dp.toPx()))
                                drawArc(
                                    color = AntiqueGold,
                                    startAngle = -90f,
                                    sweepAngle = 360f * joinedRatio,
                                    useCenter = false,
                                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                                )
                            }
                            Text(
                                "${(joinedRatio * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("اكتمال انضمام العائلة", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                "كل عضو له صلاحياته وموقعه المربوط في الشجرة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (isOwner) {
                            OutlinedButton(onClick = onOpenInvite, shape = RoundedCornerShape(12.dp)) {
                                Text("إنشاء الرابط", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            item {
                // Segmented Tabs
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        listOf(
                            0 to "الأعضاء (${collaborators.size})",
                            1 to "الدعوات (${treeInvites.size})",
                        ).forEach { (idx, label) ->
                            val active = selectedTab == idx
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                                shadowElevation = if (active) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clickable { selectedTab = idx },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                                        color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                if (ownerList.isNotEmpty()) {
                    item { SectionRoleHeader("المالك", TreeRole.OWNER) }
                    items(ownerList, key = { "owner_${it.userId}" }) { collab ->
                        CollaboratorCard(
                            collab = collab,
                            isMe = collab.userId == currentUserId,
                            canManage = false,
                            canEditPosition = collab.userId == currentUserId || isOwner,
                            linkedMember = membersById[collab.linkedMemberId],
                            onFocusPosition = { if (collab.linkedMemberId.isNotBlank()) onFocusMember(collab.linkedMemberId) },
                            onPickPosition = { pickingForCollab = collab },
                            onChangeRole = {},
                            onRemove = {},
                        )
                    }
                }
                if (editorList.isNotEmpty()) {
                    item { SectionRoleHeader("المشرفون (${editorList.size})", TreeRole.EDITOR) }
                    items(editorList, key = { "editor_${it.userId}" }) { collab ->
                        CollaboratorCard(
                            collab = collab,
                            isMe = collab.userId == currentUserId,
                            canManage = isOwner && collab.userId != currentUserId,
                            canEditPosition = collab.userId == currentUserId || isOwner,
                            linkedMember = membersById[collab.linkedMemberId],
                            onFocusPosition = { if (collab.linkedMemberId.isNotBlank()) onFocusMember(collab.linkedMemberId) },
                            onPickPosition = { pickingForCollab = collab },
                            onChangeRole = { newRole -> onChangeRole(collab.userId, collab.displayName, newRole) },
                            onRemove = { onRemoveCollaborator(collab.userId, collab.displayName) },
                        )
                    }
                }
                if (viewerList.isNotEmpty()) {
                    item { SectionRoleHeader("المشاهدون (${viewerList.size})", TreeRole.VIEWER) }
                    items(viewerList, key = { "viewer_${it.userId}" }) { collab ->
                        CollaboratorCard(
                            collab = collab,
                            isMe = collab.userId == currentUserId,
                            canManage = isOwner && collab.userId != currentUserId,
                            canEditPosition = collab.userId == currentUserId || isOwner,
                            linkedMember = membersById[collab.linkedMemberId],
                            onFocusPosition = { if (collab.linkedMemberId.isNotBlank()) onFocusMember(collab.linkedMemberId) },
                            onPickPosition = { pickingForCollab = collab },
                            onChangeRole = { newRole -> onChangeRole(collab.userId, collab.displayName, newRole) },
                            onRemove = { onRemoveCollaborator(collab.userId, collab.displayName) },
                        )
                    }
                }
            } else {
                if (treeInvites.isEmpty()) {
                    item {
                        Text(
                            "لا توجد دعوات منشأة لهذه الشجرة بعد.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp),
                        )
                    }
                } else {
                    items(treeInvites, key = { it.id }) { inv ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(inv.id, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    val roleAr = if (inv.role == "editor") "مشرف" else "مشاهد"
                                    Text(
                                        buildString {
                                            append("صلاحية: $roleAr • استُخدم ${inv.usesCount}/${inv.maxUses}")
                                            if (inv.targetMemberName.isNotBlank()) append(" • لـ ${inv.targetMemberName}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(inv.id))
                                        shareText(context, "رمز دعوة شجرة «${tree.name}»: ${inv.id}", "مشاركة الدعوة")
                                    },
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "نسخ ومشاركة")
                                }
                                if (isOwner) {
                                    Switch(
                                        checked = inv.active,
                                        onCheckedChange = { onToggleInvite(inv.id, it) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                // Bottom link to Recent Changes
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenRecentChanges() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = NightNavy)
                        Text("آخر التغييرات", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    // Modal Picker to link collaborator to their EXACT position/node in the tree!
    pickingForCollab?.let { target ->
        var query by remember { mutableStateOf("") }
        val filtered = remember(members, query) {
            val q = query.trim()
            if (q.isEmpty()) members.sortedBy { it.name }.take(80)
            else members.filter { it.name.contains(q, ignoreCase = true) || it.fullName.contains(q, ignoreCase = true) }
        }
        ModalBottomSheet(onDismissRequest = { pickingForCollab = null }, containerColor = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "ربط «${target.displayName}» بموقعه في الشجرة",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text("ابحث عن اسمه في الشجرة...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.id }) { m ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (m.id == target.linkedMemberId) AntiqueGoldSoft else MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, if (m.id == target.linkedMemberId) AntiqueGold else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onLinkPosition(target.userId, target.displayName, m)
                                    pickingForCollab = null
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                MemberAvatarCircle(gender = m.genderEnum, size = 36.dp, alive = m.alive)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.fullName.ifBlank { m.name }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("الجيل ${m.generation + 1}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (m.id == target.linkedMemberId) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = AntiqueGold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleStatChip(label: String, count: Int, tint: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$count", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = tint)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SectionRoleHeader(title: String, role: TreeRole) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = NightNavy)
        Text(role.shortDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CollaboratorCard(
    collab: TreeCollaborator,
    isMe: Boolean,
    canManage: Boolean,
    canEditPosition: Boolean,
    linkedMember: FamilyMember?,
    onFocusPosition: () -> Unit,
    onPickPosition: () -> Unit,
    onChangeRole: (TreeRole) -> Unit,
    onRemove: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val roleColor = when (collab.roleEnum) {
        TreeRole.OWNER -> AntiqueGold
        TreeRole.EDITOR -> NightNavy
        TreeRole.VIEWER -> MaleRingEmerald
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isMe) AntiqueGoldLight else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(shape = CircleShape, color = roleColor.copy(alpha = 0.14f), modifier = Modifier.size(42.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = collab.displayName.take(1).ifBlank { "ع" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = roleColor,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(collab.displayName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        if (isMe) {
                            Surface(shape = RoundedCornerShape(8.dp), color = AntiqueGoldSoft) {
                                Text(
                                    "أنت",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AntiqueGold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    if (collab.email.isNotBlank()) {
                        Text(collab.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = roleColor.copy(alpha = 0.14f)) {
                    Text(
                        collab.roleEnum.arabicLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = roleColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
                if (canManage) {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "خيارات العضو")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (collab.roleEnum != TreeRole.EDITOR) {
                                DropdownMenuItem(
                                    text = { Text("ترقية إلى مشرف") },
                                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                    onClick = { menuOpen = false; onChangeRole(TreeRole.EDITOR) },
                                )
                            }
                            if (collab.roleEnum != TreeRole.VIEWER) {
                                DropdownMenuItem(
                                    text = { Text("تخفيض إلى مشاهد") },
                                    leadingIcon = { Icon(Icons.Filled.Visibility, contentDescription = null) },
                                    onClick = { menuOpen = false; onChangeRole(TreeRole.VIEWER) },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("تحديد موقعه في الشجرة") },
                                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                                onClick = { menuOpen = false; onPickPosition() },
                            )
                            DropdownMenuItem(
                                text = { Text("إزالة من الشجرة", color = ErrorGarnet) },
                                leadingIcon = { Icon(Icons.Filled.PersonRemove, contentDescription = null, tint = ErrorGarnet) },
                                onClick = { menuOpen = false; onRemove() },
                            )
                        }
                    }
                }
            }

            // Tree Position Row!
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.AccountTree, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(16.dp))
                    Text(
                        text = when {
                            linkedMember != null -> "موقعه في الشجرة: «${linkedMember.name}» (الجيل ${linkedMember.generation + 1})"
                            collab.linkedMemberName.isNotBlank() -> "موقعه في الشجرة: «${collab.linkedMemberName}»"
                            else -> "لم يُربط بموقعه في الشجرة بعد"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (linkedMember != null) {
                        TextButton(onClick = onFocusPosition) {
                            Text("عرض", color = NightNavy, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (canEditPosition) {
                        TextButton(onClick = onPickPosition) {
                            Text(if (linkedMember != null) "تغيير" else "تحديد الموقع", color = AntiqueGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// =====================================================================
// 3. Pending Review Screen ("بانتظار المراجعة")
// =====================================================================
@Composable
fun PendingReviewScreen(
    tree: FamilyTree,
    invites: List<TreeInvite>,
    onBack: () -> Unit,
    onToggleInvite: (code: String, active: Boolean) -> Unit,
) {
    BackHandler { onBack() }
    val activeInvites = remember(invites, tree.id) { invites.filter { it.treeId == tree.id && it.active } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        TopManagementBar(title = "بانتظار المراجعة", subtitle = tree.name, onBack = onBack)
        if (activeInvites.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(32.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(130.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(color = AntiqueGoldLight.copy(alpha = 0.14f))
                            drawCircle(color = AntiqueGoldLight.copy(alpha = 0.3f), radius = size.minDimension * 0.38f, style = Stroke(width = 1.5.dp.toPx()))
                        }
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp, modifier = Modifier.size(64.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.HourglassEmpty, contentDescription = null, tint = NightNavy, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                    Text("لا شيء بانتظار المراجعة", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "تظهر هنا الاقتراحات والدعوات النشطة قبل قبولها.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(activeInvites, key = { it.id }) { inv ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(inv.id, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    "${if (inv.role == "editor") "مشرف" else "مشاهد"} • ${inv.usesCount}/${inv.maxUses} استخدام" +
                                        if (inv.targetMemberName.isNotBlank()) " • لـ ${inv.targetMemberName}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (tree.ownerId == inv.ownerId) {
                                Switch(checked = inv.active, onCheckedChange = { onToggleInvite(inv.id, it) })
                            }
                        }
                    }
                }
            }
        }
    }
}

// =====================================================================
// 4. Your Role Sheet ("صلاحيتك في شجرة ...")
// =====================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YourRoleSheet(
    treeName: String,
    currentRole: TreeRole,
    linkedMemberName: String,
    onOpenMembers: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("صلاحيتك في شجرة $treeName", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "إغلاق") }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = AntiqueGoldSoft,
                border = BorderStroke(1.2.dp, AntiqueGoldLight),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(28.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("دورك الحالي: ${currentRole.arabicLabel}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            if (linkedMemberName.isNotBlank()) "موقعك في الشجرة: «$linkedMemberName»" else "لم تحدد موقعك في الشجرة بعد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            TreeRole.entries.forEach { role ->
                val isCurrent = role == currentRole
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCurrent) NightNavy.copy(alpha = 0.06f) else MaterialTheme.colorScheme.background,
                    border = BorderStroke(if (isCurrent) 1.6.dp else 1.dp, if (isCurrent) NightNavy else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(role.arabicLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                if (isCurrent) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = NightNavy) {
                                        Text(
                                            "أنت",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PureWhite,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(role.shortDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Button(
                onClick = { onDismiss(); onOpenMembers() },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NightNavy),
            ) {
                Text("إدارة أعضاء الشجرة ومواقعهم", color = PureWhite, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// =====================================================================
// 5. Recent Changes Screen ("آخر التغييرات")
// =====================================================================
@Composable
fun RecentChangesScreen(
    treeName: String,
    currentUserId: String,
    canEdit: Boolean,
    changes: List<TreeChangeLog>,
    onBack: () -> Unit,
    onFocusMember: (String) -> Unit,
    onUndo: (TreeChangeLog) -> Unit,
) {
    BackHandler { onBack() }
    var selectedFilter by remember { mutableStateOf<ChangeLogType?>(null) }

    val filtered = remember(changes, selectedFilter) {
        if (selectedFilter == null) changes else changes.filter { it.changeTypeEnum == selectedFilter }
    }
    val todayCal = remember { Calendar.getInstance() }
    val dateFormat = remember { SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("ar")) }
    val grouped = remember(filtered) {
        filtered.groupBy { log ->
            val date = log.createdAt?.toDate() ?: return@groupBy "اليوم"
            val cal = Calendar.getInstance().apply { time = date }
            if (cal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                cal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)
            ) "اليوم" else dateFormat.format(date)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        TopManagementBar(title = "آخر التغييرات", subtitle = treeName, onBack = onBack)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selectedFilter == null,
                onClick = { selectedFilter = null },
                label = { Text("الكل") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NightNavy, selectedLabelColor = PureWhite),
            )
            ChangeLogType.entries.forEach { type ->
                FilterChip(
                    selected = selectedFilter == type,
                    onClick = { selectedFilter = type },
                    label = { Text(type.arabicLabel) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NightNavy, selectedLabelColor = PureWhite),
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("لا توجد تغييرات مسجّلة في هذه الفئة بعد.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                grouped.forEach { (dateLabel, itemsForDay) ->
                    item {
                        Text(
                            dateLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = AntiqueGold,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    items(itemsForDay, key = { it.id }) { log ->
                        val isMe = log.actorId == currentUserId
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(shape = CircleShape, color = NightNavy.copy(alpha = 0.1f), modifier = Modifier.size(34.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(log.actorName.take(1).ifBlank { "ع" }, fontWeight = FontWeight.Bold, color = NightNavy)
                                        }
                                    }
                                    Text(log.actorName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    if (isMe) {
                                        Surface(shape = RoundedCornerShape(8.dp), color = AntiqueGoldSoft) {
                                            Text("أنت", style = MaterialTheme.typography.labelSmall, color = AntiqueGold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        ArabicFormatting.formatRelativeTime(log.createdAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(log.summary, style = MaterialTheme.typography.bodyMedium)
                                if (log.diffLabel.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                        Text(
                                            log.diffLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (log.targetMemberId.isNotBlank() && log.changeTypeEnum != ChangeLogType.DELETE) {
                                        OutlinedButton(
                                            onClick = { onFocusMember(log.targetMemberId) },
                                            shape = RoundedCornerShape(10.dp),
                                        ) {
                                            Text("عرض في الشجرة", fontSize = 12.sp)
                                        }
                                    }
                                    if (canEdit && !log.undone && (log.undoField == "motherId" || (log.changeTypeEnum == ChangeLogType.ADD && log.targetMemberId.isNotBlank()))) {
                                        TextButton(onClick = { onUndo(log) }) {
                                            Icon(Icons.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp), tint = ErrorGarnet)
                                            Spacer(Modifier.width(4.dp))
                                            Text("تراجع", color = ErrorGarnet, fontSize = 12.sp)
                                        }
                                    } else if (log.undone) {
                                        Text("تم التراجع", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopManagementBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "رجوع")
        }
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Box(modifier = Modifier.width(68.dp), contentAlignment = Alignment.CenterEnd) {
            trailing()
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
}
