export const FIREBASE_PROJECT_ID = 'gen-lang-client-0188178195';
export const FIRESTORE_DATABASE_ID = 'ai-studio-android-c80c87a8-5a46-4019-83fc-8f1cbc379efa';
export const FIREBASE_SETTINGS_URL =
  `https://console.firebase.google.com/project/${FIREBASE_PROJECT_ID}/settings/general`;

export const CONFIG_STORAGE_KEY = 'shajara_firebase_web_config_v1';
export const THEME_STORAGE_KEY = 'shajara_theme_v1';

export function resolveFirebaseConfig() {
  if (window.SHAJARA_FIREBASE_CONFIG && window.SHAJARA_FIREBASE_CONFIG.apiKey) {
    return window.SHAJARA_FIREBASE_CONFIG;
  }
  try {
    const raw = localStorage.getItem(CONFIG_STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    return parsed && parsed.apiKey ? parsed : null;
  } catch {
    return null;
  }
}

export function saveLocalFirebaseConfig(configObj) {
  localStorage.setItem(CONFIG_STORAGE_KEY, JSON.stringify(configObj));
}

export function clearLocalFirebaseConfig() {
  localStorage.removeItem(CONFIG_STORAGE_KEY);
}

export function parseFirebaseConfigInput(rawText) {
  const trimmed = String(rawText || '').trim();
  if (!trimmed) throw new Error('الرجاء لصق إعدادات فايربيس');
  // Prefer the `firebaseConfig = { ... }` object so `import { initializeApp }` doesn't interfere
  const configMatch = trimmed.match(/firebaseConfig\s*=\s*(\{[^}]*\})/);
  const fallbackMatch = trimmed.match(/\{[^}]*apiKey[\s\S]*?\}/);
  const candidate = (configMatch && configMatch[1]) || (fallbackMatch && fallbackMatch[0]);
  if (!candidate) throw new Error('لم يُعثر على كائن إعدادات صالح');
  try {
    const obj = JSON.parse(candidate);
    if (!obj.apiKey) throw new Error('apiKey مفقود');
    return obj;
  } catch {
    // Only quote unquoted keys at the start of an entry (after { , or newline), leaving colons inside values untouched
    const jsonLike = candidate
      .replace(/([{,\n\r]\s*)(['"]?)([a-zA-Z0-9_]+)\2\s*:/g, '$1"$3":')
      .replace(/'([^']*)'/g, '"$1"')
      .replace(/,\s*}/g, '}');
    const obj = JSON.parse(jsonLike);
    if (!obj.apiKey) throw new Error('apiKey مفقود');
    return obj;
  }
}

export const NEWS_CATEGORIES = {
  PASSING: { label: 'خبر وفاة', short: 'وفاة', badge: 'red' },
  MARRIAGE: { label: 'زواج مبارك', short: 'زواج', badge: 'gold' },
  BIRTH: { label: 'مولود جديد', short: 'مولود', badge: 'green' },
  GRADUATION: { label: 'تخرج', short: 'تخرج', badge: 'navy' },
  EVENT: { label: 'لقاء عائلي', short: 'لقاء', badge: 'navy' },
  GENERAL: { label: 'خبر عام', short: 'خبر عام', badge: 'gold' },
};

export const ROLE_META = {
  owner: { key: 'owner', label: 'المالك', desc: 'صلاحيات كاملة تشمل إدارة الأعضاء والدعوات وحذف الشجرة' },
  editor: { key: 'editor', label: 'مشرف', desc: 'يضيف ويعدّل ويحذف الأفراد وينشر الأخبار ويرتّب الأبناء' },
  viewer: { key: 'viewer', label: 'مشاهد', desc: 'تصفح الشجرة والبحث والإحصاءات والأخبار فقط' },
};

export function getTreeRole(tree, uid) {
  if (!tree || !uid) return 'viewer';
  if (tree.ownerId === uid) return 'owner';
  if (Array.isArray(tree.editorUids) && tree.editorUids.includes(uid)) return 'editor';
  return 'viewer';
}

export function canEditRole(role) {
  return role === 'owner' || role === 'editor';
}

export function escapeHtml(str) {
  return String(str ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

export function formatRelativeDate(ts, calendarType = 'gregorian') {
  if (!ts) return '';
  const date = typeof ts.toDate === 'function' ? ts.toDate() : new Date(ts);
  if (Number.isNaN(date.getTime())) return '';
  try {
    const cal = calendarType === 'hijri' ? 'ar-SA-u-ca-islamic' : 'ar-SA-u-ca-gregory';
    return new Intl.DateTimeFormat(cal, { year: 'numeric', month: 'short', day: 'numeric' }).format(date);
  } catch {
    return date.toLocaleDateString('ar');
  }
}

export function isIosSafari() {
  const ua = navigator.userAgent || '';
  return /iP(ad|hone|od)/.test(ua) && /Safari/.test(ua) && !/CriOS|FxiOS/.test(ua);
}

export function isStandaloneMode() {
  return window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone === true;
}

export function getSavedTheme() {
  const saved = localStorage.getItem(THEME_STORAGE_KEY);
  if (saved === 'dark' || saved === 'light') return saved;
  return window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
}

export function applyTheme(theme) {
  document.documentElement.setAttribute('data-theme', theme);
  localStorage.setItem(THEME_STORAGE_KEY, theme);
  const meta = document.querySelector('meta[name="theme-color"]');
  if (meta) meta.setAttribute('content', theme === 'dark' ? '#071726' : '#08253E');
}

export function generateInviteCode() {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  let out = 'SHJ-';
  for (let i = 0; i < 6; i++) {
    out += chars[Math.floor(Math.random() * chars.length)];
  }
  return out;
}

export function sanitizeId(raw) {
  return String(raw || '')
    .trim()
    .replace(/[^a-zA-Z0-9_-]/g, '');
}

export function compressImageToBase64(file, maxChars = 165000) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('تعذر قراءة الصورة'));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error('تنسيق الصورة غير مدعوم'));
      img.onload = () => {
        const maxDim = 900;
        const scale = Math.min(1, maxDim / Math.max(img.width, img.height));
        const canvas = document.createElement('canvas');
        canvas.width = Math.max(1, Math.round(img.width * scale));
        canvas.height = Math.max(1, Math.round(img.height * scale));
        const ctx = canvas.getContext('2d');
        ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
        let q = 0.78;
        let dataUrl = canvas.toDataURL('image/jpeg', q);
        while (dataUrl.length > maxChars && q > 0.25) {
          q -= 0.1;
          dataUrl = canvas.toDataURL('image/jpeg', q);
        }
        if (dataUrl.length > maxChars) {
          reject(new Error('حجم الصورة كبير جدا، اختر صورة أصغر'));
        } else {
          resolve(dataUrl);
        }
      };
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
  });
}
