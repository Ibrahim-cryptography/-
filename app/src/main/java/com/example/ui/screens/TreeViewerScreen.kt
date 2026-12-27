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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.Gender
import com.example.data.TreeRole
import com.example.ui.components.ArabicFormatting
import com.example.ui.components.MemberAvatarCircle
import com.example.ui.state.ComputedTreeLayout
import com.example.ui.state.TreeLayoutEngine
import com.example.ui.state.TreeLayoutMode
import com.example.ui.state.TreeNodeLayout
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.AntiqueGoldSoft
import com.example.ui.theme.ConnectorLine
import com.example.ui.theme.FemaleGarnetCircle
import com.example.ui.theme.MaleNavyCircle
import com.example.ui.theme.NightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftSlate
import kotlin.math.abs
import kotlin.math.roundToInt

enum class TreeViewType(
    val arabicTitle: String,
    val arabicSubtitle: String,
    val icon: ImageVector,
) {
    TREE("الشجرة العمودية", "المخطط العائلي الكامل من الأجداد إلى الأحفاد", Icons.Filled.AccountTree),
    LINEAGE("شجرة الآباء والأجداد", "خط نسبك المباشر عبر الأجيال", Icons.Filled.Timeline),
    OUTLINE("قائمة العائلة", "عرض هرمي منظم بالأسماء والفروع", Icons.Filled.FormatListBulleted),
    SUNBURST("العائلة في دائرة", "مخطط دائري يبرز الأجيال والذرية", Icons.Filled.DonutLarge),
}

private val SpouseConnectorColor = Color(0xFF9E6B64)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TreeViewerScreen(
    tree: FamilyTree,
    members: List<FamilyMember>,
    layout: ComputedTreeLayout,
    layoutMode: TreeLayoutMode,
    currentRole: TreeRole = TreeRole.OWNER,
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
    var scale by remember(tree.id) { mutableFloatStateOf(0.92f) }
    var offsetX by remember(tree.id) { mutableFloatStateOf(0f) }
    var offsetY by remember(tree.id) { mutableFloatStateOf(0f) }
    var activeView by remember(tree.id) { mutableStateOf(TreeViewType.TREE) }
    var showViewStyleSheet by remember { mutableStateOf(false) }

    val canEdit = currentRole.canEdit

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
            val minX = layout.minX * densityPx
            val minY = layout.minY * densityPx
            val maxX = layout.maxX * densityPx
            val maxY = layout.maxY * densityPx
            val contentW = (maxX - minX).coerceAtLeast(1f)
            val contentH = (maxY - minY).coerceAtLeast(1f)
            val topReserve = 96f * densityPx
            val bottomReserve = 80f * densityPx
            val availH = (viewportH - topReserve - bottomReserve).coerceAtLeast(120f)
            val fitScale = minOf(
                (viewportW * 0.92f) / contentW,
                (availH * 0.92f) / contentH,
            ).coerceIn(0.06f, 1.15f)
            scale = fitScale
            val centerContentX = (minX + maxX) / 2f
            val centerContentY = (minY + maxY) / 2f
            offsetX = viewportW / 2f - centerContentX * fitScale
            offsetY = topReserve + availH / 2f - centerContentY * fitScale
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
                // Interactive LTR coordinate space so Canvas lines & node offsets align 1:1
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(tree.id) {
                                detectTransformGestures { centroid, pan, zoom, _ ->
                                    val oldScale = scale
                                    val newScale = (oldScale * zoom).coerceIn(0.06f, 2.4f)
                                    val zoomFactor = newScale / oldScale
                                    offsetX = centroid.x - (centroid.x - offsetX) * zoomFactor + pan.x
                                    offsetY = centroid.y - (centroid.y - offsetY) * zoomFactor + pan.y
                                    scale = newScale
                                }
                            },
                    ) {
                        // Delayed zoom-out simplification so full cards & names remain readable much further out!
                        val isDotMapLod = scale < 0.20f
                        val isMinimalLod = scale in 0.20f..0.339f

                        // Viewport culling window scaled safely even at 0.06x zoom
                        val marginPx = 280f / scale.coerceAtLeast(0.06f)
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
                            // Connector Lines Layer + Miniature Dot-Map Layer when zoomed far out
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val dpToPx = densityPx
                                val solidStroke = if (isDotMapLod) 2.2.dp.toPx() else 1.9.dp.toPx()
                                val spouseStroke = if (isDotMapLod) 1.8.dp.toPx() else 1.7.dp.toPx()
                                val dottedEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

                                // Warm muted garnet/brown spouse links (supports lowered spouse offset cleanly!)
                                for (edge in layout.spouseEdges) {
                                    val minX = minOf(edge.from.x, edge.to.x)
                                    val maxX = maxOf(edge.from.x, edge.to.x)
                                    val minY = minOf(edge.from.y, edge.to.y)
                                    val maxY = maxOf(edge.from.y, edge.to.y)
                                    if (maxX < visibleLeftDp || minX > visibleRightDp ||
                                        maxY < visibleTopDp || minY > visibleBottomDp
                                    ) continue
                                    val x1 = edge.from.x * dpToPx
                                    val y1 = edge.from.y * dpToPx
                                    val x2 = edge.to.x * dpToPx
                                    val y2 = edge.to.y * dpToPx
                                    if (abs(y1 - y2) < 2f * dpToPx) {
                                        drawLine(
                                            color = SpouseConnectorColor,
                                            start = Offset(x1, y1),
                                            end = Offset(x2, y2),
                                            strokeWidth = spouseStroke,
                                            cap = StrokeCap.Round,
                                            pathEffect = dottedEffect,
                                        )
                                    } else {
                                        val midX = (x1 + x2) / 2f
                                        drawLine(SpouseConnectorColor, Offset(x1, y1), Offset(midX, y1), spouseStroke, StrokeCap.Round, dottedEffect)
                                        drawLine(SpouseConnectorColor, Offset(midX, y1), Offset(midX, y2), spouseStroke, StrokeCap.Round, dottedEffect)
                                        drawLine(SpouseConnectorColor, Offset(midX, y2), Offset(x2, y2), spouseStroke, StrokeCap.Round, dottedEffect)
                                    }
                                }

                                // Orthogonal parent-child links in crisp slate blue (including corridor-routed multi-row drops)
                                for (edge in layout.parentChildEdges) {
                                    val route = edge.routePoints
                                    if (route.size >= 2) {
                                        val minX = route.minOf { it.x }
                                        val maxX = route.maxOf { it.x }
                                        val minY = route.minOf { it.y }
                                        val maxY = route.maxOf { it.y }
                                        if (maxX < visibleLeftDp || minX > visibleRightDp ||
                                            maxY < visibleTopDp || minY > visibleBottomDp
                                        ) continue
                                        for (i in 0 until route.lastIndex) {
                                            drawLine(
                                                color = ConnectorLine,
                                                start = Offset(route[i].x * dpToPx, route[i].y * dpToPx),
                                                end = Offset(route[i + 1].x * dpToPx, route[i + 1].y * dpToPx),
                                                strokeWidth = solidStroke,
                                                cap = StrokeCap.Round,
                                            )
                                        }
                                    } else {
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

                                // Semantic Zoom Tier 1 (< 0.20x): Crisp Miniature Dot-Map
                                if (isDotMapLod) {
                                    for (node in layout.nodes) {
                                        val cx = node.centerX * dpToPx
                                        val cy = (node.topY + 46f) * dpToPx
                                        val isFocus = node.member.id == focusMemberId || node.member.id == selfMemberId
                                        val dotColor = when {
                                            node.level == 0 && !node.isAttachedSpouse -> SoftSlate
                                            node.member.genderEnum == Gender.FEMALE -> FemaleGarnetCircle
                                            else -> MaleNavyCircle
                                        }
                                        val radius = if (isFocus) 30f * dpToPx else 24f * dpToPx
                                        drawCircle(color = dotColor, radius = radius, center = Offset(cx, cy))
                                        if (isFocus) {
                                            drawCircle(
                                                color = AntiqueGoldLight,
                                                radius = radius + 8f * dpToPx,
                                                center = Offset(cx, cy),
                                                style = Stroke(width = 5f * dpToPx),
                                            )
                                        }
                                    }
                                }
                            }

                            // Nodes Layer for Tier 2 (minimal card + avatar) & Tier 3 (full card)
                            if (!isDotMapLod) {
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
                                            minimal = isMinimalLod,
                                            canEdit = canEdit,
                                            onClick = { onMemberClick(node.member) },
                                            onAddClick = { onAddRelativeClick(node.member) },
                                            onToggleCollapse = { onToggleCollapse(node.member.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Empty tree center callout
                if (layout.nodes.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp)
                            .clickable(enabled = canEdit) { onAddRelativeClick(null) },
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(32.dp))
                            Text(
                                text = if (canEdit) "أضف أول فرد في الشجرة" else "لم يُضف أي فرد بعد",
                                style = MaterialTheme.typography.titleMedium,
                            )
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

        // Floating Rounded Top Header Pill
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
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

            if (currentRole == TreeRole.VIEWER) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = NightNavy.copy(alpha = 0.88f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, tint = AntiqueGoldLight, modifier = Modifier.size(14.dp))
                        Text(
                            text = "صلاحيتك: مشاهد (عرض فقط)",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                        )
                    }
                }
            }
        }

        // Vertical Zoom & Style Rail (TREE mode) OR single Style button (other 3 modes)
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
                    IconButton(onClick = { scale = (scale * 0.8f).coerceAtLeast(0.06f) }) {
                        Icon(Icons.Filled.Remove, contentDescription = "تصغير", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    IconButton(
                        onClick = { fitTreeToScreen() },
                        modifier = Modifier.testTag("tree_fit_all_button"),
                    ) {
                        Icon(Icons.Filled.FitScreen, contentDescription = "عرض الشجرة كاملة", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    HorizontalDivider(modifier = Modifier.width(28.dp), color = MaterialTheme.colorScheme.outline)
                    IconButton(
                        onClick = { showViewStyleSheet = true },
                        modifier = Modifier.testTag("tree_view_style_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountTree,
                            contentDescription = "نمط عرض الشجرة",
                            tint = AntiqueGold,
                        )
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(start = 18.dp, bottom = 24.dp)
                    .shadow(10.dp, RoundedCornerShape(20.dp))
                    .clickable { showViewStyleSheet = true }
                    .testTag("tree_view_style_fab"),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, AntiqueGoldLight.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.AccountTree, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(20.dp))
                    Text(
                        text = "نمط العرض",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        // Bottom Dark Navy Re-Center Target FAB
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

    if (showViewStyleSheet) {
        ModalBottomSheet(
            onDismissRequest = { showViewStyleSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "نمط عرض الشجرة",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "اختر طريقة ترتيب الأفراد في الشجرة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                TreeViewType.entries.forEach { viewType ->
                    val selected = activeView == viewType
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) AntiqueGoldSoft.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (selected) 1.6.dp else 1.dp,
                            color = if (selected) AntiqueGold else MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { activeView = viewType }
                            .testTag("view_style_${viewType.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) AntiqueGold else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = viewType.icon,
                                        contentDescription = null,
                                        tint = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = viewType.arabicTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = viewType.arabicSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (selected) {
                                Surface(
                                    shape = CircleShape,
                                    color = AntiqueGold,
                                    modifier = Modifier.size(26.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "محدد",
                                            tint = PureWhite,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Subtle toggle for vertical spacing density when in TREE mode
                if (activeView == TreeViewType.TREE) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleLayoutMode() },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "تباعد الفروع",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (layoutMode == TreeLayoutMode.COMPACT) "مدمج" else "واسع وواضح",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = AntiqueGold,
                            )
                        }
                    }
                }

                Button(
                    onClick = { showViewStyleSheet = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NightNavy),
                ) {
                    Text("تم", color = PureWhite, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun TreeNodeCard(
    node: TreeNodeLayout,
    isHighlighted: Boolean,
    minimal: Boolean,
    canEdit: Boolean,
    onClick: () -> Unit,
    onAddClick: () -> Unit,
    onToggleCollapse: () -> Unit,
) {
    // "+ إضافة" strictly on MALE nodes ONLY (and hidden in read-only VIEWER mode)
    val showAddPill = !minimal && canEdit && node.member.genderEnum == Gender.MALE
    val isMale = node.member.genderEnum == Gender.MALE

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier.size(
                width = TreeLayoutEngine.NODE_WIDTH_PX.dp,
                height = TreeLayoutEngine.NODE_HEIGHT_PX.dp,
            ),
            contentAlignment = Alignment.TopCenter,
        ) {
            // Card body (exact Y: 24..82, vertical center = 53dp)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = if (isHighlighted) 8.dp else 3.dp,
                border = if (isHighlighted) BorderStroke(1.8.dp, AntiqueGoldLight)
                else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .padding(top = 24.dp)
                    .fillMaxWidth()
                    .height(58.dp)
                    .clickable { onClick() },
            ) {
                if (!minimal) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 18.dp, start = 6.dp, end = 6.dp, bottom = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = node.member.name,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Overlapping Circular Male/Female Avatar (exact Y: 0..42)
            MemberAvatarCircle(
                gender = node.member.genderEnum,
                size = 42.dp,
                ringWidth = 2.dp,
                alive = node.member.alive,
                modifier = Modifier.clickable { onClick() },
            )

            // Antique Gold "+ إضافة" pill STRICTLY beneath MALE cards (exact Y: 74..96)
            if (showAddPill) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AntiqueGold,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .padding(top = 74.dp)
                        .height(22.dp)
                        .clickable { onAddClick() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "+ إضافة",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = PureWhite,
                        )
                    }
                }
            }

            // Collapse/Expand branch badge
            if (!minimal && node.childCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = NightNavy,
                    border = BorderStroke(1.5.dp, PureWhite),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = if (isMale && canEdit) 64.dp else 68.dp, end = 0.dp)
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
