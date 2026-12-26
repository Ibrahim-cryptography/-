package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FamilyMember
import com.example.data.FamilyTree
import com.example.ui.components.ArabicFormatting
import com.example.ui.components.MemberAvatarCircle
import com.example.ui.state.ComputedTreeLayout
import com.example.ui.state.TreeLayoutEngine
import com.example.ui.state.TreeLayoutMode
import com.example.ui.state.TreeNodeLayout
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.ConnectorLine
import com.example.ui.theme.InkNavy
import com.example.ui.theme.NightNavy
import com.example.ui.theme.PureWhite
import kotlin.math.roundToInt

enum class TreeViewType {
    TREE,
    OUTLINE,
    SUNBURST,
    LINEAGE,
}

@Composable
fun TreeViewerScreen(
    tree: FamilyTree,
    members: List<FamilyMember>,
    layout: ComputedTreeLayout,
    layoutMode: TreeLayoutMode,
    focusMemberId: String?,
    selfMemberId: String?,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenOptions: () -> Unit,
    onToggleLayoutMode: () -> Unit,
    onToggleCollapse: (String) -> Unit,
    onMemberClick: (FamilyMember) -> Unit,
    onAddRelativeClick: (FamilyMember?) -> Unit,
    onFocusConsumed: () -> Unit,
) {
    BackHandler { onBack() }

    val density = LocalDensity.current
    var scale by remember(tree.id) { mutableFloatStateOf(0.95f) }
    var offsetX by remember(tree.id) { mutableFloatStateOf(0f) }
    var offsetY by remember(tree.id) { mutableFloatStateOf(0f) }
    var activeView by remember(tree.id) { mutableStateOf(TreeViewType.TREE) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val viewportW = constraints.maxWidth.toFloat()
        val viewportH = constraints.maxHeight.toFloat()
        val densityPx = density.density

        fun fitTreeToScreen() {
            if (layout.nodes.isEmpty()) return
            val contentW = layout.boundsWidth * densityPx
            val contentH = layout.boundsHeight * densityPx
            val fitScale = minOf(
                (viewportW * 0.92f) / contentW.coerceAtLeast(1f),
                (viewportH * 0.76f) / contentH.coerceAtLeast(1f),
            ).coerceIn(0.28f, 1.15f)
            scale = fitScale
            offsetX = (viewportW - contentW * fitScale) / 2f
            offsetY = (viewportH * 0.14f).coerceAtLeast(96f * densityPx)
        }

        fun centerOnMember(targetId: String?) {
            val node = layout.nodes.firstOrNull { it.member.id == targetId }
                ?: layout.nodes.firstOrNull() ?: return
            val targetScale = scale.coerceIn(0.85f, 1.25f)
            scale = targetScale
            val nx = node.centerX * densityPx
            val ny = (node.topY + TreeLayoutEngine.NODE_HEIGHT_PX / 2f) * densityPx
            offsetX = viewportW / 2f - nx * targetScale
            offsetY = viewportH / 2f - ny * targetScale
        }

        // Initial fit when nodes first load
        LaunchedEffect(tree.id, layout.nodes.isNotEmpty()) {
            if (layout.nodes.isNotEmpty() && offsetX == 0f && offsetY == 0f) {
                fitTreeToScreen()
            }
        }

        // Jump to searched/focused member
        LaunchedEffect(focusMemberId, layout.nodes) {
            if (focusMemberId != null && layout.nodes.isNotEmpty()) {
                centerOnMember(focusMemberId)
                onFocusConsumed()
            }
        }

        when (activeView) {
            TreeViewType.TREE -> {
                // Interactive LTR coordinate space so Canvas lines & node offsets align 100% accurately
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(tree.id) {
                        detectTransformGestures { centroid, pan, zoom, _ ->
                            val oldScale = scale
                            val newScale = (oldScale * zoom).coerceIn(0.25f, 2.4f)
                            val zoomFactor = newScale / oldScale
                            offsetX = centroid.x - (centroid.x - offsetX) * zoomFactor + pan.x
                            offsetY = centroid.y - (centroid.y - offsetY) * zoomFactor + pan.y
                            scale = newScale
                        }
                    },
            ) {
                // Viewport culling window for smooth 60fps with 500+ members!
                val marginPx = 260f / scale.coerceAtLeast(0.25f)
                val visibleLeftDp = (-offsetX / scale - marginPx) / densityPx
                val visibleRightDp = ((viewportW - offsetX) / scale + marginPx) / densityPx
                val visibleTopDp = (-offsetY / scale - marginPx) / densityPx
                val visibleBottomDp = ((viewportH - offsetY) / scale + marginPx) / densityPx

                Box(
                    modifier = Modifier
                        .size(
                            width = layout.boundsWidth.dp,
                            height = layout.boundsHeight.dp,
                        )
                        .graphicsLayer {
                            translationX = offsetX
                            translationY = offsetY
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(0f, 0f)
                        },
                    contentAlignment = Alignment.TopStart,
                ) {
                    // Connector Lines Layer (Parent-Child solid orthogonal + Spouse dotted)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val dpToPx = densityPx
                        val solidStroke = 1.9.dp.toPx()
                        val dottedEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)

                        // Dotted spouse links (drawn behind cards so they connect edge-to-edge cleanly)
                        for (edge in layout.spouseEdges) {
                            val minX = minOf(edge.from.x, edge.to.x)
                            val maxX = maxOf(edge.from.x, edge.to.x)
                            if (maxX < visibleLeftDp || minX > visibleRightDp ||
                                edge.from.y < visibleTopDp || edge.from.y > visibleBottomDp
                            ) continue
                            drawLine(
                                color = ConnectorLine,
                                start = Offset(edge.from.x * dpToPx, edge.from.y * dpToPx),
                                end = Offset(edge.to.x * dpToPx, edge.to.y * dpToPx),
                                strokeWidth = solidStroke,
                                cap = StrokeCap.Round,
                                pathEffect = dottedEffect,
                            )
                        }

                        // Orthogonal parent-child links with crisp rounded joins
                        for (edge in layout.parentChildEdges) {
                            val minX = minOf(edge.parentPoint.x, edge.childPoint.x)
                            val maxX = maxOf(edge.parentPoint.x, edge.childPoint.x)
                            val minY = minOf(edge.parentPoint.y, edge.childPoint.y)
                            val maxY = maxOf(edge.parentPoint.y, edge.childPoint.y)
                            if (maxX < visibleLeftDp || minX > visibleRightDp ||
                                maxY < visibleTopDp || minY > visibleBottomDp
                            ) continue

                            val pX = edge.parentPoint.x * dpToPx
                            val pY = edge.parentPoint.y * dpToPx
                            val cX = edge.childPoint.x * dpToPx
                            val cY = edge.childPoint.y * dpToPx
                            val mY = edge.midY * dpToPx

                            drawLine(ConnectorLine, Offset(pX, pY), Offset(pX, mY), strokeWidth = solidStroke, cap = StrokeCap.Round)
                            drawLine(ConnectorLine, Offset(pX, mY), Offset(cX, mY), strokeWidth = solidStroke, cap = StrokeCap.Round)
                            drawLine(ConnectorLine, Offset(cX, mY), Offset(cX, cY), strokeWidth = solidStroke, cap = StrokeCap.Round)
                        }
                    }

                    // Visible Tree Nodes Layer — offset applied OUTSIDE RTL provider so X aligns 1:1 with Canvas!
                    layout.nodes.forEach { node ->
                        val nodeLeft = node.centerX - TreeLayoutEngine.NODE_WIDTH_PX / 2f
                        val nodeRight = node.centerX + TreeLayoutEngine.NODE_WIDTH_PX / 2f
                        val nodeBottom = node.topY + TreeLayoutEngine.NODE_HEIGHT_PX
                        if (nodeRight < visibleLeftDp || nodeLeft > visibleRightDp ||
                            nodeBottom < visibleTopDp || node.topY > visibleBottomDp
                        ) return@forEach

                        Box(
                            modifier = Modifier.offset {
                                IntOffset(
                                    (nodeLeft * densityPx).roundToInt(),
                                    (node.topY * densityPx).roundToInt(),
                                )
                            },
                        ) {
                            TreeNodeCard(
                                node = node,
                                isHighlighted = node.member.id == focusMemberId || node.member.id == selfMemberId,
                                onClick = { onMemberClick(node.member) },
                                onAddClick = { onAddRelativeClick(node.member) },
                                onToggleCollapse = { onToggleCollapse(node.member.id) },
                            )
                        }
                    }
                }
            }
        }

        // Empty tree center callout (TREE mode only)
        if (activeView == TreeViewType.TREE && layout.nodes.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp)
                    .clickable { onAddRelativeClick(null) },
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(32.dp))
                    Text("أضف أول فرد في الشجرة", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
            }
            TreeViewType.OUTLINE -> TreeOutlineView(
                tree = tree,
                members = members,
                selfMemberId = selfMemberId,
                onMemberClick = onMemberClick,
            )
            TreeViewType.SUNBURST -> TreeSunburstView(
                tree = tree,
                members = members,
                selfMemberId = selfMemberId,
                onMemberClick = onMemberClick,
            )
            TreeViewType.LINEAGE -> TreeLineageTimelineView(
                tree = tree,
                members = members,
                selfMemberId = selfMemberId,
                onMemberClick = onMemberClick,
            )
        }

        // Floating Rounded Top Header Pill matching Screenshot 1
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .shadow(10.dp, RoundedCornerShape(28.dp), ambientColor = NightNavy.copy(alpha = 0.1f)),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("tree_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "رجوع",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = tree.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${ArabicFormatting.membersCount(layout.nodes.size)}، ${ArabicFormatting.generationsCount(layout.generationCount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("tree_search_button"),
                ) {
                    Icon(Icons.Filled.Search, contentDescription = "بحث عن فرد", tint = MaterialTheme.colorScheme.onSurface)
                }
                IconButton(
                    onClick = onOpenStats,
                    modifier = Modifier.testTag("tree_stats_button"),
                ) {
                    Icon(Icons.Filled.BarChart, contentDescription = "إحصاءات الشجرة", tint = MaterialTheme.colorScheme.onSurface)
                }
                IconButton(
                    onClick = onOpenOptions,
                    modifier = Modifier.testTag("tree_more_button"),
                ) {
                    Icon(Icons.Filled.MoreHoriz, contentDescription = "خيارات الشجرة", tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        // Floating Vertical Zoom & Layout Pill (visible in TREE view)
        if (activeView == TreeViewType.TREE) {
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 14.dp)
                    .shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = NightNavy.copy(alpha = 0.12f)),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    IconButton(onClick = { scale = (scale * 1.25f).coerceAtMost(2.4f) }) {
                        Icon(Icons.Filled.Add, contentDescription = "تكبير", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    IconButton(onClick = { scale = (scale * 0.8f).coerceAtLeast(0.25f) }) {
                        Icon(Icons.Filled.Remove, contentDescription = "تصغير", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    IconButton(onClick = { fitTreeToScreen() }) {
                        Icon(Icons.Filled.FitScreen, contentDescription = "ملاءمة الشاشة", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    HorizontalDivider(modifier = Modifier.width(28.dp), color = MaterialTheme.colorScheme.outline)
                    IconButton(onClick = onToggleLayoutMode) {
                        Icon(
                            imageVector = Icons.Filled.AccountTree,
                            contentDescription = if (layoutMode == TreeLayoutMode.COMPACT) "عرض هرمي" else "عرض مدمج",
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        }

        // Floating View-Mode Switcher Pill (Tree / Outline / Sunburst / Lineage — ALL FREE!)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 16.dp, bottom = 24.dp)
                .shadow(10.dp, RoundedCornerShape(28.dp)),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                listOf(
                    Triple(TreeViewType.TREE, Icons.Filled.AccountTree, "عرض الشجرة"),
                    Triple(TreeViewType.OUTLINE, Icons.Filled.FormatListBulleted, "عرض القائمة"),
                    Triple(TreeViewType.SUNBURST, Icons.Filled.DonutLarge, "العرض الدائري"),
                    Triple(TreeViewType.LINEAGE, Icons.Filled.Timeline, "سلسلة نسبي"),
                ).forEach { (type, icon, label) ->
                    val selected = activeView == type
                    Surface(
                        shape = CircleShape,
                        color = if (selected) NightNavy else Color.Transparent,
                        modifier = Modifier
                            .size(48.dp)
                            .clickable { activeView = type },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (selected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        // Floating Dark Navy Re-Center Target Button matching reference screenshots
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 20.dp, bottom = 24.dp)
                .size(56.dp)
                .shadow(10.dp, RoundedCornerShape(18.dp))
                .clickable {
                    activeView = TreeViewType.TREE
                    centerOnMember(selfMemberId)
                }
                .testTag("tree_recenter_button"),
            shape = RoundedCornerShape(18.dp),
            color = NightNavy,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.CenterFocusStrong,
                    contentDescription = "توسيط حولك",
                    tint = PureWhite,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun TreeNodeCard(
    node: TreeNodeLayout,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    onAddClick: () -> Unit,
    onToggleCollapse: () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier.size(
                width = TreeLayoutEngine.NODE_WIDTH_PX.dp,
                height = TreeLayoutEngine.NODE_HEIGHT_PX.dp,
            ),
            contentAlignment = Alignment.TopCenter,
        ) {
            // Adaptive Name Card matching light & dark mode screenshots (exact Y: 24..82, vertical center = 53dp)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = if (isHighlighted) 8.dp else 3.dp,
                border = if (isHighlighted) BorderStroke(1.8.dp, MaterialTheme.colorScheme.primary)
                else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .padding(top = 24.dp)
                    .fillMaxWidth()
                    .height(58.dp)
                    .clickable { onClick() },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 18.dp, start = 8.dp, end = 8.dp, bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = node.member.name,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Overlapping Circular Male/Female Avatar (exact Y: 0..44)
            MemberAvatarCircle(
                gender = node.member.genderEnum,
                size = 44.dp,
                ringWidth = 2.dp,
                alive = node.member.alive,
                modifier = Modifier.clickable { onClick() },
            )

            // Antique Gold "+ إضافة" pill beneath card (exact Y: 74..98)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AntiqueGold,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .padding(top = 74.dp)
                    .height(24.dp)
                    .clickable { onAddClick() },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "+ إضافة",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                        color = PureWhite,
                    )
                }
            }

            // Collapse/Expand branch badge tucked cleanly at bottom-corner of the card
            if (node.childCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = NightNavy,
                    border = BorderStroke(1.5.dp, PureWhite),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 64.dp, end = 0.dp)
                        .size(22.dp)
                        .clickable { onToggleCollapse() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (node.hasHiddenChildren) Icons.Filled.UnfoldMore else Icons.Filled.UnfoldLess,
                            contentDescription = if (node.hasHiddenChildren) "توسيع الفرع" else "طي الفرع",
                            tint = PureWhite,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }
    }
}
