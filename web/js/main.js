import {
  FIREBASE_SETTINGS_URL, FIREBASE_PROJECT_ID, FIRESTORE_DATABASE_ID,
  ROLE_META, canEditRole, escapeHtml, getTreeRole, resolveFirebaseConfig,
  saveLocalFirebaseConfig, clearLocalFirebaseConfig, parseFirebaseConfigInput,
  getSavedTheme, applyTheme, compressImageToBase64, NEWS_CATEGORIES,
} from './config.js?v=11';
import {
  initFirebase, onAuthChanged, finishRedirectSignIn, signInWithGoogle,
  signInWithEmail, signUpWithEmail, resetPasswordEmail,
  sendVerificationEmail, reloadCurrentUser, signOutUser,
  ensureUserProfile, updateUserProfile, listenUserProfile, listenTrees, listenTreeData,
  listenOwnerInvites, createTree, deleteTree, addMember, updateMember, deleteMember,
  undoChange, createNews, deleteNews, createInvite, deleteInvite, joinTreeByInvite,
  updateCollaboratorRole, removeCollaborator, exportTreeAsJson, backupTreeTimestamp,
} from './firebase-api.js?v=11';
import { computeStats, sortByBirthOrder } from './tree-engine.js?v=11';
import { icon, avatarHtml, showToast, openSheet, closeModal, confirmDialog } from './ui-components.js?v=11';
import { mountTreeViewer } from './tree-viewer.js?v=11';
import {
  renderNewsView, renderTreesView, renderSettingsView, statsSheetHtml,
  mountRelationshipFinder, renderManageSheetHtml, bindCopyButtons,
} from './views-secondary.js?v=11';

// Register service worker with cache-bypass so updates arrive immediately on iOS/Android
if ('serviceWorker' in navigator) {
  let reloadingForSw = false;
  navigator.serviceWorker.addEventListener('controllerchange', () => {
    if (reloadingForSw) return;
    reloadingForSw = true;
    window.location.reload();
  });
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('./sw.js?v=11', { updateViaCache: 'none' })
      .then((reg) => reg.update().catch(() => {}))
      .catch(() => {});
  });
}

applyTheme(getSavedTheme());

const state = {
  phase: 'boot', // 'boot' | 'setup' | 'auth' | 'app'
  authMode: 'login', // 'login' | 'signup'
  user: null,
  profile: null,
  trees: [],
  activeTreeId: null,
  activeTree: null,
  role: 'viewer',
  members: [],
  news: [],
  collaborators: [],
  changes: [],
  invites: [],
  tab: 'home', // 'home' | 'news' | 'trees' | 'settings'
  newsFilter: 'ALL',
  treeViewerOpen: false,
  dismissCompletion: false,
};

let unsubProfile = null;
let unsubTrees = null;
let unsubTreeData = null;
let unsubInvites = null;

const appRoot = document.getElementById('app');

function actorInfo() {
  return {
    uid: state.user?.uid || '',
    displayName: state.profile?.displayName || state.user?.displayName || 'مستخدم',
  };
}

function clearSubscriptions() {
  [unsubProfile, unsubTrees, unsubTreeData, unsubInvites].forEach((fn) => fn && fn());
  unsubProfile = unsubTrees = unsubTreeData = unsubInvites = null;
}

function selectActiveTree(treeId) {
  const found = state.trees.find((t) => t.id === treeId) || state.trees[0] || null;
  if (!found) {
    state.activeTreeId = null;
    state.activeTree = null;
    state.role = 'viewer';
    state.members = [];
    state.news = [];
    state.collaborators = [];
    state.changes = [];
    state.invites = [];
    if (unsubTreeData) { unsubTreeData(); unsubTreeData = null; }
    if (unsubInvites) { unsubInvites(); unsubInvites = null; }
    return;
  }
  const changed = state.activeTreeId !== found.id;
  state.activeTreeId = found.id;
  state.activeTree = found;
  state.role = getTreeRole(found, state.user?.uid);
  if (!changed) return;

  if (unsubTreeData) unsubTreeData();
  unsubTreeData = listenTreeData(found.id, {
    onMembers: (rows) => { state.members = sortByBirthOrder(rows); render(); },
    onNews: (rows) => { state.news = rows; render(); },
    onCollaborators: (rows) => { state.collaborators = rows; render(); },
    onChanges: (rows) => { state.changes = rows; render(); },
    onError: (err) => console.warn('Tree listener note:', err?.message || err),
  });

  if (unsubInvites) unsubInvites();
  if (state.role === 'owner') {
    unsubInvites = listenOwnerInvites(state.user.uid, found.id, (rows) => {
      state.invites = rows;
      render();
    });
  } else {
    state.invites = [];
  }
}

const LAST_EMAIL_KEY = 'shajara_last_email_v1';

function getLastEmail() {
  try { return localStorage.getItem(LAST_EMAIL_KEY) || ''; } catch { return ''; }
}

function saveLastEmail(email) {
  try {
    if (email) localStorage.setItem(LAST_EMAIL_KEY, String(email).trim());
  } catch {}
}

function needsEmailVerification(user) {
  if (!user) return false;
  const usesPassword = (user.providerData || []).some((p) => p.providerId === 'password');
  return usesPassword && !user.emailVerified;
}

async function enterAppForUser(user) {
  state.user = user;
  state.phase = 'app';
  if (user.email) saveLastEmail(user.email);
  try {
    state.profile = await ensureUserProfile(user);
  } catch (err) {
    showToast('تعذر تحميل الملف الشخصي', 'error');
  }
  render();

  if (unsubProfile) unsubProfile();
  unsubProfile = listenUserProfile(user.uid, (p) => {
    if (p) { state.profile = p; render(); }
  });

  if (unsubTrees) unsubTrees();
  unsubTrees = listenTrees(user.uid, (rows) => {
    state.trees = rows;
    const preferred = state.activeTreeId || state.profile?.defaultTreeId || rows[0]?.id;
    selectActiveTree(preferred);
    render();
  }, (err) => {
    showToast('خطأ في قراءة الأشجار: ' + (err?.message || ''), 'error');
  });
}

async function bootstrap() {
  const config = resolveFirebaseConfig();
  if (!config) {
    state.phase = 'setup';
    render();
    return;
  }
  try {
    await initFirebase(config);
    await finishRedirectSignIn();
    onAuthChanged(async (user) => {
      if (!user) {
        clearSubscriptions();
        state.user = null;
        state.profile = null;
        state.trees = [];
        state.activeTree = null;
        state.activeTreeId = null;
        state.treeViewerOpen = false;
        state.phase = 'auth';
        render();
        return;
      }
      if (needsEmailVerification(user)) {
        clearSubscriptions();
        state.user = user;
        if (user.email) saveLastEmail(user.email);
        state.phase = 'verify_email';
        render();
        return;
      }
      await enterAppForUser(user);
    });
  } catch (err) {
    showToast('تحقق من صحة إعدادات فايربيس', 'error');
    state.phase = 'setup';
    render();
  }
}

function renderSetupScreen() {
  appRoot.innerHTML = `
    <div class="auth-screen">
      <div class="auth-hero">
        <img class="auth-hero-img" src="./assets/hero.jpg" alt="خلفية تراثية" />
        <div class="auth-hero-scrim"></div>
        <div class="auth-hero-content">
          <div class="auth-logo-box"><img src="./assets/logo.jpg" alt="شعار شجرة" /></div>
          <h1>شجرة</h1>
          <p>إعداد الاتصال السحابي لمرة واحدة لربط نسخة الويب بنفس بيانات تطبيق الأندرويد</p>
        </div>
      </div>
      <div class="auth-body">
        <div class="card">
          <h3 class="card-title" style="margin-bottom:8px;">ربط مشروع فايربيس</h3>
          <p class="muted" style="margin:0 0 12px;line-height:1.7;">
            افتح إعدادات المشروع ثم أضف تطبيق ويب وانسخ كائن الإعدادات والصقه بالأسفل. يُحفظ بأمان داخل متصفحك فقط، أو يمكنك وضعه في سر جيت هب باسم
            <strong style="direction:ltr;display:inline-block;">FIREBASE_WEB_CONFIG</strong>
          </p>
          <a class="btn-soft" href="${FIREBASE_SETTINGS_URL}" target="_blank" rel="noopener" style="width:100%;text-decoration:none;margin-bottom:12px;">
            ${icon('cloud', 18)} فتح إعدادات فايربيس
          </a>
          <div class="code-box" style="margin-bottom:12px;">
            Project: ${FIREBASE_PROJECT_ID}<br/>
            Database: ${FIRESTORE_DATABASE_ID}
          </div>
          <div class="field">
            <label>الصق كائن firebaseConfig</label>
            <textarea id="fb-config-input" dir="ltr" placeholder='{"apiKey":"...","authDomain":"...","projectId":"${FIREBASE_PROJECT_ID}","appId":"..."}'></textarea>
          </div>
          <div id="fb-setup-err" class="error-box" style="display:none;margin-bottom:10px;"></div>
          <button class="btn-primary" id="fb-save-btn">حفظ الاتصال وبدء الاستخدام</button>
        </div>
      </div>
    </div>
  `;
  appRoot.querySelector('#fb-save-btn').addEventListener('click', () => {
    const errEl = appRoot.querySelector('#fb-setup-err');
    errEl.style.display = 'none';
    try {
      const cfg = parseFirebaseConfigInput(appRoot.querySelector('#fb-config-input').value);
      saveLocalFirebaseConfig(cfg);
      location.reload();
    } catch (err) {
      errEl.textContent = err.message || 'صيغة غير صحيحة';
      errEl.style.display = 'block';
    }
  });
}

function mapAuthError(err) {
  switch (err?.code) {
    case 'auth/invalid-credential':
    case 'auth/wrong-password':
    case 'auth/user-not-found':
      return 'البريد الإلكتروني أو كلمة المرور غير صحيحة';
    case 'auth/email-already-in-use':
      return 'هذا البريد الإلكتروني مسجل مسبقا، يمكنك تسجيل الدخول';
    case 'auth/weak-password':
      return 'كلمة المرور يجب أن تكون 6 أحرف على الأقل';
    case 'auth/invalid-email':
      return 'صيغة البريد الإلكتروني غير صحيحة';
    case 'auth/operation-not-allowed':
      return 'فعّل خيار Email/Password من إعدادات تسجيل الدخول في فايربيس';
    case 'auth/too-many-requests':
      return 'محاولات كثيرة، انتظر قليلا ثم أعد المحاولة';
    case 'auth/unauthorized-domain':
      return 'أضف نطاق github.io في Firebase Authentication → Settings → Authorized domains';
    default:
      return err?.message || 'تعذر تسجيل الدخول';
  }
}

const EMAIL_TYPOS = {
  'gmil.com': 'gmail.com',
  'gmial.com': 'gmail.com',
  'gmai.com': 'gmail.com',
  'gmail.co': 'gmail.com',
  'gmail.con': 'gmail.com',
  'gamil.com': 'gmail.com',
  'hotmal.com': 'hotmail.com',
  'hotmial.com': 'hotmail.com',
  'hotmail.co': 'hotmail.com',
  'yaho.com': 'yahoo.com',
  'yahooo.com': 'yahoo.com',
  'yahoo.co': 'yahoo.com',
  'outlok.com': 'outlook.com',
  'icloud.co': 'icloud.com',
  'icloud.con': 'icloud.com',
};

function validateEmailAddress(raw) {
  const email = String(raw || '').trim().toLowerCase();
  if (!email) return { ok: false, error: 'الرجاء إدخال البريد الإلكتروني' };
  if (/\s/.test(email)) return { ok: false, error: 'البريد الإلكتروني لا يجب أن يحتوي على مسافات' };
  const pattern = /^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/;
  if (!pattern.test(email)) {
    return { ok: false, error: 'صيغة البريد غير صحيحة (مثال: name@gmail.com)' };
  }
  const domain = email.split('@')[1];
  if (domain.startsWith('.') || domain.endsWith('.') || domain.includes('..')) {
    return { ok: false, error: 'نطاق البريد الإلكتروني غير صالح' };
  }
  if (EMAIL_TYPOS[domain]) {
    const fixed = `${email.split('@')[0]}@${EMAIL_TYPOS[domain]}`;
    return { ok: false, error: `هل تقصد ${fixed}؟ تأكد من كتابة البريد بشكل صحيح.` };
  }
  return { ok: true, email };
}

function openForgotPasswordSheet(prefillEmail = '') {
  openSheet({
    title: 'استعادة كلمة المرور',
    bodyHtml: `
      <div id="fp-form-wrap">
        <p class="muted" style="margin:0 0 12px;line-height:1.75;">أدخل بريدك الإلكتروني المسجل وسنرسل لك رابط استعادة آمن لاختيار كلمة مرور جديدة.</p>
        <form id="fp-form" novalidate>
          <div class="field">
            <label>البريد الإلكتروني</label>
            <input type="email" id="fp-email" dir="ltr" placeholder="name@gmail.com" autocomplete="email" value="${escapeHtml(prefillEmail || getLastEmail())}" required />
          </div>
          <div id="fp-err" class="error-box" style="display:none;margin-bottom:10px;"></div>
          <button type="submit" class="btn-primary" id="fp-send-btn">إرسال رابط الاستعادة</button>
        </form>
      </div>
      <div id="fp-done-wrap" style="display:none;text-align:center;">
        <div style="width:52px;height:52px;margin:0 auto 10px;border-radius:16px;background:var(--gold-soft);color:var(--gold);display:grid;place-items:center;">
          ${icon('cloud', 26)}
        </div>
        <h3 style="margin:0 0 6px;font-size:17px;">تم إرسال رابط الاستعادة</h3>
        <p class="muted" style="margin:0 0 8px;line-height:1.7;">تحقق من صندوق الوارد أو مجلد الرسائل غير المرغوب فيها (Spam) على هذا البريد:</p>
        <div class="code-box" id="fp-sent-email" style="text-align:center;margin-bottom:14px;"></div>
        <button class="btn-soft" id="fp-resend-btn" style="width:100%;margin-bottom:8px;">إعادة إرسال الرابط</button>
        <button class="btn-outline" id="fp-close-done" style="width:100%;">العودة لتسجيل الدخول</button>
      </div>
    `,
    onMount: (el) => {
      const errEl = el.querySelector('#fp-err');
      const sendBtn = el.querySelector('#fp-send-btn');
      const resendBtn = el.querySelector('#fp-resend-btn');
      let lastSentEmail = '';

      const startCooldown = (btn) => {
        let sec = 30;
        btn.disabled = true;
        const tick = () => {
          if (!btn.isConnected) return;
          if (sec <= 0) {
            btn.disabled = false;
            btn.textContent = 'إعادة إرسال الرابط';
            return;
          }
          btn.textContent = `إعادة الإرسال بعد ${sec} ثانية`;
          sec--;
          setTimeout(tick, 1000);
        };
        tick();
      };

      el.querySelector('#fp-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        errEl.style.display = 'none';
        const check = validateEmailAddress(el.querySelector('#fp-email').value);
        if (!check.ok) {
          errEl.textContent = check.error;
          errEl.style.display = 'block';
          return;
        }
        sendBtn.disabled = true;
        sendBtn.innerHTML = '<span class="spinner"></span> جارٍ الإرسال...';
        try {
          saveLastEmail(check.email);
          await resetPasswordEmail(check.email);
          lastSentEmail = check.email;
          el.querySelector('#fp-form-wrap').style.display = 'none';
          el.querySelector('#fp-done-wrap').style.display = 'block';
          el.querySelector('#fp-sent-email').textContent = check.email;
          showToast('تم إرسال رابط استعادة كلمة المرور', 'success');
          startCooldown(resendBtn);
        } catch (err) {
          sendBtn.disabled = false;
          sendBtn.textContent = 'إرسال رابط الاستعادة';
          errEl.textContent = mapAuthError(err);
          errEl.style.display = 'block';
        }
      });

      resendBtn.addEventListener('click', async () => {
        if (!lastSentEmail) return;
        try {
          await resetPasswordEmail(lastSentEmail);
          showToast('تم إعادة إرسال الرابط', 'success');
          startCooldown(resendBtn);
        } catch (err) {
          showToast(mapAuthError(err), 'error');
        }
      });

      el.querySelector('#fp-close-done').addEventListener('click', closeModal);
    },
  });
}

function renderAuthScreen() {
  const isSignup = state.authMode === 'signup';
  appRoot.innerHTML = `
    <div class="auth-screen">
      <div class="auth-hero">
        <img class="auth-hero-img" src="./assets/hero.jpg" alt="خلفية تراثية" />
        <div class="auth-hero-scrim"></div>
        <div class="auth-hero-content">
          <div class="auth-logo-box"><img src="./assets/logo.jpg" alt="شعار شجرة" /></div>
          <h1>شجرة</h1>
          <p>احفظ أنساب عائلتك وتاريخها في مكان واحد أنيق وآمن</p>
        </div>
      </div>
      <div class="auth-body">
        <div class="card">
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:6px;background:var(--surface-stone);padding:4px;border-radius:14px;margin-bottom:16px;">
            <button type="button" id="auth-tab-login" style="min-height:42px;border-radius:10px;font-size:14px;font-weight:700;${!isSignup ? 'background:var(--surface);color:var(--text-primary);box-shadow:0 2px 8px rgba(0,0,0,0.08);' : 'color:var(--text-muted);'}">تسجيل الدخول</button>
            <button type="button" id="auth-tab-signup" style="min-height:42px;border-radius:10px;font-size:14px;font-weight:700;${isSignup ? 'background:var(--surface);color:var(--text-primary);box-shadow:0 2px 8px rgba(0,0,0,0.08);' : 'color:var(--text-muted);'}">إنشاء حساب</button>
          </div>
          <form id="email-auth-form" novalidate>
            ${isSignup ? `
              <div class="field">
                <label>الاسم الكامل</label>
                <input type="text" id="auth-name" placeholder="مثال: إبراهيم محمد" autocomplete="name" required />
              </div>` : ''}
            <div class="field">
              <label>البريد الإلكتروني</label>
              <input type="email" id="auth-email" dir="ltr" placeholder="name@gmail.com" autocomplete="email" value="${escapeHtml(getLastEmail())}" required />
            </div>
            <div class="field">
              <label>كلمة المرور</label>
              <div class="password-wrap">
                <input type="password" id="auth-pass" dir="ltr" placeholder="${isSignup ? '6 أحرف على الأقل' : '••••••••'}" autocomplete="${isSignup ? 'new-password' : 'current-password'}" minlength="6" required />
                <button type="button" class="password-toggle" id="auth-pass-toggle" aria-label="إظهار كلمة المرور">${icon('eye', 20)}</button>
              </div>
            </div>
            ${!isSignup ? `
              <div style="text-align:left;margin:-4px 0 12px;">
                <button type="button" id="auth-forgot-btn" style="min-height:36px;min-width:0;font-size:13px;font-weight:600;color:var(--gold);padding:0 4px;">نسيت كلمة المرور؟</button>
              </div>` : ''}
            <div id="auth-err" class="error-box" style="display:none;margin-bottom:10px;"></div>
            <button type="submit" class="btn-primary" id="email-submit-btn">${isSignup ? 'إنشاء حساب جديد' : 'دخول بالبريد الإلكتروني'}</button>
          </form>

          <div style="display:flex;align-items:center;gap:10px;margin:14px 0;color:var(--text-soft);font-size:12px;">
            <span style="flex:1;height:1px;background:var(--hairline);"></span>
            <span>أو</span>
            <span style="flex:1;height:1px;background:var(--hairline);"></span>
          </div>

          <button type="button" class="btn-outline" id="google-signin-btn" style="width:100%;">المتابعة بحساب جوجل</button>
        </div>

        <div class="feature-row">
          <div class="feature-icon">${icon('cloud', 20)}</div>
          <div>
            <h3>نسخ احتياطي سحابي فوري</h3>
            <p>تحفظ بياناتك تلقائيا في السحابة مع إمكانية التصدير والاستعادة في أي وقت.</p>
          </div>
        </div>
        <div class="feature-row">
          <div class="feature-icon">${icon('group', 20)}</div>
          <div>
            <h3>دعوة ومشاركة العائلة</h3>
            <p>أرسل رمز دعوة لأقاربك للانضمام والمساهمة في بناء الشجرة ونشر الأخبار.</p>
          </div>
        </div>
        <div class="feature-row">
          <div class="feature-icon">${icon('tree', 20)}</div>
          <div>
            <h3>سعة لمئات الأفراد دون قيود</h3>
            <p>تصفح الأنساب والفروع الكبيرة بسلاسة مع بحث فوري وإحصاءات شاملة.</p>
          </div>
        </div>

        ${!window.SHAJARA_FIREBASE_CONFIG ? `<button class="btn-outline" id="auth-reconfig-btn" style="width:100%;margin-top:4px;">تعديل إعدادات فايربيس</button>` : ''}
        <div style="display:flex;justify-content:center;gap:14px;margin-top:6px;font-size:12px;">
          <a href="./privacy.html" style="color:var(--text-muted);text-decoration:underline;">سياسة الخصوصية</a>
          <a href="./terms.html" style="color:var(--text-muted);text-decoration:underline;">شروط الاستخدام</a>
        </div>
        <div style="text-align:center;font-size:11px;color:var(--text-soft);margin-top:2px;">النسخة 11</div>
      </div>
    </div>
  `;

  const errEl = appRoot.querySelector('#auth-err');
  const showErr = (msg) => {
    errEl.textContent = msg;
    errEl.style.display = 'block';
  };

  const passInput = appRoot.querySelector('#auth-pass');
  const passToggle = appRoot.querySelector('#auth-pass-toggle');
  passToggle.addEventListener('click', () => {
    const showing = passInput.type === 'text';
    passInput.type = showing ? 'password' : 'text';
    passToggle.innerHTML = icon(showing ? 'eye' : 'eyeOff', 20);
    passToggle.setAttribute('aria-label', showing ? 'إظهار كلمة المرور' : 'إخفاء كلمة المرور');
  });

  appRoot.querySelector('#auth-tab-login').addEventListener('click', () => {
    state.authMode = 'login';
    renderAuthScreen();
  });
  appRoot.querySelector('#auth-tab-signup').addEventListener('click', () => {
    state.authMode = 'signup';
    renderAuthScreen();
  });

  appRoot.querySelector('#email-auth-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    errEl.style.display = 'none';
    const submitBtn = appRoot.querySelector('#email-submit-btn');
    const emailRaw = appRoot.querySelector('#auth-email').value;
    const pass = passInput.value;
    const name = isSignup ? appRoot.querySelector('#auth-name').value.trim() : '';

    if (isSignup && !name) {
      showErr('الرجاء إدخال الاسم الكامل');
      return;
    }
    const emailCheck = validateEmailAddress(emailRaw);
    if (!emailCheck.ok) {
      showErr(emailCheck.error);
      return;
    }
    if (!pass || pass.length < 6) {
      showErr('كلمة المرور يجب أن تكون 6 أحرف على الأقل');
      return;
    }

    submitBtn.disabled = true;
    submitBtn.innerHTML = '<span class="spinner"></span> جارٍ المعالجة...';
    saveLastEmail(emailCheck.email);
    try {
      if (isSignup) {
        const newUser = await signUpWithEmail({ displayName: name, email: emailCheck.email, password: pass });
        try {
          await sendVerificationEmail(newUser);
          showToast('تم إرسال رابط التفعيل إلى بريدك الإلكتروني', 'success');
        } catch (mailErr) {
          showToast('أُنشئ الحساب، لكن تعذر إرسال الرابط: ' + mapAuthError(mailErr), 'error');
        }
      } else {
        await signInWithEmail(emailCheck.email, pass);
      }
    } catch (err) {
      submitBtn.disabled = false;
      submitBtn.textContent = isSignup ? 'إنشاء حساب جديد' : 'دخول بالبريد الإلكتروني';
      showErr(mapAuthError(err));
    }
  });

  appRoot.querySelector('#auth-forgot-btn')?.addEventListener('click', () => {
    openForgotPasswordSheet(appRoot.querySelector('#auth-email').value.trim());
  });

  appRoot.querySelector('#google-signin-btn').addEventListener('click', async (e) => {
    const btn = e.currentTarget;
    errEl.style.display = 'none';
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner dark"></span> جارٍ الدخول...';
    try {
      await signInWithGoogle();
    } catch (err) {
      btn.disabled = false;
      btn.textContent = 'المتابعة بحساب جوجل';
      showErr(mapAuthError(err));
    }
  });

  appRoot.querySelector('#auth-reconfig-btn')?.addEventListener('click', () => {
    clearLocalFirebaseConfig();
    state.phase = 'setup';
    render();
  });
}

function computeImmediateFamily(members, selfId) {
  const self = (selfId && members.find((m) => m.id === selfId)) || members[0] || null;
  if (!self) return { self: null, father: null, mother: null, siblings: [], spouses: [], children: [] };
  const byId = new Map(members.map((m) => [m.id, m]));
  const father = self.fatherId ? byId.get(self.fatherId) || null : null;
  const mother = self.motherId ? byId.get(self.motherId) || null : null;
  const spouses = (self.spouseIds || []).map((id) => byId.get(id)).filter(Boolean);
  const children = members.filter((m) => m.fatherId === self.id || m.motherId === self.id);
  const siblings = members.filter((m) => {
    if (m.id === self.id) return false;
    return (self.fatherId && m.fatherId === self.fatherId) || (self.motherId && m.motherId === self.motherId);
  });
  return { self, father, mother, siblings, spouses, children };
}

function getProfileCompletion(profile) {
  let count = 1; // account name
  const missing = [];
  if (profile?.phone) count++; else missing.push('رقم الجوال');
  if (profile?.birthDate) count++; else missing.push('تاريخ الميلاد');
  if (profile?.birthCity) count++; else missing.push('مدينة الميلاد');
  return {
    count,
    label: missing.length ? `ينقصها: ${missing.join('، ')}` : 'ملفك الشخصي مكتمل',
  };
}

function renderHomeView() {
  const tree = state.activeTree;
  const stats = computeStats(state.members);
  const roleMeta = ROLE_META[state.role] || ROLE_META.viewer;
  const selfId = state.profile?.selfMemberId;
  const imm = computeImmediateFamily(state.members, selfId);
  const spouse = imm.spouses[0] || null;
  const extraSibs = Math.max(0, imm.siblings.length - 2);
  const completion = getProfileCompletion(state.profile);
  const totalCount = Math.max(stats.total, Number(tree?.memberCount || 0));
  const genCount = Math.max(stats.generationCount, Number(tree?.generationCount || 0));

  const heroHtml = tree ? `
    <div class="hero-tree-card heritage">
      <div class="hero-bg-wrap">
        <img class="hero-bg-img" src="./assets/hero.jpg" alt="" />
        <div class="hero-bg-scrim"></div>
      </div>
      <div class="hero-inner">
        <div class="hero-top-row">
          <div style="min-width:0;flex:1;">
            <div class="hero-label-row">
              <span class="gold-dot"></span>
              <span>شجرتك</span>
              <span class="hero-role-badge">${escapeHtml(roleMeta.label)}</span>
            </div>
            <h2 class="hero-tree-name" style="margin:6px 0 2px;font-size:22px;">${escapeHtml(tree.name)}</h2>
            <p class="hero-tree-desc" style="font-size:12px;">${totalCount} فرد • ${genCount} أجيال</p>
          </div>
          <button class="hero-open-pill" id="home-open-tree">
            فتح الشجرة ${icon('chevronLeft', 18)}
          </button>
        </div>

        <div class="fam-row-2">
          <button class="fam-parent-tile" id="home-tile-father">
            ${imm.father
              ? `${avatarHtml(imm.father, 'sm')}<div class="meta"><strong>${escapeHtml(imm.father.name)}</strong><small>والدك</small></div>`
              : `<div class="tile-plus">${icon('plus', 18)}</div><strong>أضف والدك</strong>`}
          </button>
          <button class="fam-parent-tile" id="home-tile-mother">
            ${imm.mother
              ? `${avatarHtml(imm.mother, 'sm')}<div class="meta"><strong>${escapeHtml(imm.mother.name)}</strong><small>والدتك</small></div>`
              : `<div class="tile-plus">${icon('plus', 18)}</div><strong>أضف والدتك</strong>`}
          </button>
        </div>

        <div class="fam-row-3">
          <button class="fam-mid-tile" id="home-tile-siblings">
            ${imm.siblings.length === 0
              ? `<div class="tile-plus">${icon('plus', 18)}</div><strong>أضف إخوتك</strong>`
              : `<div class="sib-avatars">
                  ${imm.siblings.slice(0, 2).map((s) => avatarHtml(s, 'sm')).join('')}
                  ${extraSibs > 0 ? `<span class="sib-extra">+${extraSibs}</span>` : ''}
                 </div>
                 <strong>إخوتك</strong>
                 <small>${imm.siblings.length <= 2 ? escapeHtml(imm.siblings.map((s) => s.name).join('، ')) : `${imm.siblings.length} إخوة • عرض`}</small>`}
          </button>

          <button class="fam-mid-tile self-card" id="home-tile-self">
            ${imm.self
              ? avatarHtml(imm.self)
              : `<div class="avatar male">${escapeHtml((state.profile?.displayName || 'أ').slice(0, 1))}</div>`}
            <strong>${escapeHtml(imm.self?.name || state.profile?.displayName || 'أنت')}</strong>
            <small>أنت</small>
          </button>

          <button class="fam-mid-tile ${spouse ? '' : 'dashed'}" id="home-tile-spouse">
            ${spouse
              ? `${avatarHtml(spouse, 'sm')}<strong>${escapeHtml(spouse.name)}</strong><small>${spouse.gender === 'FEMALE' ? 'زوجتك' : 'زوجك'}</small>`
              : `<div class="tile-plus">${icon('plus', 18)}</div><strong>${imm.self?.gender === 'FEMALE' ? 'زوجك' : 'زوجتك'}</strong>`}
          </button>
        </div>

        <button class="fam-children-tile ${imm.children.length ? '' : 'dashed'}" id="home-tile-children">
          <span class="tile-plus-sm">${icon('plus', 16)}</span>
          <span style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">
            ${imm.children.length === 0
              ? 'أبناؤك'
              : `أبناؤك (${imm.children.length}): ${escapeHtml(imm.children.slice(0, 3).map((c) => c.name).join('، '))}`}
          </span>
        </button>
      </div>
    </div>
  ` : `
    <div class="hero-tree-card" style="text-align:center;">
      <h2 class="hero-tree-name">ابدأ شجرة عائلتك</h2>
      <p class="hero-tree-desc" style="margin-bottom:16px;">أنشئ شجرة جديدة أو انضم إلى شجرة عائلتك باستخدام رمز الدعوة.</p>
      <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;">
        <button class="btn-primary" id="home-create-tree">${icon('plus', 18)} شجرة جديدة</button>
        <button class="btn-outline" id="home-join-tree" style="background:rgba(255,255,255,0.12);color:#fff;border-color:rgba(255,255,255,0.28);">${icon('key', 18)} رمز دعوة</button>
      </div>
    </div>
  `;

  const completionHtml = !state.dismissCompletion && state.profile ? `
    <div class="completion-card">
      <div class="completion-top">
        <div>
          <h3>${completion.count >= 4 ? 'بياناتك مكتملة' : 'التالي: أضف بياناتك'}</h3>
          <p>${escapeHtml(completion.label)}</p>
        </div>
        <button class="icon-btn stone" style="width:36px;height:36px;min-width:36px;min-height:36px;" id="home-dismiss-completion" aria-label="إخفاء">${icon('close', 16)}</button>
      </div>
      <div class="completion-bar-row">
        <div class="progress-track"><div class="progress-fill" style="width:${(completion.count / 4) * 100}%"></div></div>
        <span>${completion.count} من 4</span>
      </div>
      <button class="btn-primary" id="home-complete-profile">${completion.count >= 4 ? 'تعديل بياناتك' : 'أضف بياناتك'}</button>
    </div>
  ` : '';

  const quickActions3Html = tree ? `
    <div class="quick-actions-3">
      <button class="qa-3-tile" id="home-act-invite">${icon('group', 22)}<span>دعوة العائلة</span></button>
      <button class="qa-3-tile" id="home-act-share">${icon('share', 22)}<span>مشاركة</span></button>
      <button class="qa-3-tile" id="home-act-backup">${icon('cloud', 22)}<span>نسخ سحابي</span></button>
    </div>
    <div class="quick-grid">
      <button class="quick-tile" id="qa-relation">
        <div class="qt-icon">${icon('link', 20)}</div>
        <strong>صلة القرابة</strong>
        <span>احسب القرابة بين فردين</span>
      </button>
      <button class="quick-tile" id="qa-stats">
        <div class="qt-icon">${icon('stats', 20)}</div>
        <strong>الإحصاءات</strong>
        <span>الأجيال والفروع والأحياء</span>
      </button>
    </div>
  ` : '';

  const latestNewsHtml = tree && state.news.length ? `
    <div class="card">
      <div class="card-title-row">
        <h3 class="card-title">آخر الأخبار</h3>
        <button class="btn-soft" id="home-goto-news" style="min-height:36px;padding:0 12px;">كل الأخبار</button>
      </div>
      <div class="list-stack">
        ${state.news.slice(0, 2).map((n) => `
          <div class="row-item" style="background:var(--bg);">
            <div class="meta">
              <strong>${escapeHtml(n.title)}</strong>
              <small>${escapeHtml((NEWS_CATEGORIES[n.category]?.label || 'خبر عام') + ' • ' + (n.authorName || ''))}</small>
            </div>
          </div>
        `).join('')}
      </div>
    </div>
  ` : '';

  return `
    <div class="page-wrap">
      <div class="navy-backdrop"></div>
      <div class="page-content">
        <div class="top-header">
          <div>
            <h1>شجرة</h1>
          </div>
          <div class="header-actions">
            ${tree ? `<button class="icon-btn translucent" id="home-search-btn" aria-label="بحث">${icon('search', 22)}</button>` : ''}
            <button class="icon-btn translucent" id="home-news-btn" aria-label="الأخبار">
              ${icon('bell', 22)}
              ${state.news.length ? `<span class="badge-dot">${Math.min(9, state.news.length)}</span>` : ''}
            </button>
          </div>
        </div>
        ${heroHtml}
        ${completionHtml}
        ${quickActions3Html}
        ${latestNewsHtml}
      </div>
    </div>
  `;
}

function renderBottomNav() {
  const tabs = [
    ['home', 'الرئيسية', 'home'],
    ['news', 'الأخبار', 'news'],
    ['trees', 'أشجاري', 'tree'],
    ['settings', 'الإعدادات', 'settings'],
  ];
  return `
    <nav class="floating-nav-wrap" aria-label="التنقل الرئيسي">
      <div class="floating-nav">
        ${tabs.map(([id, label, ic]) => `
          <button class="nav-item ${state.tab === id ? 'active' : ''}" data-tab="${id}">
            ${icon(ic, 22)}
            <span>${label}</span>
          </button>
        `).join('')}
      </div>
    </nav>
  `;
}

function renderVerifyEmailScreen() {
  const email = state.user?.email || getLastEmail();
  appRoot.innerHTML = `
    <div class="auth-screen">
      <div class="auth-hero">
        <img class="auth-hero-img" src="./assets/hero.jpg" alt="خلفية تراثية" />
        <div class="auth-hero-scrim"></div>
        <div class="auth-hero-content">
          <div class="auth-logo-box"><img src="./assets/logo.jpg" alt="شعار شجرة" /></div>
          <h1>تأكيد البريد</h1>
          <p>تحقق من بريدك الإلكتروني لتفعيل حسابك والدخول إلى شجرة</p>
        </div>
      </div>
      <div class="auth-body">
        <div class="card" style="text-align:center;">
          <div style="width:56px;height:56px;margin:0 auto 12px;border-radius:18px;background:var(--gold-soft);color:var(--gold);display:grid;place-items:center;">
            ${icon('cloud', 28)}
          </div>
          <h3 style="margin:0 0 8px;font-size:18px;">اضغط على رابط التفعيل في رسالتك</h3>
          <p class="muted" style="margin:0 0 6px;line-height:1.8;">أرسلنا رابط تحقق (وليس رمزا رقميا) إلى هذا البريد:</p>
          <div class="code-box" style="text-align:center;margin-bottom:12px;">${escapeHtml(email)}</div>
          <p class="muted" style="margin:0 0 16px;font-size:12px;line-height:1.7;">إذا لم تجد الرسالة في الوارد، افتح مجلد الرسائل غير المرغوب فيها (Spam) أو أعد الإرسال.</p>
          <div id="verify-err" class="error-box" style="display:none;margin-bottom:10px;"></div>
          <button class="btn-primary" id="verify-check-btn" style="margin-bottom:10px;">لقد فعّلت البريد، تحقق الآن</button>
          <button class="btn-soft" id="verify-resend-btn" style="width:100%;margin-bottom:10px;">إعادة إرسال رابط التحقق</button>
          <button class="btn-outline" id="verify-logout-btn" style="width:100%;">تسجيل الخروج أو تغيير البريد</button>
        </div>
      </div>
    </div>
  `;

  const errEl = appRoot.querySelector('#verify-err');
  appRoot.querySelector('#verify-check-btn').addEventListener('click', async (e) => {
    const btn = e.currentTarget;
    errEl.style.display = 'none';
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner"></span> جارٍ التحقق...';
    try {
      const refreshed = await reloadCurrentUser();
      if (refreshed && refreshed.emailVerified) {
        showToast('تم تفعيل بريدك بنجاح!', 'success');
        await enterAppForUser(refreshed);
      } else {
        btn.disabled = false;
        btn.textContent = 'لقد فعّلت البريد، تحقق الآن';
        errEl.textContent = 'لم يتم تفعيل البريد بعد. افتح الرسالة واضغط على رابط التفعيل أولا.';
        errEl.style.display = 'block';
      }
    } catch (err) {
      btn.disabled = false;
      btn.textContent = 'لقد فعّلت البريد، تحقق الآن';
      errEl.textContent = mapAuthError(err);
      errEl.style.display = 'block';
    }
  });

  appRoot.querySelector('#verify-resend-btn').addEventListener('click', async (e) => {
    const btn = e.currentTarget;
    errEl.style.display = 'none';
    btn.disabled = true;
    try {
      await sendVerificationEmail(state.user);
      showToast('تم إعادة إرسال رابط التفعيل إلى بريدك', 'success');
      let sec = 30;
      const tick = () => {
        if (!btn.isConnected) return;
        if (sec <= 0) {
          btn.disabled = false;
          btn.textContent = 'إعادة إرسال رابط التحقق';
          return;
        }
        btn.textContent = `إعادة الإرسال بعد ${sec} ثانية`;
        sec--;
        setTimeout(tick, 1000);
      };
      tick();
    } catch (err) {
      btn.disabled = false;
      errEl.textContent = mapAuthError(err);
      errEl.style.display = 'block';
    }
  });

  appRoot.querySelector('#verify-logout-btn').addEventListener('click', async () => {
    state.authMode = 'login';
    await signOutUser();
  });
}

function render() {
  if (state.phase === 'setup') return renderSetupScreen();
  if (state.phase === 'auth') return renderAuthScreen();
  if (state.phase === 'verify_email') return renderVerifyEmailScreen();
  if (state.phase !== 'app') return;

  if (state.treeViewerOpen && state.activeTree) {
    mountTreeViewer({
      container: appRoot,
      tree: state.activeTree,
      members: state.members,
      role: state.role,
      onClose: () => { state.treeViewerOpen = false; render(); },
      onMemberTap: (m) => openMemberDetailSheet(m),
      onQuickAddChild: (m) => openAddMemberSheet({ parentMember: m }),
      onOpenStats: () => openStatsSheet(),
      onOpenRelation: () => openRelationSheet(),
    });
    return;
  }

  let bodyHtml = '';
  if (state.tab === 'home') bodyHtml = renderHomeView();
  else if (state.tab === 'news') bodyHtml = renderNewsView(state);
  else if (state.tab === 'trees') bodyHtml = renderTreesView(state);
  else if (state.tab === 'settings') bodyHtml = renderSettingsView(state);

  appRoot.innerHTML = bodyHtml + renderBottomNav();
  bindMainEvents();
}

function bindMainEvents() {
  appRoot.querySelectorAll('[data-tab]').forEach((btn) => {
    btn.addEventListener('click', () => {
      state.tab = btn.dataset.tab;
      render();
      window.scrollTo(0, 0);
    });
  });

  // Home bindings
  const immHome = computeImmediateFamily(state.members, state.profile?.selfMemberId);
  const canEdit = canEditRole(state.role);
  appRoot.querySelector('#home-open-tree')?.addEventListener('click', () => { state.treeViewerOpen = true; render(); });
  appRoot.querySelector('#home-search-btn')?.addEventListener('click', () => { state.treeViewerOpen = true; render(); });
  appRoot.querySelector('#home-news-btn')?.addEventListener('click', () => { state.tab = 'news'; render(); });
  appRoot.querySelector('#home-goto-news')?.addEventListener('click', () => { state.tab = 'news'; render(); });
  appRoot.querySelector('#home-create-tree')?.addEventListener('click', openCreateTreeSheet);
  appRoot.querySelector('#home-join-tree')?.addEventListener('click', openJoinTreeSheet);
  appRoot.querySelector('#home-tile-father')?.addEventListener('click', () => {
    if (immHome.father) openMemberDetailSheet(immHome.father);
    else if (canEdit && immHome.self) openAddMemberSheet({ asFatherOf: immHome.self });
    else if (canEdit) openAddMemberSheet({});
    else showToast('صلاحيتك مشاهد فقط');
  });
  appRoot.querySelector('#home-tile-mother')?.addEventListener('click', () => {
    if (immHome.mother) openMemberDetailSheet(immHome.mother);
    else if (canEdit && immHome.self) openAddMemberSheet({ asMotherOf: immHome.self });
    else if (canEdit) openAddMemberSheet({});
    else showToast('صلاحيتك مشاهد فقط');
  });
  appRoot.querySelector('#home-tile-siblings')?.addEventListener('click', () => {
    if (immHome.siblings.length) { state.treeViewerOpen = true; render(); }
    else if (canEdit && immHome.self?.fatherId) {
      const father = state.members.find((m) => m.id === immHome.self.fatherId);
      openAddMemberSheet(father ? { parentMember: father } : {});
    } else if (canEdit) openAddMemberSheet({});
    else showToast('صلاحيتك مشاهد فقط');
  });
  appRoot.querySelector('#home-tile-self')?.addEventListener('click', () => {
    if (immHome.self) openMemberDetailSheet(immHome.self);
    else if (canEdit) openAddMemberSheet({});
  });
  appRoot.querySelector('#home-tile-spouse')?.addEventListener('click', () => {
    const sp = immHome.spouses[0];
    if (sp) openMemberDetailSheet(sp);
    else if (canEdit && immHome.self) openAddMemberSheet({ spouseOf: immHome.self });
    else if (canEdit) openAddMemberSheet({});
    else showToast('صلاحيتك مشاهد فقط');
  });
  appRoot.querySelector('#home-tile-children')?.addEventListener('click', () => {
    if (canEdit && immHome.self) openAddMemberSheet({ parentMember: immHome.self });
    else if (canEdit) openAddMemberSheet({});
    else { state.treeViewerOpen = true; render(); }
  });
  appRoot.querySelector('#home-dismiss-completion')?.addEventListener('click', () => {
    state.dismissCompletion = true;
    render();
  });
  appRoot.querySelector('#home-complete-profile')?.addEventListener('click', openEditProfileSheet);
  appRoot.querySelector('#home-act-invite')?.addEventListener('click', openManageSheet);
  appRoot.querySelector('#home-act-share')?.addEventListener('click', openManageSheet);
  appRoot.querySelector('#home-act-backup')?.addEventListener('click', async () => {
    if (!state.activeTree) return;
    if (canEdit) {
      await backupTreeTimestamp(state.activeTree.id).catch(() => {});
      showToast('تم تحديث النسخ الاحتياطي السحابي', 'success');
    } else {
      exportTreeAsJson(state.activeTree, state.members, state.news);
      showToast('تم تنزيل نسخة احتياطية', 'success');
    }
  });
  appRoot.querySelector('#qa-relation')?.addEventListener('click', openRelationSheet);
  appRoot.querySelector('#qa-stats')?.addEventListener('click', openStatsSheet);

  // News bindings
  appRoot.querySelectorAll('[data-news-filter]').forEach((btn) => {
    btn.addEventListener('click', () => { state.newsFilter = btn.dataset.newsFilter; render(); });
  });
  appRoot.querySelector('#add-news-fab')?.addEventListener('click', openAddNewsSheet);
  appRoot.querySelectorAll('[data-del-news]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const ok = await confirmDialog({ title: 'حذف الخبر', message: 'هل أنت متأكد من حذف هذا الخبر؟', confirmLabel: 'حذف', danger: true });
      if (ok) {
        await deleteNews(state.activeTree.id, btn.dataset.delNews);
        showToast('تم حذف الخبر', 'success');
      }
    });
  });

  // Trees bindings
  appRoot.querySelector('#btn-new-tree')?.addEventListener('click', openCreateTreeSheet);
  appRoot.querySelector('#btn-join-tree')?.addEventListener('click', openJoinTreeSheet);
  appRoot.querySelectorAll('[data-select-tree]').forEach((btn) => {
    btn.addEventListener('click', () => {
      selectActiveTree(btn.dataset.selectTree);
      updateUserProfile(state.user.uid, { defaultTreeId: btn.dataset.selectTree }).catch(() => {});
      state.treeViewerOpen = true;
      render();
    });
  });
  appRoot.querySelectorAll('[data-manage-tree]').forEach((btn) => {
    btn.addEventListener('click', () => {
      selectActiveTree(btn.dataset.manageTree);
      openManageSheet();
    });
  });
  appRoot.querySelectorAll('[data-del-tree]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const t = state.trees.find((x) => x.id === btn.dataset.delTree);
      const ok = await confirmDialog({
        title: 'حذف الشجرة',
        message: `سيتم حذف "${t?.name || ''}" نهائيا. هل تريد المتابعة؟`,
        confirmLabel: 'حذف نهائي',
        danger: true,
      });
      if (ok && t) {
        await deleteTree(t.id);
        showToast('تم حذف الشجرة', 'success');
      }
    });
  });

  // Settings bindings
  appRoot.querySelector('#btn-edit-profile')?.addEventListener('click', openEditProfileSheet);
  appRoot.querySelector('#settings-tree-strip')?.addEventListener('click', () => { state.tab = 'trees'; render(); });
  appRoot.querySelector('#settings-cloud-card')?.addEventListener('click', async () => {
    if (!state.activeTree) return showToast('أنشئ شجرة أولا للنسخ السحابي');
    if (canEditRole(state.role)) {
      await backupTreeTimestamp(state.activeTree.id).catch(() => {});
      showToast('تم تحديث النسخ الاحتياطي السحابي', 'success');
    } else {
      exportTreeAsJson(state.activeTree, state.members, state.news);
      showToast('تم تنزيل نسخة احتياطية', 'success');
    }
  });
  appRoot.querySelector('#toggle-theme')?.addEventListener('click', () => {
    applyTheme(getSavedTheme() === 'dark' ? 'light' : 'dark');
    render();
  });
  appRoot.querySelector('#toggle-calendar')?.addEventListener('click', async () => {
    const next = state.profile?.calendarType === 'hijri' ? 'gregorian' : 'hijri';
    await updateUserProfile(state.user.uid, { calendarType: next });
    showToast(next === 'hijri' ? 'تم التبديل للتقويم الهجري' : 'تم التبديل للتقويم الميلادي');
  });
  appRoot.querySelector('#settings-export-json')?.addEventListener('click', async () => {
    exportTreeAsJson(state.activeTree, state.members, state.news);
    if (canEditRole(state.role)) backupTreeTimestamp(state.activeTree.id).catch(() => {});
    showToast('تم تنزيل النسخة الاحتياطية', 'success');
  });
  appRoot.querySelector('#settings-manage-members')?.addEventListener('click', openManageSheet);
  appRoot.querySelector('#btn-change-fb-config')?.addEventListener('click', () => {
    clearLocalFirebaseConfig();
    state.phase = 'setup';
    render();
  });
  appRoot.querySelector('#btn-signout')?.addEventListener('click', async () => {
    const ok = await confirmDialog({ title: 'تسجيل الخروج', message: 'هل تريد تسجيل الخروج من حسابك؟', confirmLabel: 'خروج', danger: true });
    if (ok) await signOutUser();
  });
}

/* ---------- Sheets & Dialogs ---------- */

function openStatsSheet() {
  openSheet({ title: 'إحصاءات الشجرة', bodyHtml: statsSheetHtml(state.members) });
}

function openRelationSheet() {
  if (state.members.length < 2) return showToast('أضف فردين على الأقل لحساب القرابة');
  openSheet({
    title: 'حساب صلة القرابة',
    bodyHtml: '<div id="rel-mount"></div>',
    onMount: (el) => mountRelationshipFinder(el.querySelector('#rel-mount'), state.members),
  });
}

function openCreateTreeSheet() {
  openSheet({
    title: 'إنشاء شجرة جديدة',
    bodyHtml: `
      <div class="field"><label>اسم الشجرة / العائلة</label><input id="ct-name" placeholder="مثال: عائلة آل محمد" /></div>
      <div class="field"><label>وصف مختصر (اختياري)</label><input id="ct-desc" placeholder="نبذة عن العائلة" /></div>
      <div class="field-row">
        <div class="field"><label>اسم أول فرد (أنت أو الجد)</label><input id="ct-root" value="${escapeHtml(state.profile?.displayName || '')}" /></div>
        <div class="field"><label>الجنس</label><select id="ct-gender"><option value="MALE">ذكر</option><option value="FEMALE">أنثى</option></select></div>
      </div>
      <button class="btn-primary" id="ct-save">إنشاء الشجرة</button>
    `,
    onMount: (el) => {
      el.querySelector('#ct-save').addEventListener('click', async (e) => {
        const name = el.querySelector('#ct-name').value.trim();
        if (!name) return showToast('أدخل اسم الشجرة', 'error');
        e.currentTarget.disabled = true;
        try {
          const id = await createTree({
            uid: state.user.uid,
            displayName: state.profile?.displayName,
            email: state.user.email,
            name,
            description: el.querySelector('#ct-desc').value,
            rootName: el.querySelector('#ct-root').value,
            rootGender: el.querySelector('#ct-gender').value,
          });
          selectActiveTree(id);
          closeModal();
          showToast('تم إنشاء الشجرة بنجاح', 'success');
        } catch (err) {
          e.currentTarget.disabled = false;
          showToast(err?.message || 'تعذر إنشاء الشجرة', 'error');
        }
      });
    },
  });
}

function openJoinTreeSheet() {
  openSheet({
    title: 'الانضمام برمز دعوة',
    bodyHtml: `
      <div class="field"><label>رمز الدعوة</label><input id="jt-code" dir="ltr" placeholder="SHJ-XXXXXX" /></div>
      <button class="btn-primary" id="jt-join">انضمام إلى الشجرة</button>
    `,
    onMount: (el) => {
      el.querySelector('#jt-join').addEventListener('click', async (e) => {
        e.currentTarget.disabled = true;
        try {
          const treeId = await joinTreeByInvite({
            codeRaw: el.querySelector('#jt-code').value,
            user: state.user,
            displayName: state.profile?.displayName,
          });
          selectActiveTree(treeId);
          closeModal();
          showToast('تم الانضمام للشجرة بنجاح', 'success');
        } catch (err) {
          e.currentTarget.disabled = false;
          showToast(err?.message || 'تعذر الانضمام', 'error');
        }
      });
    },
  });
}

function openMemberDetailSheet(member) {
  const canEdit = canEditRole(state.role);
  const father = state.members.find((m) => m.id === member.fatherId);
  const mother = state.members.find((m) => m.id === member.motherId);
  const spouses = (member.spouseIds || []).map((id) => state.members.find((m) => m.id === id)).filter(Boolean);
  const children = state.members.filter((m) => m.fatherId === member.id || m.motherId === member.id);

  openSheet({
    title: member.name,
    bodyHtml: `
      <div style="display:flex;align-items:center;gap:14px;margin-bottom:16px;">
        ${avatarHtml(member, 'lg')}
        <div>
          <h3 style="margin:0;font-size:19px;">${escapeHtml(member.fullName || member.name)}</h3>
          <div style="display:flex;gap:6px;margin-top:6px;flex-wrap:wrap;">
            <span class="pill-badge navy">الجيل ${Number(member.generation || 0) + 1}</span>
            <span class="pill-badge ${member.alive === false ? 'red' : 'green'}">${member.alive === false ? 'متوفى' : 'على قيد الحياة'}</span>
            ${member.branchName ? `<span class="pill-badge">${escapeHtml(member.branchName)}</span>` : ''}
          </div>
        </div>
      </div>
      <div class="card flat" style="margin-bottom:12px;font-size:14px;line-height:1.9;">
        ${member.birthDate ? `<div><strong>الميلاد:</strong> ${escapeHtml(member.birthDate)}</div>` : ''}
        ${member.deathDate ? `<div><strong>الوفاة:</strong> ${escapeHtml(member.deathDate)}</div>` : ''}
        ${member.birthCity ? `<div><strong>المدينة:</strong> ${escapeHtml(member.birthCity)}</div>` : ''}
        ${member.phone ? `<div><strong>الجوال:</strong> <span dir="ltr">${escapeHtml(member.phone)}</span></div>` : ''}
        ${father ? `<div><strong>الأب:</strong> ${escapeHtml(father.name)}</div>` : ''}
        ${mother ? `<div><strong>الأم:</strong> ${escapeHtml(mother.name)}</div>` : ''}
        ${spouses.length ? `<div><strong>الأزواج:</strong> ${spouses.map((s) => escapeHtml(s.name)).join('، ')}</div>` : ''}
        ${children.length ? `<div><strong>الأبناء (${children.length}):</strong> ${children.map((c) => escapeHtml(c.name)).join('، ')}</div>` : ''}
        ${member.notes ? `<div style="margin-top:6px;"><strong>ملاحظات:</strong> ${escapeHtml(member.notes)}</div>` : ''}
      </div>
      ${canEdit ? `
        <div class="quick-grid" style="margin-bottom:10px;">
          <button class="btn-primary" id="md-add-child">${icon('plus', 18)} إضافة ابن/ابنة</button>
          <button class="btn-outline" id="md-add-spouse">${icon('plus', 18)} إضافة زوج/زوجة</button>
          ${!father ? `<button class="btn-outline" id="md-add-father">${icon('plus', 16)} إضافة أب</button>` : ''}
          ${!mother ? `<button class="btn-outline" id="md-add-mother">${icon('plus', 16)} إضافة أم</button>` : ''}
        </div>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;">
          <button class="btn-soft" id="md-edit">${icon('edit', 16)} تعديل البيانات</button>
          <button class="btn-danger" id="md-delete">${icon('trash', 16)} حذف الفرد</button>
        </div>
      ` : ''}
    `,
    onMount: (el) => {
      if (!canEdit) return;
      el.querySelector('#md-add-child')?.addEventListener('click', () => openAddMemberSheet({ parentMember: member }));
      el.querySelector('#md-add-spouse')?.addEventListener('click', () => openAddMemberSheet({ spouseOf: member }));
      el.querySelector('#md-add-father')?.addEventListener('click', () => openAddMemberSheet({ asFatherOf: member }));
      el.querySelector('#md-add-mother')?.addEventListener('click', () => openAddMemberSheet({ asMotherOf: member }));
      el.querySelector('#md-edit')?.addEventListener('click', () => openAddMemberSheet({ editing: member }));
      el.querySelector('#md-delete')?.addEventListener('click', async () => {
        const ok = await confirmDialog({ title: 'حذف فرد', message: `هل أنت متأكد من حذف ${member.name}؟`, confirmLabel: 'حذف', danger: true });
        if (ok) {
          await deleteMember(state.activeTree.id, actorInfo(), member, state.members);
          closeModal();
          showToast('تم حذف الفرد', 'success');
        }
      });
    },
  });
}

function openAddMemberSheet({ editing = null, parentMember = null, spouseOf = null, asFatherOf = null, asMotherOf = null }) {
  const defaultGender = asFatherOf ? 'MALE' : asMotherOf ? 'FEMALE'
    : spouseOf ? (spouseOf.gender === 'MALE' ? 'FEMALE' : 'MALE')
    : (editing?.gender || 'MALE');
  const title = editing ? `تعديل ${editing.name}`
    : parentMember ? `إضافة ابن/ابنة لـ ${parentMember.name}`
    : spouseOf ? `إضافة زوج/زوجة لـ ${spouseOf.name}`
    : asFatherOf ? `إضافة والد ${asFatherOf.name}`
    : asMotherOf ? `إضافة والدة ${asMotherOf.name}`
    : 'إضافة فرد جديد';

  openSheet({
    title,
    bodyHtml: `
      <div class="field-row">
        <div class="field"><label>الاسم الأول</label><input id="mf-name" value="${escapeHtml(editing?.name || '')}" /></div>
        <div class="field"><label>الجنس</label><select id="mf-gender">
          <option value="MALE" ${defaultGender === 'MALE' ? 'selected' : ''}>ذكر</option>
          <option value="FEMALE" ${defaultGender === 'FEMALE' ? 'selected' : ''}>أنثى</option>
        </select></div>
      </div>
      <div class="field"><label>الاسم الكامل (اختياري)</label><input id="mf-full" value="${escapeHtml(editing?.fullName || '')}" /></div>
      <div class="field-row">
        <div class="field"><label>الحالة</label><select id="mf-alive">
          <option value="true" ${editing?.alive !== false ? 'selected' : ''}>على قيد الحياة</option>
          <option value="false" ${editing?.alive === false ? 'selected' : ''}>متوفى</option>
        </select></div>
        <div class="field"><label>الفرع (اختياري)</label><input id="mf-branch" value="${escapeHtml(editing?.branchName || '')}" /></div>
      </div>
      <div class="field-row">
        <div class="field"><label>تاريخ الميلاد</label><input id="mf-birth" placeholder="مثال: 1990" value="${escapeHtml(editing?.birthDate || '')}" /></div>
        <div class="field"><label>تاريخ الوفاة</label><input id="mf-death" value="${escapeHtml(editing?.deathDate || '')}" /></div>
      </div>
      <div class="field-row">
        <div class="field"><label>مدينة الميلاد</label><input id="mf-city" value="${escapeHtml(editing?.birthCity || '')}" /></div>
        <div class="field"><label>الجوال</label><input id="mf-phone" dir="ltr" value="${escapeHtml(editing?.phone || '')}" /></div>
      </div>
      <div class="field"><label>ترتيب الميلاد (يدوي اختياري)</label><input id="mf-order" type="number" value="${Number(editing?.sortOrder || 0)}" /></div>
      <div class="field"><label>ملاحظات / سيرة</label><textarea id="mf-notes">${escapeHtml(editing?.notes || '')}</textarea></div>
      <button class="btn-primary" id="mf-save">${editing ? 'حفظ التعديلات' : 'إضافة الفرد'}</button>
    `,
    onMount: (el) => {
      el.querySelector('#mf-save').addEventListener('click', async (e) => {
        const name = el.querySelector('#mf-name').value.trim();
        if (!name) return showToast('أدخل الاسم الأول', 'error');
        e.currentTarget.disabled = true;
        const fields = {
          name,
          fullName: el.querySelector('#mf-full').value,
          gender: el.querySelector('#mf-gender').value,
          alive: el.querySelector('#mf-alive').value === 'true',
          branchName: el.querySelector('#mf-branch').value,
          birthDate: el.querySelector('#mf-birth').value,
          deathDate: el.querySelector('#mf-death').value,
          birthCity: el.querySelector('#mf-city').value,
          phone: el.querySelector('#mf-phone').value,
          sortOrder: Number(el.querySelector('#mf-order').value || 0),
          notes: el.querySelector('#mf-notes').value,
        };
        try {
          if (editing) {
            await updateMember(state.activeTree.id, actorInfo(), editing.id, fields, editing);
            showToast('تم حفظ التعديلات', 'success');
          } else {
            let gen = 0;
            if (parentMember) {
              gen = Number(parentMember.generation || 0) + 1;
              if (parentMember.gender === 'MALE') fields.fatherId = parentMember.id;
              else fields.motherId = parentMember.id;
              const spId = (parentMember.spouseIds || [])[0];
              if (spId) {
                if (parentMember.gender === 'MALE') fields.motherId = spId;
                else fields.fatherId = spId;
              }
            } else if (spouseOf) {
              gen = Number(spouseOf.generation || 0);
              fields.spouseIds = [spouseOf.id];
              fields.linkSpouseId = spouseOf.id;
            } else if (asFatherOf) {
              gen = Math.max(0, Number(asFatherOf.generation || 0) - 1);
              fields.asFatherOfId = asFatherOf.id;
            } else if (asMotherOf) {
              gen = Math.max(0, Number(asMotherOf.generation || 0) - 1);
              fields.asMotherOfId = asMotherOf.id;
            }
            fields.generation = gen;
            await addMember(state.activeTree.id, actorInfo(), fields, state.members);
            showToast('تمت إضافة الفرد', 'success');
          }
          closeModal();
        } catch (err) {
          e.currentTarget.disabled = false;
          showToast(err?.message || 'تعذر الحفظ', 'error');
        }
      });
    },
  });
}

function openAddNewsSheet() {
  let photoBase64 = '';
  const catOpts = Object.entries(NEWS_CATEGORIES)
    .map(([k, v]) => `<option value="${k}">${escapeHtml(v.label)}</option>`).join('');
  openSheet({
    title: 'نشر خبر عائلي جديد',
    bodyHtml: `
      <div class="field"><label>التصنيف</label><select id="nw-cat">${catOpts}</select></div>
      <div class="field"><label>عنوان الخبر</label><input id="nw-title" placeholder="مثال: بارك الله للمولود الجديد" /></div>
      <div class="field"><label>التفاصيل</label><textarea id="nw-body" placeholder="اكتب تفاصيل الخبر أو الدعوة..."></textarea></div>
      <div class="field-row">
        <div class="field"><label>اسم الفرد (اختياري)</label><input id="nw-member" /></div>
        <div class="field"><label>التاريخ (اختياري)</label><input id="nw-date" /></div>
      </div>
      <div class="field"><label>رابط الموقع (اختياري)</label><input id="nw-loc" dir="ltr" placeholder="https://maps.google.com/..." /></div>
      <div class="field"><label>صورة مرفقة (اختياري)</label><input type="file" accept="image/*" id="nw-photo" /></div>
      <button class="btn-primary" id="nw-save">نشر الخبر</button>
    `,
    onMount: (el) => {
      el.querySelector('#nw-photo').addEventListener('change', async (e) => {
        const f = e.target.files?.[0];
        if (!f) return;
        try {
          photoBase64 = await compressImageToBase64(f);
          showToast('تم إرفاق الصورة', 'success');
        } catch (err) {
          showToast(err.message, 'error');
        }
      });
      el.querySelector('#nw-save').addEventListener('click', async (e) => {
        const title = el.querySelector('#nw-title').value.trim();
        if (!title) return showToast('أدخل عنوان الخبر', 'error');
        e.currentTarget.disabled = true;
        try {
          await createNews(state.activeTree.id, actorInfo(), {
            category: el.querySelector('#nw-cat').value,
            title,
            body: el.querySelector('#nw-body').value,
            memberName: el.querySelector('#nw-member').value,
            eventDate: el.querySelector('#nw-date').value,
            locationUrl: el.querySelector('#nw-loc').value,
            photoBase64,
          });
          closeModal();
          showToast('تم نشر الخبر بنجاح', 'success');
        } catch (err) {
          e.currentTarget.disabled = false;
          showToast(err?.message || 'تعذر النشر', 'error');
        }
      });
    },
  });
}

function openEditProfileSheet() {
  const p = state.profile || {};
  openSheet({
    title: 'تعديل الملف الشخصي',
    bodyHtml: `
      <div class="field"><label>الاسم المعروض</label><input id="pf-name" value="${escapeHtml(p.displayName || '')}" /></div>
      <div class="field"><label>رقم الجوال</label><input id="pf-phone" dir="ltr" value="${escapeHtml(p.phone || '')}" /></div>
      <div class="field-row">
        <div class="field"><label>تاريخ الميلاد</label><input id="pf-birth" value="${escapeHtml(p.birthDate || '')}" /></div>
        <div class="field"><label>مدينة الميلاد</label><input id="pf-city" value="${escapeHtml(p.birthCity || '')}" /></div>
      </div>
      <button class="btn-primary" id="pf-save">حفظ التغييرات</button>
    `,
    onMount: (el) => {
      el.querySelector('#pf-save').addEventListener('click', async (e) => {
        const name = el.querySelector('#pf-name').value.trim();
        if (!name) return showToast('الاسم مطلوب', 'error');
        e.currentTarget.disabled = true;
        try {
          await updateUserProfile(state.user.uid, {
            displayName: name,
            phone: el.querySelector('#pf-phone').value.trim(),
            birthDate: el.querySelector('#pf-birth').value.trim(),
            birthCity: el.querySelector('#pf-city').value.trim(),
          });
          closeModal();
          showToast('تم تحديث ملفك', 'success');
        } catch (err) {
          e.currentTarget.disabled = false;
          showToast(err?.message || 'تعذر الحفظ', 'error');
        }
      });
    },
  });
}

function openManageSheet() {
  if (!state.activeTree) return;
  openSheet({
    title: 'المشاركون والدعوات',
    bodyHtml: renderManageSheetHtml(state),
    onMount: (el) => {
      bindCopyButtons(el);
      el.querySelector('#btn-create-invite')?.addEventListener('click', async () => {
        const role = el.querySelector('#inv-role').value;
        const targetId = el.querySelector('#inv-target').value;
        const targetMember = state.members.find((m) => m.id === targetId) || null;
        await createInvite({ tree: state.activeTree, ownerUid: state.user.uid, role, targetMember });
        showToast('تم إنشاء رمز الدعوة', 'success');
        setTimeout(() => openManageSheet(), 180);
      });
      el.querySelectorAll('[data-del-invite]').forEach((btn) => {
        btn.addEventListener('click', async () => {
          await deleteInvite(btn.dataset.delInvite);
          showToast('تم حذف الدعوة');
          setTimeout(() => openManageSheet(), 180);
        });
      });
      el.querySelectorAll('[data-toggle-role]').forEach((btn) => {
        btn.addEventListener('click', async () => {
          const c = state.collaborators.find((x) => x.userId === btn.dataset.toggleRole);
          if (!c) return;
          const next = c.role === 'editor' ? 'viewer' : 'editor';
          await updateCollaboratorRole(state.activeTree, c, next, actorInfo());
          showToast('تم تحديث الصلاحية', 'success');
          setTimeout(() => openManageSheet(), 180);
        });
      });
      el.querySelectorAll('[data-remove-collab]').forEach((btn) => {
        btn.addEventListener('click', async () => {
          const c = state.collaborators.find((x) => x.userId === btn.dataset.removeCollab);
          if (!c) return;
          await removeCollaborator(state.activeTree, c);
          showToast('تمت إزالة المشارك');
          setTimeout(() => openManageSheet(), 180);
        });
      });
      el.querySelectorAll('[data-undo-change]').forEach((btn) => {
        btn.addEventListener('click', async () => {
          const ch = state.changes.find((x) => x.id === btn.dataset.undoChange);
          if (ch) {
            await undoChange(state.activeTree.id, ch);
            showToast('تم التراجع عن التعديل', 'success');
            setTimeout(() => openManageSheet(), 180);
          }
        });
      });
    },
  });
}

bootstrap();
