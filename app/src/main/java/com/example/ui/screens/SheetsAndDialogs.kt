package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChildFriendly
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.Image
import androidx.compose.ui.unit.sp
import com.example.data.FamilyMember
import com.example.data.Gender
import com.example.data.NewsCategory
import com.example.data.RelationType
import com.example.data.TreeRole
import com.example.data.UserProfile
import com.example.ui.components.MemberAvatarCircle
import com.example.ui.components.shareText
import com.example.ui.state.BirthOrderSorter
import com.example.ui.state.TreeAnalytics
import com.example.ui.state.TreeStats
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldSoft
import com.example.ui.theme.FemaleGarnetCircle
import com.example.ui.theme.FemaleRingRose
import com.example.ui.theme.MaleRingEmerald
import com.example.ui.theme.NightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SandStone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable
fun CreateTreeDialog(
    defaultOwnerName: String,
    isBusy: Boolean,
    onCreate: (name: String, description: String, rootName: String, rootGender: Gender) -> Unit,
    onDismiss: () -> Unit,
) {
    var treeName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var rootName by remember { mutableStateOf(defaultOwnerName) }
    var rootGender by remember { mutableStateOf(Gender.MALE) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("إنشاء شجرة عائلة جديدة", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = treeName,
                    onValueChange = { treeName = it.take(80) },
                    label = { Text("اسم العائلة (مثال: آل باري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_tree_name_input"),
                    shape = RoundedCornerShape(14.dp),
                )
                OutlinedTextField(
                    value = rootName,
                    onValueChange = { rootName = it.take(80) },
                    label = { Text("اسمك أو اسم الجد الأول") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_tree_root_input"),
                    shape = RoundedCornerShape(14.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = rootGender == Gender.MALE,
                        onClick = { rootGender = Gender.MALE },
                        label = { Text("ذكر") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NightNavy, selectedLabelColor = PureWhite),
                    )
                    FilterChip(
                        selected = rootGender == Gender.FEMALE,
                        onClick = { rootGender = Gender.FEMALE },
                        label = { Text("أنثى") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FemaleRingRose, selectedLabelColor = PureWhite),
                    )
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(300) },
                    label = { Text("وصف مختصر (اختياري)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = { onCreate(treeName.trim(), description.trim(), rootName.trim().ifBlank { "أنت" }, rootGender) },
                        enabled = !isBusy && treeName.isNotBlank(),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("confirm_create_tree_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                    ) {
                        Text("إنشاء", color = PureWhite)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditMemberSheet(
    editingMember: FamilyMember?,
    anchorMember: FamilyMember?,
    initialRelation: RelationType,
    fromQuickAddMenu: Boolean = false,
    allMembers: List<FamilyMember> = emptyList(),
    isBusy: Boolean,
    onSaveNew: (
        name: String, fullName: String, gender: Gender, alive: Boolean,
        birthDate: String, deathDate: String, birthCity: String,
        branchName: String, phone: String, notes: String, relation: RelationType,
        selectedMotherId: String?,
    ) -> Unit,
    onSaveEdit: (
        memberId: String, name: String, fullName: String, gender: Gender, alive: Boolean,
        birthDate: String, deathDate: String, birthCity: String,
        branchName: String, phone: String, notes: String,
        updatedMotherId: String?,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val isEditing = editingMember != null
    val membersById = remember(allMembers) { allMembers.associateBy { it.id } }

    var relation by remember { mutableStateOf(initialRelation) }
    var name by remember { mutableStateOf(editingMember?.name.orEmpty()) }
    var fullName by remember { mutableStateOf(editingMember?.fullName.orEmpty()) }
    var gender by remember {
        mutableStateOf(
            editingMember?.genderEnum ?: when (initialRelation) {
                RelationType.DAUGHTER, RelationType.MOTHER, RelationType.SISTER -> Gender.FEMALE
                RelationType.SPOUSE -> if (anchorMember?.genderEnum == Gender.MALE) Gender.FEMALE else Gender.MALE
                else -> Gender.MALE
            }
        )
    }
    var alive by remember { mutableStateOf(editingMember?.alive ?: true) }
    var birthDate by remember { mutableStateOf(editingMember?.birthDate.orEmpty()) }
    var deathDate by remember { mutableStateOf(editingMember?.deathDate.orEmpty()) }
    var birthCity by remember { mutableStateOf(editingMember?.birthCity.orEmpty()) }
    var branchName by remember { mutableStateOf(editingMember?.branchName.orEmpty()) }
    var phone by remember { mutableStateOf(editingMember?.phone.orEmpty()) }
    var notes by remember { mutableStateOf(editingMember?.notes.orEmpty()) }

    // Candidate wives for mother picker (when adding a child to a father OR editing a child whose father has wives)
    val fatherForMotherPicker = remember(isEditing, editingMember, anchorMember, relation, membersById) {
        when {
            isEditing -> editingMember?.fatherId?.takeIf { it.isNotBlank() }?.let { membersById[it] }
            anchorMember != null && anchorMember.genderEnum == Gender.MALE &&
                (relation == RelationType.SON || relation == RelationType.DAUGHTER) -> anchorMember
            else -> null
        }
    }
    val candidateWives = remember(fatherForMotherPicker, membersById) {
        fatherForMotherPicker?.spouseIds
            ?.mapNotNull { membersById[it] }
            ?.filter { it.genderEnum == Gender.FEMALE }
            ?.distinctBy { it.id }
            .orEmpty()
    }
    var selectedMotherId by remember(editingMember?.id, anchorMember?.id, candidateWives) {
        mutableStateOf(
            when {
                isEditing -> editingMember?.motherId.orEmpty()
                candidateWives.size == 1 -> candidateWives.first().id
                else -> candidateWives.firstOrNull()?.id.orEmpty()
            }
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val isFixedSpouse = fromQuickAddMenu && !isEditing && anchorMember != null && relation == RelationType.SPOUSE
            val isFixedFather = fromQuickAddMenu && !isEditing && anchorMember != null && relation == RelationType.FATHER
            val isFixedMother = fromQuickAddMenu && !isEditing && anchorMember != null && relation == RelationType.MOTHER
            val isChildToggle = fromQuickAddMenu && !isEditing && anchorMember != null &&
                (relation == RelationType.SON || relation == RelationType.DAUGHTER)
            val isSiblingToggle = fromQuickAddMenu && !isEditing && anchorMember != null &&
                (relation == RelationType.BROTHER || relation == RelationType.SISTER)
            val hideGenderToggle = isFixedSpouse || isFixedFather || isFixedMother

            val headerTitle = when {
                isEditing -> "تعديل بيانات ${editingMember?.name}"
                isFixedSpouse && anchorMember?.genderEnum == Gender.MALE -> "إضافة زوجة لـ «${anchorMember.name}»"
                isFixedSpouse -> "إضافة زوج لـ «${anchorMember?.name}»"
                isFixedFather -> "إضافة أب لـ «${anchorMember?.name}»"
                isFixedMother -> "إضافة أمّ لـ «${anchorMember?.name}»"
                isChildToggle -> "إضافة ابن أو ابنة لـ «${anchorMember?.name}»"
                isSiblingToggle -> "إضافة أخ أو أخت لـ «${anchorMember?.name}»"
                anchorMember != null -> "إضافة قريب لـ «${anchorMember.name}»"
                else -> "إضافة فرد جديد للشجرة"
            }

            Text(
                text = headerTitle,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )

            // Only show full relation chips when NOT launched from a specific Quick Add button
            if (!isEditing && anchorMember != null && !fromQuickAddMenu) {
                Text("صلة القرابة:", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        RelationType.SON, RelationType.DAUGHTER,
                        RelationType.FATHER, RelationType.MOTHER,
                        RelationType.SPOUSE, RelationType.BROTHER, RelationType.SISTER,
                    ).forEach { rel ->
                        FilterChip(
                            selected = relation == rel,
                            onClick = {
                                relation = rel
                                gender = when (rel) {
                                    RelationType.DAUGHTER, RelationType.MOTHER, RelationType.SISTER -> Gender.FEMALE
                                    RelationType.SPOUSE -> if (anchorMember.genderEnum == Gender.MALE) Gender.FEMALE else Gender.MALE
                                    else -> Gender.MALE
                                }
                            },
                            label = { Text(rel.arabicLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NightNavy,
                                selectedLabelColor = PureWhite,
                            ),
                        )
                    }
                }
            }

            // Contextual single binary toggle for Child or Sibling when launched from Quick Add
            if (isChildToggle || isSiblingToggle) {
                val maleLabel = if (isChildToggle) "ابن (ذكر)" else "أخ (ذكر)"
                val femaleLabel = if (isChildToggle) "ابنة (أنثى)" else "أخت (أنثى)"
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = gender == Gender.MALE,
                        onClick = {
                            gender = Gender.MALE
                            relation = if (isChildToggle) RelationType.SON else RelationType.BROTHER
                        },
                        label = { Text(maleLabel) },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NightNavy, selectedLabelColor = PureWhite),
                    )
                    FilterChip(
                        selected = gender == Gender.FEMALE,
                        onClick = {
                            gender = Gender.FEMALE
                            relation = if (isChildToggle) RelationType.DAUGHTER else RelationType.SISTER
                        },
                        label = { Text(femaleLabel) },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FemaleRingRose, selectedLabelColor = PureWhite),
                    )
                }
            }

            if (fatherForMotherPicker != null && candidateWives.isNotEmpty()) {
                MotherPickerSection(
                    title = "الأمّ *",
                    subtitle = "اختر أمّ الفرد من زوجات ${fatherForMotherPicker.name}.",
                    wives = candidateWives,
                    selectedMotherId = selectedMotherId,
                    onSelectMother = { selectedMotherId = it },
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(80) },
                label = { Text("الاسم الأول (يظهر على الشجرة) *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("member_name_input"),
                shape = RoundedCornerShape(14.dp),
            )
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it.take(160) },
                label = { Text("الاسم الكامل / النسب (اختياري)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (!hideGenderToggle && !isChildToggle && !isSiblingToggle) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = gender == Gender.MALE,
                            onClick = { gender = Gender.MALE },
                            label = { Text("ذكر") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NightNavy, selectedLabelColor = PureWhite),
                        )
                        FilterChip(
                            selected = gender == Gender.FEMALE,
                            onClick = { gender = Gender.FEMALE },
                            label = { Text("أنثى") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = FemaleRingRose, selectedLabelColor = PureWhite),
                        )
                    }
                } else {
                    val lockedLabel = when {
                        isFixedSpouse && anchorMember?.genderEnum == Gender.MALE -> "زوجة (أنثى)"
                        isFixedSpouse -> "زوج (ذكر)"
                        isFixedFather -> "أب (ذكر)"
                        isFixedMother -> "أمّ (أنثى)"
                        else -> ""
                    }
                    if (lockedLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = lockedLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (alive) "على قيد الحياة" else "متوفى", style = MaterialTheme.typography.labelLarge)
                    Switch(checked = alive, onCheckedChange = { alive = it })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = birthDate,
                    onValueChange = { birthDate = it.take(40) },
                    label = { Text("سنة/تاريخ الميلاد") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                )
                OutlinedTextField(
                    value = birthCity,
                    onValueChange = { birthCity = it.take(80) },
                    label = { Text("مدينة الميلاد") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                )
            }
            if (!alive) {
                OutlinedTextField(
                    value = deathDate,
                    onValueChange = { deathDate = it.take(40) },
                    label = { Text("سنة/تاريخ الوفاة (رحمه الله)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = branchName,
                    onValueChange = { branchName = it.take(80) },
                    label = { Text("الفخذ / الفرع") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(30) },
                    label = { Text("رقم التواصل") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                )
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(500) },
                label = { Text("ملاحظات أو سيرة مختصرة") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val motherArg = if (fatherForMotherPicker != null && candidateWives.isNotEmpty()) {
                        selectedMotherId
                    } else null
                    if (isEditing && editingMember != null) {
                        val updatedMother = if (motherArg != null && motherArg != editingMember.motherId) motherArg else null
                        onSaveEdit(editingMember.id, name, fullName, gender, alive, birthDate, deathDate, birthCity, branchName, phone, notes, updatedMother)
                    } else {
                        onSaveNew(name, fullName, gender, alive, birthDate, deathDate, birthCity, branchName, phone, notes, relation, motherArg)
                    }
                },
                enabled = !isBusy && name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_member_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
            ) {
                val saveCta = when {
                    isEditing -> "حفظ التعديلات"
                    fromQuickAddMenu && relation == RelationType.SPOUSE && anchorMember?.genderEnum == Gender.MALE -> "إضافة الزوجة"
                    fromQuickAddMenu && relation == RelationType.SPOUSE -> "إضافة الزوج"
                    fromQuickAddMenu && relation == RelationType.FATHER -> "إضافة الأب"
                    fromQuickAddMenu && relation == RelationType.MOTHER -> "إضافة الأمّ"
                    else -> "إضافة إلى الشجرة"
                }
                Text(saveCta, color = PureWhite, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberDetailSheet(
    member: FamilyMember,
    treeName: String,
    allMembers: List<FamilyMember> = emptyList(),
    isSelfLinked: Boolean,
    canEdit: Boolean = true,
    onAddRelative: () -> Unit,
    onEdit: () -> Unit,
    onFocusInTree: () -> Unit,
    onLinkAsSelf: () -> Unit,
    onOpenMember: (FamilyMember) -> Unit = {},
    onAssignChildrenToWife: (wife: FamilyMember, husband: FamilyMember) -> Unit = { _, _ -> },
    onCorrectChildMother: (child: FamilyMember, father: FamilyMember) -> Unit = { _, _ -> },
    onReorderMembers: (List<String>) -> Unit = {},
    onOpenRelationshipFinder: () -> Unit = {},
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val byId = remember(allMembers) { allMembers.associateBy { it.id } }
    val father = member.fatherId.takeIf { it.isNotBlank() }?.let { byId[it] }
    val mother = member.motherId.takeIf { it.isNotBlank() }?.let { byId[it] }
    val spouses = remember(member, byId) {
        member.spouseIds.mapNotNull { byId[it] }.distinctBy { it.id }
    }
    val initialChildren = remember(member, allMembers) {
        BirthOrderSorter.sort(allMembers.filter { it.fatherId == member.id || it.motherId == member.id })
    }
    var children by remember(initialChildren) { mutableStateOf(initialChildren) }
    val initialSiblings = remember(member, allMembers) {
        BirthOrderSorter.sort(
            allMembers.filter { other ->
                other.id != member.id && (
                    (member.fatherId.isNotBlank() && other.fatherId == member.fatherId) ||
                        (member.motherId.isNotBlank() && other.motherId == member.motherId)
                    )
            }
        )
    }
    var siblings by remember(initialSiblings) { mutableStateOf(initialSiblings) }
    val lineageChain = remember(member, byId, treeName) {
        val chain = TreeAnalytics.getAncestorChain(member, byId)
        val joined = chain.joinToString(" بن ") { it.name }
        if (treeName.isNotBlank() && !joined.contains(treeName)) "$joined $treeName" else joined
    }
    val fatherWives = remember(father, byId) {
        father?.spouseIds?.mapNotNull { byId[it] }?.filter { it.genderEnum == Gender.FEMALE }.orEmpty()
    }
    val primaryHusband = remember(member, spouses) {
        if (member.genderEnum == Gender.FEMALE) spouses.firstOrNull { it.genderEnum == Gender.MALE } else null
    }
    val missingFields = remember(member) {
        buildList {
            if (member.birthDate.isBlank()) add("تاريخ الميلاد")
            if (member.birthCity.isBlank()) add("مدينة الميلاد")
            if (member.branchName.isBlank()) add("الفرع / الفخذ")
            if (member.phone.isBlank()) add("رقم الجوال")
            if (member.notes.isBlank()) add("نبذة")
        }
    }
    val completenessPct = ((5 - missingFields.size) * 100) / 5

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MemberAvatarCircle(gender = member.genderEnum, size = 76.dp, alive = member.alive)
                Text(
                    member.fullName.ifBlank { member.name },
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(
                            text = "الجيل ${member.generation + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = if (member.alive) MaleRingEmerald.copy(alpha = 0.12f) else SandStone) {
                        Text(
                            text = if (member.alive) "على قيد الحياة" else "رحمه الله",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (member.alive) MaleRingEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Quick Action Buttons (edit & add hidden for read-only VIEWER role)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailActionTile(Icons.Filled.CenterFocusStrong, "في الشجرة", false, Modifier.weight(1f), onFocusInTree)
                if (canEdit) {
                    DetailActionTile(Icons.Filled.Edit, "تعديل", false, Modifier.weight(1f), onEdit)
                    DetailActionTile(Icons.Filled.Add, "إضافة قريب", true, Modifier.weight(1f), onAddRelative)
                }
                DetailActionTile(Icons.Filled.Share, "مشاركة", false, Modifier.weight(1f)) {
                    shareText(
                        context,
                        "بطاقة نسب من شجرة «$treeName»:\nالنسب: $lineageChain\nالمدينة: ${member.birthCity}\nالميلاد: ${member.birthDate}",
                        "مشاركة بطاقة الفرد",
                    )
                }
            }

            // Relationship Finder & Lineage Details
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenRelationshipFinder() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.AccountTree, contentDescription = null, tint = NightNavy, modifier = Modifier.size(20.dp))
                        Text("صلته بفرد آخر", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    Text("النسب", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(lineageChain, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                    if (member.birthDate.isNotBlank()) Text("الميلاد: ${member.birthDate}", style = MaterialTheme.typography.bodySmall)
                    if (member.deathDate.isNotBlank()) Text("الوفاة: ${member.deathDate}", style = MaterialTheme.typography.bodySmall)
                    if (member.birthCity.isNotBlank()) Text("المدينة: ${member.birthCity}", style = MaterialTheme.typography.bodySmall)
                    if (member.phone.isNotBlank()) Text("الجوال: ${member.phone}", style = MaterialTheme.typography.bodySmall)
                    if (member.notes.isNotBlank()) Text(member.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Data Completeness Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("اكتمال البيانات", style = MaterialTheme.typography.labelLarge)
                        Text("$completenessPct% مكتملة", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    LinearProgressIndicator(
                        progress = { completenessPct / 100f },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
                        color = AntiqueGold,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    if (missingFields.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            missingFields.forEach { field ->
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                    Text(field, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Family Section ("الأسرة") with "تصحيح" action for mother/children linking!
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("الأسرة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                if (canEdit) {
                    when {
                        primaryHusband != null -> {
                            TextButton(onClick = { onAssignChildrenToWife(member, primaryHusband) }) {
                                Text("تصحيح أبنائها", color = AntiqueGold, fontWeight = FontWeight.Bold)
                            }
                        }
                        father != null && fatherWives.isNotEmpty() -> {
                            TextButton(onClick = { onCorrectChildMother(member, father) }) {
                                Text("تصحيح", color = AntiqueGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (father != null || mother != null) {
                Text("الوالدان", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                father?.let { FamilyPersonRow(it, "الأب") { onOpenMember(it) } }
                mother?.let { FamilyPersonRow(it, "الأمّ") { onOpenMember(it) } }
            }

            // For a male with wives: group EACH wife clearly with HER OWN children!
            if (member.genderEnum == Gender.MALE && spouses.isNotEmpty()) {
                Text("الزوجات وأبناؤهن", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                spouses.forEach { wife ->
                    val wifeKids = children.filter { it.motherId == wife.id }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { onOpenMember(wife) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                MemberAvatarCircle(gender = wife.genderEnum, size = 40.dp, alive = wife.alive)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(wife.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        if (wifeKids.isEmpty()) "لا يوجد أبناء مرتبطون بها بعد" else "${wifeKids.size} من الأبناء",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TextButton(onClick = { onAssignChildrenToWife(wife, member) }) {
                                    Text("تحديد الأبناء", color = AntiqueGold, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (wifeKids.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                wifeKids.forEach { kid ->
                                    FamilyPersonRow(kid, if (kid.genderEnum == Gender.MALE) "ابن" else "ابنة") { onOpenMember(kid) }
                                }
                            }
                        }
                    }
                }
                val unassignedKids = children.filter { kid -> kid.motherId.isBlank() || spouses.none { it.id == kid.motherId } }
                if (unassignedKids.isNotEmpty()) {
                    Text("أبناء بدون أمّ محددة", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    unassignedKids.forEach { kid ->
                        FamilyPersonRow(kid, "اضغط لتحديد الأمّ") { onCorrectChildMother(kid, member) }
                    }
                }
            } else {
                if (spouses.isNotEmpty()) {
                    Text(if (member.genderEnum == Gender.MALE) "الزوجة" else "الزوج", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    spouses.forEach { FamilyPersonRow(it, "شريك الحياة") { onOpenMember(it) } }
                }
                if (children.isNotEmpty()) {
                    Text("الأبناء (${children.size}) — من الأكبر للأصغر", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    children.forEachIndexed { idx, kid ->
                        ReorderablePersonRow(
                            person = kid,
                            subtitle = if (kid.genderEnum == Gender.MALE) "ابن" else "ابنة",
                            canMoveUp = canEdit && idx > 0,
                            canMoveDown = canEdit && idx < children.lastIndex,
                            onMoveUp = {
                                val next = children.toMutableList().also {
                                    val t = it[idx - 1]; it[idx - 1] = it[idx]; it[idx] = t
                                }
                                children = next
                                onReorderMembers(next.map { it.id })
                            },
                            onMoveDown = {
                                val next = children.toMutableList().also {
                                    val t = it[idx + 1]; it[idx + 1] = it[idx]; it[idx] = t
                                }
                                children = next
                                onReorderMembers(next.map { it.id })
                            },
                            onClick = { onOpenMember(kid) },
                        )
                    }
                }
            }

            if (siblings.isNotEmpty()) {
                Text("الإخوة (${siblings.size}) — من الأكبر للأصغر", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                siblings.forEachIndexed { idx, sib ->
                    val sibMother = sib.motherId.takeIf { it.isNotBlank() }?.let { byId[it]?.name }
                    val note = when {
                        sibMother != null && sib.motherId == member.motherId -> "شقيق من نفس الأمّ ($sibMother)"
                        sibMother != null -> "الأمّ: $sibMother"
                        else -> "أخ / أخت"
                    }
                    ReorderablePersonRow(
                        person = sib,
                        subtitle = note,
                        canMoveUp = canEdit && idx > 0,
                        canMoveDown = canEdit && idx < siblings.lastIndex,
                        onMoveUp = {
                            val next = siblings.toMutableList().also {
                                val t = it[idx - 1]; it[idx - 1] = it[idx]; it[idx] = t
                            }
                            siblings = next
                            onReorderMembers(next.map { it.id })
                        },
                        onMoveDown = {
                            val next = siblings.toMutableList().also {
                                val t = it[idx + 1]; it[idx + 1] = it[idx]; it[idx] = t
                            }
                            siblings = next
                            onReorderMembers(next.map { it.id })
                        },
                        onClick = { onOpenMember(sib) },
                    )
                }
            }

            if (!isSelfLinked) {
                OutlinedButton(
                    onClick = onLinkAsSelf,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("هذا أنا (تحديد موقعي في الشجرة)")
                }
            }

            if (canEdit) {
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("حذف الفرد من الشجرة", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun ReorderablePersonRow(
    person: FamilyMember,
    subtitle: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MemberAvatarCircle(gender = person.genderEnum, size = 38.dp, alive = person.alive)
            Column(modifier = Modifier.weight(1f)) {
                Text(person.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (canMoveUp || canMoveDown) {
                IconButton(enabled = canMoveUp, onClick = onMoveUp) {
                    Icon(Icons.Filled.ArrowUpward, contentDescription = "تحريك لأعلى", modifier = Modifier.size(18.dp))
                }
                IconButton(enabled = canMoveDown, onClick = onMoveDown) {
                    Icon(Icons.Filled.ArrowDownward, contentDescription = "تحريك لأسفل", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun DetailActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (highlighted) AntiqueGold else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(50.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (highlighted) PureWhite else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (highlighted) AntiqueGold else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun FamilyPersonRow(
    person: FamilyMember,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MemberAvatarCircle(gender = person.genderEnum, size = 38.dp, alive = person.alive)
            Column(modifier = Modifier.weight(1f)) {
                Text(person.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TreeStatsSheet(
    treeName: String,
    stats: TreeStats,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("إحصاءات شجرة «$treeName»", style = MaterialTheme.typography.titleLarge)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("الأفراد", stats.totalMembers.toString(), Modifier.weight(1f))
                StatTile("الأجيال", stats.generationCount.toString(), Modifier.weight(1f))
                StatTile("الأحياء", stats.livingCount.toString(), Modifier.weight(1f))
            }

            if (stats.totalMembers > 0) {
                val maleRatio = stats.maleCount.toFloat() / stats.totalMembers
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("توزيع الذكور والإناث", style = MaterialTheme.typography.titleSmall)
                        LinearProgressIndicator(
                            progress = { maleRatio },
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(8.dp)),
                            color = NightNavy,
                            trackColor = FemaleRingRose,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("ذكور: ${stats.maleCount}", style = MaterialTheme.typography.bodySmall, color = NightNavy)
                            Text("إناث: ${stats.femaleCount}", style = MaterialTheme.typography.bodySmall, color = FemaleRingRose)
                        }
                    }
                }

                if (stats.generationDistribution.isNotEmpty()) {
                    Text("توزيع الأفراد حسب الأجيال", style = MaterialTheme.typography.titleSmall)
                    val maxGen = stats.generationDistribution.maxOf { it.second }.coerceAtLeast(1)
                    stats.generationDistribution.forEach { (gen, count) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("الجيل $gen", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(60.dp))
                            LinearProgressIndicator(
                                progress = { count.toFloat() / maxGen },
                                modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(6.dp)),
                                color = AntiqueGold,
                                trackColor = SandStone,
                            )
                            Text(count.toString(), style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(34.dp))
                        }
                    }
                }

                if (stats.branchCounts.isNotEmpty()) {
                    Text("الفروع والفخوذ", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        stats.branchCounts.forEach { (branch, count) ->
                            Surface(shape = RoundedCornerShape(14.dp), color = SandStone) {
                                Text(
                                    text = "$branch ($count)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NightNavy,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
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
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NightNavy,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
            Text(label, style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.78f))
        }
    }
}

@Composable
fun EditProfileDialog(
    profile: UserProfile?,
    fallbackName: String,
    isBusy: Boolean,
    onSave: (name: String, englishName: String, phone: String, birthDate: String, birthCity: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(profile?.displayName?.ifBlank { fallbackName } ?: fallbackName) }
    var englishName by remember { mutableStateOf(profile?.englishName.orEmpty()) }
    var phone by remember { mutableStateOf(profile?.phone.orEmpty()) }
    var birthDate by remember { mutableStateOf(profile?.birthDate.orEmpty()) }
    var birthCity by remember { mutableStateOf(profile?.birthCity.orEmpty()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.padding(22.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("تعديل بياناتك الشخصية", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = name, onValueChange = { name = it.take(80) }, label = { Text("الاسم بالعربية *") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = englishName, onValueChange = { englishName = it.take(80) }, label = { Text("الاسم بالإنجليزية") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it.take(30) }, label = { Text("رقم الجوال") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = birthDate, onValueChange = { birthDate = it.take(30) }, label = { Text("تاريخ الميلاد") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = birthCity, onValueChange = { birthCity = it.take(80) }, label = { Text("مدينة الميلاد") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) { Text("إلغاء") }
                    Button(
                        onClick = { onSave(name, englishName, phone, birthDate, birthCity) },
                        enabled = !isBusy && name.isNotBlank(),
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                    ) { Text("حفظ", color = PureWhite) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddNewsSheet(
    treeName: String = "",
    currentRole: TreeRole = TreeRole.OWNER,
    isBusy: Boolean,
    onPost: (
        category: NewsCategory,
        title: String,
        body: String,
        memberName: String,
        eventDate: String,
        audience: String,
        locationUrl: String,
        photoBase64: String,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var category by remember { mutableStateOf(NewsCategory.BIRTH) }
    var audience by remember { mutableStateOf("all") }
    var showAudienceMenu by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var locationUrl by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf("") }
    var photoBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val compressed = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            val decoded = BitmapFactory.decodeStream(stream) ?: return@use null
                            val maxSide = 720
                            val ratio = minOf(maxSide.toFloat() / decoded.width, maxSide.toFloat() / decoded.height, 1f)
                            val w = (decoded.width * ratio).toInt().coerceAtLeast(1)
                            val h = (decoded.height * ratio).toInt().coerceAtLeast(1)
                            val scaled = if (ratio < 1f) Bitmap.createScaledBitmap(decoded, w, h, true) else decoded
                            var quality = 78
                            var bytes: ByteArray
                            do {
                                val out = ByteArrayOutputStream()
                                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                                bytes = out.toByteArray()
                                quality -= 10
                            } while (bytes.size > 110_000 && quality >= 30)
                            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                            if (b64.length <= 180_000) scaled to b64 else null
                        }
                    }.getOrNull()
                }
                if (compressed != null) {
                    photoBitmap = compressed.first
                    photoBase64 = compressed.second
                }
            }
        }
    }

    val categoryItems = listOf(
        Triple(NewsCategory.PASSING, Icons.Filled.VolunteerActivism, FemaleGarnetCircle),
        Triple(NewsCategory.MARRIAGE, Icons.Filled.Favorite, AntiqueGold),
        Triple(NewsCategory.BIRTH, Icons.Filled.ChildFriendly, MaleRingEmerald),
        Triple(NewsCategory.GRADUATION, Icons.Filled.School, NightNavy),
        Triple(NewsCategory.EVENT, Icons.Filled.Groups, Color(0xFF28537A)),
        Triple(NewsCategory.GENERAL, Icons.Filled.Campaign, AntiqueGold),
    )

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("خبر جديد", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }

            // Tree & Role Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "يظهر في شجرة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = treeName.ifBlank { "عائلتك" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AntiqueGoldSoft,
                    ) {
                        Text(
                            text = "• ${currentRole.arabicLabel}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = AntiqueGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            // Audience Picker ("لمن يظهر الخبر؟")
            Box {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAudienceMenu = true },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("لمن يظهر الخبر؟", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = if (audience == "contributors") "المساهمون والمشرفون فقط" else "الشجرة كلها",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null)
                    }
                }
                DropdownMenu(expanded = showAudienceMenu, onDismissRequest = { showAudienceMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("الشجرة كلها") },
                        onClick = { audience = "all"; showAudienceMenu = false },
                    )
                    DropdownMenuItem(
                        text = { Text("المساهمون والمشرفون فقط") },
                        onClick = { audience = "contributors"; showAudienceMenu = false },
                    )
                }
            }

            // 2×3 Category Grid
            Text("نوع الخبر *", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                categoryItems.chunked(2).forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { (cat, icon, tint) ->
                            val selected = category == cat
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) tint.copy(alpha = 0.12f) else MaterialTheme.colorScheme.background,
                                border = BorderStroke(
                                    width = if (selected) 1.8.dp else 1.dp,
                                    color = if (selected) tint else MaterialTheme.colorScheme.outline,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clickable { category = cat },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) tint else tint.copy(alpha = 0.14f),
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (selected) PureWhite else tint,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = cat.shortLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(120) },
                label = { Text("عنوان الخبر *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("news_title_input"),
                shape = RoundedCornerShape(14.dp),
            )
            OutlinedTextField(
                value = body,
                onValueChange = { body = it.take(1000) },
                label = { Text("التفاصيل (اختياري)") },
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )

            // Optional Single Photo via Zero-Permission Android Photo Picker
            Text("صورة (اختياري)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            if (photoBitmap != null) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        bitmap = photoBitmap!!.asImageBitmap(),
                        contentDescription = "صورة الخبر",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                    Surface(
                        shape = CircleShape,
                        color = NightNavy.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(48.dp)
                            .clickable { photoBitmap = null; photoBase64 = "" },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Close, contentDescription = "حذف الصورة", tint = PureWhite, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("إضافة صورة من الجهاز")
                }
            }

            // Optional Location (Open Google Maps / Paste Link)
            Text("الموقع (اختياري)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")).apply {
                            setPackage("com.google.android.apps.maps")
                        }
                        runCatching { context.startActivity(intent) }.onFailure {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com")))
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("فتح خرائط Google", fontSize = 12.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val pasted = clipboard.getText()?.text?.trim().orEmpty()
                        if (pasted.isNotBlank()) locationUrl = pasted.take(500)
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("لصق الموقع", fontSize = 12.sp, maxLines = 1)
                }
            }
            if (locationUrl.isNotBlank()) {
                OutlinedTextField(
                    value = locationUrl,
                    onValueChange = { locationUrl = it.take(500) },
                    label = { Text("رابط أو اسم الموقع") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { locationUrl = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "مسح")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
            }

            Button(
                onClick = {
                    onPost(category, title, body, "", "", audience, locationUrl, photoBase64)
                },
                enabled = !isBusy && title.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("publish_news_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
            ) {
                Text("نشر الخبر", color = PureWhite, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchMembersSheet(
    members: List<FamilyMember>,
    onSelectMember: (FamilyMember) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val results = remember(members, query) {
        val q = query.trim()
        if (q.isEmpty()) members.sortedBy { it.name }.take(80)
        else members.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.fullName.contains(q, ignoreCase = true) ||
                it.branchName.contains(q, ignoreCase = true) ||
                it.birthCity.contains(q, ignoreCase = true)
        }.take(100)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("البحث في أفراد الشجرة (${members.size})", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("ابحث بالاسم أو الفرع أو المدينة...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("search_members_input"),
                shape = RoundedCornerShape(14.dp),
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(results, key = { it.id }) { m ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectMember(m) },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MemberAvatarCircle(gender = m.genderEnum, size = 40.dp, alive = m.alive)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.fullName.ifBlank { m.name }, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = listOfNotNull(
                                        m.branchName.takeIf { it.isNotBlank() }?.let { "فرع $it" },
                                        m.birthCity.takeIf { it.isNotBlank() },
                                        if (m.alive) "حي" else "متوفى",
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(shape = RoundedCornerShape(10.dp), color = SandStone) {
                                Text(
                                    text = "ج${m.generation + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NightNavy,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
