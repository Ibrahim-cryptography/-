package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FamilyMember
import com.example.data.FamilyTree
import com.example.ui.components.ArabicFormatting
import com.example.ui.components.ConcentricRingsBackground
import com.example.ui.components.GoldDotBadge
import com.example.ui.components.MemberAvatarCircle
import com.example.ui.components.shareText
import com.example.ui.state.OutlineNode
import com.example.ui.state.TreeAnalytics
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.InkNavy
import com.example.ui.theme.NightNavy
import com.example.ui.theme.NightNavySoft
import com.example.ui.theme.PureWhite
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 1) Collapsible Indented Outline List View (matching Reference Screenshot 3)
 */
@Composable
fun TreeOutlineView(
    tree: FamilyTree,
    members: List<FamilyMember>,
    selfMemberId: String?,
    onMemberClick: (FamilyMember) -> Unit,
) {
    val roots = remember(members) { TreeAnalytics.buildOutlineRoots(members) }
    var selectedRootIndex by remember(roots.size) { mutableStateOf(0) }
    val activeRoot = roots.getOrNull(selectedRootIndex) ?: roots.firstOrNull()
    val expandedMap = remember { mutableStateMapOf<String, Boolean>() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(top = 104.dp, bottom = 112.dp, start = 16.dp, end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (activeRoot == null) {
            item {
                Text(
                    "لا يوجد أفراد في الشجرة بعد",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 48.dp),
                )
            }
            return@LazyColumn
        }

        // Breadcrumb chips if multiple roots exist
        if (roots.size > 1) {
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    roots.forEachIndexed { idx, root ->
                        val selected = idx == selectedRootIndex
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) NightNavy else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (selected) NightNavy else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.clickable { selectedRootIndex = idx },
                        ) {
                            Text(
                                text = root.member.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        // Root Hero Summary Card matching Screenshot 3
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .clickable { onMemberClick(activeRoot.member) },
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    MemberAvatarCircle(
                        gender = activeRoot.member.genderEnum,
                        size = 56.dp,
                        ringWidth = 2.5.dp,
                        alive = activeRoot.member.alive,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = activeRoot.member.fullName.ifBlank { "${activeRoot.member.name} • ${tree.name}" },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlineBadgePill("الجيل ${activeRoot.member.generation + 1}")
                            if (activeRoot.children.isNotEmpty()) {
                                OutlineBadgePill("${activeRoot.children.size} أبناء")
                            }
                            if (activeRoot.descendantsCount > 0) {
                                OutlineBadgePill("${activeRoot.descendantsCount} من ذريته")
                            }
                        }
                    }
                }
            }
        }

        // Collapsible indented children tree
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (activeRoot.children.isEmpty()) {
                        Text(
                            "لم يُضف أبناء بعد لهذا الجذر.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    } else {
                        activeRoot.children.forEach { child ->
                            OutlineTreeRow(
                                node = child,
                                depth = 0,
                                selfMemberId = selfMemberId,
                                expandedMap = expandedMap,
                                onMemberClick = onMemberClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OutlineTreeRow(
    node: OutlineNode,
    depth: Int,
    selfMemberId: String?,
    expandedMap: MutableMap<String, Boolean>,
    onMemberClick: (FamilyMember) -> Unit,
) {
    val isExpanded = expandedMap[node.member.id] ?: (depth == 0)
    val hasChildren = node.children.isNotEmpty()
    val isSelf = node.member.id == selfMemberId

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (depth * 14).coerceAtMost(70).dp),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (depth > 0) MaterialTheme.colorScheme.background.copy(alpha = 0.65f) else Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onMemberClick(node.member) },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Vertical gold accent bar
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isSelf || isExpanded) AntiqueGoldLight else MaterialTheme.colorScheme.outline),
                )
                MemberAvatarCircle(
                    gender = node.member.genderEnum,
                    size = 40.dp,
                    ringWidth = 1.8.dp,
                    alive = node.member.alive,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = node.member.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isSelf) {
                            Surface(shape = RoundedCornerShape(8.dp), color = AntiqueGoldLight.copy(alpha = 0.2f)) {
                                Text(
                                    text = "أنت",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AntiqueGoldLight,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    if (!node.member.alive) {
                        Text("رحمه الله", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (hasChildren) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(30.dp)
                            .clickable { expandedMap[node.member.id] = !isExpanded },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = node.children.size.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Filled.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = if (isExpanded) "طي" else "توسيع",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(28.dp)
                            .clickable { expandedMap[node.member.id] = !isExpanded },
                    )
                }
            }
        }
        AnimatedVisibility(visible = hasChildren && isExpanded) {
            Column(
                modifier = Modifier.padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                node.children.forEach { kid ->
                    OutlineTreeRow(
                        node = kid,
                        depth = depth + 1,
                        selfMemberId = selfMemberId,
                        expandedMap = expandedMap,
                        onMemberClick = onMemberClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun OutlineBadgePill(text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/**
 * 2) Interactive Sunburst / Fan Chart View (matching Reference Screenshot 5)
 */
@Composable
fun TreeSunburstView(
    tree: FamilyTree,
    members: List<FamilyMember>,
    selfMemberId: String?,
    onMemberClick: (FamilyMember) -> Unit,
) {
    val root = remember(members, selfMemberId) { TreeAnalytics.findEarliestRoot(members, selfMemberId) }
    val chart = remember(root, selfMemberId, members) { TreeAnalytics.buildSunburstLayout(root, selfMemberId, members) }
    var selectedMember by remember(chart.root?.id) { mutableStateOf(chart.root) }

    val surfaceBg = MaterialTheme.colorScheme.background
    val ringBorderColor = MaterialTheme.colorScheme.background

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 88.dp, bottom = 92.dp, start = 16.dp, end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (chart.root == null) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("أضف أفراداً لعرض المخطط الدائري", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Column
        }

        // Interactive Sunburst Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(chart) {
                        detectTapGestures { tapOffset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = tapOffset.x - cx
                            val dy = tapOffset.y - cy
                            val dist = sqrt(dx * dx + dy * dy)
                            val maxR = minOf(size.width, size.height) / 2f - 8f
                            val innerR = maxR * 0.28f
                            if (dist <= innerR) {
                                selectedMember = chart.root
                                return@detectTapGestures
                            }
                            if (dist > maxR) return@detectTapGestures
                            val ringW = (maxR - innerR) / chart.maxRing.coerceAtLeast(1)
                            val tappedRing = ((dist - innerR) / ringW).toInt() + 1
                            var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                            if (angle < -90f) angle += 360f
                            val hit = chart.sectors.firstOrNull { s ->
                                s.ring == tappedRing &&
                                    angle >= s.startAngle &&
                                    angle <= s.startAngle + s.sweepAngle
                            }
                            if (hit != null) {
                                selectedMember = hit.member
                            }
                        }
                    },
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxR = size.minDimension / 2f - 8f
                val innerR = maxR * 0.28f
                val ringW = (maxR - innerR) / chart.maxRing.coerceAtLeast(1)

                // Draw outer-to-inner sectors
                val paintText = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    textAlign = android.graphics.Paint.Align.CENTER
                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                }

                for (sector in chart.sectors) {
                    val outerRadius = innerR + sector.ring * ringW
                    val midRadius = outerRadius - ringW / 2f
                    val isSelected = selectedMember?.id == sector.member.id
                    val fillColor = when {
                        isSelected -> AntiqueGoldLight
                        sector.isSelfLineage -> Color(0xFF396182)
                        sector.ring % 2 == 1 -> NightNavySoft
                        else -> Color(0xFF426787)
                    }
                    val topLeft = Offset(cx - midRadius, cy - midRadius)
                    val arcSize = Size(midRadius * 2f, midRadius * 2f)

                    drawArc(
                        color = fillColor,
                        startAngle = sector.startAngle,
                        sweepAngle = sector.sweepAngle,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = ringW - 2f),
                    )
                    // Thin divider stroke
                    drawArc(
                        color = if (sector.isSelfLineage) AntiqueGoldLight else ringBorderColor,
                        startAngle = sector.startAngle,
                        sweepAngle = sector.sweepAngle,
                        useCenter = false,
                        topLeft = Offset(cx - outerRadius, cy - outerRadius),
                        size = Size(outerRadius * 2f, outerRadius * 2f),
                        style = Stroke(width = if (sector.isSelfLineage) 3f else 2f),
                    )

                    // Draw label if arc is wide enough
                    if (sector.sweepAngle >= 18f) {
                        val midRad = ((sector.startAngle + sector.sweepAngle / 2f) * PI / 180.0)
                        val tx = (cx + midRadius * cos(midRad)).toFloat()
                        val ty = (cy + midRadius * sin(midRad)).toFloat() + 6f
                        paintText.color = if (isSelected) android.graphics.Color.parseColor("#08253E") else android.graphics.Color.WHITE
                        paintText.textSize = (ringW * 0.28f).coerceIn(22f, 36f)
                        val label = if (sector.member.name.length > 9) sector.member.name.take(8) + "…" else sector.member.name
                        drawContext.canvas.nativeCanvas.drawText(label, tx, ty, paintText)
                    }
                }

                // Center Root Circle
                drawCircle(color = NightNavy, radius = innerR - 2f, center = Offset(cx, cy))
                drawCircle(color = AntiqueGoldLight, radius = innerR - 2f, center = Offset(cx, cy), style = Stroke(width = 3f))
                paintText.color = android.graphics.Color.WHITE
                paintText.textSize = (innerR * 0.34f).coerceIn(28f, 48f)
                drawContext.canvas.nativeCanvas.drawText(chart.root.name.take(10), cx, cy + 4f, paintText)
                paintText.color = android.graphics.Color.parseColor("#C9D3DC")
                paintText.textSize = (innerR * 0.18f).coerceIn(18f, 26f)
                drawContext.canvas.nativeCanvas.drawText(ArabicFormatting.membersCount(chart.totalInChart), cx, cy + innerR * 0.34f, paintText)
            }
        }

        // Selected Member Summary Card matching Screenshot 5
        val focused = selectedMember ?: chart.root
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clickable { onMemberClick(focused) },
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (focused.id == chart.root.id) "${focused.name}، الجدّ الأعلى" else focused.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${ArabicFormatting.membersCount(members.size)} في الشجرة، ${ArabicFormatting.generationsCount(chart.maxRing + 1)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AntiqueGoldLight.copy(alpha = 0.18f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        GoldDotBadge(size = 7.dp)
                        Text("سلسلة نسبك", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = AntiqueGoldLight)
                    }
                }
            }
        }

        // Top descendants highlight card matching Screenshot 5
        chart.topAncestorWithDescendants?.let { (topM, descCount) ->
            Row(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.clickable { onMemberClick(topM) },
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("أكثر أبنائه ذرية", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(topM.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                        Text(ArabicFormatting.membersCount(descCount), style = MaterialTheme.typography.bodySmall, color = AntiqueGoldLight)
                    }
                }
            }
        }
    }
}

/**
 * 3) Vertical Connected Lineage Timeline View ("سلسلة نسبي", matching Reference Screenshot 13)
 */
@Composable
fun TreeLineageTimelineView(
    tree: FamilyTree,
    members: List<FamilyMember>,
    selfMemberId: String?,
    onMemberClick: (FamilyMember) -> Unit,
) {
    val context = LocalContext.current
    val selfMember = remember(members, selfMemberId) {
        members.firstOrNull { it.id == selfMemberId }
            ?: members.firstOrNull { it.linkedUserId.isNotBlank() }
            ?: members.maxByOrNull { it.generation }
    }
    val lineage = remember(selfMember, members, tree.name) {
        TreeAnalytics.buildLineageChain(selfMember, members, tree.name)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(top = 104.dp, bottom = 112.dp, start = 16.dp, end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (lineage.steps.isEmpty()) {
            item {
                Text(
                    "حدّد «هذا أنا» في بطاقة فردك لعرض سلسلة نسبك الكاملة.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 48.dp, start = 24.dp, end = 24.dp),
                )
            }
            return@LazyColumn
        }

        // Top Navy Hero Card matching Screenshot 13
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = NightNavy,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
            ) {
                Box {
                    ConcentricRingsBackground(color = PureWhite.copy(alpha = 0.08f), centerFractionX = 0.16f, centerFractionY = 0.18f)
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            GoldDotBadge(size = 8.dp)
                            Text("سلسلة نسبي", style = MaterialTheme.typography.labelLarge, color = AntiqueGoldLight)
                        }
                        Text(
                            text = lineage.fullChainText,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = PureWhite,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${ArabicFormatting.generationsCount(lineage.generationCount)} حتى الجدّ الأعلى",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.82f),
                            )
                            Button(
                                onClick = {
                                    shareText(
                                        context,
                                        "سلسلة نسبي في شجرة «${tree.name}»:\n${lineage.fullChainText}\n(${ArabicFormatting.generationsCount(lineage.generationCount)} حتى الجدّ الأعلى)",
                                        "مشاركة سلسلة النسب",
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = PureWhite)
                                Spacer(Modifier.width(6.dp))
                                Text("مشاركة", color = PureWhite, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Connected vertical timeline steps
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
            ) {
                lineage.steps.forEachIndexed { idx, step ->
                    val isLast = idx == lineage.steps.lastIndex
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Left/Start Avatar + Vertical Connector + Gold Number Badge
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(contentAlignment = Alignment.BottomEnd) {
                                MemberAvatarCircle(
                                    gender = step.member.genderEnum,
                                    size = 54.dp,
                                    ringWidth = 2.dp,
                                    alive = step.member.alive,
                                    modifier = Modifier.clickable { onMemberClick(step.member) },
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = AntiqueGoldLight,
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.background),
                                    modifier = Modifier.size(22.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = step.generationNumber.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                            color = InkNavy,
                                        )
                                    }
                                }
                            }
                            if (!isLast) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(34.dp)
                                        .background(Color(0xFF7CA5C8)),
                                )
                            }
                        }

                        // Step Detail Card
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .padding(bottom = if (isLast) 0.dp else 10.dp)
                                .clickable { onMemberClick(step.member) },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = step.member.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (step.isSelf) {
                                        Text("أنت", style = MaterialTheme.typography.labelMedium, color = AntiqueGoldLight)
                                    } else if (step.isEarliestAncestor) {
                                        Text("الجدّ الأعلى", style = MaterialTheme.typography.labelMedium, color = AntiqueGoldLight)
                                    }
                                    if (step.siblingNote.isNotBlank()) {
                                        Text(step.siblingNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                step.spouse?.let { sp ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.clickable { onMemberClick(sp) },
                                    ) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(sp.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                            Text(
                                                if (sp.genderEnum == com.example.data.Gender.FEMALE) "زوجة" else "زوج",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        MemberAvatarCircle(gender = sp.genderEnum, size = 36.dp, ringWidth = 1.5.dp, alive = sp.alive)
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
