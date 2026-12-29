import {
  NEWS_CATEGORIES, ROLE_META, canEditRole, escapeHtml, formatRelativeDate,
  getTreeRole, isIosSafari, isStandaloneMode, getSavedTheme,
} from './config.js?v=12';
import { computeStats, findRelationship } from './tree-engine.js?v=12';
import { icon, avatarHtml, copyToClipboard } from './ui-components.js?v=12';

export function renderNewsView(state) {
  const canEdit = canEditRole(state.role);
  const filter = state.newsFilter || 'ALL';
  const filtered = filter === 'ALL'
    ? state.news
    : state.news.filter((n) => n.category === filter);

  const treeInitial = state.activeTree
    ? state.activeTree.name.replace(/^آل\s+/, '').trim().slice(0, 1) || 'ش'
    : 'ش';

  const treeBadgeChip = state.activeTree
    ? `<span class="news-tree-chip"><span class="sq">${escapeHtml(treeInitial)}</span><span>${escapeHtml(state.activeTree.name)}</span></span>`
    : '';

  const filterChips = [
    `<button class="chip ${filter === 'ALL' ? 'active' : ''}" data-news-filter="ALL">الكل</button>`,
    treeBadgeChip,
    ...Object.entries(NEWS_CATEGORIES).map(([k, v]) => `
      <button class="chip ${filter === k ? 'active' : ''}" data-news-filter="${k}">${escapeHtml(v.short)}</button>
    `),
  ].join('');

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
    : `<div class="news-empty-wrap">
        <div class="news-empty-ring">
          <span class="accent-dot"></span>
          <div class="inner-circle">${icon('news', 38)}</div>
        </div>
        <h3>${state.activeTree ? 'لا أخبار حتى الآن' : 'أنشئ شجرة أولا'}</h3>
        <p>ستظهر هنا أخبار العائلة، مثل خبر وفاة أو زواج أو مولود أو تخرج.</p>
        ${state.activeTree && canEdit
          ? `<button class="btn-primary" id="news-post-first" style="width:auto;padding:0 26px;margin-top:8px;">${icon('plus', 18)} انشر أول خبر</button>
             <small class="muted">يصل الخبر إلى جميع أعضاء الشجرة.</small>`
          : (state.activeTree ? '<small class="muted">صلاحيتك مشاهد فقط — يمكن للمالك والمشرفين نشر الأخبار.</small>' : '')}
       </div>`;

  return `
    <div class="page-wrap">
      <div class="page-content">
        <div class="plain-header">
          <div>
            <h1>أخبار العائلة</h1>
            <div class="subtitle">${state.activeTree ? `آخر أخبار ${escapeHtml(state.activeTree.name)}` : 'آخر أخبار عائلتك'}</div>
          </div>
          ${state.activeTree && state.news.length && canEdit
            ? `<button class="gold-circle-btn" id="add-news-fab" aria-label="نشر خبر">${icon('plus', 22)}</button>`
            : ''}
        </div>
        <div class="chips-row">${filterChips}</div>
        ${itemsHtml}
      </div>
    </div>
  `;
}

export function renderTreesView(state) {
  const filter = state.treesFilter || 'all';
  const uid = state.user?.uid;
  const filtered = state.trees.filter((t) => {
    if (filter === 'owned') return t.ownerId === uid;
    if (filter === 'joined') return t.ownerId !== uid;
    return true;
  });

  const rows = filtered.length
    ? filtered.map((t) => {
      const isOwner = t.ownerId === uid;
      const count = Number(t.memberCount || 0);
      const gens = Number(t.generationCount || 0);
      const contrib = Math.max(1, (t.memberUids || []).length);
      const shownAvs = Math.min(3, Math.max(1, count));
      return `
        <div class="featured-tree-card" data-open-tree-card="${escapeHtml(t.id)}">
          <div style="position:relative;z-index:1;">
            <div class="hero-label-row" style="margin-bottom:4px;">
              <span class="gold-dot"></span>
              <span>${isOwner ? 'شجرتك' : 'شجرة مشتركة'}</span>
            </div>
            <h3 style="margin:0;font-size:23px;font-weight:800;">${escapeHtml(t.name)}</h3>
            <div style="font-size:12px;color:rgba(255,255,255,0.72);margin-top:2px;">آخر تحديث ${escapeHtml(formatRelativeDate(t.updatedAt, state.profile?.calendarType))}</div>
          </div>
          <div class="ft-kpis" style="position:relative;z-index:1;">
            <div class="ft-kpi"><strong>${count}</strong><span>أفراد</span></div>
            <div class="ft-kpi"><strong>${gens}</strong><span>أجيال</span></div>
            <div class="ft-kpi"><strong>${contrib}</strong><span>مساهمون</span></div>
          </div>
          <button class="ft-stats-row" style="position:relative;z-index:1;" data-stats-tree="${escapeHtml(t.id)}">
            <div class="ft-stats-ic">${icon('stats', 20)}</div>
            <div class="meta">
              <strong>إحصاءات الشجرة</strong>
              <small>${count} أفراد • ${gens} أجيال</small>
            </div>
            ${icon('chevronLeft', 20)}
          </button>
          <div class="ft-bottom" style="position:relative;z-index:1;">
            <div class="ft-avatars">
              ${Array.from({ length: shownAvs }).map(() => `<span class="ft-av-dot">${icon('group', 14)}</span>`).join('')}
              ${count > 3 ? `<span class="ft-av-dot">+${count - 3}</span>` : ''}
            </div>
            <button class="hero-open-pill" data-select-tree="${escapeHtml(t.id)}">فتح الشجرة ${icon('chevronLeft', 18)}</button>
          </div>
        </div>
      `;
    }).join('')
    : `<div class="card empty-state">
        <h3>${filter === 'joined' ? 'لم تنضم إلى أي شجرة مشتركة بعد' : 'لا توجد أشجار هنا بعد'}</h3>
        <p>أنشئ شجرتك الأولى أو أدخل رمز دعوة من أحد أفراد عائلتك.</p>
        <div style="display:flex;gap:10px;margin-top:6px;">
          <button class="btn-navy" style="width:auto;padding:0 18px;min-height:44px;" id="btn-empty-new-tree">إنشاء شجرة</button>
          <button class="btn-soft" id="btn-empty-join-tree">إدخال رمز دعوة</button>
        </div>
       </div>`;

  return `
    <div class="page-wrap">
      <div class="page-content">
        <div class="plain-header">
          <div>
            <h1>أشجاري</h1>
            <div class="subtitle">${state.trees.length} شجرة</div>
          </div>
          <button class="navy-sq-btn" id="btn-new-tree" aria-label="إنشاء شجرة جديدة">${icon('plus', 24)}</button>
        </div>

        <div class="seg-tabs">
          <button class="seg-tab ${filter === 'all' ? 'active' : ''}" data-tree-filter="all">الكل</button>
          <button class="seg-tab ${filter === 'owned' ? 'active' : ''}" data-tree-filter="owned">أملكها</button>
          <button class="seg-tab ${filter === 'joined' ? 'active' : ''}" data-tree-filter="joined">انضمت إليها</button>
        </div>

        <div class="list-stack">${rows}</div>

        <div class="sand-banner">
          <div class="sand-banner-ic">${icon('tree', 22)}</div>
          <div>
            <strong>سعة مفتوحة لمئات الأفراد</strong>
            <small>أضف جميع فروع عائلتك والأجيال دون قيود مزعجة مع مزامنة سحابية فورية.</small>
          </div>
        </div>

        <button class="settings-group-card" style="padding:14px 16px;display:flex;align-items:center;gap:14px;text-align:right;width:100%;" id="btn-join-tree">
          <div class="sr-ic" style="width:46px;height:46px;border-radius:14px;background:var(--surface-stone);display:grid;place-items:center;color:var(--navy);flex-shrink:0;">${icon('group', 22)}</div>
          <div style="flex:1;min-width:0;">
            <strong style="display:block;font-size:14px;">الانضمام إلى شجرة العائلة</strong>
            <small class="muted">أدخل رمز الدعوة للانضمام والمساهمة في شجرة قريبك</small>
          </div>
          ${icon('chevronLeft', 20)}
        </button>
      </div>
    </div>
  `;
}

export function renderSettingsView(state) {
  const theme = getSavedTheme();
  const themeLabel = theme === 'dark' ? 'داكن' : 'فاتح';
  const cal = state.profile?.calendarType === 'hijri' ? 'hijri' : 'gregorian';
  const calLabel = cal === 'hijri' ? 'هجري' : 'ميلادي';
  const notifsOn = state.profile?.notificationsEnabled !== false;
  const showIosGuide = isIosSafari() && !isStandaloneMode();
  const lastBackup = state.activeTree?.lastBackupAt
    ? `آخر نسخ سحابي: ${formatRelativeDate(state.activeTree.lastBackupAt, cal)} • اضغط للتحديث`
    : 'بياناتك محفوظة تلقائيا في السحابة • اضغط للنسخ الفوري';

  return `
    <div class="page-wrap">
      <div class="page-content">
        <div class="plain-header">
          <div><h1>الإعدادات</h1></div>
        </div>

        <div class="card" style="border-radius:26px;">
          <div style="display:flex;align-items:center;gap:14px;">
            <div class="avatar male lg" style="width:72px;height:72px;font-size:24px;">${escapeHtml((state.profile?.displayName || 'م').slice(0, 1))}</div>
            <div style="flex:1;min-width:0;">
              <h3 style="margin:0;font-size:20px;font-weight:700;">${escapeHtml(state.profile?.displayName || 'مستخدم شجرة')}</h3>
              ${state.profile?.englishName ? `<p class="muted" style="margin:2px 0 0;font-size:13px;">${escapeHtml(state.profile.englishName)}</p>` : ''}
              ${state.profile?.phone ? `<p class="muted" style="margin:2px 0 0;font-size:12px;">${escapeHtml(state.profile.phone)}</p>` : ''}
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
          <span style="width:36px;height:36px;border-radius:50%;background:rgba(255,255,255,0.2);display:grid;place-items:center;position:relative;z-index:1;">${icon('chevronLeft', 18)}</span>
        </button>

        <div class="settings-section-title">النسخ والمشاركة</div>
        <div class="settings-group-card">
          <button class="settings-row-btn" id="settings-export-json">
            <div class="sr-ic">${icon('download', 20)}</div>
            <div class="meta"><strong>تصدير نسخة احتياطية</strong><small>احفظ نسخة محلية كاملة من شجرتك على جهازك</small></div>
            ${icon('chevronLeft', 20)}
          </button>
          ${state.activeTree ? `
          <div class="settings-divider"></div>
          <button class="settings-row-btn" id="settings-manage-members">
            <div class="sr-ic">${icon('group', 20)}</div>
            <div class="meta"><strong>دعوة أفراد العائلة ومشاركة الشجرة</strong><small>إدارة رموز الانضمام والمشاركين (${state.collaborators.length})</small></div>
            ${icon('chevronLeft', 20)}
          </button>` : ''}
        </div>

        <div class="settings-section-title">الحساب</div>
        <div class="settings-group-card">
          <div class="settings-row-btn">
            <div class="sr-ic">${icon('cloud', 20)}</div>
            <div class="meta"><strong>البريد الإلكتروني</strong><small dir="ltr" style="text-align:right;">${escapeHtml(state.user?.email || 'مربوط بحساب جوجل')}</small></div>
          </div>
          <div class="settings-divider"></div>
          <button class="settings-row-btn danger" id="btn-signout">
            <div class="sr-ic">${icon('logout', 20)}</div>
            <div class="meta"><strong>تسجيل الخروج</strong><small>يمكنك تسجيل الدخول مجددا لاستعادة كل بياناتك</small></div>
            ${icon('chevronLeft', 20)}
          </button>
        </div>

        <div class="settings-section-title">التفضيلات</div>
        <div class="settings-group-card">
          <button class="settings-row-btn" id="toggle-theme">
            <div class="sr-ic">${icon('settings', 20)}</div>
            <div class="meta"><strong>المظهر والتقويم</strong><small>العربية • ${themeLabel} • ${calLabel}</small></div>
            ${icon('chevronLeft', 20)}
          </button>
          <div class="settings-divider"></div>
          <button class="settings-row-btn" id="toggle-calendar">
            <div class="sr-ic">${icon('history', 20)}</div>
            <div class="meta"><strong>نوع التقويم</strong><small>${cal === 'hijri' ? 'هجري (اضغط للتبديل إلى ميلادي)' : 'ميلادي (اضغط للتبديل إلى هجري)'}</small></div>
            ${icon('chevronLeft', 20)}
          </button>
          <div class="settings-divider"></div>
          <div class="settings-row-btn">
            <div class="sr-ic">${icon('bell', 20)}</div>
            <div class="meta"><strong>إشعارات العائلة</strong><small>وفيات • مواليد • أعضاء جدد</small></div>
            <button class="toggle-btn ${notifsOn ? 'on' : ''}" id="toggle-notifs" aria-label="إشعارات العائلة">
              <span class="toggle-knob"></span>
            </button>
          </div>
        </div>

        ${showIosGuide ? `
        <div class="card">
          <h3 class="card-title" style="margin-bottom:6px;">تثبيت على الشاشة الرئيسية</h3>
          <p class="muted" style="margin:0;line-height:1.7;font-size:13px;">اضغط زر المشاركة في سفاري بالأسفل ثم اختر إضافة إلى الشاشة الرئيسية ليفتح التطبيق بملء الشاشة.</p>
        </div>` : ''}

        ${!window.SHAJARA_FIREBASE_CONFIG ? `<button class="btn-outline" id="btn-change-fb-config" style="width:100%;">${icon('cloud', 18)} إعدادات اتصال فايربيس</button>` : ''}
        <div style="display:flex;justify-content:center;gap:16px;padding:6px 0 4px;font-size:12px;">
          <a href="./privacy.html" style="color:var(--text-muted);text-decoration:underline;">سياسة الخصوصية</a>
          <a href="./terms.html" style="color:var(--text-muted);text-decoration:underline;">شروط الاستخدام</a>
        </div>
        <div style="text-align:center;font-size:11px;color:var(--text-soft);padding-bottom:10px;">النسخة 12</div>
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
