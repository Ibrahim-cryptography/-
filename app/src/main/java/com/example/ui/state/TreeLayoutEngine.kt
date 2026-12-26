package com.example.ui.state

import androidx.compose.ui.geometry.Offset
import com.example.data.FamilyMember
import com.example.data.Gender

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
)

data class SpouseEdge(
    val from: Offset,
    val to: Offset,
)

data class ParentChildEdge(
    val parentPoint: Offset,
    val childPoint: Offset,
    val midY: Float,
)

data class ComputedTreeLayout(
    val nodes: List<TreeNodeLayout>,
    val spouseEdges: List<SpouseEdge>,
    val parentChildEdges: List<ParentChildEdge>,
    val boundsWidth: Float,
    val boundsHeight: Float,
    val generationCount: Int,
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

object TreeLayoutEngine {

    const val NODE_WIDTH_PX = 132f
    const val NODE_HEIGHT_PX = 112f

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

        val hGap = if (mode == TreeLayoutMode.COMPACT) 24f else 36f
        val vStep = if (mode == TreeLayoutMode.COMPACT) 168f else 188f
        val spouseGap = if (mode == TreeLayoutMode.COMPACT) 24f else 36f
        val nodeW = NODE_WIDTH_PX

        // Visual anchors matching TreeNodeCard geometry (in dp):
        // Avatar: top 0..44 (center 22)
        // White card: top 24..82 (vertical center 53)
        // "+ إضافة" pill: top 74..98 (bottom center 98)
        val spouseLineYOffset = 53f
        val singleParentBottomOffset = 96f
        val childTopAnchorOffset = 2f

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

        // Identify root anchors (no visible parent, not rendered purely as someone's attached spouse)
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
        }.sortedWith(compareBy({ levelCache[it.id] ?: 0 }, { it.name }))

        val placedX = mutableMapOf<String, Float>()
        val placedY = mutableMapOf<String, Float>()
        val visitedSubtree = mutableSetOf<String>()
        val subtreeMembers = mutableMapOf<String, MutableList<String>>()

        fun visibleSpousesOf(m: FamilyMember): List<FamilyMember> =
            m.spouseIds
                .mapNotNull { byId[it] }
                .filter { sp ->
                    sp.id !in hiddenIds &&
                        sp.id !in visitedSubtree &&
                        (sp.fatherId.isBlank() || sp.fatherId !in byId) &&
                        (sp.motherId.isBlank() || sp.motherId !in byId)
                }

        fun shiftSubtree(rootId: String, deltaX: Float) {
            if (deltaX == 0f) return
            subtreeMembers[rootId]?.forEach { memberId ->
                placedX[memberId]?.let { placedX[memberId] = it + deltaX }
            }
        }

        fun placeUnit(m: FamilyMember, startX: Float): Float {
            if (!visitedSubtree.add(m.id)) return 0f
            val lvl = levelCache[m.id] ?: 0
            val y = lvl * vStep + 48f

            val spouses = visibleSpousesOf(m)
            spouses.forEach { visitedSubtree.add(it.id) }
            val selfGroupW = nodeW + spouses.size * (nodeW + spouseGap)

            val kids = if (m.id in collapsedIds) emptyList()
            else childrenMap[m.id].orEmpty()
                .filter { it.id !in hiddenIds && it.id !in visitedSubtree }
                .sortedBy { it.name }

            val collected = mutableListOf(m.id)
            spouses.forEach { collected.add(it.id) }

            val totalWidth: Float
            if (kids.isEmpty()) {
                totalWidth = selfGroupW
                var cx = startX + nodeW / 2f
                placedX[m.id] = cx
                placedY[m.id] = y
                for (sp in spouses) {
                    cx += nodeW + spouseGap
                    placedX[sp.id] = cx
                    placedY[sp.id] = y
                }
            } else {
                var childCursor = startX
                val childCenters = mutableListOf<Float>()
                for (kid in kids) {
                    val w = placeUnit(kid, childCursor)
                    childCenters.add(placedX[kid.id] ?: (childCursor + nodeW / 2f))
                    childCursor += w + hGap
                    subtreeMembers[kid.id]?.let { collected.addAll(it) }
                }
                val kidsSpan = (childCursor - hGap - startX).coerceAtLeast(0f)
                totalWidth = maxOf(selfGroupW, kidsSpan)

                // Center parent cluster over children, or center children under parent cluster
                val kidsMid = if (childCenters.isNotEmpty()) {
                    (childCenters.first() + childCenters.last()) / 2f
                } else {
                    startX + totalWidth / 2f
                }
                var groupStart = kidsMid - selfGroupW / 2f
                if (groupStart < startX) {
                    val shift = startX - groupStart
                    kids.forEach { shiftSubtree(it.id, shift) }
                    groupStart = startX
                }
                var cx = groupStart + nodeW / 2f
                placedX[m.id] = cx
                placedY[m.id] = y
                for (sp in spouses) {
                    cx += nodeW + spouseGap
                    placedX[sp.id] = cx
                    placedY[sp.id] = y
                }
            }
            subtreeMembers[m.id] = collected
            return totalWidth
        }

        var cursorX = 56f
        for (root in roots) {
            if (root.id !in visitedSubtree) {
                val w = placeUnit(root, cursorX)
                cursorX += w + hGap * 1.6f
            }
        }

        // Place any remaining unplaced visible members (e.g., cycles or spouses with independent parents)
        for (m in members) {
            if (m.id !in hiddenIds && m.id !in placedX) {
                val lvl = levelCache[m.id] ?: 0
                placedX[m.id] = cursorX + nodeW / 2f
                placedY[m.id] = lvl * vStep + 48f
                cursorX += nodeW + hGap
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
            )
        }

        // Build spouse edges (exact center height of white name cards, avoid duplicates)
        val spousePairs = mutableSetOf<Pair<String, String>>()
        val spouseEdges = mutableListOf<SpouseEdge>()
        for (m in members) {
            val x1 = placedX[m.id] ?: continue
            val y1 = placedY[m.id] ?: continue
            for (spId in m.spouseIds) {
                val x2 = placedX[spId] ?: continue
                val y2 = placedY[spId] ?: continue
                val key = if (m.id < spId) m.id to spId else spId to m.id
                if (spousePairs.add(key)) {
                    spouseEdges.add(
                        SpouseEdge(
                            from = Offset(x1, y1 + spouseLineYOffset),
                            to = Offset(x2, y2 + spouseLineYOffset),
                        )
                    )
                }
            }
        }

        // Build orthogonal parent-child edges with shared sibling rail Y
        val parentChildEdges = mutableListOf<ParentChildEdge>()
        for (child in members) {
            val cx = placedX[child.id] ?: continue
            val cy = placedY[child.id] ?: continue
            val fX = child.fatherId.takeIf { it.isNotBlank() }?.let { placedX[it] }
            val fY = child.fatherId.takeIf { it.isNotBlank() }?.let { placedY[it] }
            val mX = child.motherId.takeIf { it.isNotBlank() }?.let { placedX[it] }
            val mY = child.motherId.takeIf { it.isNotBlank() }?.let { placedY[it] }

            val hasBothParentsOnSameRow =
                fX != null && fY != null && mX != null && mY != null && kotlin.math.abs(fY - mY) < 40f

            val anchorOffset = when {
                hasBothParentsOnSameRow ->
                    Offset((fX + mX) / 2f, maxOf(fY, mY) + spouseLineYOffset)
                fX != null && fY != null ->
                    Offset(fX, fY + singleParentBottomOffset)
                mX != null && mY != null ->
                    Offset(mX, mY + singleParentBottomOffset)
                else -> null
            } ?: continue

            val parentRowTop = when {
                fY != null && mY != null -> maxOf(fY, mY)
                fY != null -> fY
                else -> mY ?: cy
            }
            val childTop = Offset(cx, cy + childTopAnchorOffset)
            // Uniform rail line sitting cleanly midway between the bottom of the parent row and top of child row
            val railY = ((parentRowTop + singleParentBottomOffset) + childTop.y) / 2f
            parentChildEdges.add(
                ParentChildEdge(
                    parentPoint = anchorOffset,
                    childPoint = childTop,
                    midY = railY,
                )
            )
        }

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
        val siblings = members.filter { other ->
            other.id != self.id && (
                (self.fatherId.isNotBlank() && other.fatherId == self.fatherId) ||
                    (self.motherId.isNotBlank() && other.motherId == self.motherId)
                )
        }
        val spouses = self.spouseIds.mapNotNull { byId[it] }
        val children = members.filter { other ->
            other.fatherId == self.id || other.motherId == self.id
        }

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
