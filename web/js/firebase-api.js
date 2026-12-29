import { FIRESTORE_DATABASE_ID, generateInviteCode, sanitizeId } from './config.js?v=11';

const FB_VER = '10.14.1';
const APP_URL = `https://www.gstatic.com/firebasejs/${FB_VER}/firebase-app.js`;
const AUTH_URL = `https://www.gstatic.com/firebasejs/${FB_VER}/firebase-auth.js`;
const FS_URL = `https://www.gstatic.com/firebasejs/${FB_VER}/firebase-firestore.js`;

let fbApp = null;
let authMod = null;
let fsMod = null;
let auth = null;
let db = null;

export async function initFirebase(config) {
  if (fbApp && auth && db) return { app: fbApp, auth, db, authMod, fsMod };
  const appMod = await import(APP_URL);
  authMod = await import(AUTH_URL);
  fsMod = await import(FS_URL);

  fbApp = appMod.getApps().length ? appMod.getApp() : appMod.initializeApp(config);
  auth = authMod.getAuth(fbApp);
  auth.languageCode = 'ar';
  db = fsMod.getFirestore(fbApp, FIRESTORE_DATABASE_ID);
  return { app: fbApp, auth, db, authMod, fsMod };
}

export function onAuthChanged(cb) {
  return authMod.onAuthStateChanged(auth, cb);
}

export async function finishRedirectSignIn() {
  try {
    await authMod.getRedirectResult(auth);
  } catch (err) {
    console.warn('Redirect sign-in note:', err?.message || err);
  }
}

export async function signInWithGoogle() {
  const provider = new authMod.GoogleAuthProvider();
  provider.setCustomParameters({ prompt: 'select_account' });
  try {
    const res = await authMod.signInWithPopup(auth, provider);
    return res.user;
  } catch (err) {
    if (
      err?.code === 'auth/popup-blocked' ||
      err?.code === 'auth/operation-not-supported-in-this-environment' ||
      /iP(ad|hone|od)/.test(navigator.userAgent)
    ) {
      await authMod.signInWithRedirect(auth, provider);
      return null;
    }
    throw err;
  }
}

export async function signInWithEmail(email, password) {
  const res = await authMod.signInWithEmailAndPassword(auth, email.trim(), password);
  return res.user;
}

let pendingDisplayName = '';

export async function signUpWithEmail({ displayName, email, password }) {
  const cleanName = String(displayName || '').trim().slice(0, 80);
  pendingDisplayName = cleanName;
  try {
    const res = await authMod.createUserWithEmailAndPassword(auth, email.trim(), password);
    if (cleanName) {
      await authMod.updateProfile(res.user, { displayName: cleanName }).catch(() => {});
    }
    return res.user;
  } catch (err) {
    pendingDisplayName = '';
    throw err;
  }
}

export async function sendVerificationEmail(user) {
  const target = user || auth?.currentUser;
  if (!target) throw new Error('لا يوجد مستخدم مسجل حاليا');
  await authMod.sendEmailVerification(target);
}

export async function reloadCurrentUser() {
  if (!auth?.currentUser) return null;
  await authMod.reload(auth.currentUser);
  return auth.currentUser;
}

export async function resetPasswordEmail(email) {
  await authMod.sendPasswordResetEmail(auth, email.trim());
}

export async function signOutUser() {
  if (auth && authMod) await authMod.signOut(auth);
}

export async function ensureUserProfile(user) {
  const ref = fsMod.doc(db, 'users', user.uid);
  const snap = await fsMod.getDoc(ref);
  if (snap.exists()) {
    pendingDisplayName = '';
    return { id: snap.id, ...snap.data() };
  }
  const chosenName = pendingDisplayName || user.displayName || 'مستخدم شجرة';
  pendingDisplayName = '';
  const payload = {
    userId: user.uid,
    displayName: chosenName.slice(0, 80),
    email: (user.email || '').slice(0, 120),
    calendarType: 'gregorian',
    notificationsEnabled: true,
    createdAt: fsMod.serverTimestamp(),
    updatedAt: fsMod.serverTimestamp(),
  };
  await fsMod.setDoc(ref, payload);
  return { id: user.uid, ...payload };
}

export async function updateUserProfile(uid, updates) {
  const allowed = [
    'displayName', 'englishName', 'email', 'phone', 'defaultTreeId',
    'selfMemberId', 'birthDate', 'birthCity', 'calendarType', 'notificationsEnabled',
  ];
  const body = { updatedAt: fsMod.serverTimestamp() };
  for (const k of allowed) {
    if (k in updates && updates[k] !== undefined) {
      body[k] = updates[k];
    }
  }
  await fsMod.updateDoc(fsMod.doc(db, 'users', uid), body);
}

export function listenUserProfile(uid, cb) {
  return fsMod.onSnapshot(fsMod.doc(db, 'users', uid), (snap) => {
    cb(snap.exists() ? { id: snap.id, ...snap.data() } : null);
  });
}

export function listenTrees(uid, cb, onErr) {
  const q = fsMod.query(
    fsMod.collection(db, 'trees'),
    fsMod.where('memberUids', 'array-contains', uid)
  );
  return fsMod.onSnapshot(q, (snap) => {
    const rows = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    cb(rows);
  }, onErr);
}

export function listenTreeData(treeId, handlers) {
  const unsubs = [];
  const membersCol = fsMod.collection(db, 'trees', treeId, 'members');
  unsubs.push(fsMod.onSnapshot(membersCol, (snap) => {
    handlers.onMembers(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
  }, handlers.onError));

  const newsCol = fsMod.query(
    fsMod.collection(db, 'trees', treeId, 'news'),
    fsMod.orderBy('createdAt', 'desc')
  );
  unsubs.push(fsMod.onSnapshot(newsCol, (snap) => {
    handlers.onNews(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
  }, handlers.onError));

  const colabsCol = fsMod.collection(db, 'trees', treeId, 'collaborators');
  unsubs.push(fsMod.onSnapshot(colabsCol, (snap) => {
    handlers.onCollaborators(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
  }, handlers.onError));

  const changesCol = fsMod.query(
    fsMod.collection(db, 'trees', treeId, 'changes'),
    fsMod.orderBy('createdAt', 'desc')
  );
  unsubs.push(fsMod.onSnapshot(changesCol, (snap) => {
    handlers.onChanges(snap.docs.map((d) => ({ id: d.id, ...d.data() })));
  }, handlers.onError));

  return () => unsubs.forEach((u) => u && u());
}

export function listenOwnerInvites(uid, treeId, cb) {
  const q = fsMod.query(
    fsMod.collection(db, 'invites'),
    fsMod.where('ownerId', '==', uid)
  );
  return fsMod.onSnapshot(q, (snap) => {
    const all = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    cb(treeId ? all.filter((i) => i.treeId === treeId) : all);
  }, () => cb([]));
}

export async function createTree({ uid, displayName, email, name, description, rootName, rootGender }) {
  const treeRef = fsMod.doc(fsMod.collection(db, 'trees'));
  const rootRef = rootName?.trim()
    ? fsMod.doc(fsMod.collection(db, 'trees', treeRef.id, 'members'))
    : null;

  const batch = fsMod.writeBatch(db);
  const treeData = {
    ownerId: uid,
    name: name.trim().slice(0, 80),
    description: (description || '').trim().slice(0, 300),
    memberUids: [uid],
    editorUids: [uid],
    memberCount: rootRef ? 1 : 0,
    generationCount: rootRef ? 1 : 0,
    createdAt: fsMod.serverTimestamp(),
    updatedAt: fsMod.serverTimestamp(),
  };
  if (rootRef) treeData.rootMemberId = rootRef.id;
  batch.set(treeRef, treeData);

  if (rootRef) {
    batch.set(rootRef, {
      treeId: treeRef.id,
      createdBy: uid,
      name: rootName.trim().slice(0, 80),
      fullName: rootName.trim().slice(0, 160),
      gender: rootGender === 'FEMALE' ? 'FEMALE' : 'MALE',
      alive: true,
      generation: 0,
      spouseIds: [],
      linkedUserId: uid,
      sortOrder: 0,
      createdAt: fsMod.serverTimestamp(),
      updatedAt: fsMod.serverTimestamp(),
    });
  }

  batch.set(fsMod.doc(db, 'trees', treeRef.id, 'collaborators', uid), {
    treeId: treeRef.id,
    userId: uid,
    displayName: (displayName || 'المالك').slice(0, 80),
    email: (email || '').slice(0, 120),
    role: 'owner',
    ...(rootRef ? { linkedMemberId: rootRef.id, linkedMemberName: rootName.trim().slice(0, 80) } : {}),
    joinedAt: fsMod.serverTimestamp(),
    updatedAt: fsMod.serverTimestamp(),
  });

  await batch.commit();
  await updateUserProfile(uid, {
    defaultTreeId: treeRef.id,
    ...(rootRef ? { selfMemberId: rootRef.id } : {}),
  });
  return treeRef.id;
}

export async function deleteTree(treeId) {
  await fsMod.deleteDoc(fsMod.doc(db, 'trees', treeId));
}

export async function updateTreeCounters(treeId, members, rootMemberId = null) {
  const gens = members.length
    ? new Set(members.map((m) => Number(m.generation || 0))).size
    : 0;
  const payload = {
    memberCount: members.length,
    generationCount: gens,
    updatedAt: fsMod.serverTimestamp(),
  };
  if (rootMemberId) payload.rootMemberId = rootMemberId;
  await fsMod.updateDoc(fsMod.doc(db, 'trees', treeId), payload);
}

export async function logChange(treeId, actor, entry) {
  const ref = fsMod.doc(fsMod.collection(db, 'trees', treeId, 'changes'));
  const data = {
    treeId,
    actorId: actor.uid,
    actorName: (actor.displayName || 'مشارك').slice(0, 80),
    changeType: entry.changeType || 'EDIT',
    summary: String(entry.summary || 'تعديل').slice(0, 200),
    createdAt: fsMod.serverTimestamp(),
  };
  if (entry.targetMemberId) data.targetMemberId = entry.targetMemberId;
  if (entry.targetMemberName) data.targetMemberName = String(entry.targetMemberName).slice(0, 80);
  if (entry.diffLabel) data.diffLabel = String(entry.diffLabel).slice(0, 160);
  if (entry.undoField) data.undoField = String(entry.undoField).slice(0, 40);
  if (entry.undoValue !== undefined && entry.undoValue !== null) data.undoValue = String(entry.undoValue).slice(0, 128);
  await fsMod.setDoc(ref, data);
}

function cleanMemberFields(raw) {
  const out = {};
  const strFields = [
    ['fullName', 160], ['fatherId', 128], ['motherId', 128], ['birthDate', 40],
    ['deathDate', 40], ['birthCity', 80], ['branchName', 80], ['phone', 30],
    ['notes', 500], ['linkedUserId', 128],
  ];
  for (const [k, max] of strFields) {
    if (k in raw && raw[k] !== undefined && raw[k] !== null && String(raw[k]).trim() !== '') {
      out[k] = String(raw[k]).trim().slice(0, max);
    } else if (k in raw && raw[k] === '') {
      out[k] = '';
    }
  }
  if ('sortOrder' in raw && Number.isFinite(Number(raw.sortOrder))) {
    out.sortOrder = Math.max(-100000, Math.min(100000, Math.round(Number(raw.sortOrder))));
  }
  return out;
}

export async function addMember(treeId, actor, memberData, allMembers) {
  const ref = fsMod.doc(fsMod.collection(db, 'trees', treeId, 'members'));
  const payload = {
    treeId,
    createdBy: actor.uid,
    name: String(memberData.name || '').trim().slice(0, 80),
    gender: memberData.gender === 'FEMALE' ? 'FEMALE' : 'MALE',
    alive: memberData.alive !== false,
    generation: Math.max(0, Math.min(200, Math.round(Number(memberData.generation || 0)))),
    spouseIds: Array.isArray(memberData.spouseIds) ? memberData.spouseIds.slice(0, 10) : [],
    ...cleanMemberFields(memberData),
    createdAt: fsMod.serverTimestamp(),
    updatedAt: fsMod.serverTimestamp(),
  };
  await fsMod.setDoc(ref, payload);

  // Bidirectional spouse link if requested
  if (memberData.linkSpouseId) {
    const spRef = fsMod.doc(db, 'trees', treeId, 'members', memberData.linkSpouseId);
    const sp = allMembers.find((m) => m.id === memberData.linkSpouseId);
    if (sp) {
      const next = Array.from(new Set([...(sp.spouseIds || []), ref.id])).slice(0, 10);
      await fsMod.updateDoc(spRef, { spouseIds: next, updatedAt: fsMod.serverTimestamp() });
    }
  }

  // If added as father/mother of an existing child, update child's fatherId/motherId
  if (memberData.asFatherOfId) {
    await fsMod.updateDoc(fsMod.doc(db, 'trees', treeId, 'members', memberData.asFatherOfId), {
      fatherId: ref.id,
      updatedAt: fsMod.serverTimestamp(),
    });
  }
  if (memberData.asMotherOfId) {
    await fsMod.updateDoc(fsMod.doc(db, 'trees', treeId, 'members', memberData.asMotherOfId), {
      motherId: ref.id,
      updatedAt: fsMod.serverTimestamp(),
    });
  }

  await updateTreeCounters(treeId, [...allMembers, { id: ref.id, ...payload }]);
  await logChange(treeId, actor, {
    changeType: 'ADD',
    summary: `إضافة ${payload.name}`,
    targetMemberId: ref.id,
    targetMemberName: payload.name,
  });
  return ref.id;
}

export async function updateMember(treeId, actor, memberId, updates, previous) {
  const ref = fsMod.doc(db, 'trees', treeId, 'members', memberId);
  const body = { updatedAt: fsMod.serverTimestamp() };
  if ('name' in updates) body.name = String(updates.name).trim().slice(0, 80);
  if ('gender' in updates) body.gender = updates.gender === 'FEMALE' ? 'FEMALE' : 'MALE';
  if ('alive' in updates) body.alive = Boolean(updates.alive);
  if ('generation' in updates) body.generation = Math.max(0, Math.min(200, Math.round(Number(updates.generation))));
  if ('spouseIds' in updates) body.spouseIds = Array.isArray(updates.spouseIds) ? updates.spouseIds.slice(0, 10) : [];
  Object.assign(body, cleanMemberFields(updates));

  await fsMod.updateDoc(ref, body);

  const undoField = previous && updates.name && updates.name !== previous.name ? 'name' : '';
  await logChange(treeId, actor, {
    changeType: 'EDIT',
    summary: `تعديل بيانات ${body.name || previous?.name || ''}`.trim(),
    targetMemberId: memberId,
    targetMemberName: body.name || previous?.name || '',
    undoField: undoField || undefined,
    undoValue: undoField ? previous.name : undefined,
  });
}

export async function deleteMember(treeId, actor, member, allMembers) {
  const ref = fsMod.doc(db, 'trees', treeId, 'members', member.id);
  await fsMod.deleteDoc(ref);
  // Clean up references on spouses and children
  for (const m of allMembers) {
    if (m.id === member.id) continue;
    const patch = {};
    if (m.fatherId === member.id) patch.fatherId = '';
    if (m.motherId === member.id) patch.motherId = '';
    if (Array.isArray(m.spouseIds) && m.spouseIds.includes(member.id)) {
      patch.spouseIds = m.spouseIds.filter((s) => s !== member.id);
    }
    if (Object.keys(patch).length) {
      await fsMod.updateDoc(fsMod.doc(db, 'trees', treeId, 'members', m.id), {
        ...patch,
        updatedAt: fsMod.serverTimestamp(),
      }).catch(() => {});
    }
  }
  await updateTreeCounters(treeId, allMembers.filter((m) => m.id !== member.id));
  await logChange(treeId, actor, {
    changeType: 'DELETE',
    summary: `حذف ${member.name}`,
    targetMemberId: member.id,
    targetMemberName: member.name,
  });
}

export async function undoChange(treeId, change) {
  if (!change.undoField || !change.targetMemberId) return false;
  await fsMod.updateDoc(fsMod.doc(db, 'trees', treeId, 'members', change.targetMemberId), {
    [change.undoField]: change.undoValue,
    updatedAt: fsMod.serverTimestamp(),
  });
  await fsMod.updateDoc(fsMod.doc(db, 'trees', treeId, 'changes', change.id), {
    undone: true,
  });
  return true;
}

export async function createNews(treeId, actor, post) {
  const ref = fsMod.doc(fsMod.collection(db, 'trees', treeId, 'news'));
  const data = {
    treeId,
    authorId: actor.uid,
    authorName: (actor.displayName || 'مشارك').slice(0, 80),
    category: post.category || 'GENERAL',
    title: String(post.title || '').trim().slice(0, 120),
    body: String(post.body || '').trim().slice(0, 1000),
    audience: 'all',
    createdAt: fsMod.serverTimestamp(),
    updatedAt: fsMod.serverTimestamp(),
  };
  if (post.memberName) data.memberName = String(post.memberName).trim().slice(0, 80);
  if (post.eventDate) data.eventDate = String(post.eventDate).trim().slice(0, 40);
  if (post.locationUrl) data.locationUrl = String(post.locationUrl).trim().slice(0, 500);
  if (post.photoBase64 && post.photoBase64.length <= 180000) data.photoBase64 = post.photoBase64;
  await fsMod.setDoc(ref, data);
}

export async function deleteNews(treeId, newsId) {
  await fsMod.deleteDoc(fsMod.doc(db, 'trees', treeId, 'news', newsId));
}

export async function createInvite({ tree, ownerUid, role, maxUses = 25, targetMember }) {
  const code = generateInviteCode();
  const data = {
    treeId: tree.id,
    treeName: String(tree.name || 'شجرة').slice(0, 80),
    ownerId: ownerUid,
    role: role === 'editor' ? 'editor' : 'viewer',
    active: true,
    usesCount: 0,
    maxUses: Math.max(1, Math.min(1000, Number(maxUses || 25))),
    createdAt: fsMod.serverTimestamp(),
    updatedAt: fsMod.serverTimestamp(),
  };
  if (targetMember) {
    data.targetMemberId = targetMember.id;
    data.targetMemberName = String(targetMember.name || '').slice(0, 80);
  }
  await fsMod.setDoc(fsMod.doc(db, 'invites', code), data);
  return { id: code, ...data };
}

export async function toggleInviteActive(code, active) {
  await fsMod.updateDoc(fsMod.doc(db, 'invites', code), {
    active: Boolean(active),
    updatedAt: fsMod.serverTimestamp(),
  });
}

export async function deleteInvite(code) {
  await fsMod.deleteDoc(fsMod.doc(db, 'invites', code));
}

export async function joinTreeByInvite({ codeRaw, user, displayName }) {
  const code = sanitizeId(codeRaw.toUpperCase());
  if (!code) throw new Error('أدخل رمز دعوة صحيح');
  const inviteRef = fsMod.doc(db, 'invites', code);
  const inviteSnap = await fsMod.getDoc(inviteRef);
  if (!inviteSnap.exists()) throw new Error('رمز الدعوة غير موجود');
  const invite = inviteSnap.data();
  if (!invite.active || invite.usesCount >= invite.maxUses) {
    throw new Error('رمز الدعوة منتهي أو تم استنفاد استخداماته');
  }

  const treeRef = fsMod.doc(db, 'trees', invite.treeId);
  const treeSnap = await fsMod.getDoc(treeRef);
  if (!treeSnap.exists()) throw new Error('الشجرة المرتبطة بالدعوة غير موجودة');
  const tree = treeSnap.data();

  if (!Array.isArray(tree.memberUids) || !tree.memberUids.includes(user.uid)) {
    const nextMembers = [...(tree.memberUids || []), user.uid];
    const nextEditors = invite.role === 'editor'
      ? Array.from(new Set([...(tree.editorUids || []), user.uid]))
      : (tree.editorUids || []);

    await fsMod.updateDoc(treeRef, {
      memberUids: nextMembers,
      editorUids: nextEditors,
      lastInviteCode: code,
      updatedAt: fsMod.serverTimestamp(),
    });
    await fsMod.updateDoc(inviteRef, {
      usesCount: Number(invite.usesCount || 0) + 1,
      updatedAt: fsMod.serverTimestamp(),
    });
  }

  await fsMod.setDoc(fsMod.doc(db, 'trees', invite.treeId, 'collaborators', user.uid), {
    treeId: invite.treeId,
    userId: user.uid,
    displayName: (displayName || user.displayName || 'مشارك').slice(0, 80),
    email: (user.email || '').slice(0, 120),
    role: invite.role === 'editor' ? 'editor' : 'viewer',
    ...(invite.targetMemberId ? {
      linkedMemberId: invite.targetMemberId,
      linkedMemberName: (invite.targetMemberName || '').slice(0, 80),
    } : {}),
    joinedAt: fsMod.serverTimestamp(),
    updatedAt: fsMod.serverTimestamp(),
  }, { merge: true });

  await updateUserProfile(user.uid, {
    defaultTreeId: invite.treeId,
    ...(invite.targetMemberId ? { selfMemberId: invite.targetMemberId } : {}),
  });

  return invite.treeId;
}

export async function updateCollaboratorRole(tree, collaborator, newRole, actor) {
  const nextEditors = newRole === 'editor'
    ? Array.from(new Set([...(tree.editorUids || []), collaborator.userId]))
    : (tree.editorUids || []).filter((u) => u !== collaborator.userId);
  await fsMod.updateDoc(fsMod.doc(db, 'trees', tree.id), {
    editorUids: nextEditors,
    updatedAt: fsMod.serverTimestamp(),
  });
  await fsMod.updateDoc(fsMod.doc(db, 'trees', tree.id, 'collaborators', collaborator.userId), {
    role: newRole,
    updatedAt: fsMod.serverTimestamp(),
  });
  await logChange(tree.id, actor, {
    changeType: 'ROLE',
    summary: `تغيير صلاحية ${collaborator.displayName} إلى ${newRole === 'editor' ? 'مشرف' : 'مشاهد'}`,
  });
}

export async function removeCollaborator(tree, collaborator) {
  const nextMembers = (tree.memberUids || []).filter((u) => u !== collaborator.userId);
  const nextEditors = (tree.editorUids || []).filter((u) => u !== collaborator.userId);
  await fsMod.updateDoc(fsMod.doc(db, 'trees', tree.id), {
    memberUids: nextMembers,
    editorUids: nextEditors,
    updatedAt: fsMod.serverTimestamp(),
  });
  await fsMod.deleteDoc(fsMod.doc(db, 'trees', tree.id, 'collaborators', collaborator.userId));
}

export async function backupTreeTimestamp(treeId) {
  await fsMod.updateDoc(fsMod.doc(db, 'trees', treeId), {
    lastBackupAt: fsMod.serverTimestamp(),
    updatedAt: fsMod.serverTimestamp(),
  });
}

export function exportTreeAsJson(tree, members, news) {
  const payload = {
    exportedAt: new Date().toISOString(),
    app: 'شجرة (Shajara Web)',
    tree: { id: tree.id, name: tree.name, description: tree.description || '' },
    members: members.map(({ createdAt, updatedAt, ...rest }) => rest),
    news: news.map(({ createdAt, updatedAt, ...rest }) => rest),
  };
  const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = `shajara-${sanitizeId(tree.id) || 'backup'}.json`;
  a.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
