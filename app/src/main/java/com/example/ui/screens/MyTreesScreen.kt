package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FamilyTree
import com.example.ui.components.ArabicFormatting
import com.example.ui.components.ConcentricRingsBackground
import com.example.ui.components.GoldDotBadge
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.NightNavy
import com.example.ui.theme.NightNavySoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SandStone

@Composable
fun MyTreesScreen(
    trees: List<FamilyTree>,
    activeTreeId: String?,
    currentUserId: String,
    activeLivingCount: Int,
    onSelectAndOpenTree: (FamilyTree) -> Unit,
    onOpenStats: (FamilyTree) -> Unit,
    onCreateTree: () -> Unit,
    onJoinByCode: () -> Unit,
) {
    var filter by remember { mutableStateOf("all") } // all | owned | joined
    val filtered = remember(trees, filter, currentUserId) {
        when (filter) {
            "owned" -> trees.filter { it.ownerId == currentUserId }
            "joined" -> trees.filter { it.ownerId != currentUserId }
            else -> trees
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "أشجاري",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = ArabicFormatting.treesCount(trees.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(NightNavy)
                        .clickable { onCreateTree() }
                        .testTag("add_tree_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "إنشاء شجرة جديدة",
                        tint = PureWhite,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }

        // Segmented filter tabs matching Screenshot 3
        item {
            Surface(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf("all" to "الكل", "owned" to "أملكها", "joined" to "انضمت إليها").forEach { (key, label) ->
                        val selected = filter == key
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) MaterialTheme.colorScheme.surface else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable { filter = key }
                                .testTag("tree_filter_$key"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (filter == "joined") "لم تنضم إلى أي شجرة مشتركة بعد" else "لا توجد أشجار هنا بعد",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "أنشئ شجرتك الأولى أو أدخل رمز دعوة من أحد أفراد عائلتك.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onCreateTree,
                                colors = ButtonDefaults.buttonColors(containerColor = NightNavy),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text("إنشاء شجرة", color = PureWhite)
                            }
                            TextButton(onClick = onJoinByCode) {
                                Text("إدخال رمز دعوة", color = AntiqueGold)
                            }
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { tree ->
                val isOwner = tree.ownerId == currentUserId
                val isActive = tree.id == activeTreeId
                FeaturedTreeCard(
                    tree = tree,
                    isOwner = isOwner,
                    livingHint = if (isActive && activeLivingCount > 0) "$activeLivingCount على قيد الحياة" else null,
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    onOpen = { onSelectAndOpenTree(tree) },
                    onStats = { onOpenStats(tree) },
                )
            }
        }

        // Open unlimited capacity & cloud collaboration card (replacing annoying free-tier limits!)
        item {
            Spacer(Modifier.height(14.dp))
            Surface(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(22.dp),
                color = SandStone,
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(PureWhite),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AllInclusive,
                            contentDescription = null,
                            tint = AntiqueGold,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "سعة مفتوحة لمئات الأفراد",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = NightNavy,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "أضف جميع فروع عائلتك والأجيال دون قيود مزعجة مع مزامنة سحابية فورية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Join via invite code card
        item {
            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable { onJoinByCode() }
                    .testTag("my_trees_join_card"),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = NightNavy)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("الانضمام إلى شجرة العائلة", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "أدخل رمز الدعوة للانضمام والمساهمة في شجرة قريبك",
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
    }
}

@Composable
private fun FeaturedTreeCard(
    tree: FamilyTree,
    isOwner: Boolean,
    livingHint: String?,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
    onStats: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = NightNavy,
        modifier = modifier.clickable { onOpen() },
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            ConcentricRingsBackground(
                color = PureWhite.copy(alpha = 0.08f),
                centerFractionX = 0.18f,
                centerFractionY = 0.16f,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        GoldDotBadge(size = 8.dp)
                        Text(
                            text = if (isOwner) "شجرتك" else "شجرة مشتركة",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite.copy(alpha = 0.85f),
                        )
                    }
                    Text(
                        text = tree.name,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "آخر تحديث ${ArabicFormatting.formatRelativeTime(tree.updatedAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.7f),
                    )
                }

                // 3 KPI counters matching Screenshot 3
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    TreeMetric(tree.memberCount.toString(), "أفراد")
                    TreeMetric(tree.generationCount.toString(), "أجيال")
                    TreeMetric(
                        if (tree.memberUids.size <= 1) "١" else tree.memberUids.size.toString(),
                        "مساهمون",
                    )
                }

                // Tree stats row
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NightNavySoft.copy(alpha = 0.85f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onStats() }
                        .testTag("tree_card_stats_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(PureWhite.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.BarChart, contentDescription = null, tint = PureWhite)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "إحصاءات الشجرة",
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite,
                            )
                            Text(
                                text = buildString {
                                    append("${tree.memberCount} أفراد، ${tree.generationCount} أجيال")
                                    if (livingHint != null) append("، $livingHint")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.72f),
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = PureWhite.copy(alpha = 0.8f),
                        )
                    }
                }

                // Bottom row: Overlapping avatars + Open Tree pill button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.height(38.dp)) {
                        val shown = minOf(3, tree.memberCount.toInt().coerceAtLeast(1))
                        repeat(shown) { idx ->
                            Box(
                                modifier = Modifier
                                    .offset(x = (idx * 22).dp)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, NightNavy, CircleShape)
                                    .background(NightNavySoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (tree.memberCount > 3) {
                            Box(
                                modifier = Modifier
                                    .offset(x = (shown * 22).dp)
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, NightNavy, CircleShape)
                                    .background(NightNavySoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "+${tree.memberCount - 3}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite,
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = PureWhite.copy(alpha = 0.16f),
                        modifier = Modifier
                            .height(46.dp)
                            .clickable { onOpen() },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("فتح الشجرة", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TreeMetric(value: String, label: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = PureWhite,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = PureWhite.copy(alpha = 0.72f),
        )
    }
}
