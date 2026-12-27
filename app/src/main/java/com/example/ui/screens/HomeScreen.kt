package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.FamilyMember
import com.example.data.FamilyTree
import com.example.data.Gender
import com.example.data.RelationType
import com.example.data.TreeRole
import com.example.data.UserProfile
import com.example.ui.components.ArabicFormatting
import com.example.ui.components.ConcentricRingsBackground
import com.example.ui.components.GoldDotBadge
import com.example.ui.components.MemberAvatarCircle
import com.example.ui.state.ImmediateFamily
import com.example.ui.state.TreeStats
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.InkNavy
import com.example.ui.theme.NightNavy
import com.example.ui.theme.NightNavyDeep
import com.example.ui.theme.NightNavySoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SandStone

@Composable
fun HomeScreen(
    activeTree: FamilyTree?,
    profile: UserProfile?,
    immediateFamily: ImmediateFamily,
    treeStats: TreeStats,
    newsCount: Int,
    currentRole: TreeRole = TreeRole.OWNER,
    onOpenTree: () -> Unit,
    onCreateTree: () -> Unit,
    onJoinTree: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPendingActions: () -> Unit,
    onOpenFirstSteps: () -> Unit,
    onOpenShareInvite: () -> Unit,
    onTriggerBackup: () -> Unit,
    onEditProfile: () -> Unit,
    onMemberClick: (FamilyMember) -> Unit,
    onQuickAddRelation: (FamilyMember?, RelationType) -> Unit,
    onOpenSiblings: () -> Unit = {},
    onOpenYourRole: () -> Unit = {},
) {
    var dismissCompletionCard by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Sweeping nocturnal navy top backdrop curve matching Screenshot 5
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(bottomStart = 44.dp, bottomEnd = 44.dp))
                .background(NightNavy),
        ) {
            ConcentricRingsBackground(
                color = PureWhite.copy(alpha = 0.08f),
                centerFractionX = 0.16f,
                centerFractionY = 0.35f,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                // Top Brand Header Row
                Row(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "شجرة",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = PureWhite,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(PureWhite.copy(alpha = 0.12f))
                                .clickable { onOpenSearch() }
                                .testTag("home_search_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "بحث في الشجرة",
                                tint = PureWhite,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(PureWhite.copy(alpha = 0.12f))
                                    .clickable { onOpenPendingActions() }
                                    .testTag("home_notifications_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = "أخبار العائلة",
                                    tint = PureWhite,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            if (newsCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .offset(x = (-2).dp, y = (-2).dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(AntiqueGoldLight),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = newsCount.coerceAtMost(9).toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = NightNavyDeep,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    if (activeTree == null) {
                        EmptyTreeHeroCard(
                            onCreateTree = onCreateTree,
                            onJoinTree = onJoinTree,
                        )
                    } else {
                        ActiveTreeHeroCard(
                            tree = activeTree,
                            stats = treeStats,
                            immediate = immediateFamily,
                            userName = profile?.displayName.orEmpty(),
                            currentRole = currentRole,
                            onOpenTree = onOpenTree,
                            onMemberClick = onMemberClick,
                            onQuickAddRelation = onQuickAddRelation,
                            onOpenSiblings = onOpenSiblings,
                            onOpenYourRole = onOpenYourRole,
                        )
                    }
                }
            }

            // Profile Completion Card matching Screenshot 5
            if (!dismissCompletionCard && profile != null) {
                val completed = profile.completionCount()
                item {
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable { onOpenFirstSteps() },
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        shadowElevation = 2.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (completed >= 4) "بياناتك مكتملة" else "التالي: أضف بياناتك",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = profile.missingFieldsLabel(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = { dismissCompletionCard = true },
                                    modifier = Modifier.testTag("dismiss_completion_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "إخفاء",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                LinearProgressIndicator(
                                    progress = { completed / 4f },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    color = AntiqueGold,
                                    trackColor = SandStone,
                                )
                                Text(
                                    text = "$completed من 4",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Button(
                                onClick = onEditProfile,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("complete_profile_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                            ) {
                                Text(
                                    text = if (completed >= 4) "تعديل بياناتك" else "أضف بياناتك",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite,
                                )
                            }
                        }
                    }
                }
            }

            // Quick Family Management Actions Row (Invite, Share, Cloud Backup)
            if (activeTree != null) {
                item {
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QuickActionTile(
                            icon = Icons.Filled.GroupAdd,
                            label = "دعوة العائلة",
                            modifier = Modifier.weight(1f).testTag("home_invite_action"),
                            onClick = onOpenShareInvite,
                        )
                        QuickActionTile(
                            icon = Icons.Filled.Share,
                            label = "مشاركة",
                            modifier = Modifier.weight(1f).testTag("home_share_action"),
                            onClick = onOpenShareInvite,
                        )
                        QuickActionTile(
                            icon = Icons.Filled.CloudDone,
                            label = "نسخ سحابي",
                            modifier = Modifier.weight(1f).testTag("home_backup_action"),
                            onClick = onTriggerBackup,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveTreeHeroCard(
    tree: FamilyTree,
    stats: TreeStats,
    immediate: ImmediateFamily,
    userName: String,
    currentRole: TreeRole,
    onOpenTree: () -> Unit,
    onMemberClick: (FamilyMember) -> Unit,
    onQuickAddRelation: (FamilyMember?, RelationType) -> Unit,
    onOpenSiblings: () -> Unit,
    onOpenYourRole: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_skyline_1798260088466)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(NightNavy),
    ) {
        // Atmospheric night heritage village illustration smoothly faded into hero card
        AsyncImage(
            model = R.drawable.img_hero_skyline_1798260088466,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .align(Alignment.TopCenter),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to NightNavyDeep.copy(alpha = 0.25f),
                            0.55f to NightNavy.copy(alpha = 0.72f),
                            1.0f to NightNavy,
                        )
                    )
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top label & Open Tree pill button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        GoldDotBadge(size = 8.dp)
                        Text(
                            text = "شجرتك",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite.copy(alpha = 0.85f),
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AntiqueGoldLight.copy(alpha = 0.22f),
                            modifier = Modifier.clickable { onOpenYourRole() },
                        ) {
                            Text(
                                text = currentRole.arabicLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = AntiqueGoldLight,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tree.name,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${ArabicFormatting.membersCount(stats.totalMembers.coerceAtLeast(tree.memberCount.toInt()))}، ${ArabicFormatting.generationsCount(stats.generationCount.coerceAtLeast(tree.generationCount.toInt()))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.72f),
                    )
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = PureWhite.copy(alpha = 0.16f),
                    modifier = Modifier
                        .clickable { onOpenTree() }
                        .height(48.dp)
                        .testTag("home_open_tree_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "فتح الشجرة",
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            // Row 1: Parents (Father & Mother)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ParentTile(
                    member = immediate.father,
                    emptyLabel = "أضف والدك",
                    relationLabel = "والدك",
                    gender = Gender.MALE,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (immediate.father != null) onMemberClick(immediate.father)
                        else onQuickAddRelation(immediate.self, RelationType.FATHER)
                    },
                )
                ParentTile(
                    member = immediate.mother,
                    emptyLabel = "أضف والدتك",
                    relationLabel = "والدتك",
                    gender = Gender.FEMALE,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (immediate.mother != null) onMemberClick(immediate.mother)
                        else onQuickAddRelation(immediate.self, RelationType.MOTHER)
                    },
                )
            }

            // Row 2: Siblings | Self (White elevated highlight card!) | Spouse
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Siblings tile (clean max-2 avatars + "+N" badge for large families)
                val extraSibs = (immediate.siblings.size - 2).coerceAtLeast(0)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = NightNavySoft.copy(alpha = 0.85f),
                    modifier = Modifier
                        .weight(1f)
                        .height(114.dp)
                        .clickable {
                            if (immediate.siblings.isNotEmpty()) onOpenSiblings()
                            else if (currentRole.canEdit) onQuickAddRelation(immediate.self, RelationType.BROTHER)
                        }
                        .testTag("home_siblings_tile"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (immediate.siblings.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(PureWhite.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = PureWhite)
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    immediate.siblings.take(2).forEachIndexed { idx, sib ->
                                        MemberAvatarCircle(
                                            gender = sib.genderEnum,
                                            size = 32.dp,
                                            ringWidth = 1.5.dp,
                                            modifier = Modifier.offset(x = if (idx == 0) 6.dp else (-4).dp),
                                        )
                                    }
                                    if (extraSibs > 0) {
                                        Box(
                                            modifier = Modifier
                                                .offset(x = (-10).dp)
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(AntiqueGoldLight)
                                                .border(1.5.dp, NightNavy, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "+$extraSibs",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = NightNavyDeep,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (immediate.siblings.isEmpty()) "أضف إخوتك" else "إخوتك",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite,
                            maxLines = 1,
                        )
                        if (immediate.siblings.isNotEmpty()) {
                            Text(
                                text = if (immediate.siblings.size <= 2) {
                                    immediate.siblings.joinToString("، ") { it.name }
                                } else {
                                    "${immediate.siblings.size} إخوة • عرض الكل"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                                color = PureWhite.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Self white elevated card matching Screenshot 5 centerpiece
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PureWhite,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .weight(1.05f)
                        .height(122.dp)
                        .clickable {
                            immediate.self?.let { onMemberClick(it) }
                                ?: onQuickAddRelation(null, RelationType.STANDALONE)
                        }
                        .testTag("home_self_tile"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        MemberAvatarCircle(
                            gender = immediate.self?.genderEnum ?: Gender.MALE,
                            size = 44.dp,
                            ringWidth = 2.dp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = immediate.self?.name ?: userName.ifBlank { "أنت" },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = InkNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "أنت",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF6C757E),
                        )
                    }
                }

                // Spouse tile (dashed border if empty)
                val spouse = immediate.spouses.firstOrNull()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(114.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .then(
                            if (spouse == null) Modifier.dashedRoundBorder(PureWhite.copy(alpha = 0.35f), 18.dp)
                            else Modifier.background(NightNavySoft.copy(alpha = 0.85f))
                        )
                        .clickable {
                            if (spouse != null) onMemberClick(spouse)
                            else onQuickAddRelation(immediate.self, RelationType.SPOUSE)
                        }
                        .testTag("home_spouse_tile"),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(8.dp),
                    ) {
                        if (spouse == null) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(PureWhite.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = PureWhite)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (immediate.self?.genderEnum == Gender.FEMALE) "زوجك" else "زوجتك",
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite,
                            )
                        } else {
                            MemberAvatarCircle(gender = spouse.genderEnum, size = 34.dp, ringWidth = 1.5.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = spouse.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (spouse.genderEnum == Gender.FEMALE) "زوجتك" else "زوجك",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.72f),
                            )
                        }
                    }
                }
            }

            // Row 3: Children full-width dashed tile
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .then(
                        if (immediate.children.isEmpty()) Modifier.dashedRoundBorder(PureWhite.copy(alpha = 0.35f), 16.dp)
                        else Modifier.background(NightNavySoft.copy(alpha = 0.8f))
                    )
                    .clickable { onQuickAddRelation(immediate.self, RelationType.SON) }
                    .testTag("home_children_tile"),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(PureWhite.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "إضافة أبناء",
                            tint = PureWhite,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = if (immediate.children.isEmpty()) "أبناؤك"
                        else "أبناؤك (${immediate.children.size}): ${immediate.children.take(3).joinToString("، ") { it.name }}",
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ParentTile(
    member: FamilyMember?,
    emptyLabel: String,
    relationLabel: String,
    gender: Gender,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NightNavySoft.copy(alpha = 0.82f),
        modifier = modifier
            .height(66.dp)
            .clickable { onClick() },
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (member != null) {
                MemberAvatarCircle(gender = member.genderEnum, size = 38.dp, ringWidth = 1.5.dp, alive = member.alive)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = member.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = relationLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.68f),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(PureWhite.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = emptyLabel, tint = PureWhite, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = emptyLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun EmptyTreeHeroCard(
    onCreateTree: () -> Unit,
    onJoinTree: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = NightNavy,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box {
            ConcentricRingsBackground(color = PureWhite.copy(alpha = 0.08f))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(PureWhite.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountTree,
                        contentDescription = null,
                        tint = AntiqueGoldLight,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Text(
                    text = "ابدأ شجرة عائلتك",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                )
                Text(
                    text = "أنشئ شجرة جديدة لحفظ أنساب أسرتك أو انضم إلى شجرة قائمة عبر رمز الدعوة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onCreateTree,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("empty_create_tree_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                ) {
                    Text("إنشاء شجرة جديدة", color = PureWhite)
                }
                OutlinedButton(
                    onClick = onJoinTree,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("empty_join_tree_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.35f)),
                ) {
                    Text("الانضمام عبر رمز دعوة", color = PureWhite)
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
            .height(78.dp)
            .clickable { onClick() },
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = NightNavy,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun Modifier.dashedRoundBorder(color: Color, cornerRadius: androidx.compose.ui.unit.Dp): Modifier =
    this.drawBehind {
        val stroke = Stroke(
            width = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
        )
        drawRoundRect(
            color = color,
            cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
            style = stroke,
        )
    }
