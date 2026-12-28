// Faithful JS port of BirthOrderSorter, compact TreeLayoutEngine, and TreeAnalytics

export const NODE_WIDTH = 108;
export const NODE_HEIGHT = 108;

function normalizeDigits(input) {
  return String(input || '').replace(/[٠-٩]/g, (d) => d.charCodeAt(0) - 1632)
    .replace(/[۰-۹]/g, (d) => d.charCodeAt(0) - 1776);
}

export function extractDateKey(rawDate) {
  const norm = normalizeDigits(rawDate).trim();
  if (!norm) return Number.MAX_SAFE_INTEGER;
  const yearMatch = norm.match(/(1[0-9]{3}|2[0-9]{3})/);
  if (yearMatch) {
    const year = Number(yearMatch[1]);
    const nums = (norm.match(/\d+/g) || []).map(Number);
    let month = 6;
    let day = 15;
    if (nums.length >= 3 && nums[0] === year) { month = clamp(nums[1], 1, 12); day = clamp(nums[2], 1, 31); }
    else if (nums.length >= 3 && nums[2] === year) { month = clamp(nums[1], 1, 12); day = clamp(nums[0], 1, 31); }
    else if (nums.length === 2 && nums[0] === year) { month = clamp(nums[1], 1, 12); }
    else if (nums.length === 2 && nums[1] === year) { month = clamp(nums[0], 1, 12); }
    return year * 10000 + month * 100 + day;
  }
  const shortY = norm.match(/\b(\d{3,4})\b/);
  return shortY ? Number(shortY[1]) * 10000 + 615 : Number.MAX_SAFE_INTEGER;
}

function clamp(v, lo, hi) {
  return Math.max(lo, Math.min(hi, v));
}

export function compareBirthOrder(a, b) {
  const kA = extractDateKey(a.birthDate);
  const kB = extractDateKey(b.birthDate);
  if (kA !== kB && kA !== Number.MAX_SAFE_INTEGER && kB !== Number.MAX_SAFE_INTEGER) {
    return kA - kB;
  }
  const oA = Number(a.sortOrder || 0);
  const oB = Number(b.sortOrder || 0);
  if (oA !== oB) return oA - oB;
  if (kA !== kB) return kA - kB;
  const tA = a.createdAt?.seconds ?? Number.MAX_SAFE_INTEGER;
  const tB = b.createdAt?.seconds ?? Number.MAX_SAFE_INTEGER;
  if (tA !== tB) return tA - tB;
  return String(a.name || '').localeCompare(String(b.name || ''), 'ar');
}

export function sortByBirthOrder(list) {
  return [...list].sort(compareBirthOrder);
}

/**
 * Compact hierarchical family tree layout with:
 * - Oldest -> youngest right-to-left ordering
 * - Balanced multi-row wrapping for leaf-only sibling groups (threshold 6)
 * - Stepped spouse connectors and corridor-routed parent-child edges
 */
export function layoutTree(members) {
  if (!members || !members.length) {
    return { nodes: [], parentEdges: [], spouseEdges: [], width: 400, height: 300 };
  }

  const compact = members.length >= 25;
  const leafGap = compact ? 14 : 18;
  const branchGap = compact ? 44 : 56;
  const spouseGap = compact ? 16 : 20;
  const vStep = compact ? 174 : 192;
  const leafRowStep = compact ? 136 : 146;
  const wrapThreshold = 6;
  const corridorGap = 28;

  const byId = new Map(members.map((m) => [m.id, m]));
  const childrenMap = new Map();
  members.forEach((m) => {
    const pId = m.fatherId && byId.has(m.fatherId)
      ? m.fatherId
      : (m.motherId && byId.has(m.motherId) ? m.motherId : null);
    if (pId) {
      if (!childrenMap.has(pId)) childrenMap.set(pId, []);
      childrenMap.get(pId).push(m);
    }
  });
  childrenMap.forEach((arr, k) => childrenMap.set(k, sortByBirthOrder(arr)));

  const attachedSpouses = new Set();
  members.forEach((m) => {
    if (m.gender === 'MALE') {
      (m.spouseIds || []).forEach((sId) => {
        const sp = byId.get(sId);
        if (sp && sp.gender === 'FEMALE' && !sp.fatherId && !sp.motherId) {
          attachedSpouses.add(sp.id);
        } else if (sp && sp.gender === 'FEMALE' && !(childrenMap.get(sp.id)?.length) && !attachedSpouses.has(sp.id)) {
          attachedSpouses.add(sp.id);
        }
      });
    }
  });

  const roots = sortByBirthOrder(
    members.filter((m) => {
      if (attachedSpouses.has(m.id)) return false;
      const hasParent = (m.fatherId && byId.has(m.fatherId)) || (m.motherId && byId.has(m.motherId));
      return !hasParent;
    })
  );
  const effectiveRoots = roots.length ? roots : [members[0]];

  const visited = new Set();
  const isLeaf = (m) => {
    const kids = childrenMap.get(m.id) || [];
    const spouses = (m.spouseIds || []).filter((id) => attachedSpouses.has(id));
    return kids.length === 0 && spouses.length === 0;
  };

  function buildSubtree(person) {
    if (visited.has(person.id)) return null;
    visited.add(person.id);

    const attached = (person.spouseIds || [])
      .map((id) => byId.get(id))
      .filter((sp) => sp && attachedSpouses.has(sp.id) && !visited.has(sp.id));
    attached.forEach((sp) => visited.add(sp.id));

    const kidsRaw = (childrenMap.get(person.id) || []).filter((k) => !visited.has(k.id));
    const headCount = 1 + attached.length;
    const headWidth = headCount * NODE_WIDTH + Math.max(0, headCount - 1) * spouseGap;

    const leafOnly = kidsRaw.length >= wrapThreshold && kidsRaw.every(isLeaf);
    if (leafOnly) {
      const cols = Math.min(5, Math.ceil(Math.sqrt(kidsRaw.length * 1.4)));
      const rows = Math.ceil(kidsRaw.length / cols);
      const gridW = cols * NODE_WIDTH + (cols - 1) * leafGap;
      const gridH = rows * NODE_HEIGHT + (rows - 1) * (leafRowStep - NODE_HEIGHT);
      kidsRaw.forEach((k) => visited.add(k.id));
      return {
        person,
        attached,
        headWidth,
        leafGrid: { items: kidsRaw, cols, rows, gridW, gridH },
        children: [],
        width: Math.max(headWidth, gridW),
      };
    }

    const childTrees = kidsRaw.map((k) => buildSubtree(k)).filter(Boolean);
    let childrenW = 0;
    childTrees.forEach((ct, i) => {
      childrenW += ct.width;
      if (i > 0) {
        const prevLeaf = isLeaf(childTrees[i - 1].person);
        const curLeaf = isLeaf(ct.person);
        childrenW += (prevLeaf && curLeaf) ? leafGap : branchGap;
      }
    });

    return {
      person,
      attached,
      headWidth,
      leafGrid: null,
      children: childTrees,
      width: Math.max(headWidth, childrenW),
    };
  }

  const rootTrees = effectiveRoots.map((r) => buildSubtree(r)).filter(Boolean);
  // Any disconnected leftovers
  members.forEach((m) => {
    if (!visited.has(m.id)) {
      const t = buildSubtree(m);
      if (t) rootTrees.push(t);
    }
  });

  const nodes = [];
  const nodePos = new Map();
  const parentEdges = [];
  const spouseEdges = [];

  function place(tree, leftX, topY) {
    const centerX = leftX + tree.width / 2;
    const headLeft = centerX - tree.headWidth / 2;

    // Place primary member on the right side of the couple unit for RTL feel
    const primaryX = headLeft + tree.headWidth - NODE_WIDTH;
    const pNode = { member: tree.person, x: primaryX, y: topY };
    nodes.push(pNode);
    nodePos.set(tree.person.id, pNode);

    // Place attached spouses stepping leftwards
    tree.attached.forEach((sp, idx) => {
      const spX = primaryX - (idx + 1) * (NODE_WIDTH + spouseGap);
      const spNode = { member: sp, x: spX, y: topY };
      nodes.push(spNode);
      nodePos.set(sp.id, spNode);
      spouseEdges.push({ from: pNode, to: spNode, idx });
    });

    const anchorX = tree.attached.length
      ? primaryX - spouseGap / 2
      : primaryX + NODE_WIDTH / 2;
    const anchorY = tree.attached.length
      ? topY + NODE_HEIGHT / 2
      : topY + NODE_HEIGHT;

    if (tree.leafGrid) {
      const { items, cols, gridW } = tree.leafGrid;
      const startRight = centerX + gridW / 2 - NODE_WIDTH;
      const childTopY = topY + vStep;
      const busY = topY + NODE_HEIGHT + 34;

      items.forEach((kid, i) => {
        const r = Math.floor(i / cols);
        const c = i % cols;
        // Strict oldest -> youngest right-to-left on every row, top-to-bottom
        const x = startRight - c * (NODE_WIDTH + leafGap);
        const y = childTopY + r * leafRowStep;
        const kNode = { member: kid, x, y };
        nodes.push(kNode);
        nodePos.set(kid.id, kNode);

        if (r === 0) {
          parentEdges.push({
            points: [
              [anchorX, anchorY],
              [anchorX, busY],
              [x + NODE_WIDTH / 2, busY],
              [x + NODE_WIDTH / 2, y],
            ],
          });
        } else {
          const corridorX = x + NODE_WIDTH + leafGap / 2;
          parentEdges.push({
            points: [
              [anchorX, anchorY],
              [anchorX, busY],
              [startRight + NODE_WIDTH + corridorGap / 2, busY],
              [startRight + NODE_WIDTH + corridorGap / 2, y - 16],
              [x + NODE_WIDTH / 2, y - 16],
              [x + NODE_WIDTH / 2, y],
            ],
          });
          void corridorX;
        }
      });
      return;
    }

    if (tree.children.length) {
      let totalChildW = 0;
      tree.children.forEach((ct, i) => {
        totalChildW += ct.width;
        if (i > 0) {
          const prevLeaf = isLeaf(tree.children[i - 1].person);
          const curLeaf = isLeaf(ct.person);
          totalChildW += (prevLeaf && curLeaf) ? leafGap : branchGap;
        }
      });
      // Place children strictly oldest -> youngest RIGHT to LEFT
      let cursorRight = centerX + totalChildW / 2;
      const childTopY = topY + vStep;
      const busY = topY + NODE_HEIGHT + 36;

      tree.children.forEach((ct, i) => {
        if (i > 0) {
          const prevLeaf = isLeaf(tree.children[i - 1].person);
          const curLeaf = isLeaf(ct.person);
          cursorRight -= (prevLeaf && curLeaf) ? leafGap : branchGap;
        }
        const childLeft = cursorRight - ct.width;
        place(ct, childLeft, childTopY);
        cursorRight = childLeft;

        const childNode = nodePos.get(ct.person.id);
        if (childNode) {
          parentEdges.push({
            points: [
              [anchorX, anchorY],
              [anchorX, busY],
              [childNode.x + NODE_WIDTH / 2, busY],
              [childNode.x + NODE_WIDTH / 2, childNode.y],
            ],
          });
        }
      });
    }
  }

  let cursorX = 80;
  rootTrees.forEach((rt) => {
    place(rt, cursorX, 80);
    cursorX += rt.width + 90;
  });

  // Normalize bounds with generous padding
  let minX = Infinity, minY = Infinity, maxX = -Infinity, maxY = -Infinity;
  nodes.forEach((n) => {
    minX = Math.min(minX, n.x);
    minY = Math.min(minY, n.y);
    maxX = Math.max(maxX, n.x + NODE_WIDTH);
    maxY = Math.max(maxY, n.y + NODE_HEIGHT);
  });
  const pad = 100;
  const shiftX = pad - minX;
  const shiftY = pad - minY;
  nodes.forEach((n) => { n.x += shiftX; n.y += shiftY; });
  parentEdges.forEach((e) => {
    e.points = e.points.map(([x, y]) => [x + shiftX, y + shiftY]);
  });

  return {
    nodes,
    parentEdges,
    spouseEdges,
    width: Math.max(400, maxX - minX + pad * 2),
    height: Math.max(300, maxY - minY + pad * 2),
  };
}

export function findRelationship(a, b, members) {
  if (!a || !b) return null;
  if (a.id === b.id) {
    return { label: 'نفس الفرد', explanation: 'لقد اخترت نفس الشخص في الخانتين.', ancestor: a };
  }
  const byId = new Map(members.map((m) => [m.id, m]));
  if ((a.spouseIds || []).includes(b.id) || (b.spouseIds || []).includes(a.id)) {
    return {
      label: a.gender === 'MALE' ? 'زوج وزوجة' : 'زوجة وزوج',
      explanation: `رابطة زواج مباشرة بين ${a.name} و${b.name}.`,
      ancestor: null,
    };
  }

  function ancestorPaths(start) {
    const paths = new Map([[start.id, [start]]]);
    const queue = [[start]];
    while (queue.length) {
      const path = queue.shift();
      const node = path[path.length - 1];
      for (const pId of [node.fatherId, node.motherId]) {
        if (pId && byId.has(pId) && !paths.has(pId)) {
          const next = [...path, byId.get(pId)];
          paths.set(pId, next);
          queue.push(next);
        }
      }
    }
    return paths;
  }

  const pA = ancestorPaths(a);
  const pB = ancestorPaths(b);
  let bestId = null;
  let bestDist = Infinity;
  for (const [id, pathA] of pA.entries()) {
    if (pB.has(id)) {
      const d = (pathA.length - 1) + (pB.get(id).length - 1);
      if (d < bestDist) {
        bestDist = d;
        bestId = id;
      }
    }
  }

  if (!bestId) {
    return {
      label: 'لم يُعثر على جد مشترك مباشر',
      explanation: 'قد ينتمي الفردان إلى فرعين لم يُربط بينهما في الشجرة بعد، أو عن طريق المصاهرة.',
      ancestor: null,
    };
  }

  const ancestor = byId.get(bestId);
  const dA = pA.get(bestId).length - 1;
  const dB = pB.get(bestId).length - 1;
  const maleA = a.gender === 'MALE';

  let label = 'قرابة عائلية';
  if (dA === 1 && dB === 0) label = maleA ? `${a.name} ابن ${b.name}` : `${a.name} ابنة ${b.name}`;
  else if (dA === 0 && dB === 1) label = maleA ? `${a.name} والد ${b.name}` : `${a.name} والدة ${b.name}`;
  else if (dA === 2 && dB === 0) label = maleA ? `${a.name} حفيد ${b.name}` : `${a.name} حفيدة ${b.name}`;
  else if (dA === 0 && dB === 2) label = maleA ? `${a.name} جد ${b.name}` : `${a.name} جدة ${b.name}`;
  else if (dA === 1 && dB === 1) label = maleA ? 'أخوان / أخ وأخت' : 'أختان / أخت وأخ';
  else if (dA === 1 && dB === 2) {
    const parentOfB = pB.get(bestId)[1];
    const paternal = parentOfB?.id === b.fatherId;
    label = paternal
      ? (maleA ? `${a.name} عم ${b.name}` : `${a.name} عمة ${b.name}`)
      : (maleA ? `${a.name} خال ${b.name}` : `${a.name} خالة ${b.name}`);
  } else if (dA === 2 && dB === 1) {
    const parentOfA = pA.get(bestId)[1];
    const paternal = parentOfA?.id === a.fatherId;
    label = paternal
      ? (maleA ? `${a.name} ابن أخ / أخت ${b.name}` : `${a.name} ابنة أخ / أخت ${b.name}`)
      : (maleA ? `${a.name} ابن خال / خالة` : `${a.name} ابنة خال / خالة`);
  } else if (dA === 2 && dB === 2) {
    const parentA = pA.get(bestId)[1];
    const parentB = pB.get(bestId)[1];
    if (parentA?.id === a.fatherId && parentB?.id === b.fatherId) label = maleA ? 'ابن عم' : 'ابنة عم';
    else if (parentA?.id === a.motherId && parentB?.id === b.motherId) label = maleA ? 'ابن خالة' : 'ابنة خالة';
    else label = maleA ? 'أبناء عمومة / خؤولة' : 'بنات عمومة / خؤولة';
  } else if (dA === 0 && dB > 2) {
    label = maleA ? `جد أكبر (${dB} أجيال)` : `جدة كبرى (${dB} أجيال)`;
  } else if (dB === 0 && dA > 2) {
    label = maleA ? `حفيد (${dA} أجيال)` : `حفيدة (${dA} أجيال)`;
  } else {
    label = `أقارب من الدرجة ${dA + dB}`;
  }

  return {
    label,
    explanation: `الجد المشترك الأقرب: ${ancestor.name}.`,
    ancestor,
  };
}

export function computeStats(members) {
  const total = members.length;
  const living = members.filter((m) => m.alive !== false).length;
  const deceased = total - living;
  const males = members.filter((m) => m.gender !== 'FEMALE').length;
  const females = total - males;
  const genMap = new Map();
  const branchMap = new Map();
  const cityMap = new Map();

  let complete = 0;
  members.forEach((m) => {
    const g = Number(m.generation || 0);
    genMap.set(g, (genMap.get(g) || 0) + 1);
    if (m.branchName) branchMap.set(m.branchName, (branchMap.get(m.branchName) || 0) + 1);
    if (m.birthCity) cityMap.set(m.birthCity, (cityMap.get(m.birthCity) || 0) + 1);
    if (m.birthDate && m.birthCity) complete++;
  });

  const generations = [...genMap.entries()].sort((a, b) => a[0] - b[0]);
  const branches = [...branchMap.entries()].sort((a, b) => b[1] - a[1]).slice(0, 6);
  const cities = [...cityMap.entries()].sort((a, b) => b[1] - a[1]).slice(0, 6);
  const completeness = total ? Math.round((complete / total) * 100) : 0;

  return {
    total,
    living,
    deceased,
    males,
    females,
    generationCount: generations.length,
    generations,
    branches,
    cities,
    completeness,
  };
}
