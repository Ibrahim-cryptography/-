package com.example.ui.state

import androidx.compose.ui.geometry.Offset
import com.example.data.FamilyMember
import com.example.data.Gender
import kotlin.math.abs
import kotlin.math.ceil

enum class TreeLayoutMode {
    HIERARCHICAL,
    COMPACT,
}

data class TreeNodeLayout(
    val member: FamilyMember,
    val centerX: Float,
    val topY: Float,
    val level: Int,
    val childCount: Int,
    val hasHiddenChildren: Boolean,
    val isAttachedWife: Boolean = false,
    val isAttachedSpouse: Boolean = false,
)

data class SpouseEdge(
    val from: Offset,
    val to: Offset,
)

data class ParentChildEdge(
    val parentPoint: Offset,
    val childPoint: Offset,
    val midY: Float,
    val routePoints: List<Offset> = emptyList(),
)

data class ComputedTreeLayout(
    val nodes: List<TreeNodeLayout>,
    val spouseEdges: List<SpouseEdge>,
    val parentChildEdges: List<ParentChildEdge>,
    val boundsWidth: Float,
    val boundsHeight: Float,
    val generationCount: Int,
    val minX: Float = 0f,
    val minY: Float = 0f,
    val maxX: Float = 600f,
    val maxY: Float = 400f,
)

data class ImmediateFamily(
    val self: FamilyMember?,
    val father: FamilyMember?,
    val mother: FamilyMember?,
    val siblings: List<FamilyMember>,
    val spouses: List<FamilyMember>,
    val children: List<FamilyMember>,
)

data class TreeStats(
    val totalMembers: Int,
    val generationCount: Int,
    val livingCount: Int,
    val deceasedCount: Int,
    val maleCount: Int,
    val femaleCount: Int,
    val branchCounts: List<Pair<String, Int>>,
    val generationDistribution: List<Pair<Int, Int>>,
)

private data class WrappedLeafMeta(
    val rowIndex: Int,
    val rail0Y: Float,
    val rowRailY: Float,
    val corridorLeftId: String,
    val corridorRightId: String,
)

object TreeLayoutEngine {

    const val NODE_WIDTH_PX = 108f
    const val NODE_HEIGHT_PX = 108f

    /** Minimum number of unmarried leaf-only siblings before wrapping into balanced multi-row grids. */
    private const val WRAP_LEAF_THRESHOLD = 6

    fun computeLayout(
        members: List<FamilyMember>,
        mode: TreeLayoutMode = TreeLayoutMode.HIERARCHICAL,
        collapsedIds: Set<String> = emptySet(),
    ): ComputedTreeLayout {
        if (members.isEmpty()) {
            return ComputedTreeLayout(emptyList(), emptyList(), emptyList(), 600f, 400f, 0)
        }

        val byId = members.associateBy { it.id }

        // Build children map (primary parent is father if present, else mother)
        val childrenMap = mutableMapOf<String, MutableList<FamilyMember>>()
        val allChildrenCount = mutableMapOf<String, Int>()
        for (m in members) {
            val fId = m.fatherId.takeIf { it.isNotBlank() && it in byId }
            val mId = m.motherId.takeIf { it.isNotBlank() && it in byId }
            if (fId != null) allChildrenCount[fId] = (allChildrenCount[fId] ?: 0) + 1
            if (mId != null && mId != fId) allChildrenCount[mId] = (allChildrenCount[mId] ?: 0) + 1
            val primaryParent = fId ?: mId
            if (primaryParent != null) {
                childrenMap.getOrPut(primaryParent) { mutableListOf() }.add(m)
            }
        }

        // Compute topological generation levels safely (handles cycles & newly added ancestors!)
        val levelCache = mutableMapOf<String, Int>()
        fun resolveLevel(id: String, visiting: MutableSet<String>): Int {
            levelCache[id]?.let { return it }
            if (!visiting.add(id)) return 0
            val m = byId[id] ?: return 0
            val fId = m.fatherId.takeIf { it.isNotBlank() && it in byId }
            val mId = m.motherId.takeIf { it.isNotBlank() && it in byId }
            val parentLevel = maxOf(
                fId?.let { resolveLevel(it, visiting) + 1 } ?: 0,
                mId?.let { resolveLevel(it, visiting) + 1 } ?: 0,
            )
            visiting.remove(id)
            levelCache[id] = parentLevel
            return parentLevel
        }
        for (m in members) resolveLevel(m.id, mutableSetOf())

        // Align spouses to the same visual level (max of the two)
        for (m in members) {
            for (spId in m.spouseIds) {
                if (spId in byId) {
                    val maxLvl = maxOf(levelCache[m.id] ?: 0, levelCache[spId] ?: 0)
                    levelCache[m.id] = maxLvl
                    levelCache[spId] = maxLvl
                }
            }
        }

        // Context-aware horizontal spacing:
        // - Unmarried leaf siblings sit snugly together so 8-10 siblings feel crisp & unified.
        // - Branches with spouses or children keep a wide gap so a spouse never looks like a sibling!
        val leafGap = if (mode == TreeLayoutMode.COMPACT) 10f else 14f
        val branchGap = if (mode == TreeLayoutMode.COMPACT) 40f else 54f
        val spouseGap = if (mode == TreeLayoutMode.COMPACT) 12f else 16f
        val spineCorridorGap = 28f
        val vStep = if (mode == TreeLayoutMode.COMPACT) 172f else 188f
        val leafRowStep = if (mode == TreeLayoutMode.COMPACT) 134f else 142f
        val spouseDropOffsetY = 26f
        val nodeW = NODE_WIDTH_PX

        // Visual anchors matching TreeNodeCard geometry (in dp):
        // Avatar: top 0..42 (center 21)
        // White card: top 24..82 (vertical center 53, bottom 82)
        // "+ إضافة" pill (shown strictly on MALE nodes ONLY): top 74..96 (bottom center 96)
        val spouseLineYOffset = 53f
        val maleBottomOffset = 96f
        val femaleBottomOffset = 82f
        val childTopAnchorOffset = 2f

        fun bottomAnchorOf(memberId: String): Float =
            if (byId[memberId]?.genderEnum == Gender.MALE) maleBottomOffset else femaleBottomOffset

        // Determine visible set by skipping descendants of collapsed nodes
        val hiddenIds = mutableSetOf<String>()
        fun hideDescendants(parentId: String) {
            for (child in childrenMap[parentId].orEmpty()) {
                if (hiddenIds.add(child.id)) {
                    for (sp in child.spouseIds) hiddenIds.add(sp)
                    hideDescendants(child.id)
                }
            }
        }
        for (cId in collapsedIds) {
            if (cId in byId) hideDescendants(cId)
        }

        // Identify attached spouses (no visible parent in tree, linked to a primary member)
        val attachedSpouses = mutableSetOf<String>()
        for (m in members) {
            if (m.id in hiddenIds) continue
            val hasParent = (m.fatherId in byId) || (m.motherId in byId)
            if (hasParent) continue
            for (spId in m.spouseIds) {
                val sp = byId[spId] ?: continue
                if (sp.id in hiddenIds) continue
                val spHasParent = (sp.fatherId in byId) || (sp.motherId in byId)
                if (m.id !in attachedSpouses && sp.id !in attachedSpouses) {
                    if (!spHasParent && (m.genderEnum == Gender.MALE || sp.genderEnum == Gender.FEMALE)) {
                        attachedSpouses.add(sp.id)
                    } else if (spHasParent) {
                        attachedSpouses.add(m.id)
                    }
                }
            }
        }

        val roots = members.filter { m ->
            m.id !in hiddenIds &&
                m.id !in attachedSpouses &&
                (m.fatherId.isBlank() || m.fatherId !in byId) &&
                (m.motherId.isBlank() || m.motherId !in byId)
        }.sortedWith(compareBy<FamilyMember> { levelCache[it.id] ?: 0 }.then(BirthOrderSorter.comparator))

        val placedX = mutableMapOf<String, Float>()
        val placedY = mutableMapOf<String, Float>()
        val visitedSubtree = mutableSetOf<String>()
        val subtreeMembers = mutableMapOf<String, MutableList<String>>()
        val orderedSpousesByPrimary = mutableMapOf<String, List<FamilyMember>>()
        val attachedSpouseNodeIds = mutableSetOf<String>()
        val attachedWifeNodeIds = mutableSetOf<String>()
        val motherGroupedChildIds = mutableSetOf<String>()
        val wrappedLeafMetaById = mutableMapOf<String, WrappedLeafMeta>()

        fun visibleSpousesOf(m: FamilyMember): List<FamilyMember> =
            m.spouseIds
                .mapNotNull { byId[it] }
                .distinctBy { it.id }
                .filter { sp ->
                    sp.id !in hiddenIds &&
                        sp.id !in visitedSubtree &&
                        (sp.fatherId.isBlank() || sp.fatherId !in byId) &&
                        (sp.motherId.isBlank() || sp.motherId !in byId)
                }

        fun hasSubtreeOrSpouse(m: FamilyMember): Boolean {
            if (visibleSpousesOf(m).isNotEmpty()) return true
            val kids = if (m.id in collapsedIds) emptyList()
            else childrenMap[m.id].orEmpty().filter { it.id !in hiddenIds }
            return kids.isNotEmpty()
        }

        fun gapBetween(leftKid: FamilyMember, rightKid: FamilyMember): Float =
            if (hasSubtreeOrSpouse(leftKid) || hasSubtreeOrSpouse(rightKid)) branchGap else leafGap

        fun shiftSubtree(rootId: String, deltaX: Float) {
            if (deltaX == 0f) return
            subtreeMembers[rootId]?.forEach { memberId ->
                placedX[memberId]?.let { placedX[memberId] = it + deltaX }
            }
        }

        /**
         * Splits a large list of leaf-only children (LTR youngest->oldest order) into balanced rows,
         * keeping RTL reading order (oldest at top-right, youngest at bottom-left).
         */
        fun splitLeafRows(kidsYoungestToOldest: List<FamilyMember>): List<List<FamilyMember>> {
            val n = kidsYoungestToOldest.size
            val rowCount = when {
                n <= 10 -> 2
                n <= 15 -> 3
                else -> ceil(n / 5.0).toInt()
            }
            val oldestFirst = kidsYoungestToOldest.reversed()
            val baseSize = n / rowCount
            val remainder = n % rowCount
            val rows = mutableListOf<List<FamilyMember>>()
            var idx = 0
            for (r in 0 until rowCount) {
                val sz = baseSize + if (r < remainder) 1 else 0
                // Reverse each row back to LTR so the oldest in that row sits on the RIGHT
                rows.add(oldestFirst.subList(idx, idx + sz).reversed())
                idx += sz
            }
            return rows
        }

        /**
         * Places a balanced multi-row grid of leaf-only siblings starting at [startX].
         * All rows above the final row split cleanly around a vertical center corridor ([spineCorridorGap])
         * so the parent's spine drops straight down between cards without ever crossing a card.
         * Returns the total occupied horizontal width.
         */
        fun placeWrappedLeafGroup(
            kids: List<FamilyMember>,
            parentLevelY: Float,
            parentBottomY: Float,
            startX: Float,
            collected: MutableList<String>,
            markMotherGrouped: Boolean,
        ): Pair<Float, Float> {
            val rows = splitLeafRows(kids)
            val row0Y = parentLevelY + vStep
            val rail0Y = (parentBottomY + (row0Y + childTopAnchorOffset)) / 2f

            // Mark visited & collected
            for (kid in kids) {
                visitedSubtree.add(kid.id)
                collected.add(kid.id)
                if (markMotherGrouped) motherGroupedChildIds.add(kid.id)
                subtreeMembers[kid.id] = mutableListOf(kid.id)
            }

            // Compute widths relative to a virtual spineX = 0
            var minRelX = 0f
            var maxRelX = 0f
            val rowXs = mutableListOf<List<Float>>()
            val rowCorridorPairs = mutableListOf<Pair<String, String>>()

            for (rIdx in rows.indices) {
                val row = rows[rIdx]
                val needsCorridor = rIdx < rows.lastIndex && row.size >= 2
                val centers = mutableListOf<Float>()
                if (needsCorridor) {
                    val leftCount = row.size / 2
                    val rightCount = row.size - leftCount
                    // Left half sits to the left of -spineCorridorGap / 2
                    var rightEdge = -spineCorridorGap / 2f
                    val leftCenters = mutableListOf<Float>()
                    for (i in leftCount - 1 downTo 0) {
                        val cx = rightEdge - nodeW / 2f
                        leftCenters.add(0, cx)
                        rightEdge = cx - nodeW / 2f - leafGap
                    }
                    // Right half sits to the right of +spineCorridorGap / 2
                    var leftEdge = spineCorridorGap / 2f
                    val rightCenters = mutableListOf<Float>()
                    for (i in 0 until rightCount) {
                        val cx = leftEdge + nodeW / 2f
                        rightCenters.add(cx)
                        leftEdge = cx + nodeW / 2f + leafGap
                    }
                    centers.addAll(leftCenters)
                    centers.addAll(rightCenters)
                    rowCorridorPairs.add(row[leftCount - 1].id to row[leftCount].id)
                } else {
                    val rw = row.size * nodeW + (row.size - 1) * leafGap
                    var cx = -rw / 2f + nodeW / 2f
                    for (i in row.indices) {
                        centers.add(cx)
                        cx += nodeW + leafGap
                    }
                    rowCorridorPairs.add(row.first().id to row.last().id)
                }
                rowXs.add(centers)
                val rowLeft = centers.first() - nodeW / 2f
                val rowRight = centers.last() + nodeW / 2f
                if (rIdx == 0) {
                    minRelX = rowLeft
                    maxRelX = rowRight
                } else {
                    minRelX = minOf(minRelX, rowLeft)
                    maxRelX = maxOf(maxRelX, rowRight)
                }
            }

            val spineX = startX - minRelX
            val totalW = (maxRelX - minRelX).coerceAtLeast(nodeW)
            val topCorridorLeftId = rowCorridorPairs.first().first
            val topCorridorRightId = rowCorridorPairs.first().second

            for (rIdx in rows.indices) {
                val row = rows[rIdx]
                val centers = rowXs[rIdx]
                val rowY = row0Y + rIdx * leafRowStep
                val rowRailY = if (rIdx == 0) rail0Y else rowY - 22f
                for (i in row.indices) {
                    val kid = row[i]
                    placedX[kid.id] = spineX + centers[i]
                    placedY[kid.id] = rowY
                    wrappedLeafMetaById[kid.id] = WrappedLeafMeta(
                        rowIndex = rIdx,
                        rail0Y = rail0Y,
                        rowRailY = rowRailY,
                        corridorLeftId = topCorridorLeftId,
                        corridorRightId = topCorridorRightId,
                    )
                }
            }
            return totalW to spineX
        }

        /**
         * Places a list of siblings (already in LTR youngest->oldest order) belonging to a parent.
         * Preserves 100% STRICT oldest->youngest order from RIGHT to LEFT, and TOP to BOTTOM
         * whenever contiguous runs of unmarried leaf siblings wrap into balanced multi-row grids!
         * Returns Pair(totalWidth, visualCenterForParent).
         */
        fun placeChildrenGroup(
            kids: List<FamilyMember>,
            parentLevelY: Float,
            parentBottomY: Float,
            startX: Float,
            collected: MutableList<String>,
            markMotherGrouped: Boolean,
            placeUnitFn: (FamilyMember, Float) -> Float,
        ): Pair<Float, Float> {
            if (kids.isEmpty()) return nodeW to (startX + nodeW / 2f)

            // Partition into contiguous runs preserving exact birth order (LTR: youngest -> oldest):
            // - Each branch sibling (has spouse or children) is its own single-item run.
            // - Consecutive unmarried leaf-only siblings stay grouped in a leaf run.
            data class SiblingRun(val isLeaf: Boolean, val items: List<FamilyMember>)
            val runs = mutableListOf<SiblingRun>()
            var idx = 0
            while (idx < kids.size) {
                if (hasSubtreeOrSpouse(kids[idx])) {
                    runs.add(SiblingRun(isLeaf = false, items = listOf(kids[idx])))
                    idx++
                } else {
                    val start = idx
                    while (idx < kids.size && !hasSubtreeOrSpouse(kids[idx])) {
                        idx++
                    }
                    runs.add(SiblingRun(isLeaf = true, items = kids.subList(start, idx)))
                }
            }

            // Wrap a single pure-leaf family at 6+ siblings (e.g. 10 -> 5+5),
            // or any contiguous leaf run of 4+ siblings inside a mixed family (e.g. 4 -> 2+2).
            val wrapMinSize = if (runs.size == 1 && runs[0].isLeaf) WRAP_LEAF_THRESHOLD else 4

            var cursor = startX
            val runCenters = mutableListOf<Float>()

            for (rIdx in runs.indices) {
                val run = runs[rIdx]
                if (run.isLeaf && run.items.size >= wrapMinSize) {
                    val (leafW, leafSpineX) = placeWrappedLeafGroup(
                        kids = run.items,
                        parentLevelY = parentLevelY,
                        parentBottomY = parentBottomY,
                        startX = cursor,
                        collected = collected,
                        markMotherGrouped = markMotherGrouped,
                    )
                    runCenters.add(leafSpineX)
                    cursor += leafW
                } else {
                    for (i in run.items.indices) {
                        val kid = run.items[i]
                        if (markMotherGrouped) motherGroupedChildIds.add(kid.id)
                        val w = placeUnitFn(kid, cursor)
                        runCenters.add(placedX[kid.id] ?: (cursor + nodeW / 2f))
                        val internalGap = if (i < run.items.lastIndex) {
                            gapBetween(kid, run.items[i + 1])
                        } else 0f
                        cursor += w + internalGap
                        subtreeMembers[kid.id]?.let { collected.addAll(it) }
                    }
                }
                if (rIdx < runs.lastIndex) {
                    val nextRun = runs[rIdx + 1]
                    val sepGap = if (run.isLeaf && nextRun.isLeaf) leafGap else branchGap
                    cursor += sepGap
                }
            }

            val span = (cursor - startX).coerceAtLeast(nodeW)
            val mid = if (runCenters.isNotEmpty()) {
                (runCenters.first() + runCenters.last()) / 2f
            } else startX + nodeW / 2f
            return span to mid
        }

        fun placeUnit(m: FamilyMember, startX: Float): Float {
            if (!visitedSubtree.add(m.id)) return 0f
            val lvl = levelCache[m.id] ?: 0
            val y = lvl * vStep + 48f

            val spouses = visibleSpousesOf(m)
            spouses.forEach { sp ->
                visitedSubtree.add(sp.id)
                attachedSpouseNodeIds.add(sp.id)
                if (sp.genderEnum == Gender.FEMALE) {
                    attachedWifeNodeIds.add(sp.id)
                }
            }
            if (spouses.isNotEmpty()) {
                orderedSpousesByPrimary[m.id] = spouses
            }

            // Sort oldest -> youngest, then reverse so RTL visual order places OLDEST on the RIGHT!
            val allKids = if (m.id in collapsedIds) emptyList()
            else BirthOrderSorter.sort(
                childrenMap[m.id].orEmpty().filter { it.id !in hiddenIds && it.id !in visitedSubtree }
            ).reversed()

            val collected = mutableListOf(m.id)
            spouses.forEach { collected.add(it.id) }

            val spouseIdSet = spouses.map { it.id }.toSet()
            val unassignedKids = allKids.filter { it.motherId.isBlank() || it.motherId !in spouseIdSet }
            val hasMotherAssignedKids = allKids.any { it.motherId.isNotBlank() && it.motherId in spouseIdSet }

            val useWifeGrouping = spouses.isNotEmpty() && (
                spouses.size >= 2 ||
                    (hasMotherAssignedKids && unassignedKids.isNotEmpty())
                )

            val selfBottomY = y + bottomAnchorOf(m.id)
            val spouseBottomY = y + spouseDropOffsetY + (spouses.maxOfOrNull { bottomAnchorOf(it.id) } ?: femaleBottomOffset)
            val parentRowBottomY = if (spouses.isNotEmpty()) maxOf(selfBottomY, spouseBottomY) else selfBottomY

            val totalWidth: Float
            when {
                spouses.isEmpty() && allKids.isEmpty() -> {
                    totalWidth = nodeW
                    placedX[m.id] = startX + nodeW / 2f
                    placedY[m.id] = y
                }

                spouses.isEmpty() -> {
                    val (kidsSpan, mid) = placeChildrenGroup(
                        kids = allKids,
                        parentLevelY = y,
                        parentBottomY = parentRowBottomY,
                        startX = startX,
                        collected = collected,
                        markMotherGrouped = false,
                        placeUnitFn = ::placeUnit,
                    )
                    totalWidth = maxOf(nodeW, kidsSpan)
                    var parentX = mid
                    if (parentX - nodeW / 2f < startX) {
                        val shift = startX - (parentX - nodeW / 2f)
                        allKids.forEach { shiftSubtree(it.id, shift) }
                        parentX = startX + nodeW / 2f
                    }
                    placedX[m.id] = parentX
                    placedY[m.id] = y
                }

                useWifeGrouping -> {
                    var cursor = startX
                    val groupSlots = spouses.reversed().map { sp ->
                        val spKids = if (sp.id in collapsedIds) emptyList()
                        else allKids.filter { it.motherId == sp.id }
                        sp to spKids
                    } + listOf(m to unassignedKids)

                    var prevRightEdge: Float? = null
                    for ((person, personKids) in groupSlots) {
                        val groupStart = if (prevRightEdge != null) prevRightEdge + spouseGap else cursor
                        val personY = if (person.id in attachedSpouseNodeIds) y + spouseDropOffsetY else y
                        if (personKids.isEmpty()) {
                            placedX[person.id] = groupStart + nodeW / 2f
                            placedY[person.id] = personY
                            prevRightEdge = groupStart + nodeW
                        } else {
                            val (kidsSpan, kidsMid) = placeChildrenGroup(
                                kids = personKids,
                                parentLevelY = y,
                                parentBottomY = parentRowBottomY,
                                startX = groupStart,
                                collected = collected,
                                markMotherGrouped = true,
                                placeUnitFn = ::placeUnit,
                            )
                            var personX = kidsMid
                            if (personX - nodeW / 2f < groupStart) {
                                val shift = groupStart - (personX - nodeW / 2f)
                                personKids.forEach { shiftSubtree(it.id, shift) }
                                personX = groupStart + nodeW / 2f
                            }
                            placedX[person.id] = personX
                            placedY[person.id] = personY
                            val kidsRight = groupStart + kidsSpan
                            prevRightEdge = maxOf(personX + nodeW / 2f, kidsRight)
                        }
                        cursor = prevRightEdge
                    }
                    totalWidth = (cursor - startX).coerceAtLeast(nodeW)
                }

                else -> {
                    val orderedRow = listOf(spouses.first(), m)
                    val selfGroupW = nodeW + spouseGap + nodeW
                    if (allKids.isEmpty()) {
                        totalWidth = selfGroupW
                        placedX[orderedRow[0].id] = startX + nodeW / 2f
                        placedY[orderedRow[0].id] = y + spouseDropOffsetY
                        placedX[orderedRow[1].id] = startX + nodeW + spouseGap + nodeW / 2f
                        placedY[orderedRow[1].id] = y
                    } else {
                        val (kidsSpan, kidsMid) = placeChildrenGroup(
                            kids = allKids,
                            parentLevelY = y,
                            parentBottomY = parentRowBottomY,
                            startX = startX,
                            collected = collected,
                            markMotherGrouped = false,
                            placeUnitFn = ::placeUnit,
                        )
                        totalWidth = maxOf(selfGroupW, kidsSpan)
                        var groupStart = kidsMid - selfGroupW / 2f
                        if (groupStart < startX) {
                            val shift = startX - groupStart
                            allKids.forEach { shiftSubtree(it.id, shift) }
                            groupStart = startX
                        }
                        placedX[orderedRow[0].id] = groupStart + nodeW / 2f
                        placedY[orderedRow[0].id] = y + spouseDropOffsetY
                        placedX[orderedRow[1].id] = groupStart + nodeW + spouseGap + nodeW / 2f
                        placedY[orderedRow[1].id] = y
                    }
                }
            }
            subtreeMembers[m.id] = collected
            return totalWidth
        }

        var cursorX = 56f
        for (root in roots) {
            if (root.id !in visitedSubtree) {
                val w = placeUnit(root, cursorX)
                cursorX += w + branchGap * 1.4f
            }
        }

        // Place any remaining unplaced visible members (e.g., cycles or independent spouses)
        for (m in members) {
            if (m.id !in hiddenIds && m.id !in placedX) {
                val lvl = levelCache[m.id] ?: 0
                placedX[m.id] = cursorX + nodeW / 2f
                placedY[m.id] = lvl * vStep + 48f
                cursorX += nodeW + branchGap
            }
        }

        // Build final nodes list
        val nodes = members.mapNotNull { m ->
            val cx = placedX[m.id] ?: return@mapNotNull null
            val ty = placedY[m.id] ?: return@mapNotNull null
            val cCount = allChildrenCount[m.id] ?: 0
            TreeNodeLayout(
                member = m,
                centerX = cx,
                topY = ty,
                level = levelCache[m.id] ?: 0,
                childCount = cCount,
                hasHiddenChildren = cCount > 0 && m.id in collapsedIds,
                isAttachedWife = m.id in attachedWifeNodeIds,
                isAttachedSpouse = m.id in attachedSpouseNodeIds,
            )
        }

        // Build clean adjacent horizontal/stepped spouse dotted edges
        val spousePairs = mutableSetOf<Pair<String, String>>()
        val spouseEdges = mutableListOf<SpouseEdge>()
        for ((primaryId, spouses) in orderedSpousesByPrimary) {
            val rowMembers = (spouses.reversed() + listOfNotNull(byId[primaryId]))
                .filter { it.id in placedX && it.id in placedY }
                .sortedBy { placedX[it.id] ?: 0f }
            for (i in 0 until rowMembers.lastIndex) {
                val a = rowMembers[i]
                val b = rowMembers[i + 1]
                val key = if (a.id < b.id) a.id to b.id else b.id to a.id
                if (spousePairs.add(key)) {
                    spouseEdges.add(
                        SpouseEdge(
                            from = Offset((placedX[a.id] ?: 0f) + nodeW / 2f, (placedY[a.id] ?: 0f) + spouseLineYOffset),
                            to = Offset((placedX[b.id] ?: 0f) - nodeW / 2f, (placedY[b.id] ?: 0f) + spouseLineYOffset),
                        )
                    )
                }
            }
        }
        // Any remaining spouse links outside primary-grouped rows
        for (m in members) {
            val x1 = placedX[m.id] ?: continue
            val y1 = placedY[m.id] ?: continue
            if (m.id in orderedSpousesByPrimary) continue
            for (spId in m.spouseIds) {
                if (spId in orderedSpousesByPrimary) continue
                val x2 = placedX[spId] ?: continue
                val y2 = placedY[spId] ?: continue
                val key = if (m.id < spId) m.id to spId else spId to m.id
                if (spousePairs.add(key)) {
                    val leftX = minOf(x1, x2) + nodeW / 2f
                    val rightX = maxOf(x1, x2) - nodeW / 2f
                    spouseEdges.add(
                        SpouseEdge(
                            from = Offset(leftX, y1 + spouseLineYOffset),
                            to = Offset(rightX, y2 + spouseLineYOffset),
                        )
                    )
                }
            }
        }

        // Build orthogonal parent-child edges (with corridor-routed spine drops for multi-row leaf grids!)
        val parentChildEdges = mutableListOf<ParentChildEdge>()
        for (child in members) {
            val cx = placedX[child.id] ?: continue
            val cy = placedY[child.id] ?: continue
            val fX = child.fatherId.takeIf { it.isNotBlank() }?.let { placedX[it] }
            val fY = child.fatherId.takeIf { it.isNotBlank() }?.let { placedY[it] }
            val mX = child.motherId.takeIf { it.isNotBlank() }?.let { placedX[it] }
            val mY = child.motherId.takeIf { it.isNotBlank() }?.let { placedY[it] }

            val fBottom = bottomAnchorOf(child.fatherId)
            val mBottom = bottomAnchorOf(child.motherId)

            val hasBothParentsOnSameRow =
                fX != null && fY != null && mX != null && mY != null && abs(fY - mY) < 60f

            val anchorOffset = when {
                child.id in motherGroupedChildIds && mX != null && mY != null ->
                    Offset(mX, mY + mBottom)
                child.id in motherGroupedChildIds && fX != null && fY != null ->
                    Offset(fX, fY + fBottom)
                hasBothParentsOnSameRow ->
                    Offset((fX + mX) / 2f, maxOf(fY, mY) + spouseLineYOffset)
                fX != null && fY != null ->
                    Offset(fX, fY + fBottom)
                mX != null && mY != null ->
                    Offset(mX, mY + mBottom)
                else -> null
            } ?: continue

            val parentRowBottom = when {
                fY != null && mY != null -> maxOf(fY + fBottom, mY + mBottom)
                fY != null -> fY + fBottom
                mY != null -> mY + mBottom
                else -> cy
            }
            val childTop = Offset(cx, cy + childTopAnchorOffset)
            val wrapMeta = wrappedLeafMetaById[child.id]

            if (wrapMeta != null && wrapMeta.rowIndex > 0) {
                val leftEdgeX = (placedX[wrapMeta.corridorLeftId] ?: cx) + nodeW / 2f
                val rightEdgeX = (placedX[wrapMeta.corridorRightId] ?: cx) - nodeW / 2f
                val spineX = (leftEdgeX + rightEdgeX) / 2f
                val rail0Y = wrapMeta.rail0Y
                val rowRailY = wrapMeta.rowRailY
                val route = listOf(
                    anchorOffset,
                    Offset(anchorOffset.x, rail0Y),
                    Offset(spineX, rail0Y),
                    Offset(spineX, rowRailY),
                    Offset(cx, rowRailY),
                    childTop,
                )
                parentChildEdges.add(
                    ParentChildEdge(
                        parentPoint = anchorOffset,
                        childPoint = childTop,
                        midY = rail0Y,
                        routePoints = route,
                    )
                )
            } else {
                val railY = wrapMeta?.rail0Y ?: ((parentRowBottom + childTop.y) / 2f)
                parentChildEdges.add(
                    ParentChildEdge(
                        parentPoint = anchorOffset,
                        childPoint = childTop,
                        midY = railY,
                    )
                )
            }
        }

        val minNodeX = (nodes.minOfOrNull { it.centerX - nodeW / 2f } ?: 0f) - 48f
        val minNodeY = (nodes.minOfOrNull { it.topY } ?: 0f) - 40f
        val maxX = (nodes.maxOfOrNull { it.centerX + nodeW / 2f } ?: 320f) + 56f
        val maxY = (nodes.maxOfOrNull { it.topY + NODE_HEIGHT_PX } ?: 260f) + 64f
        val genCount = (nodes.maxOfOrNull { it.level } ?: 0) + 1

        return ComputedTreeLayout(
            nodes = nodes,
            spouseEdges = spouseEdges,
            parentChildEdges = parentChildEdges,
            boundsWidth = maxX,
            boundsHeight = maxY,
            generationCount = genCount,
            minX = minNodeX.coerceAtLeast(0f),
            minY = minNodeY.coerceAtLeast(0f),
            maxX = maxX,
            maxY = maxY,
        )
    }

    fun findImmediateFamily(
        members: List<FamilyMember>,
        selfMemberId: String?,
        userId: String,
    ): ImmediateFamily {
        if (members.isEmpty()) {
            return ImmediateFamily(null, null, null, emptyList(), emptyList(), emptyList())
        }
        val byId = members.associateBy { it.id }
        val self = selfMemberId?.let { byId[it] }
            ?: members.firstOrNull { it.linkedUserId == userId }
            ?: members.firstOrNull()

        if (self == null) {
            return ImmediateFamily(null, null, null, emptyList(), emptyList(), emptyList())
        }

        val father = self.fatherId.takeIf { it.isNotBlank() }?.let { byId[it] }
        val mother = self.motherId.takeIf { it.isNotBlank() }?.let { byId[it] }
        val siblings = BirthOrderSorter.sort(
            members.filter { other ->
                other.id != self.id && (
                    (self.fatherId.isNotBlank() && other.fatherId == self.fatherId) ||
                        (self.motherId.isNotBlank() && other.motherId == self.motherId)
                    )
            }
        )
        val spouses = self.spouseIds.mapNotNull { byId[it] }
        val children = BirthOrderSorter.sort(
            members.filter { other ->
                other.fatherId == self.id || other.motherId == self.id
            }
        )

        return ImmediateFamily(self, father, mother, siblings, spouses, children)
    }

    fun computeStats(members: List<FamilyMember>): TreeStats {
        if (members.isEmpty()) {
            return TreeStats(0, 0, 0, 0, 0, 0, emptyList(), emptyList())
        }
        val layout = computeLayout(members)
        val living = members.count { it.alive }
        val males = members.count { it.genderEnum == Gender.MALE }
        val branches = members
            .map { it.branchName.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }

        val genDist = layout.nodes
            .groupingBy { it.level + 1 }
            .eachCount()
            .entries
            .sortedBy { it.key }
            .map { it.key to it.value }

        return TreeStats(
            totalMembers = members.size,
            generationCount = layout.generationCount,
            livingCount = living,
            deceasedCount = members.size - living,
            maleCount = males,
            femaleCount = members.size - males,
            branchCounts = branches,
            generationDistribution = genDist,
        )
    }
}
