import { escapeHtml, canEditRole } from './config.js?v=12';
import { NODE_WIDTH, NODE_HEIGHT, layoutTree } from './tree-engine.js?v=12';
import { icon, avatarHtml, showToast } from './ui-components.js?v=12';

export function exportPosterPng(treeName, layout) {
  const scale = Math.min(2, 3200 / Math.max(layout.width, layout.height, 1));
  const canvas = document.createElement('canvas');
  canvas.width = Math.max(600, Math.round(layout.width * scale));
  canvas.height = Math.max(400, Math.round((layout.height + 90) * scale));
  const ctx = canvas.getContext('2d');

  ctx.fillStyle = '#F8F4EC';
  ctx.fillRect(0, 0, canvas.width, canvas.height);

  // Header band
  ctx.fillStyle = '#08253E';
  ctx.fillRect(0, 0, canvas.width, 80 * scale);
  ctx.fillStyle = '#F4DCA0';
  ctx.font = `bold ${Math.round(32 * scale)}px "IBM Plex Sans Arabic", sans-serif`;
  ctx.textAlign = 'center';
  ctx.textBaseline = 'middle';
  ctx.fillText(treeName || 'شجرة العائلة', canvas.width / 2, 40 * scale);

  ctx.save();
  ctx.translate(0, 80 * scale);
  ctx.scale(scale, scale);

  // Parent-child edges
  ctx.strokeStyle = '#9EB0BE';
  ctx.lineWidth = 2.4;
  ctx.lineCap = 'round';
  ctx.lineJoin = 'round';
  layout.parentEdges.forEach((e) => {
    ctx.beginPath();
    e.points.forEach(([x, y], i) => (i === 0 ? ctx.moveTo(x, y) : ctx.lineTo(x, y)));
    ctx.stroke();
  });

  // Spouse edges
  ctx.strokeStyle = '#C69B3A';
  ctx.lineWidth = 2.2;
  layout.spouseEdges.forEach((e) => {
    ctx.beginPath();
    ctx.moveTo(e.from.x, e.from.y + NODE_HEIGHT / 2);
    ctx.lineTo(e.to.x + NODE_WIDTH, e.to.y + NODE_HEIGHT / 2);
    ctx.stroke();
  });

  // Nodes
  layout.nodes.forEach((n) => {
    const m = n.member;
    const isFemale = m.gender === 'FEMALE';
    ctx.fillStyle = '#FCFAF6';
    ctx.strokeStyle = '#E8E1D4';
    ctx.lineWidth = 2;
    roundRect(ctx, n.x, n.y, NODE_WIDTH, NODE_HEIGHT, 16);
    ctx.fill();
    ctx.stroke();

    // Accent top bar
    ctx.fillStyle = isFemale ? '#9E3C43' : '#267052';
    roundRect(ctx, n.x + 12, n.y, NODE_WIDTH - 24, 4, 2);
    ctx.fill();

    // Avatar circle
    ctx.beginPath();
    ctx.arc(n.x + NODE_WIDTH / 2, n.y + 34, 20, 0, Math.PI * 2);
    ctx.fillStyle = isFemale ? '#4B1216' : '#0B2C42';
    ctx.fill();
    ctx.lineWidth = 2.5;
    ctx.strokeStyle = isFemale ? '#9E3C43' : '#267052';
    ctx.stroke();

    ctx.fillStyle = '#FFFFFF';
    ctx.font = 'bold 16px "IBM Plex Sans Arabic", sans-serif';
    ctx.fillText(String(m.name || '؟').slice(0, 1), n.x + NODE_WIDTH / 2, n.y + 35);

    ctx.fillStyle = '#102436';
    ctx.font = 'bold 13px "IBM Plex Sans Arabic", sans-serif';
    ctx.fillText(String(m.name || '').slice(0, 14), n.x + NODE_WIDTH / 2, n.y + 72);

    if (m.birthDate) {
      ctx.fillStyle = '#6C757E';
      ctx.font = '10px "IBM Plex Sans Arabic", sans-serif';
      ctx.fillText(String(m.birthDate).slice(0, 12), n.x + NODE_WIDTH / 2, n.y + 92);
    }
  });

  ctx.restore();
  canvas.toBlob((blob) => {
    if (!blob) return showToast('تعذر إنشاء الصورة', 'error');
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `shajara-${Date.now()}.png`;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
    showToast('تم حفظ صورة الشجرة', 'success');
  });
}

function roundRect(ctx, x, y, w, h, r) {
  ctx.beginPath();
  ctx.moveTo(x + r, y);
  ctx.arcTo(x + w, y, x + w, y + h, r);
  ctx.arcTo(x + w, y + h, x, y + h, r);
  ctx.arcTo(x, y + h, x, y, r);
  ctx.arcTo(x, y, x + w, y, r);
  ctx.closePath();
}

export function mountTreeViewer({
  container,
  tree,
  members,
  role,
  onClose,
  onMemberTap,
  onQuickAddChild,
  onOpenStats,
  onOpenRelation,
}) {
  const layout = layoutTree(members);
  const canEdit = canEditRole(role);
  const MIN_ZOOM = 0.06;
  const MAX_ZOOM = 2.6;

  const edgesPaths = layout.parentEdges.map((e) => {
    const d = e.points.map(([x, y], i) => `${i === 0 ? 'M' : 'L'}${x},${y}`).join(' ');
    return `<path d="${d}" fill="none" stroke="var(--connector)" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/>`;
  }).join('');

  const spousePaths = layout.spouseEdges.map((e) => {
    const y = e.from.y + NODE_HEIGHT / 2;
    return `<line x1="${e.from.x}" y1="${y}" x2="${e.to.x + NODE_WIDTH}" y2="${y}" stroke="var(--gold-light)" stroke-width="2.4" stroke-dasharray="5 3"/>`;
  }).join('');

  const nodesHtml = layout.nodes.map((n) => {
    const m = n.member;
    const gClass = m.gender === 'FEMALE' ? 'female' : 'male';
    const dClass = m.alive === false ? 'deceased' : '';
    const sub = m.birthDate ? m.birthDate : (m.alive === false ? 'رحمه الله' : (m.branchName || ''));
    return `
      <div class="tree-node ${gClass} ${dClass}" data-member-id="${escapeHtml(m.id)}"
           style="left:${n.x}px;top:${n.y}px;">
        ${avatarHtml(m, 'sm')}
        <div class="tree-node-name">${escapeHtml(m.name)}</div>
        ${sub ? `<div class="tree-node-sub">${escapeHtml(sub)}</div>` : ''}
        ${canEdit ? `<button class="tree-node-add" data-add-child="${escapeHtml(m.id)}" aria-label="إضافة ابن لـ ${escapeHtml(m.name)}">+ إضافة</button>` : ''}
      </div>
    `;
  }).join('');

  container.innerHTML = `
    <div class="tree-screen">
      <div class="tree-topbar">
        <button class="icon-btn translucent" id="tv-back" aria-label="رجوع">${icon('back', 22)}</button>
        <div class="tree-topbar-title">
          <h2>${escapeHtml(tree?.name || 'الشجرة')}</h2>
          <small>${members.length} فرد</small>
        </div>
        <button class="icon-btn translucent" id="tv-relation" aria-label="صلة القرابة" title="صلة القرابة">${icon('link', 20)}</button>
        <button class="icon-btn translucent" id="tv-stats" aria-label="الإحصاءات" title="الإحصاءات">${icon('stats', 20)}</button>
        <button class="icon-btn translucent" id="tv-poster" aria-label="حفظ كصورة" title="حفظ كصورة">${icon('download', 20)}</button>
      </div>
      <div class="tree-search-bar">
        <input type="search" id="tv-search" placeholder="ابحث عن اسم في الشجرة..." style="flex:1;min-height:42px;border:1.5px solid var(--hairline);border-radius:12px;padding:0 12px;background:var(--bg);font-size:14px;outline:none;" />
        <button class="btn-soft" id="tv-fit" style="min-height:42px;">${icon('fit', 18)} ملاءمة</button>
      </div>
      <div class="tree-canvas-wrap" id="tv-wrap">
        <div id="tv-search-results" class="search-results-pop" style="display:none;"></div>
        <div class="tree-stage" id="tv-stage" style="width:${layout.width}px;height:${layout.height}px;">
          <svg class="tree-edges-svg" width="${layout.width}" height="${layout.height}">
            ${edgesPaths}
            ${spousePaths}
          </svg>
          ${nodesHtml}
        </div>
        <div class="tree-zoom-controls">
          <button class="zoom-btn" id="tv-zoom-in" aria-label="تكبير">+</button>
          <button class="zoom-btn" id="tv-zoom-out" aria-label="تصغير">−</button>
          <button class="zoom-btn" id="tv-zoom-fit" aria-label="ملاءمة للشاشة">${icon('fit', 18)}</button>
        </div>
        <div class="tree-zoom-pill" id="tv-zoom-pill">100%</div>
      </div>
    </div>
  `;

  const wrap = container.querySelector('#tv-wrap');
  const stage = container.querySelector('#tv-stage');
  const zoomPill = container.querySelector('#tv-zoom-pill');
  const searchInput = container.querySelector('#tv-search');
  const searchPop = container.querySelector('#tv-search-results');

  let scale = 1;
  let tx = 0;
  let ty = 0;

  function applyTransform() {
    stage.style.transform = `translate3d(${tx}px, ${ty}px, 0) scale(${scale})`;
    zoomPill.textContent = `${Math.round(scale * 100)}%`;
    stage.classList.toggle('lod-minimal', scale < 0.34 && scale >= 0.2);
    stage.classList.toggle('lod-dots', scale < 0.2);
  }

  function fitToScreen() {
    const r = wrap.getBoundingClientRect();
    if (!r.width || !r.height) return;
    const fitScale = Math.min(r.width / layout.width, r.height / layout.height) * 0.92;
    scale = Math.max(MIN_ZOOM, Math.min(1.15, fitScale));
    tx = (r.width - layout.width * scale) / 2;
    ty = Math.max(16, (r.height - layout.height * scale) / 2);
    applyTransform();
  }

  function focusMember(memberId) {
    const n = layout.nodes.find((item) => item.member.id === memberId);
    if (!n) return;
    const r = wrap.getBoundingClientRect();
    scale = Math.max(0.85, Math.min(1.2, scale));
    tx = r.width / 2 - (n.x + NODE_WIDTH / 2) * scale;
    ty = r.height / 2 - (n.y + NODE_HEIGHT / 2) * scale;
    applyTransform();
    stage.querySelectorAll('.tree-node.selected').forEach((el) => el.classList.remove('selected'));
    const nodeEl = stage.querySelector(`[data-member-id="${CSS.escape(memberId)}"]`);
    if (nodeEl) nodeEl.classList.add('selected');
  }

  function zoomAt(factor, cx, cy) {
    const r = wrap.getBoundingClientRect();
    const ox = cx ?? r.width / 2;
    const oy = cy ?? r.height / 2;
    const nextScale = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, scale * factor));
    const ratio = nextScale / scale;
    tx = ox - (ox - tx) * ratio;
    ty = oy - (oy - ty) * ratio;
    scale = nextScale;
    applyTransform();
  }

  // Pointer drag + pinch zoom (works cleanly on iOS Safari & desktop)
  const pointers = new Map();
  let lastDist = 0;
  let lastMid = null;
  let movedDist = 0;

  wrap.addEventListener('pointerdown', (e) => {
    if (e.target.closest('#tv-search-results') || e.target.closest('.tree-zoom-controls')) return;
    wrap.setPointerCapture(e.pointerId);
    pointers.set(e.pointerId, { x: e.clientX, y: e.clientY });
    movedDist = 0;
    if (pointers.size === 2) {
      const [a, b] = [...pointers.values()];
      lastDist = Math.hypot(a.x - b.x, a.y - b.y);
      lastMid = { x: (a.x + b.x) / 2, y: (a.y + b.y) / 2 };
    }
  });

  wrap.addEventListener('pointermove', (e) => {
    if (!pointers.has(e.pointerId)) return;
    const prev = pointers.get(e.pointerId);
    const cur = { x: e.clientX, y: e.clientY };
    pointers.set(e.pointerId, cur);

    if (pointers.size === 1) {
      const dx = cur.x - prev.x;
      const dy = cur.y - prev.y;
      movedDist += Math.hypot(dx, dy);
      tx += dx;
      ty += dy;
      applyTransform();
    } else if (pointers.size === 2) {
      const [a, b] = [...pointers.values()];
      const dist = Math.hypot(a.x - b.x, a.y - b.y);
      const mid = { x: (a.x + b.x) / 2, y: (a.y + b.y) / 2 };
      const r = wrap.getBoundingClientRect();
      if (lastDist > 0) {
        const factor = dist / lastDist;
        zoomAt(factor, mid.x - r.left, mid.y - r.top);
      }
      if (lastMid) {
        tx += mid.x - lastMid.x;
        ty += mid.y - lastMid.y;
        applyTransform();
      }
      lastDist = dist;
      lastMid = mid;
      movedDist = 999;
    }
  });

  const endPointer = (e) => {
    pointers.delete(e.pointerId);
    if (pointers.size < 2) {
      lastDist = 0;
      lastMid = null;
    }
  };
  wrap.addEventListener('pointerup', endPointer);
  wrap.addEventListener('pointercancel', endPointer);

  wrap.addEventListener('wheel', (e) => {
    e.preventDefault();
    const r = wrap.getBoundingClientRect();
    zoomAt(e.deltaY < 0 ? 1.12 : 0.89, e.clientX - r.left, e.clientY - r.top);
  }, { passive: false });

  // Card clicks
  stage.addEventListener('click', (e) => {
    if (movedDist > 12) return;
    const addBtn = e.target.closest('[data-add-child]');
    if (addBtn) {
      e.stopPropagation();
      const m = members.find((item) => item.id === addBtn.dataset.addChild);
      if (m) onQuickAddChild(m);
      return;
    }
    const node = e.target.closest('[data-member-id]');
    if (node) {
      const m = members.find((item) => item.id === node.dataset.memberId);
      if (m) onMemberTap(m);
    }
  });

  // Search
  searchInput.addEventListener('input', () => {
    const q = searchInput.value.trim().toLowerCase();
    if (!q) {
      searchPop.style.display = 'none';
      return;
    }
    const hits = members.filter((m) =>
      String(m.name || '').toLowerCase().includes(q) ||
      String(m.fullName || '').toLowerCase().includes(q)
    ).slice(0, 12);
    if (!hits.length) {
      searchPop.innerHTML = '<div class="muted" style="padding:12px;text-align:center;">لا توجد نتائج مطابقة</div>';
    } else {
      searchPop.innerHTML = hits.map((m) => `
        <button class="row-item" data-jump-id="${escapeHtml(m.id)}" style="margin-bottom:4px;">
          ${avatarHtml(m, 'sm')}
          <div class="meta"><strong>${escapeHtml(m.name)}</strong><small>${escapeHtml(m.fullName || m.branchName || '')}</small></div>
        </button>
      `).join('');
    }
    searchPop.style.display = 'block';
    searchPop.querySelectorAll('[data-jump-id]').forEach((btn) => {
      btn.addEventListener('click', () => {
        focusMember(btn.dataset.jumpId);
        searchPop.style.display = 'none';
      });
    });
  });

  // Topbar & Zoom buttons
  container.querySelector('#tv-back').addEventListener('click', onClose);
  container.querySelector('#tv-fit').addEventListener('click', fitToScreen);
  container.querySelector('#tv-zoom-fit').addEventListener('click', fitToScreen);
  container.querySelector('#tv-zoom-in').addEventListener('click', () => zoomAt(1.25));
  container.querySelector('#tv-zoom-out').addEventListener('click', () => zoomAt(0.78));
  container.querySelector('#tv-stats').addEventListener('click', onOpenStats);
  container.querySelector('#tv-relation').addEventListener('click', onOpenRelation);
  container.querySelector('#tv-poster').addEventListener('click', () => exportPosterPng(tree?.name, layout));

  requestAnimationFrame(fitToScreen);
}
