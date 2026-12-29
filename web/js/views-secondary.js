import {
  NEWS_CATEGORIES, ROLE_META, canEditRole, escapeHtml, formatRelativeDate,
  getTreeRole, isIosSafari, isStandaloneMode, getSavedTheme,
} from './config.js?v=11';
import { computeStats, findRelationship } from './tree-engine.js?v=11';
import { icon, avatarHtml, copyToClipboard } from './ui-components.js?v=11';

export function renderNewsView(state) {
  const canEdit = canEditRole(state.role);
  const filter = state.newsFilter || 'ALL';
  const filtered = filter === 'ALL'
    ? state.news
    : state.news.filter((n) => n.category === filter);

  const filterChips = [
    ['ALL', 'الكل'],
    ...Object.entries(NEWS_CATEGORIES).map(([k, v]) => [k, v.short]),
  ].map(([k, label]) => `
    <button class="chip ${filter === k ? 'active' : ''}" data-news-filter="${k}">${escapeHtml(label)}</button>
  `).join('');

  const itemsHtml = filtered.length
    ? filtered.map((post) => {
      const cat = NEWS_CATEGORIES[post.category] || NEWS_CATEGORIES.GENERAL;
      const canDelete = state.role === 'owner' || post.authorId === state.user?.uid;
      return `
        <article class="news-card">
          ${post.photoBase64 ? `<img class="news-photo" src="${escapeHtml(post.photoBase64)}" alt="${escapeHtml(post.title)}" />` : ''}
          <div class="news-content">
            <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;">
              <span class="pill-badge ${cat.badge}">${escapeHtml(cat.label)}</span>
              ${canDelete ? `<button class="icon-btn stone" style="width:36px;height:36px;min-width:36px;min-height:36px;" data-del-news="${escapeHtml(post.id)}" aria-label="حذف الخبر">${icon('trash', 16)}</button>` : ''}
            </div>
            <h3>${escapeHtml(post.title)}</h3>
            <p>${escapeHtml(post.body)}</p>
            ${post.locationUrl ? `<a href="${escapeHtml(post.locationUrl)}" target="_blank" rel="noopener" class="btn-soft" style="margin-bottom:8px;text-decoration:none;">عرض الموقع</a>` : ''}
            <div class="news-footer">
              <span>${escapeHtml(post.authorName || '')}${post.memberName ? ' • ' + escapeHtml(post.memberName) : ''}</span>
              <span>${escapeHtml(post.eventDate || formatRelativeDate(post.createdAt, state.profile?.calendarType))}</span>
            </div>
          </div>
        </article>
      `;
    }).join('')
    : `<div class="card empty-state">
        ${icon('news', 36)}
        <h3>لا توجد أخبار بعد</h3>
        <p>${canEdit ? 'شارك أول مناسبة أو خبر مع أفراد عائلتك.' : 'ستظهر أخبار ومناسبات العائلة هنا فور نشرها.'}</p>
       </div>`;

  return `
    <div class="page-wrap">
      <div class="navy-backdrop compact"></div>
      <div class="page-content">
        <div class="top-header">
          <div>
            <h1>أخبار العائلة</h1>
            <div class="subtitle">${escapeHtml(state.activeTree?.name || 'اختر شجرة لعرض أخبارها')}</div>
          </div>
        </div>
        ${state.activeTree ? `<div class="chips-row">${filterChips}</div>${itemsHtml}` : `
          <div class="card empty-state">
            <h3>لم تختر شجرة بعد</h3>
            <p>أنشئ شجرة أو انضم برمز دعوة من تبويب أشجاري.</p>
          </div>`}
      </div>
      ${state.activeTree && canEdit ? `<button class="fab" id="add-news-fab">${icon('plus', 20)} خبر جديد</button>` : ''}
    </div>
  `;
}

export function renderTreesView(state) {
  const rows = state.trees.length
    ? state.trees.map((t) => {
      const roleKey = getTreeRole(t, state.user?.uid);
      const roleMeta = ROLE_META[roleKey] || ROLE_META.viewer;
      const active = t.id === state.activeTree?.id;
      return `
        <div class="card" style="${active ? 'border-color:var(--gold-light);border-width:2px;' : ''}">
          <div style="display:flex;align-items:flex-start;justify-content:space-between;gap:10px;">
            <div style="min-width:0;flex:1;">
              <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;margin-bottom:4px;">
                <span class="pill-badge">${escapeHtml(roleMeta.label)}</span>
                ${active ? '<span class="pill-badge green">الشجرة النشطة</span>' : ''}
              </div>
              <h3 style="margin:4px 0;font-size:18px;">${escapeHtml(t.name)}</h3>
              <p class="muted" style="margin:0;">${Number(t.memberCount || 0)} فرد • ${Number(t.generationCount || 0)} أجيال</p>
            </div>
            ${roleKey === 'owner' ? `<button class="icon-btn stone" data-del-tree="${escapeHtml(t.id)}" aria-label="حذف الشجرة">${icon('trash', 18)}</button>` : ''}
          </div>
          <div style="display:flex;gap:8px;margin-top:12px;flex-wrap:wrap;">
            <button class="btn-navy" style="flex:1;min-height:44px;" data-select-tree="${escapeHtml(t.id)}">${icon('tree', 18)} عرض الشجرة</button>
            <button class="btn-outline" style="min-height:44px;" data-manage-tree="${escapeHtml(t.id)}">${icon('group', 18)} الأعضاء</button>
          </div>
        </div>
      `;
    }).join('')
    : `<div class="card empty-state">
        ${icon('tree', 40)}
        <h3>لا توجد أشجار عائلة بعد</h3>
        <p>أنشئ شجرة جديدة لعائلتك أو انضم باستخدام رمز دعوة.</p>
       </div>`;

  return `
    <div class="page-wrap">
      <div class="navy-backdrop compact"></div>
      <div class="page-content">
        <div class="top-header">
          <div>
            <h1>أشجاري</h1>
            <div class="subtitle">${state.trees.length} شجرة متاحة</div>
          </div>
        </div>
        <div class="quick-grid">
          <button class="btn-primary" id="btn-new-tree">${icon('plus', 18)} شجرة جديدة</button>
          <button class="btn-outline" id="btn-join-tree">${icon('key', 18)} انضمام بدعوة</button>
        </div>
        <div class="list-stack">${rows}</div>
      </div>
    </div>
  `;
}

export function renderSettingsView(state) {
  const theme = getSavedTheme();
  const cal = state.profile?.calendarType === 'hijri' ? 'hijri' : 'gregorian';
  const showIosGuide = isIosSafari() && !isStandaloneMode();
  const lastBackup = state.activeTree?.lastBackupAt
    ? `آخر نسخ سحابي: ${formatRelativeDate(state.activeTree.lastBackupAt, cal)} • اضغط للتحديث`
    : 'بياناتك محفوظة تلقائيا في السحابة • اضغط للنسخ الفوري';

  return `
    <div class="page-wrap">
      <div class="navy-backdrop compact"></div>
      <div class="page-content">
        <div class="top-header">
          <div>
            <h1>الإعدادات</h1>
            <div class="subtitle">${escapeHtml(state.user?.email || '')}</div>
          </div>
        </div>

        <div class="card">
          <div style="display:flex;align-items:center;gap:14px;">
            <div class="avatar male lg" style="width:72px;height:72px;font-size:24px;">${escapeHtml((state.profile?.displayName || 'م').slice(0, 1))}</div>
            <div style="flex:1;min-width:0;">
              <h3 style="margin:0;font-size:19px;font-weight:700;">${escapeHtml(state.profile?.displayName || 'مستخدم شجرة')}</h3>
              ${state.profile?.englishName ? `<p class="muted" style="margin:2px 0 0;font-size:13px;">${escapeHtml(state.profile.englishName)}</p>` : ''}
              <p class="muted" style="margin:2px 0 0;font-size:12px;">${escapeHtml(state.profile?.phone || state.user?.email || '')}</p>
            </div>
            <button class="icon-btn stone" style="border-radius:14px;width:48px;height:48px;" id="btn-edit-profile" aria-label="تعديل الملف الشخصي">${icon('edit', 20)}</button>
          </div>
        </div>

        ${state.activeTree ? `
        <button class="current-tree-strip" id="settings-tree-strip">
          <span class="strip-ic">${icon('tree', 20)}</span>
          <span>أنت في شجرة ${escapeHtml(state.activeTree.name)}</span>
          ${icon('chevronLeft', 20)}
        </button>` : ''}

        <button class="gold-backup-card" id="settings-cloud-card">
          <div class="gold-backup-icon">${icon('cloud', 28)}</div>
          <div class="meta">
            <strong>النسخ الاحتياطي السحابي</strong>
            <small>${escapeHtml(lastBackup)}</small>
          </div>
        </button>

        <div class="card">
          <h3 class="card-title" style="margin-bottom:4px;">التفضيلات</h3>
          <div class="toggle-row">
            <div>
              <strong style="font-size:14px;display:block;">الوضع الداكن</strong>
              <small class="muted">ألوان ليلية مريحة للعين</small>
            </div>
            <button class="toggle-btn ${theme === 'dark' ? 'on' : ''}" id="toggle-theme" aria-label="تبديل الوضع الداكن">
              <span class="toggle-knob"></span>
            </button>
          </div>
          <div class="toggle-row">
            <div>
              <strong style="font-size:14px;display:block;">التقويم الهجري</strong>
              <small class="muted">${cal === 'hijri' ? 'يعرض التواريخ بالهجري' : 'يعرض التواريخ بالميلادي'}</small>
            </div>
            <button class="toggle-btn ${cal === 'hijri' ? 'on' : ''}" id="toggle-calendar" aria-label="تبديل التقويم">
              <span class="toggle-knob"></span>
            </button>
          </div>
        </div>

        <div class="card">
          <h3 class="card-title" style="margin-bottom:8px;">تثبيت على الآيفون والأندرويد</h3>
          <p class="muted" style="margin:0;line-height:1.7;">
            ${showIosGuide
              ? 'أنت تتصفح من سفاري على الآيفون. اضغط زر المشاركة بالأسفل ثم اختر "إضافة إلى الشاشة الرئيسية" (Add to Home Screen) ليفتح التطبيق بملء الشاشة مثل أي تطبيق عادي.'
              : 'على الآيفون: افتح الرابط في سفاري، اضغط زر المشاركة، ثم "إضافة إلى الشاشة الرئيسية". على الأندرويد: اضغط قائمة المتصفح ثم "تثبيت التطبيق".'}
          </p>
        </div>

        ${state.activeTree ? `
        <div class="card">
          <h3 class="card-title" style="margin-bottom:10px;">إدارة الشجرة النشطة</h3>
          <div class="list-stack">
            <button class="row-item" id="settings-export-json">
              ${icon('download', 20)}
              <div class="meta"><strong>تصدير نسخة احتياطية</strong><small>تنزيل بيانات الشجرة بصيغة JSON</small></div>
            </button>
            <button class="row-item" id="settings-manage-members">
              ${icon('group', 20)}
              <div class="meta"><strong>الأعضاء والدعوات وسجل التعديلات</strong><small>${state.collaborators.length} مشارك</small></div>
            </button>
          </div>
        </div>` : ''}

        <div class="card">
          ${!window.SHAJARA_FIREBASE_CONFIG ? `<button class="btn-outline" id="btn-change-fb-config" style="width:100%;margin-bottom:10px;">${icon('cloud', 18)} إعدادات اتصال فايربيس</button>` : ''}
          <button class="btn-danger" id="btn-signout" style="width:100%;">${icon('logout', 18)} تسجيل الخروج</button>
        </div>
        <div style="display:flex;justify-content:center;gap:16px;padding:6px 0 4px;font-size:12px;">
          <a href="./privacy.html" style="color:var(--text-muted);text-decoration:underline;">سياسة الخصوصية</a>
          <a href="./terms.html" style="color:var(--text-muted);text-decoration:underline;">شروط الاستخدام</a>
        </div>
        <div style="text-align:center;font-size:11px;color:var(--text-soft);padding-bottom:10px;">النسخة 11</div>
      </div>
    </div>
  `;
}

export function statsSheetHtml(members) {
  const s = computeStats(members);
  const maxGen = Math.max(1, ...s.generations.map((g) => g[1]));
  const genBars = s.generations.map(([g, c]) => `
    <div class="bar-row">
      <div class="bar-label">الجيل ${g + 1}</div>
      <div class="bar-track"><div class="bar-fill" style="width:${Math.round((c / maxGen) * 100)}%"></div></div>
      <div class="bar-val">${c}</div>
    </div>
  `).join('');

  const branchRows = s.branches.length
    ? s.branches.map(([name, c]) => `<span class="pill-badge navy">${escapeHtml(name)} (${c})</span>`).join(' ')
    : '<span class="muted">لا توجد فروع مسجلة بعد</span>';

  return `
    <div class="stat-grid" style="margin-bottom:14px;">
      <div class="stat-tile"><strong>${s.total}</strong><span>إجمالي الأفراد</span></div>
      <div class="stat-tile"><strong>${s.generationCount}</strong><span>عدد الأجيال</span></div>
      <div class="stat-tile"><strong>${s.living}</strong><span>أحياء (${s.total ? Math.round((s.living / s.total) * 100) : 0}%)</span></div>
      <div class="stat-tile"><strong>${s.deceased}</strong><span>متوفون</span></div>
      <div class="stat-tile"><strong>${s.males}</strong><span>ذكور</span></div>
      <div class="stat-tile"><strong>${s.females}</strong><span>إناث</span></div>
    </div>
    <div class="card flat" style="margin-bottom:12px;">
      <h3 class="card-title" style="margin-bottom:10px;">توزيع الأجيال</h3>
      ${genBars || '<p class="muted">لا توجد بيانات</p>'}
    </div>
    <div class="card flat" style="margin-bottom:12px;">
      <div style="display:flex;justify-content:space-between;margin-bottom:6px;">
        <strong style="font-size:14px;">اكتمال البيانات</strong>
        <strong style="font-size:14px;color:var(--gold);">${s.completeness}%</strong>
      </div>
      <div class="progress-track"><div class="progress-fill" style="width:${s.completeness}%"></div></div>
    </div>
    <div class="card flat">
      <h3 class="card-title" style="margin-bottom:8px;">أبرز الفروع</h3>
      <div style="display:flex;flex-wrap:wrap;gap:6px;">${branchRows}</div>
    </div>
  `;
}

export function mountRelationshipFinder(bodyEl, members) {
  const opts = members.map((m) => `<option value="${escapeHtml(m.id)}">${escapeHtml(m.name)}${m.fullName ? ' — ' + escapeHtml(m.fullName) : ''}</option>`).join('');
  bodyEl.innerHTML = `
    <div class="field">
      <label>الفرد الأول</label>
      <select id="rel-a">${opts}</select>
    </div>
    <div class="field">
      <label>الفرد الثاني</label>
      <select id="rel-b">${opts}</select>
    </div>
    <button class="btn-primary" id="rel-calc" style="margin-bottom:14px;">حساب صلة القرابة</button>
    <div id="rel-result"></div>
  `;
  if (members.length > 1) bodyEl.querySelector('#rel-b').selectedIndex = 1;
  bodyEl.querySelector('#rel-calc').addEventListener('click', () => {
    const a = members.find((m) => m.id === bodyEl.querySelector('#rel-a').value);
    const b = members.find((m) => m.id === bodyEl.querySelector('#rel-b').value);
    const res = findRelationship(a, b, members);
    if (!res) return;
    bodyEl.querySelector('#rel-result').innerHTML = `
      <div class="card flat" style="text-align:center;border-color:var(--gold-light);background:var(--gold-soft);">
        <h3 style="margin:0 0 6px;color:var(--navy);font-size:20px;">${escapeHtml(res.label)}</h3>
        <p style="margin:0;color:var(--navy-mid);font-size:13px;">${escapeHtml(res.explanation)}</p>
      </div>
    `;
  });
}

export function renderManageSheetHtml(state) {
  const isOwner = state.role === 'owner';
  const membersOpts = state.members.map((m) =>
    `<option value="${escapeHtml(m.id)}">${escapeHtml(m.name)}</option>`
  ).join('');

  const collabHtml = state.collaborators.map((c) => {
    const meta = ROLE_META[c.role] || ROLE_META.viewer;
    return `
      <div class="row-item">
        <div class="avatar male sm">${escapeHtml((c.displayName || 'م').slice(0, 1))}</div>
        <div class="meta">
          <strong>${escapeHtml(c.displayName)}${c.linkedMemberName ? ' (' + escapeHtml(c.linkedMemberName) + ')' : ''}</strong>
          <small>${escapeHtml(meta.label)}${c.email ? ' • ' + escapeHtml(c.email) : ''}</small>
        </div>
        ${isOwner && c.role !== 'owner' ? `
          <button class="btn-soft" style="min-height:36px;padding:0 10px;" data-toggle-role="${escapeHtml(c.userId)}">${c.role === 'editor' ? 'لمشاهد' : 'لمشرف'}</button>
          <button class="icon-btn stone" style="width:36px;height:36px;min-width:36px;min-height:36px;" data-remove-collab="${escapeHtml(c.userId)}" aria-label="إزالة">${icon('trash', 16)}</button>
        ` : `<span class="pill-badge">${escapeHtml(meta.label)}</span>`}
      </div>
    `;
  }).join('') || '<p class="muted">لا يوجد مشاركون</p>';

  const invitesHtml = isOwner ? `
    <div class="card flat" style="margin:12px 0;">
      <h3 class="card-title" style="margin-bottom:8px;">إنشاء رمز دعوة جديد</h3>
      <div class="field-row">
        <div class="field" style="margin:0;">
          <label>الصلاحية</label>
          <select id="inv-role">
            <option value="editor">مشرف (إضافة وتعديل)</option>
            <option value="viewer">مشاهد (قراءة فقط)</option>
          </select>
        </div>
        <div class="field" style="margin:0;">
          <label>ربط بشخص (اختياري)</label>
          <select id="inv-target">
            <option value="">بدون ربط</option>
            ${membersOpts}
          </select>
        </div>
      </div>
      <button class="btn-primary" id="btn-create-invite" style="margin-top:10px;">${icon('plus', 18)} توليد رمز دعوة</button>
      <div class="list-stack" style="margin-top:10px;">
        ${state.invites.map((inv) => `
          <div class="row-item">
            <div class="meta">
              <strong style="direction:ltr;text-align:right;">${escapeHtml(inv.id)}</strong>
              <small>${inv.role === 'editor' ? 'مشرف' : 'مشاهد'} • استخدم ${inv.usesCount}/${inv.maxUses}${inv.targetMemberName ? ' • ' + escapeHtml(inv.targetMemberName) : ''}</small>
            </div>
            <button class="icon-btn stone" data-copy-invite="${escapeHtml(inv.id)}" aria-label="نسخ">${icon('copy', 18)}</button>
            <button class="icon-btn stone" data-del-invite="${escapeHtml(inv.id)}" aria-label="حذف">${icon('trash', 18)}</button>
          </div>
        `).join('')}
      </div>
    </div>
  ` : '';

  const changesHtml = state.changes.slice(0, 15).map((ch) => `
    <div class="row-item">
      <div class="meta">
        <strong>${escapeHtml(ch.summary)}</strong>
        <small>${escapeHtml(ch.actorName)} • ${escapeHtml(formatRelativeDate(ch.createdAt, state.profile?.calendarType))}</small>
      </div>
      ${!ch.undone && ch.undoField && (isOwner || ch.actorId === state.user?.uid)
        ? `<button class="btn-soft" style="min-height:36px;padding:0 10px;" data-undo-change="${escapeHtml(ch.id)}">${icon('undo', 16)} تراجع</button>`
        : (ch.undone ? '<span class="pill-badge">تم التراجع</span>' : '')}
    </div>
  `).join('') || '<p class="muted">لا توجد تعديلات مسجلة بعد</p>';

  return `
    <h3 class="card-title" style="margin-bottom:8px;">المشاركون (${state.collaborators.length})</h3>
    <div class="list-stack" style="margin-bottom:12px;">${collabHtml}</div>
    ${invitesHtml}
    <h3 class="card-title" style="margin:12px 0 8px;">سجل التعديلات الأخيرة</h3>
    <div class="list-stack">${changesHtml}</div>
  `;
}

export function bindCopyButtons(root) {
  root.querySelectorAll('[data-copy-invite]').forEach((btn) => {
    btn.addEventListener('click', () => copyToClipboard(btn.dataset.copyInvite));
  });
}
