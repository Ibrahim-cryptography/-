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
import com.example.data.FamilyMember
import com.example.data.Gender
import com.example.data.NewsCategory
import com.example.data.RelationType
import com.example.data.UserProfile
import com.example.ui.components.MemberAvatarCircle
import com.example.ui.components.shareText
import com.example.ui.state.TreeStats
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.FemaleRingRose
import com.example.ui.theme.MaleRingEmerald
import com.example.ui.theme.NightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SandStone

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
    isBusy: Boolean,
    onSaveNew: (
        name: String, fullName: String, gender: Gender, alive: Boolean,
        birthDate: String, deathDate: String, birthCity: String,
        branchName: String, phone: String, notes: String, relation: RelationType,
    ) -> Unit,
    onSaveEdit: (
        memberId: String, name: String, fullName: String, gender: Gender, alive: Boolean,
        birthDate: String, deathDate: String, birthCity: String,
        branchName: String, phone: String, notes: String,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val isEditing = editingMember != null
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

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = when {
                    isEditing -> "تعديل بيانات ${editingMember?.name}"
                    anchorMember != null -> "إضافة قريب لـ «${anchorMember.name}»"
                    else -> "إضافة فرد جديد للشجرة"
                },
                style = MaterialTheme.typography.titleLarge,
            )

            if (!isEditing && anchorMember != null) {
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
                    if (isEditing && editingMember != null) {
                        onSaveEdit(editingMember.id, name, fullName, gender, alive, birthDate, deathDate, birthCity, branchName, phone, notes)
                    } else {
                        onSaveNew(name, fullName, gender, alive, birthDate, deathDate, birthCity, branchName, phone, notes, relation)
                    }
                },
                enabled = !isBusy && name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_member_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
            ) {
                Text(if (isEditing) "حفظ التعديلات" else "إضافة إلى الشجرة", color = PureWhite)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberDetailSheet(
    member: FamilyMember,
    treeName: String,
    isSelfLinked: Boolean,
    onAddRelative: () -> Unit,
    onEdit: () -> Unit,
    onFocusInTree: () -> Unit,
    onLinkAsSelf: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                MemberAvatarCircle(gender = member.genderEnum, size = 64.dp, alive = member.alive)
                Column(modifier = Modifier.weight(1f)) {
                    Text(member.name, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                    if (member.fullName.isNotBlank()) {
                        Text(member.fullName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = buildString {
                            append(if (member.alive) "على قيد الحياة" else "رحمه الله")
                            if (member.branchName.isNotBlank()) append(" • فرع ${member.branchName}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (member.alive) MaleRingEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = {
                    shareText(
                        context,
                        "بطاقة نسب من شجرة «$treeName»:\nالاسم: ${member.fullName.ifBlank { member.name }}\nالمدينة: ${member.birthCity}\nالميلاد: ${member.birthDate}",
                        "مشاركة بطاقة الفرد",
                    )
                }) {
                    Icon(Icons.Filled.Share, contentDescription = "مشاركة البطاقة")
                }
            }

            if (member.birthDate.isNotBlank() || member.birthCity.isNotBlank() || member.phone.isNotBlank() || member.notes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (member.birthDate.isNotBlank()) Text("الميلاد: ${member.birthDate}", style = MaterialTheme.typography.bodyMedium)
                        if (member.deathDate.isNotBlank()) Text("الوفاة: ${member.deathDate}", style = MaterialTheme.typography.bodyMedium)
                        if (member.birthCity.isNotBlank()) Text("المدينة: ${member.birthCity}", style = MaterialTheme.typography.bodyMedium)
                        if (member.phone.isNotBlank()) Text("الجوال: ${member.phone}", style = MaterialTheme.typography.bodyMedium)
                        if (member.notes.isNotBlank()) Text(member.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onAddRelative,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إضافة قريب", color = PureWhite)
                }
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تعديل")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onFocusInTree,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("عرض في الشجرة")
                }
                if (!isSelfLinked) {
                    OutlinedButton(
                        onClick = onLinkAsSelf,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("هذا أنا")
                    }
                }
            }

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
    isBusy: Boolean,
    onPost: (category: NewsCategory, title: String, body: String, memberName: String, eventDate: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var category by remember { mutableStateOf(NewsCategory.BIRTH) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var memberName by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("نشر خبر عائلي", style = MaterialTheme.typography.titleLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NewsCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.arabicLabel) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NightNavy, selectedLabelColor = PureWhite),
                    )
                }
            }
            OutlinedTextField(value = title, onValueChange = { title = it.take(120) }, label = { Text("عنوان الخبر *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("news_title_input"), shape = RoundedCornerShape(14.dp))
            OutlinedTextField(value = memberName, onValueChange = { memberName = it.take(80) }, label = { Text("اسم الفرد المعني (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            OutlinedTextField(value = eventDate, onValueChange = { eventDate = it.take(40) }, label = { Text("تاريخ المناسبة (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            OutlinedTextField(value = body, onValueChange = { body = it.take(1000) }, label = { Text("تفاصيل الخبر") }, maxLines = 4, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            Button(
                onClick = { onPost(category, title, body, memberName, eventDate) },
                enabled = !isBusy && title.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("publish_news_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
            ) {
                Text("نشر الخبر لجميع أعضاء الشجرة", color = PureWhite)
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
