package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FamilyMember
import com.example.data.FamilyTree
import com.example.ui.components.ArabicFormatting
import com.example.ui.components.ConcentricRingsBackground
import com.example.ui.components.GoldDotBadge
import com.example.ui.components.shareText
import com.example.ui.state.TreeAnalytics
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.FemaleRingRose
import com.example.ui.theme.NightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SuccessEmerald
import java.util.Locale

/**
 * Full-screen Family Statistics screen matching Reference Screenshots 9, 10, 11, and 12.
 * 100% FREE — zero locked cards, zero paywalls, zero "Upgrade to Premium" prompts!
 */
@Composable
fun StatsScreen(
    tree: FamilyTree,
    members: List<FamilyMember>,
    selfMemberId: String?,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var onlySelfBranch by remember { mutableStateOf(false) }

    val stats = remember(members, selfMemberId, tree.name, onlySelfBranch) {
        TreeAnalytics.computeRichStats(members, selfMemberId, tree.name, onlySelfBranch)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top Header Bar
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { onBack() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "رجوع",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "إحصاءات",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = tree.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .size(48.dp)
                        .clickable {
                            shareText(
                                context,
                                "إحصاءات شجرة «${tree.name}»:\n" +
                                    "الأفراد: ${stats.totalMembers} | الأجيال: ${stats.generationCount}\n" +
                                    "الأحياء: ${stats.livingCount} (${stats.livingPercent}%) | المتوفون: ${stats.deceasedCount}\n" +
                                    "الذكور: ${stats.maleCount} | الإناث: ${stats.femaleCount}",
                                "مشاركة إحصاءات الشجرة",
                            )
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Share, contentDescription = "مشاركة الإحصاءات", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Toggle Pill: كل الشجرة | أنت وذريتك
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    StatsScopeTab(
                        label = "كل الشجرة",
                        icon = Icons.Filled.AccountTree,
                        selected = !onlySelfBranch,
                        modifier = Modifier.weight(1f),
                        onClick = { onlySelfBranch = false },
                    )
                    StatsScopeTab(
                        label = "أنت وذريتك",
                        icon = Icons.Filled.Timeline,
                        selected = onlySelfBranch,
                        modifier = Modifier.weight(1f),
                        onClick = { onlySelfBranch = true },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // Centered Title
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (onlySelfBranch) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = "أنت",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = tree.name.removePrefix("آل ").trim().take(1).ifBlank { "ش" },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = NightNavy,
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    text = stats.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stats.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        // Hero Navy Card: العائلة بالأرقام + Generation Bars
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = NightNavy,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Box {
                    ConcentricRingsBackground(color = PureWhite.copy(alpha = 0.08f), centerFractionX = 0.16f, centerFractionY = 0.14f)
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            GoldDotBadge(size = 8.dp)
                            Text(
                                text = if (onlySelfBranch) "الذرية بالأرقام" else "العائلة بالأرقام",
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite.copy(alpha = 0.85f),
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stats.totalMembers.toString(),
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = PureWhite,
                            )
                            Text(
                                text = if (stats.totalMembers == 1) "فرد" else "أفراد",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite.copy(alpha = 0.78f),
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                text = ArabicFormatting.generationsCount(stats.generationCount),
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite.copy(alpha = 0.9f),
                            )
                            if (stats.branchCount > 0 && !onlySelfBranch) {
                                Text(
                                    text = "${stats.branchCount} فروع",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PureWhite.copy(alpha = 0.9f),
                                )
                            }
                        }

                        if (stats.generationDistribution.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(PureWhite.copy(alpha = 0.06f))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "الأفراد في كل جيل",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhite.copy(alpha = 0.78f),
                                    textAlign = TextAlign.Center,
                                )
                                val maxCount = stats.generationDistribution.maxOf { it.second }.coerceAtLeast(1)
                                stats.generationDistribution.forEach { (gen, count) ->
                                    val isLargest = gen == stats.largestGeneration
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = "الجيل $gen",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PureWhite.copy(alpha = 0.85f),
                                            modifier = Modifier.width(56.dp),
                                        )
                                        LinearProgressIndicator(
                                            progress = { count.toFloat() / maxCount },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(6.dp)),
                                            color = if (isLargest) AntiqueGoldLight else PureWhite.copy(alpha = 0.75f),
                                            trackColor = PureWhite.copy(alpha = 0.14f),
                                        )
                                        Text(
                                            text = count.toString(),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (isLargest) AntiqueGoldLight else PureWhite,
                                            modifier = Modifier.width(28.dp),
                                            textAlign = TextAlign.End,
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    GoldDotBadge(size = 7.dp)
                                    Text(
                                        text = "أكبر أجيالها الجيل ${stats.largestGeneration}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = PureWhite,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        if (!stats.hasAnyBirthDate) {
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    Text(
                        text = "أضف تواريخ الميلاد لتكتمل بيانات الأعمار والأحداث.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        // In-laws Card (أنسباء العائلة)
        if (!onlySelfBranch) {
            item {
                StatsCardContainer(title = "أنسباء العائلة", icon = Icons.Filled.Group) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stats.inLawsCount.toString(),
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (stats.inLawsCount == 1) "فرد" else "أفراد",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    Text(
                        text = "لا يُحتسبون ضمن أفراد العائلة، وهم الأزواج والزوجات المنضمون من خارج خط الجد الأعلى في الشجرة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        // Living vs Deceased & Average Children Card (توزيع الأفراد)
        item {
            StatsCardContainer(title = "توزيع الأفراد", icon = Icons.Filled.Group) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "%${stats.livingPercent}",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "أحياء",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                LinearProgressIndicator(
                    progress = { stats.livingPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = SuccessEmerald,
                    trackColor = MaterialTheme.colorScheme.outline,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${stats.livingCount} أحياء", style = MaterialTheme.typography.bodySmall, color = SuccessEmerald)
                    Text("${stats.deceasedCount} متوفون", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("ذكور: ${stats.maleCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text("إناث: ${stats.femaleCount}", style = MaterialTheme.typography.bodySmall, color = FemaleRingRose)
                }
                Spacer(Modifier.height(4.dp))
                Text("متوسط عدد الأبناء لكل أسرة", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = "${String.format(Locale.US, "%.1f", stats.avgChildrenPerFamily)} ابن",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        // Data Completeness Card (اكتمال البيانات)
        item {
            StatsCardContainer(title = "اكتمال البيانات", icon = Icons.Filled.Edit) {
                Text(
                    text = "%${stats.completenessPercent}",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "أفراد اكتملت بياناتهم: ${stats.fullyCompleteCount} من ${stats.totalMembers}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                val denom = stats.totalMembers.coerceAtLeast(1).toFloat()
                Text("أكثر ما ينقص", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                RankedBarRow("تاريخ الميلاد", stats.missingBirthDateCount, denom, MaterialTheme.colorScheme.primary)
                RankedBarRow("مدينة الميلاد", stats.missingBirthCityCount, denom, AntiqueGoldLight)
                RankedBarRow("رقم التواصل", stats.missingPhoneCount, denom, MaterialTheme.colorScheme.tertiary)
            }
            Spacer(Modifier.height(12.dp))
        }

        // 100% FREE UNLOCKED CARD 1: الأسماء الأكثر شيوعًا في عائلتك
        item {
            StatsCardContainer(title = "الأسماء الأكثر شيوعًا في عائلتك", icon = Icons.Filled.Badge) {
                if (stats.topMaleNames.isEmpty() && stats.topFemaleNames.isEmpty()) {
                    Text("ستظهر الأسماء الأكثر تكراراً هنا تلقائياً.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    if (stats.topMaleNames.isNotEmpty()) {
                        Text("أسماء الذكور", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val maxM = stats.topMaleNames.maxOf { it.second }.toFloat().coerceAtLeast(1f)
                        stats.topMaleNames.forEach { (name, count) ->
                            RankedBarRow(name, count, maxM, MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (stats.topFemaleNames.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text("أسماء الإناث", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val maxF = stats.topFemaleNames.maxOf { it.second }.toFloat().coerceAtLeast(1f)
                        stats.topFemaleNames.forEach { (name, count) ->
                            RankedBarRow(name, count, maxF, FemaleRingRose)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // 100% FREE UNLOCKED CARD 2: مدن الميلاد في عائلتك
        item {
            StatsCardContainer(title = "مدن الميلاد في عائلتك", icon = Icons.Filled.LocationCity) {
                if (stats.birthCities.isEmpty()) {
                    Text(
                        "أضف مدن الميلاد في بطاقات الأفراد لتظهر هنا مرتّبة تلقائياً مجاناً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val maxC = stats.birthCities.maxOf { it.second }.toFloat().coerceAtLeast(1f)
                    stats.birthCities.forEach { (city, count) ->
                        RankedBarRow(city, count, maxC, AntiqueGoldLight)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // 100% FREE UNLOCKED CARD 3: نمو شجرة عائلتك
        item {
            StatsCardContainer(title = "نمو شجرة عائلتك", icon = Icons.Filled.TrendingUp) {
                if (stats.monthlyGrowth.isEmpty()) {
                    Text(
                        "سيظهر نمو شجرة عائلتك شهراً بعد شهر كلما أضفت أفراداً جدداً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val maxG = stats.monthlyGrowth.maxOf { it.second }.toFloat().coerceAtLeast(1f)
                    stats.monthlyGrowth.forEach { (month, count) ->
                        RankedBarRow(month, count, maxG, SuccessEmerald)
                    }
                }
            }
            Spacer(Modifier.height(16.dp).windowInsetsPadding(WindowInsets.navigationBars))
        }
    }
}

@Composable
private fun StatsScopeTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
        modifier = modifier
            .height(46.dp)
            .clickable { onClick() },
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatsCardContainer(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(icon, contentDescription = null, tint = AntiqueGoldLight, modifier = Modifier.size(18.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            content()
        }
    }
}

@Composable
private fun RankedBarRow(
    label: String,
    count: Int,
    maxCount: Float,
    color: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
            Text(count.toString(), style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LinearProgressIndicator(
            progress = { (count / maxCount).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(6.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }
}
