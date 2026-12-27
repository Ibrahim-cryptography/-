package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.RadioButtonUnchecked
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.BulkChildDraft
import com.example.data.FamilyMember
import com.example.data.Gender
import com.example.data.RelationType
import com.example.ui.components.MemberAvatarCircle
import com.example.ui.state.BirthOrderSorter
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.FemaleRingRose
import com.example.ui.theme.NightNavy
import com.example.ui.theme.PureWhite
import java.util.UUID

/**
 * Reusable radio-card section to pick which wife/mother a child belongs to.
 * Supports explicit "غير محدد" (empty string "") option.
 */
@Composable
fun MotherPickerSection(
    title: String = "الأمّ *",
    subtitle: String,
    wives: List<FamilyMember>,
    selectedMotherId: String,
    onSelectMother: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        wives.forEach { wife ->
            val selected = selectedMotherId == wife.id
            MotherChoiceCard(
                title = wife.name,
                subtitle = wife.birthDate.takeIf { it.isNotBlank() }?.let { "ميلاد: $it" }
                    ?: "لم يُضف تاريخ ميلادها.",
                showAvatar = true,
                selected = selected,
                onClick = { onSelectMother(wife.id) },
            )
        }
        MotherChoiceCard(
            title = "غير محدد",
            subtitle = "يمكن إضافة الأمّ لاحقاً.",
            showAvatar = false,
            selected = selectedMotherId.isBlank(),
            onClick = { onSelectMother("") },
        )
    }
}

@Composable
private fun MotherChoiceCard(
    title: String,
    subtitle: String,
    showAvatar: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) NightNavy else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (showAvatar) {
                MemberAvatarCircle(gender = Gender.FEMALE, size = 40.dp, ringWidth = 2.dp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (selected) "محدد" else "غير محدد",
                tint = if (selected) NightNavy else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/**
 * Clean Quick Add Relative Menu ("إضافة قريب") matching reference screenshots:
 * ابن / زوجة أو زوج / أحد الوالدين / الأمّ / أخ أو أخت.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddRelativeSheet(
    anchor: FamilyMember,
    onSelectRelation: (RelationType) -> Unit,
    onBulkAddChildren: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val hasFather = anchor.fatherId.isNotBlank()
    val hasMother = anchor.motherId.isNotBlank()
    val isMale = anchor.genderEnum == Gender.MALE

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "إضافة قريب",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        anchor.fullName.ifBlank { anchor.name },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }

            QuickAddRow(
                title = "إضافة ابن أو ابنة",
                subtitle = if (isMale) "أضف ابناً أو ابنةً وحدّد والدته." else "أضف ابناً أو ابنةً لهذه الأمّ.",
                accent = false,
                onClick = { onSelectRelation(RelationType.SON) },
            )
            QuickAddRow(
                title = if (isMale) "إضافة زوجة" else "إضافة زوج",
                subtitle = if (isMale) "يمكنك إضافة أكثر من زوجة وربط أبنائها بها." else "اربطها بزوج في الشجرة.",
                accent = true,
                onClick = { onSelectRelation(RelationType.SPOUSE) },
            )
            if (!hasFather) {
                QuickAddRow(
                    title = "إضافة الأب",
                    subtitle = "أضف الأب فوق هذا الفرد.",
                    accent = false,
                    onClick = { onSelectRelation(RelationType.FATHER) },
                )
            }
            if (!hasMother) {
                QuickAddRow(
                    title = "إضافة الأمّ",
                    subtitle = "أضف الأمّ فوق هذا الفرد.",
                    accent = false,
                    onClick = { onSelectRelation(RelationType.MOTHER) },
                )
            }
            QuickAddRow(
                title = "إضافة أخ أو أخت",
                subtitle = "يشارك نفس الوالدين في الشجرة.",
                accent = false,
                onClick = { onSelectRelation(RelationType.BROTHER) },
            )
            QuickAddRow(
                title = "إضافة عدة أفراد (أبناء دفعة واحدة)",
                subtitle = "أدخل قائمة أسماء الأبناء دفعة واحدة أو الصقها ورتّبهم من الأكبر للأصغر.",
                accent = true,
                onClick = onBulkAddChildren,
            )
        }
    }
}

@Composable
private fun QuickAddRow(
    title: String,
    subtitle: String,
    accent: Boolean,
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
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (accent) AntiqueGold else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Multi-select sheet shown right after adding a new wife (or from "تصحيح"),
 * asking which of the husband's existing children belong to this wife,
 * followed by a crisp confirmation step ("حفظ أمّ الأبناء؟").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignWifeChildrenSheet(
    wife: FamilyMember,
    husband: FamilyMember,
    husbandChildren: List<FamilyMember>,
    membersById: Map<String, FamilyMember>,
    isBusy: Boolean,
    onConfirmAssign: (selectedChildIds: List<String>, removedChildIds: List<String>) -> Unit,
    onSkip: () -> Unit,
) {
    val initiallyAssigned = remember(wife.id, husbandChildren) {
        husbandChildren.filter { it.motherId == wife.id }.map { it.id }.toSet()
    }
    var selectedIds by remember(wife.id, husbandChildren) { mutableStateOf(initiallyAssigned) }
    var showConfirmStep by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onSkip, containerColor = MaterialTheme.colorScheme.surface) {
        if (!showConfirmStep) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "اختر أبناءها",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            wife.name,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    IconButton(onClick = onSkip) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                    }
                }

                Text(
                    "أي من أبناء ${husband.fullName.ifBlank { husband.name }} هم أبناء ${wife.name}؟",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(husbandChildren, key = { it.id }) { child ->
                        val isSelected = child.id in selectedIds
                        val currentMother = child.motherId.takeIf { it.isNotBlank() }?.let { membersById[it] }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.background,
                            border = BorderStroke(
                                if (isSelected) 1.6.dp else 1.dp,
                                if (isSelected) NightNavy else MaterialTheme.colorScheme.outline,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedIds = if (isSelected) selectedIds - child.id else selectedIds + child.id
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                MemberAvatarCircle(gender = child.genderEnum, size = 40.dp, alive = child.alive)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        child.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    val motherLabel = when {
                                        currentMother == null -> "الأمّ الحالية: غير محددة"
                                        currentMother.id == wife.id -> "الأمّ الحالية: ${wife.name}"
                                        else -> "الأمّ الحالية: ${currentMother.name}"
                                    }
                                    Text(
                                        motherLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = if (isSelected) "محدد" else "غير محدد",
                                    tint = if (isSelected) NightNavy else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = { showConfirmStep = true },
                    enabled = !isBusy && (selectedIds != initiallyAssigned || selectedIds.isNotEmpty()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("assign_wife_children_continue"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NightNavy),
                ) {
                    Text(
                        if (selectedIds.isEmpty()) "متابعة" else "متابعة (${selectedIds.size})",
                        color = PureWhite,
                    )
                }
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text("تخطي", color = AntiqueGold, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            val selectedNames = husbandChildren.filter { it.id in selectedIds }.map { it.name }
            val summaryText = when (selectedNames.size) {
                0 -> "ستتم إزالة ارتباط الأبناء المحددين سابقاً بـ ${wife.name}."
                1 -> "ستصبح ${wife.name} أمّاً لـ ${selectedNames.first()}."
                2 -> "ستصبح ${wife.name} أمّاً لاثنين من الأبناء: ${selectedNames[0]} و${selectedNames[1]}."
                else -> "ستصبح ${wife.name} أمّاً لـ ${selectedNames.size} من الأبناء، منهم ${selectedNames[0]} و${selectedNames[1]}."
            }
            val removedIds = (initiallyAssigned - selectedIds).toList()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.AccountTree, contentDescription = null, tint = NightNavy, modifier = Modifier.size(30.dp))
                }
                Text(
                    "حفظ أمّ الأبناء؟",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    wife.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AntiqueGold,
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = { onConfirmAssign(selectedIds.toList(), removedIds) },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_assign_wife_children"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NightNavy),
                ) {
                    Text("حفظ", color = PureWhite, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { showConfirmStep = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Text("إلغاء", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Quick dialog/sheet to correct or assign the mother of an existing child.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReassignChildMotherSheet(
    child: FamilyMember,
    father: FamilyMember,
    wives: List<FamilyMember>,
    isBusy: Boolean,
    onSaveMother: (motherId: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedMotherId by remember(child.id) { mutableStateOf(child.motherId) }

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "تحديد أمّ الفرد",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        child.fullName.ifBlank { child.name },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }

            MotherPickerSection(
                title = "اختر الأمّ من زوجات ${father.name}",
                subtitle = "سيظهر ${child.name} مباشرةً تحت والدته في مخطط الشجرة.",
                wives = wives,
                selectedMotherId = selectedMotherId,
                onSelectMother = { selectedMotherId = it },
            )

            Button(
                onClick = { onSaveMother(selectedMotherId.takeIf { it.isNotBlank() }) },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NightNavy),
            ) {
                Text("حفظ", color = PureWhite, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Bulk Add Multiple Children Sheet ("إضافة عدة أفراد"):
 * optional MotherPickerSection, single-name + gender entry, multi-line paste entry,
 * live reorderable review list (↑ ↓), gender toggle, remove ×, and atomic batch save.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkAddChildrenSheet(
    anchor: FamilyMember,
    wives: List<FamilyMember>,
    isBusy: Boolean,
    onSaveBulk: (motherId: String?, children: List<BulkChildDraft>) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedMotherId by remember(anchor.id, wives) {
        mutableStateOf(wives.firstOrNull()?.id.orEmpty())
    }
    var singleName by remember { mutableStateOf("") }
    var singleGender by remember { mutableStateOf(Gender.MALE) }
    var pasteText by remember { mutableStateOf("") }
    var showPasteBox by remember { mutableStateOf(false) }
    var drafts by remember { mutableStateOf<List<BulkChildDraft>>(emptyList()) }

    fun addSingle() {
        val clean = singleName.trim()
        if (clean.isEmpty()) return
        drafts = drafts + BulkChildDraft(UUID.randomUUID().toString(), clean.take(80), singleGender)
        singleName = ""
    }

    fun addFromPaste() {
        val lines = pasteText.lines()
            .map { it.trim().removePrefix("-").removePrefix("•").trim() }
            .filter { it.isNotEmpty() }
            .take(40)
        if (lines.isEmpty()) return
        drafts = drafts + lines.map { BulkChildDraft(UUID.randomUUID().toString(), it.take(80), singleGender) }
        pasteText = ""
        showPasteBox = false
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "إضافة عدة أفراد",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        "إلى أبناء «${anchor.name}» من الأكبر إلى الأصغر",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }

            if (anchor.genderEnum == Gender.MALE && wives.isNotEmpty()) {
                MotherPickerSection(
                    title = "اختر الأمّ (اختياري)",
                    subtitle = "تُربط الأسماء المضافة بهذه الأمّ مباشرةً.",
                    wives = wives,
                    selectedMotherId = selectedMotherId,
                    onSelectMother = { selectedMotherId = it },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = singleName,
                    onValueChange = { singleName = it.take(80) },
                    label = { Text("اسم الابن أو الابنة") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                )
                FilterChip(
                    selected = singleGender == Gender.MALE,
                    onClick = { singleGender = Gender.MALE },
                    label = { Text("ابن") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NightNavy, selectedLabelColor = PureWhite),
                )
                FilterChip(
                    selected = singleGender == Gender.FEMALE,
                    onClick = { singleGender = Gender.FEMALE },
                    label = { Text("ابنة") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FemaleRingRose, selectedLabelColor = PureWhite),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { addSingle() },
                    enabled = singleName.isNotBlank(),
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = PureWhite)
                    Spacer(Modifier.width(4.dp))
                    Text("إضافة للقائمة", color = PureWhite)
                }
                OutlinedButton(
                    onClick = { showPasteBox = !showPasteBox },
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("لصق قائمة")
                }
            }

            if (showPasteBox) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = pasteText,
                        onValueChange = { pasteText = it.take(1600) },
                        label = { Text("اكتب أو الصق اسماً في كل سطر") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                    Button(
                        onClick = { addFromPaste() },
                        enabled = pasteText.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NightNavy),
                    ) {
                        Text("تحويل الأسطر إلى قائمة", color = PureWhite)
                    }
                }
            }

            if (drafts.isNotEmpty()) {
                Text(
                    "قائمة المراجعة (${drafts.size}) — من الأكبر للأصغر:",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(drafts.size, key = { drafts[it].localId }) { index ->
                        val item = drafts[index]
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "${index + 1}.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.weight(1f),
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (item.gender == Gender.MALE) NightNavy else FemaleRingRose,
                                    modifier = Modifier.clickable {
                                        val nextGender = if (item.gender == Gender.MALE) Gender.FEMALE else Gender.MALE
                                        drafts = drafts.toMutableList().also { list -> list[index] = item.copy(gender = nextGender) }
                                    },
                                ) {
                                    Text(
                                        text = if (item.gender == Gender.MALE) "ابن" else "ابنة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                                IconButton(
                                    enabled = index > 0,
                                    onClick = {
                                        drafts = drafts.toMutableList().also { list ->
                                            val tmp = list[index - 1]
                                            list[index - 1] = list[index]
                                            list[index] = tmp
                                        }
                                    },
                                ) {
                                    Icon(Icons.Filled.ArrowUpward, contentDescription = "تحريك لأعلى", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    enabled = index < drafts.lastIndex,
                                    onClick = {
                                        drafts = drafts.toMutableList().also { list ->
                                            val tmp = list[index + 1]
                                            list[index + 1] = list[index]
                                            list[index] = tmp
                                        }
                                    },
                                ) {
                                    Icon(Icons.Filled.ArrowDownward, contentDescription = "تحريك لأسفل", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        drafts = drafts.filterNot { it.localId == item.localId }
                                    },
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onSaveBulk(selectedMotherId.takeIf { it.isNotBlank() }, drafts)
                },
                enabled = !isBusy && drafts.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_bulk_children_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NightNavy),
            ) {
                Text("حفظ الكل (${drafts.size}) في الشجرة", color = PureWhite, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Dedicated scrollable sheet for large families (>8 siblings) separating:
 * - الأشقاء (same father & mother)
 * - إخوتك من الأب (grouped by mother name / "غير محددة")
 * - إخوتك من الأمّ
 * Ordered oldest -> youngest with optional manual ↑ ↓ reorder controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiblingsSheet(
    self: FamilyMember,
    allMembers: List<FamilyMember>,
    canEdit: Boolean,
    onMemberClick: (FamilyMember) -> Unit,
    onAddSibling: () -> Unit,
    onReorderSiblings: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val byId = remember(allMembers) { allMembers.associateBy { it.id } }
    val allSiblings = remember(self, allMembers) {
        BirthOrderSorter.sort(
            allMembers.filter { other ->
                other.id != self.id && (
                    (self.fatherId.isNotBlank() && other.fatherId == self.fatherId) ||
                        (self.motherId.isNotBlank() && other.motherId == self.motherId)
                    )
            }
        )
    }

    var localOrder by remember(allSiblings) { mutableStateOf(allSiblings) }

    val fullSiblings = localOrder.filter {
        self.fatherId.isNotBlank() && self.motherId.isNotBlank() &&
            it.fatherId == self.fatherId && it.motherId == self.motherId
    }
    val paternalHalf = localOrder.filter {
        self.fatherId.isNotBlank() && it.fatherId == self.fatherId &&
            (self.motherId.isBlank() || it.motherId != self.motherId)
    }
    val paternalByMother = paternalHalf.groupBy { sib ->
        sib.motherId.takeIf { it.isNotBlank() }?.let { byId[it]?.name } ?: "غير محددة"
    }
    val maternalHalf = localOrder.filter {
        self.motherId.isNotBlank() && it.motherId == self.motherId &&
            (self.fatherId.isBlank() || it.fatherId != self.fatherId)
    }

    fun swapInList(groupList: List<FamilyMember>, idxA: Int, idxB: Int) {
        val a = groupList.getOrNull(idxA) ?: return
        val b = groupList.getOrNull(idxB) ?: return
        val mutable = localOrder.toMutableList()
        val posA = mutable.indexOfFirst { it.id == a.id }
        val posB = mutable.indexOfFirst { it.id == b.id }
        if (posA >= 0 && posB >= 0) {
            mutable[posA] = b
            mutable[posB] = a
            localOrder = mutable
            onReorderSiblings(mutable.map { it.id })
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "إخوتك (${localOrder.size})",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        "مرتبون من الأكبر إلى الأصغر",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (canEdit) {
                    TextButton(onClick = onAddSibling) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = AntiqueGold)
                        Spacer(Modifier.width(4.dp))
                        Text("إضافة", color = AntiqueGold, fontWeight = FontWeight.Bold)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (fullSiblings.isNotEmpty()) {
                    item {
                        Text(
                            "الأشقاء (${fullSiblings.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = NightNavy,
                        )
                    }
                    items(fullSiblings.size, key = { "full_${fullSiblings[it].id}" }) { idx ->
                        SiblingOrderRow(
                            member = fullSiblings[idx],
                            subtitle = if (fullSiblings[idx].birthDate.isNotBlank()) "ميلاد: ${fullSiblings[idx].birthDate}" else "شقيق / شقيقة",
                            canMoveUp = canEdit && idx > 0,
                            canMoveDown = canEdit && idx < fullSiblings.lastIndex,
                            onMoveUp = { swapInList(fullSiblings, idx, idx - 1) },
                            onMoveDown = { swapInList(fullSiblings, idx, idx + 1) },
                            onClick = { onMemberClick(fullSiblings[idx]) },
                        )
                    }
                }

                if (paternalByMother.isNotEmpty()) {
                    paternalByMother.forEach { (motherLabel, list) ->
                        item {
                            Text(
                                "إخوتك من الأب — الأمّ: $motherLabel (${list.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = AntiqueGold,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        items(list.size, key = { "pat_${motherLabel}_${list[it].id}" }) { idx ->
                            SiblingOrderRow(
                                member = list[idx],
                                subtitle = if (list[idx].birthDate.isNotBlank()) "ميلاد: ${list[idx].birthDate}" else "أخ / أخت من الأب",
                                canMoveUp = canEdit && idx > 0,
                                canMoveDown = canEdit && idx < list.lastIndex,
                                onMoveUp = { swapInList(list, idx, idx - 1) },
                                onMoveDown = { swapInList(list, idx, idx + 1) },
                                onClick = { onMemberClick(list[idx]) },
                            )
                        }
                    }
                }

                if (maternalHalf.isNotEmpty()) {
                    item {
                        Text(
                            "إخوتك من الأمّ (${maternalHalf.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    items(maternalHalf.size, key = { "mat_${maternalHalf[it].id}" }) { idx ->
                        SiblingOrderRow(
                            member = maternalHalf[idx],
                            subtitle = if (maternalHalf[idx].birthDate.isNotBlank()) "ميلاد: ${maternalHalf[idx].birthDate}" else "أخ / أخت من الأمّ",
                            canMoveUp = canEdit && idx > 0,
                            canMoveDown = canEdit && idx < maternalHalf.lastIndex,
                            onMoveUp = { swapInList(maternalHalf, idx, idx - 1) },
                            onMoveDown = { swapInList(maternalHalf, idx, idx + 1) },
                            onClick = { onMemberClick(maternalHalf[idx]) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SiblingOrderRow(
    member: FamilyMember,
    subtitle: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MemberAvatarCircle(gender = member.genderEnum, size = 38.dp, alive = member.alive)
            Column(modifier = Modifier.weight(1f)) {
                Text(member.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (canMoveUp || canMoveDown) {
                IconButton(enabled = canMoveUp, onClick = onMoveUp) {
                    Icon(Icons.Filled.ArrowUpward, contentDescription = "رفع الترتيب", modifier = Modifier.size(18.dp))
                }
                IconButton(enabled = canMoveDown, onClick = onMoveDown) {
                    Icon(Icons.Filled.ArrowDownward, contentDescription = "خفض الترتيب", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

