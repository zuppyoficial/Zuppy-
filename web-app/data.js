/* ==========================================================================
   ZUPPY WEB — Camada Firebase Authentication & Cloud Firestore (v11 modular)
   Conecta-se ao MESMO banco de dados do aplicativo Android e segue 100%
   das regras de segurança definidas em firestore.rules.
   ========================================================================== */

import { initializeApp } from "https://www.gstatic.com/firebasejs/11.6.1/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signInWithRedirect,
  getRedirectResult,
  signOut,
  onAuthStateChanged
} from "https://www.gstatic.com/firebasejs/11.6.1/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  getDoc,
  getDocs,
  setDoc,
  addDoc,
  updateDoc,
  deleteDoc,
  query,
  where,
  onSnapshot,
  writeBatch,
  serverTimestamp,
  increment,
  arrayUnion,
  arrayRemove,
  deleteField,
  FieldPath,
  Timestamp
} from "https://www.gstatic.com/firebasejs/11.6.1/firebase-firestore.js";

import { FIREBASE_CONFIG, FIRESTORE_DATABASE_ID } from "./firebase-config.js";
import {
  acceptanceDocId,
  deterministicChatId,
  deterministicFollowId,
  extractHashtags,
  normalizeHandle,
  toDate
} from "./utils.js";

const firebaseApp = initializeApp(FIREBASE_CONFIG);
export const auth = getAuth(firebaseApp);
export const db = getFirestore(firebaseApp, FIRESTORE_DATABASE_ID);

const googleProvider = new GoogleAuthProvider();
googleProvider.setCustomParameters({ prompt: "select_account" });

export function observeAuth(callback) {
  return onAuthStateChanged(auth, callback);
}

export async function consumeRedirectAuth() {
  try {
    await getRedirectResult(auth);
  } catch (err) {
    console.warn("Redirect auth result:", err?.message || err);
  }
}

export async function signInWithGoogle(loginHint = "") {
  const provider = new GoogleAuthProvider();
  const params = { prompt: "select_account" };
  if (loginHint && String(loginHint).trim()) {
    params.login_hint = String(loginHint).trim();
  }
  provider.setCustomParameters(params);
  try {
    return await signInWithPopup(auth, provider);
  } catch (err) {
    if (err?.code === "auth/popup-blocked") {
      await signInWithRedirect(auth, provider);
      return null;
    }
    throw err;
  }
}

export function logoutUser() {
  return signOut(auth);
}

function sortByDateDesc(list, field = "createdAt") {
  return [...list].sort((a, b) => {
    const da = toDate(a[field])?.getTime() || 0;
    const dbTime = toDate(b[field])?.getTime() || 0;
    return dbTime - da;
  });
}

function sortByDateAsc(list, field = "createdAt") {
  return [...list].sort((a, b) => {
    const da = toDate(a[field])?.getTime() || 0;
    const dbTime = toDate(b[field])?.getTime() || 0;
    return da - dbTime;
  });
}

function mapDocs(snap) {
  return snap.docs.map((d) => ({ id: d.id, ...d.data() }));
}

export async function setUserOnlineStatus(uid, online) {
  if (!uid || auth.currentUser?.uid !== uid) return;
  try {
    await updateDoc(doc(db, "users", uid), {
      online: Boolean(online),
      lastSeenAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
  } catch {
    // Presence updates are best-effort
  }
}

export async function ensureUserProfile(firebaseUser) {
  const uid = firebaseUser.uid;
  const userRef = doc(db, "users", uid);
  const existing = await getDoc(userRef);

  if (existing.exists()) {
    await updateDoc(userRef, {
      online: true,
      lastSeenAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }).catch(() => {});
    return { id: existing.id, ...existing.data() };
  }

  const rawName = (firebaseUser.displayName || "Usuário Zuppy").trim().slice(0, 60);
  const baseHandle = normalizeHandle(
    (firebaseUser.email || rawName).split("@")[0],
    `zuppy${uid.slice(0, 5)}`
  );

  const profilePayload = {
    uid,
    displayName: rawName.length >= 1 ? rawName : "Usuário Zuppy",
    handle: baseHandle.length >= 2 ? baseHandle : `z_${uid.slice(0, 6)}`,
    bio: "Novo no Zuppy Web!",
    avatarKey: "mascot",
    coverKey: "cover",
    privateAccount: false,
    verified: false,
    badgeType: "NONE",
    online: true,
    lastSeenAt: serverTimestamp(),
    suspended: false,
    banned: false,
    followersCount: 0,
    followingCount: 0,
    postsCount: 0,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  };

  await setDoc(userRef, profilePayload);

  // Grava informações privadas iniciais (isoladas ao dono)
  await setDoc(doc(db, "users", uid, "private", "info"), {
    email: String(firebaseUser.email || "").trim().toLowerCase().slice(0, 120),
    blockedUserIds: [],
    restrictedUserIds: [],
    savedPostIds: [],
    updatedAt: serverTimestamp()
  }).catch(() => {});

  return { id: uid, ...profilePayload };
}

export function observeLegalDocuments(onUpdate) {
  return onSnapshot(
    collection(db, "legalDocuments"),
    (snap) => {
      const map = {};
      snap.docs.forEach((d) => {
        const data = d.data();
        map[data.docId || d.id] = { id: d.id, ...data };
      });
      onUpdate(map);
    },
    (err) => console.warn("legalDocuments listener:", err?.message || err)
  );
}

export function observeUserAcceptances(uid, onUpdate) {
  const q = query(collection(db, "legalAcceptances"), where("userId", "==", uid));
  return onSnapshot(
    q,
    (snap) => onUpdate(mapDocs(snap)),
    (err) => console.warn("legalAcceptances listener:", err?.message || err)
  );
}

/* Mesmo padrão seguro do app Android: consulta os IDs já existentes
   antes do lote para nunca tentar sobrescrever documentos imutáveis. */
export async function recordLegalAcceptances({
  user,
  termsDoc,
  privacyDoc,
  optionalGranted,
  optionalDocVersion
}) {
  const uid = user.uid;
  const email = String(user.email || "").trim().toLowerCase().slice(0, 120);
  const userName = String(user.displayName || "Usuário Zuppy").trim().slice(0, 80) || "Usuário Zuppy";

  const candidates = [];
  if (termsDoc) {
    const versionNumber = Math.max(1, Number(termsDoc.versionNumber || 1));
    candidates.push([
      acceptanceDocId(termsDoc.docId || "terms_of_use", uid, "REQUIRED_TERMS", versionNumber),
      {
        userId: uid,
        userEmail: email,
        userName,
        docId: termsDoc.docId || "terms_of_use",
        version: String(termsDoc.version || "1.0").slice(0, 20),
        versionNumber,
        kind: "REQUIRED_TERMS",
        optionalConsentGranted: false,
        acceptedAt: serverTimestamp()
      }
    ]);
  }
  if (privacyDoc) {
    const versionNumber = Math.max(1, Number(privacyDoc.versionNumber || 1));
    candidates.push([
      acceptanceDocId(privacyDoc.docId || "privacy_policy", uid, "PRIVACY_ACKNOWLEDGMENT", versionNumber),
      {
        userId: uid,
        userEmail: email,
        userName,
        docId: privacyDoc.docId || "privacy_policy",
        version: String(privacyDoc.version || "1.0").slice(0, 20),
        versionNumber,
        kind: "PRIVACY_ACKNOWLEDGMENT",
        optionalConsentGranted: false,
        acceptedAt: serverTimestamp()
      }
    ]);
  }
  if (optionalGranted && optionalDocVersion) {
    const versionNumber = Math.max(1, Number(optionalDocVersion.versionNumber || 1));
    candidates.push([
      acceptanceDocId(optionalDocVersion.docId || "privacy_policy", uid, "OPTIONAL_COMMUNICATIONS", versionNumber),
      {
        userId: uid,
        userEmail: email,
        userName,
        docId: optionalDocVersion.docId || "privacy_policy",
        version: String(optionalDocVersion.version || "1.0").slice(0, 20),
        versionNumber,
        kind: "OPTIONAL_COMMUNICATIONS",
        optionalConsentGranted: true,
        acceptedAt: serverTimestamp()
      }
    ]);
  }

  if (!candidates.length) return;

  const existingSnap = await getDocs(
    query(collection(db, "legalAcceptances"), where("userId", "==", uid))
  );
  const existingIds = new Set(existingSnap.docs.map((d) => d.id));
  const seen = new Set();
  const toWrite = candidates.filter(([id]) => {
    if (existingIds.has(id) || seen.has(id)) return false;
    seen.add(id);
    return true;
  });

  if (!toWrite.length) return;

  const batch = writeBatch(db);
  toWrite.forEach(([id, payload]) => {
    batch.set(doc(db, "legalAcceptances", id), payload);
  });
  await batch.commit();
}

export function observeUsers(onUpdate) {
  return onSnapshot(
    collection(db, "users"),
    (snap) => onUpdate(mapDocs(snap).map((u) => ({ ...u, uid: u.uid || u.id }))),
    (err) => console.warn("users listener:", err?.message || err)
  );
}

export function observePosts(onUpdate) {
  const q = query(collection(db, "posts"), where("hidden", "==", false));
  return onSnapshot(
    q,
    (snap) => onUpdate(sortByDateDesc(mapDocs(snap))),
    (err) => console.warn("posts listener:", err?.message || err)
  );
}

export function observeStories(onUpdate) {
  return onSnapshot(
    collection(db, "stories"),
    (snap) => {
      const nowMs = Date.now();
      const active = mapDocs(snap).filter((s) => {
        if (s.permanentHighlight) return true;
        const exp = toDate(s.expiresAt)?.getTime() || 0;
        return exp > nowMs;
      });
      onUpdate(sortByDateDesc(active));
    },
    (err) => console.warn("stories listener:", err?.message || err)
  );
}

export function observeReels(onUpdate) {
  return onSnapshot(
    collection(db, "reels"),
    (snap) => onUpdate(sortByDateDesc(mapDocs(snap))),
    (err) => console.warn("reels listener:", err?.message || err)
  );
}

export function observeFollows(onUpdate) {
  return onSnapshot(
    collection(db, "follows"),
    (snap) => onUpdate(mapDocs(snap)),
    (err) => console.warn("follows listener:", err?.message || err)
  );
}

export function observeChats(uid, onUpdate) {
  const q = query(collection(db, "chats"), where("participantIds", "array-contains", uid));
  return onSnapshot(
    q,
    (snap) => onUpdate(sortByDateDesc(mapDocs(snap), "updatedAt")),
    (err) => console.warn("chats listener:", err?.message || err)
  );
}

export function observeChatMessages(chatId, uid, onUpdate) {
  const q = query(
    collection(db, "chats", chatId, "messages"),
    where("participantIds", "array-contains", uid)
  );
  return onSnapshot(
    q,
    (snap) => onUpdate(sortByDateAsc(mapDocs(snap), "createdAt")),
    (err) => console.warn("messages listener:", err?.message || err)
  );
}

export function observeNotifications(uid, onUpdate) {
  const q = query(collection(db, "notifications"), where("recipientId", "==", uid));
  return onSnapshot(
    q,
    (snap) => onUpdate(sortByDateDesc(mapDocs(snap))),
    (err) => console.warn("notifications listener:", err?.message || err)
  );
}

export function observePostComments(postId, onUpdate) {
  return onSnapshot(
    collection(db, "posts", postId, "comments"),
    (snap) => onUpdate(sortByDateAsc(mapDocs(snap))),
    (err) => console.warn("comments listener:", err?.message || err)
  );
}

export function observeReelComments(reelId, onUpdate) {
  return onSnapshot(
    collection(db, "reels", reelId, "comments"),
    (snap) => onUpdate(sortByDateAsc(mapDocs(snap))),
    (err) => console.warn("reel comments listener:", err?.message || err)
  );
}

export async function isPostLikedBy(postId, uid) {
  const snap = await getDoc(doc(db, "posts", postId, "likes", uid));
  return snap.exists();
}

export async function isReelLikedBy(reelId, uid) {
  const snap = await getDoc(doc(db, "reels", reelId, "likes", uid));
  return snap.exists();
}

export async function createPost({ author, caption, location, mediaKeys, pollQuestion = "", pollOptions = [] }) {
  const cleanCaption = String(caption || "").trim().slice(0, 1000);
  const safeMedia = (Array.isArray(mediaKeys) ? mediaKeys : [])
    .filter(Boolean)
    .slice(0, 5);
  const finalMedia = safeMedia.length ? safeMedia : ["rooftop"];
  const cleanPollQ = String(pollQuestion || "").trim().slice(0, 160);
  const cleanPollOpts = (Array.isArray(pollOptions) ? pollOptions : [])
    .map((o) => String(o || "").trim().slice(0, 60))
    .filter(Boolean)
    .slice(0, 4);
  const hasValidPoll = cleanPollQ.length >= 3 && cleanPollOpts.length >= 2;
  const payload = {
    authorId: author.uid,
    authorName: String(author.displayName || "Usuário Zuppy").slice(0, 60),
    authorHandle: String(author.handle || "zuppy").slice(0, 30),
    authorAvatarKey: String(author.avatarKey || "mascot").slice(0, 500),
    caption: cleanCaption,
    hashtags: extractHashtags(cleanCaption),
    taggedUsers: [],
    location: String(location || "").trim().slice(0, 80),
    mediaKeys: finalMedia,
    mediaType: finalMedia.length > 1 ? "CAROUSEL" : "PHOTO",
    likesCount: 0,
    commentsCount: 0,
    sharesCount: 0,
    hidden: false,
    pinned: false,
    pollQuestion: hasValidPoll ? cleanPollQ : "",
    pollOptions: hasValidPoll ? cleanPollOpts : [],
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  };

  await addDoc(collection(db, "posts"), payload);
  await updateDoc(doc(db, "users", author.uid), {
    postsCount: increment(1),
    updatedAt: serverTimestamp()
  }).catch(() => {});
}

export async function togglePostPinned(postId, pinned) {
  await updateDoc(doc(db, "posts", postId), {
    pinned: Boolean(pinned),
    updatedAt: serverTimestamp()
  });
}

export async function setPostPromoted(postId, promoted, label = "Destaque", durationHours = 72) {
  if (promoted) {
    const hours = Math.min(720, Math.max(1, Number(durationHours || 72)));
    const until = Timestamp.fromDate(new Date(Date.now() + hours * 3600 * 1000));
    await updateDoc(doc(db, "posts", postId), {
      promoted: true,
      promotedLabel: String(label || "Destaque").trim().slice(0, 30),
      promotedUntil: until,
      updatedAt: serverTimestamp()
    });
  } else {
    await updateDoc(doc(db, "posts", postId), {
      promoted: false,
      promotedLabel: "",
      promotedUntil: null,
      updatedAt: serverTimestamp()
    });
  }
}

export async function incrementPromoViews(postId) {
  if (!postId) return;
  await updateDoc(doc(db, "posts", postId), {
    promoViewsCount: increment(1),
    updatedAt: serverTimestamp()
  }).catch(() => {});
}

export async function incrementPromoClicks(postId) {
  if (!postId) return;
  await updateDoc(doc(db, "posts", postId), {
    promoClicksCount: increment(1),
    updatedAt: serverTimestamp()
  }).catch(() => {});
}

export async function toggleStoryHighlight(storyId, title, permanent) {
  if (!storyId) return;
  await updateDoc(doc(db, "stories", storyId), {
    highlightTitle: String(title || "").trim().slice(0, 40),
    permanentHighlight: Boolean(permanent)
  });
}

export function observePollVotes(postId, onUpdate) {
  return onSnapshot(
    collection(db, "posts", postId, "pollVotes"),
    (snap) => onUpdate(mapDocs(snap)),
    () => onUpdate([])
  );
}

export async function voteOnPoll(postId, uid, optionIndex) {
  const safeIdx = Math.max(0, Math.min(3, Number(optionIndex || 0)));
  await setDoc(doc(db, "posts", postId, "pollVotes", uid), {
    userId: uid,
    optionIndex: safeIdx,
    createdAt: serverTimestamp()
  });
}

export function observeAnnouncements(onUpdate) {
  return onSnapshot(
    collection(db, "announcements"),
    (snap) => {
      const list = sortByDateDesc(mapDocs(snap).filter((a) => a.active !== false));
      onUpdate(list);
    },
    () => onUpdate([])
  );
}

export async function deletePost(post) {
  await deleteDoc(doc(db, "posts", post.id));
  await updateDoc(doc(db, "users", post.authorId), {
    postsCount: increment(-1),
    updatedAt: serverTimestamp()
  }).catch(() => {});
}

export async function togglePostLike(post, actor) {
  const likeRef = doc(db, "posts", post.id, "likes", actor.uid);
  const snap = await getDoc(likeRef);
  const postRef = doc(db, "posts", post.id);
  if (snap.exists()) {
    await deleteDoc(likeRef);
    await updateDoc(postRef, {
      likesCount: Math.max(0, Number(post.likesCount || 0) - 1),
      updatedAt: serverTimestamp()
    });
    return false;
  }
  await setDoc(likeRef, { userId: actor.uid, createdAt: serverTimestamp() });
  await updateDoc(postRef, {
    likesCount: Math.max(0, Number(post.likesCount || 0)) + 1,
    updatedAt: serverTimestamp()
  });
  if (post.authorId !== actor.uid) {
    await createNotification({
      recipientId: post.authorId,
      actor,
      type: "LIKE",
      message: `${actor.displayName} curtiu sua publicação`,
      targetId: post.id
    });
  }
  return true;
}

export async function addPostComment(post, actor, text) {
  const clean = String(text || "").trim().slice(0, 500);
  if (!clean) throw new Error("Escreva um comentário.");
  await addDoc(collection(db, "posts", post.id, "comments"), {
    authorId: actor.uid,
    authorName: String(actor.displayName || "Usuário Zuppy").slice(0, 60),
    authorHandle: String(actor.handle || "zuppy").slice(0, 30),
    authorAvatarKey: String(actor.avatarKey || "mascot").slice(0, 500),
    text: clean,
    createdAt: serverTimestamp()
  });
  await updateDoc(doc(db, "posts", post.id), {
    commentsCount: Math.max(0, Number(post.commentsCount || 0)) + 1,
    updatedAt: serverTimestamp()
  });
  if (post.authorId !== actor.uid) {
    await createNotification({
      recipientId: post.authorId,
      actor,
      type: "COMMENT",
      message: `${actor.displayName} comentou na sua publicação`,
      targetId: post.id
    });
  }
}

export const COMMENT_REACTION_EMOJIS = ["❤️", "😂", "👏", "🔥", "😮", "😢"];

export async function togglePostCommentLike(postId, comment, uid) {
  const ref = doc(db, "posts", postId, "comments", comment.id);
  const liked = Boolean(comment.likeUsers && comment.likeUsers[uid]);
  await updateDoc(ref, new FieldPath("likeUsers", uid), liked ? deleteField() : true);
}

export async function togglePostCommentReaction(postId, comment, uid, emoji) {
  if (!COMMENT_REACTION_EMOJIS.includes(emoji)) return;
  const ref = doc(db, "posts", postId, "comments", comment.id);
  const current = comment.reactionUsers && comment.reactionUsers[uid];
  await updateDoc(ref, new FieldPath("reactionUsers", uid), current === emoji ? deleteField() : emoji);
}

export async function sharePostToUser(post, sender, targetUser, note = "") {
  const chat = await getOrCreateChat(sender, targetUser);
  const targetUid = targetUser.uid;
  const authorTag = post.authorHandle ? `@${post.authorHandle}` : post.authorName || "Zuppy";
  const cleanNote = String(note || "").trim().slice(0, 240);
  await sendChatMessage(chat, sender, targetUid, cleanNote, {
    messageType: "POST_SHARE",
    mediaKey: (post.mediaKeys && post.mediaKeys[0]) || "",
    sharedPostId: post.id,
    sharedPostAuthor: authorTag,
    sharedPostCaption: String(post.caption || "").trim().slice(0, 240)
  });
  await updateDoc(doc(db, "posts", post.id), {
    sharesCount: increment(1),
    updatedAt: serverTimestamp()
  }).catch(() => {});
}

export async function deletePostComment(post, commentId) {
  await deleteDoc(doc(db, "posts", post.id, "comments", commentId));
  await updateDoc(doc(db, "posts", post.id), {
    commentsCount: Math.max(0, Number(post.commentsCount || 0) - 1),
    updatedAt: serverTimestamp()
  }).catch(() => {});
}

export async function createStory({ author, mediaKey, caption, highlightTitle }) {
  const expires = Timestamp.fromDate(new Date(Date.now() + 24 * 60 * 60 * 1000));
  const cleanHighlight = String(highlightTitle || "").trim().slice(0, 40);
  await addDoc(collection(db, "stories"), {
    authorId: author.uid,
    authorName: String(author.displayName || "Usuário Zuppy").slice(0, 60),
    authorHandle: String(author.handle || "zuppy").slice(0, 30),
    authorAvatarKey: String(author.avatarKey || "mascot").slice(0, 500),
    mediaKey: String(mediaKey || "rooftop").slice(0, 500),
    caption: String(caption || "").trim().slice(0, 240),
    highlightTitle: cleanHighlight,
    permanentHighlight: Boolean(cleanHighlight),
    viewsCount: 0,
    expiresAt: expires,
    createdAt: serverTimestamp()
  });
}

export async function replyToStory({ story, actor, targetUser, text = "", reactionEmoji = "" }) {
  if (!story || !actor || story.authorId === actor.uid) return;
  const emoji = String(reactionEmoji || "").trim().slice(0, 16);
  const cleanText = String(text || "").trim().slice(0, 400);
  if (!emoji && !cleanText) return;

  if (emoji) {
    await setDoc(doc(db, "stories", story.id, "views", actor.uid), {
      userId: actor.uid,
      viewerName: String(actor.displayName || "Usuário Zuppy").slice(0, 60),
      viewerHandle: String(actor.handle || "zuppy").slice(0, 30),
      reactionEmoji: emoji,
      viewedAt: serverTimestamp()
    }).catch(() => {});
  }

  const recipient = targetUser || {
    uid: story.authorId,
    displayName: story.authorName || "Usuário Zuppy",
    handle: story.authorHandle || "zuppy",
    avatarKey: story.authorAvatarKey || "mascot"
  };
  const chat = await getOrCreateChat(actor, recipient);
  const msgText = emoji && !cleanText
    ? `Reagiu ao seu Story: ${emoji}`
    : `Respondeu ao seu Story${story.caption ? ` ("${String(story.caption).slice(0, 40)}")` : ""}: ${cleanText}`;
  await sendChatMessage(chat, actor, story.authorId, msgText, { messageType: "TEXT" });
}

export async function createReel({ author, mediaKey, caption, musicTitle, musicArtist }) {
  await addDoc(collection(db, "reels"), {
    authorId: author.uid,
    authorName: String(author.displayName || "Usuário Zuppy").slice(0, 60),
    authorHandle: String(author.handle || "zuppy").slice(0, 30),
    authorAvatarKey: String(author.avatarKey || "mascot").slice(0, 500),
    mediaKey: String(mediaKey || "studio").slice(0, 500),
    caption: String(caption || "").trim().slice(0, 500),
    musicTitle: String(musicTitle || "Som Original").trim().slice(0, 80) || "Som Original",
    musicArtist: String(musicArtist || author.displayName || "Zuppy").trim().slice(0, 80) || "Zuppy",
    viewsCount: 0,
    likesCount: 0,
    commentsCount: 0,
    sharesCount: 0,
    createdAt: serverTimestamp()
  });
}

export async function deleteReel(reel) {
  await deleteDoc(doc(db, "reels", reel.id));
}

export async function toggleReelLike(reel, actor) {
  const likeRef = doc(db, "reels", reel.id, "likes", actor.uid);
  const snap = await getDoc(likeRef);
  const reelRef = doc(db, "reels", reel.id);
  if (snap.exists()) {
    await deleteDoc(likeRef);
    await updateDoc(reelRef, {
      likesCount: Math.max(0, Number(reel.likesCount || 0) - 1)
    });
    return false;
  }
  await setDoc(likeRef, { userId: actor.uid, createdAt: serverTimestamp() });
  await updateDoc(reelRef, {
    likesCount: Math.max(0, Number(reel.likesCount || 0)) + 1
  });
  return true;
}

export async function addReelComment(reel, actor, text) {
  const clean = String(text || "").trim().slice(0, 500);
  if (!clean) throw new Error("Escreva um comentário.");
  await addDoc(collection(db, "reels", reel.id, "comments"), {
    authorId: actor.uid,
    authorName: String(actor.displayName || "Usuário Zuppy").slice(0, 60),
    authorHandle: String(actor.handle || "zuppy").slice(0, 30),
    authorAvatarKey: String(actor.avatarKey || "mascot").slice(0, 500),
    text: clean,
    createdAt: serverTimestamp()
  });
  await updateDoc(doc(db, "reels", reel.id), {
    commentsCount: Math.max(0, Number(reel.commentsCount || 0)) + 1
  });
}

export async function toggleFollow(actor, target) {
  if (!actor || !target || actor.uid === target.uid) return false;
  const followId = deterministicFollowId(actor.uid, target.uid);
  const followRef = doc(db, "follows", followId);
  const snap = await getDoc(followRef);

  if (snap.exists()) {
    await deleteDoc(followRef);
    await updateDoc(doc(db, "users", actor.uid), {
      followingCount: Math.max(0, Number(actor.followingCount || 0) - 1),
      updatedAt: serverTimestamp()
    }).catch(() => {});
    await updateDoc(doc(db, "users", target.uid), {
      followersCount: Math.max(0, Number(target.followersCount || 0) - 1),
      updatedAt: serverTimestamp()
    }).catch(() => {});
    return false;
  }

  await setDoc(followRef, {
    followerId: actor.uid,
    targetId: target.uid,
    createdAt: serverTimestamp()
  });
  await updateDoc(doc(db, "users", actor.uid), {
    followingCount: Math.max(0, Number(actor.followingCount || 0)) + 1,
    updatedAt: serverTimestamp()
  }).catch(() => {});
  await updateDoc(doc(db, "users", target.uid), {
    followersCount: Math.max(0, Number(target.followersCount || 0)) + 1,
    updatedAt: serverTimestamp()
  }).catch(() => {});
  await createNotification({
    recipientId: target.uid,
    actor,
    type: "FOLLOW",
    message: `${actor.displayName} começou a seguir você`,
    targetId: actor.uid
  });
  return true;
}

export async function getOrCreateChat(actor, other) {
  const chatId = deterministicChatId(actor.uid, other.uid);
  const chatRef = doc(db, "chats", chatId);
  const snap = await getDoc(chatRef);
  if (snap.exists()) {
    return { id: snap.id, ...snap.data() };
  }

  const ordered = [actor, other].sort((a, b) => a.uid.localeCompare(b.uid));
  const payload = {
    participantIds: [ordered[0].uid, ordered[1].uid],
    userAId: ordered[0].uid,
    userAName: String(ordered[0].displayName || "Usuário Zuppy").slice(0, 60),
    userAHandle: String(ordered[0].handle || "zuppy").slice(0, 30),
    userAAvatarKey: String(ordered[0].avatarKey || "mascot").slice(0, 500),
    userBId: ordered[1].uid,
    userBName: String(ordered[1].displayName || "Usuário Zuppy").slice(0, 60),
    userBHandle: String(ordered[1].handle || "zuppy").slice(0, 30),
    userBAvatarKey: String(ordered[1].avatarKey || "mascot").slice(0, 500),
    lastMessageText: "",
    lastMessageType: "TEXT",
    lastSenderId: actor.uid,
    unreadBy: [],
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  };
  await setDoc(chatRef, payload);
  return { id: chatId, ...payload };
}

export async function sendChatMessage(chat, sender, otherUid, text, opts = {}) {
  const messageType = opts.messageType || "TEXT";
  const clean = String(text || "").trim().slice(0, 1000);
  if (messageType === "TEXT" && !clean) return;
  const payload = {
    participantIds: chat.participantIds,
    senderId: sender.uid,
    text: clean,
    mediaKey: String(opts.mediaKey || "").slice(0, 500),
    messageType,
    seen: false,
    deleted: false,
    audioDurationSec: Math.min(600, Math.max(0, Math.round(Number(opts.audioDurationSec || 0)))),
    createdAt: serverTimestamp()
  };
  if (opts.audioDataUrl && String(opts.audioDataUrl).length <= 200000) {
    payload.audioDataUrl = String(opts.audioDataUrl);
  }
  if (opts.replyToMessageId) {
    payload.replyToMessageId = String(opts.replyToMessageId).slice(0, 128);
    payload.replyToText = String(opts.replyToText || "").trim().slice(0, 200);
    payload.replyToSenderId = String(opts.replyToSenderId || "").slice(0, 128);
  }
  if (messageType === "POST_SHARE") {
    payload.sharedPostId = String(opts.sharedPostId || "").slice(0, 128);
    payload.sharedPostAuthor = String(opts.sharedPostAuthor || "").slice(0, 80);
    payload.sharedPostCaption = String(opts.sharedPostCaption || "").slice(0, 240);
  }
  await addDoc(collection(db, "chats", chat.id, "messages"), payload);
  const preview =
    messageType === "AUDIO"
      ? `🎤 Áudio (${payload.audioDurationSec}s)`
      : messageType === "PHOTO"
        ? "📷 Foto"
        : messageType === "POST_SHARE"
          ? `📤 Compartilhou post de ${payload.sharedPostAuthor || "@zuppy"}`.slice(0, 120)
          : clean.slice(0, 400);
  await updateDoc(doc(db, "chats", chat.id), {
    lastMessageText: preview,
    lastMessageType: messageType,
    lastSenderId: sender.uid,
    unreadBy: otherUid ? [otherUid] : [],
    updatedAt: serverTimestamp()
  });
  if (otherUid && otherUid !== sender.uid) {
    await createNotification({
      recipientId: otherUid,
      actor: sender,
      type: "MESSAGE",
      message: `${sender.displayName} enviou uma mensagem`,
      targetId: chat.id
    });
  }
}

export async function softDeleteChatMessage(chatId, messageId) {
  await updateDoc(doc(db, "chats", chatId, "messages", messageId), {
    deleted: true,
    text: "",
    mediaKey: "",
    audioDataUrl: ""
  });
}

export function observePrivateInfo(uid, onUpdate) {
  return onSnapshot(
    doc(db, "users", uid, "private", "info"),
    (snap) => onUpdate(snap.exists() ? snap.data() : { blockedUserIds: [] }),
    () => onUpdate({ blockedUserIds: [] })
  );
}

export async function toggleBlockUser(uid, targetUid, currentlyBlocked) {
  await updateDoc(doc(db, "users", uid, "private", "info"), {
    blockedUserIds: currentlyBlocked ? arrayRemove(targetUid) : arrayUnion(targetUid),
    updatedAt: serverTimestamp()
  });
}

export async function markChatRead(chat, uid) {
  if (!chat || !Array.isArray(chat.unreadBy) || !chat.unreadBy.includes(uid)) return;
  await updateDoc(doc(db, "chats", chat.id), {
    unreadBy: arrayRemove(uid),
    updatedAt: serverTimestamp()
  }).catch(() => {});
}

export async function createNotification({ recipientId, actor, type, message, targetId }) {
  await addDoc(collection(db, "notifications"), {
    recipientId,
    actorId: actor.uid,
    actorName: String(actor.displayName || "Usuário Zuppy").slice(0, 60),
    actorHandle: String(actor.handle || "zuppy").slice(0, 30),
    actorAvatarKey: String(actor.avatarKey || "mascot").slice(0, 500),
    type,
    message: String(message || "Nova interação").slice(0, 200),
    targetId: String(targetId || "").slice(0, 128),
    read: false,
    createdAt: serverTimestamp()
  }).catch(() => {});
}

export async function markNotificationRead(notifId) {
  await updateDoc(doc(db, "notifications", notifId), { read: true }).catch(() => {});
}

export async function updateOwnProfile(uid, updates) {
  const displayName = String(updates.displayName || "").trim().slice(0, 60);
  const handle = normalizeHandle(updates.handle);
  if (!displayName) throw new Error("Informe um nome de exibição válido.");
  const rawLink = String(updates.bioLink || "").trim();
  let bioLink = "";
  if (rawLink) {
    if (/^https?:\/\//i.test(rawLink)) {
      bioLink = rawLink;
    } else if (rawLink.includes("://") || /javascript:|data:/i.test(rawLink)) {
      throw new Error("Use apenas links http:// ou https:// válidos na bio.");
    } else {
      bioLink = `https://${rawLink}`;
    }
    if (bioLink.length > 200 || !/^https?:\/\/[^\s]+$/i.test(bioLink)) {
      throw new Error("Informe um link válido (ex.: https://seusite.com).");
    }
  }
  await updateDoc(doc(db, "users", uid), {
    displayName,
    handle,
    bio: String(updates.bio || "").trim().slice(0, 240),
    bioLink,
    avatarKey: String(updates.avatarKey || "mascot").slice(0, 500),
    coverKey: String(updates.coverKey || "cover").slice(0, 500),
    privateAccount: Boolean(updates.privateAccount),
    updatedAt: serverTimestamp()
  });
}

export async function submitReport({ reporterId, targetType, targetId, reason }) {
  const clean = String(reason || "").trim().slice(0, 300);
  if (clean.length < 4) throw new Error("Descreva o motivo da denúncia.");
  await addDoc(collection(db, "reports"), {
    reporterId,
    targetType,
    targetId: String(targetId).slice(0, 128),
    reason: clean,
    status: "OPEN",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
}

export async function submitDataRequest({ user, requestType, details }) {
  const clean = String(details || "").trim().slice(0, 1000);
  if (clean.length < 10) throw new Error("Descreva sua solicitação com pelo menos 10 caracteres.");
  await addDoc(collection(db, "dataRequests"), {
    userId: user.uid,
    userEmail: String(user.email || "").trim().toLowerCase().slice(0, 120),
    userName: String(user.displayName || "Usuário Zuppy").trim().slice(0, 80) || "Usuário Zuppy",
    requestType,
    details: clean,
    status: "OPEN",
    responseNote: "",
    resolvedBy: "",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
}

// --- Help Center Support Tickets & Real-Time Chat ---

export function observeUserSupportTickets(uid, onUpdate) {
  const q = query(collection(db, "supportTickets"), where("userId", "==", uid));
  return onSnapshot(
    q,
    (snap) => onUpdate(sortByDateDesc(mapDocs(snap), "updatedAt")),
    () => onUpdate([])
  );
}

export function observeSupportMessages(ticketId, ownerUid, onUpdate) {
  const q = query(
    collection(db, "supportTickets", ticketId, "messages"),
    where("ticketOwnerUid", "==", ownerUid)
  );
  return onSnapshot(
    q,
    (snap) => onUpdate(sortByDateAsc(mapDocs(snap), "createdAt")),
    () => onUpdate([])
  );
}

export async function createSupportTicket({ user, subject, category, firstMessage }) {
  const cleanSubject = String(subject || "").trim().slice(0, 100);
  const cleanMsg = String(firstMessage || "").trim().slice(0, 1000);
  if (cleanSubject.length < 3) throw new Error("Informe um assunto com pelo menos 3 caracteres.");
  if (cleanMsg.length < 5) throw new Error("Descreva sua mensagem com pelo menos 5 caracteres.");
  const validCat = ["PROBLEMA", "CONTA", "ERRO", "DENUNCIA", "OUTRO"].includes(category)
    ? category
    : "PROBLEMA";
  const ticketRef = doc(collection(db, "supportTickets"));
  const payload = {
    userId: user.uid,
    userName: String(user.displayName || "Usuário Zuppy").trim().slice(0, 60) || "Usuário Zuppy",
    userHandle: String(user.handle || "usuario").trim().slice(0, 30) || "usuario",
    subject: cleanSubject,
    category: validCat,
    status: "OPEN",
    lastMessageText: cleanMsg.slice(0, 500),
    lastSenderRole: "USER",
    unreadByAdmin: true,
    unreadByUser: false,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  };
  if (user.avatarKey) payload.userAvatarKey = String(user.avatarKey).slice(0, 500);
  // Write ticket first so rules get() on messages subcollection succeeds.
  await setDoc(ticketRef, payload);
  await addDoc(collection(db, "supportTickets", ticketRef.id, "messages"), {
    ticketOwnerUid: user.uid,
    senderId: user.uid,
    senderName: payload.userName,
    senderRole: "USER",
    text: cleanMsg,
    createdAt: serverTimestamp()
  });
  return ticketRef.id;
}

export async function sendSupportMessage({ ticket, sender, text }) {
  const clean = String(text || "").trim().slice(0, 1000);
  if (!clean) return;
  await addDoc(collection(db, "supportTickets", ticket.id, "messages"), {
    ticketOwnerUid: ticket.userId,
    senderId: sender.uid,
    senderName: String(sender.displayName || "Usuário Zuppy").trim().slice(0, 60) || "Usuário Zuppy",
    senderRole: "USER",
    text: clean,
    createdAt: serverTimestamp()
  });
  await updateDoc(doc(db, "supportTickets", ticket.id), {
    status: ticket.status === "RESOLVED" ? "OPEN" : ticket.status,
    lastMessageText: clean.slice(0, 500),
    lastSenderRole: "USER",
    unreadByAdmin: true,
    unreadByUser: false,
    updatedAt: serverTimestamp()
  });
}

export async function markSupportTicketRead(ticket) {
  if (!ticket || !ticket.unreadByUser) return;
  await updateDoc(doc(db, "supportTickets", ticket.id), {
    unreadByUser: false,
    updatedAt: serverTimestamp()
  }).catch(() => {});
}



/* ---------------- Moderation Appeals ---------------- */

export function observeMyModerationAppeals(uid, cb) {
  if (!uid) return () => {};
  const q = query(collection(db, "moderationAppeals"), where("userId", "==", uid));
  return onSnapshot(
    q,
    (snap) => {
      const list = snap.docs
        .map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => toMillis(b.createdAt) - toMillis(a.createdAt));
      cb(list);
    },
    (err) => {
      console.warn("observeMyModerationAppeals error:", err);
      cb([]);
    }
  );
}

export async function submitModerationAppeal({ user, message }) {
  const cleanMsg = String(message || "").trim().slice(0, 1000);
  if (cleanMsg.length < 10) {
    throw new Error("Explique sua contestação com pelo menos 10 caracteres.");
  }
  const actionType = user.banned ? "BAN" : "SUSPENSION";
  const originalReason = String(user.banned ? (user.banReason || "") : (user.suspendReason || "")).trim().slice(0, 300);
  const payload = {
    userId: user.uid,
    userName: String(user.displayName || "Usuário Zuppy").trim().slice(0, 60) || "Usuário Zuppy",
    userHandle: String(user.handle || "usuario").trim().slice(0, 30) || "usuario",
    actionType,
    originalReason,
    appealMessage: cleanMsg,
    status: "PENDING",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  };
  if (user.avatarKey) payload.userAvatarKey = String(user.avatarKey).slice(0, 500);
  await addDoc(collection(db, "moderationAppeals"), payload);
}
