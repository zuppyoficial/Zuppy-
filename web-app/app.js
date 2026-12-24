/* ==========================================================================
   ZUPPY WEB — Controlador principal da SPA
   ========================================================================== */

import {
  addPostComment,
  addReelComment,
  consumeRedirectAuth,
  createPost,
  createReel,
  createStory,
  createSupportTicket,
  deletePost,
  deletePostComment,
  deleteReel,
  ensureUserProfile,
  getOrCreateChat,
  isPostLikedBy,
  isReelLikedBy,
  logoutUser,
  markChatRead,
  markNotificationRead,
  markSupportTicketRead,
  observeAuth,
  observeChatMessages,
  observeChats,
  observeFollows,
  observeLegalDocuments,
  observeMyModerationAppeals,
  observeNotifications,
  observePostComments,
  observePosts,
  observePrivateInfo,
  observeReelComments,
  observeReels,
  observeStories,
  observeSupportMessages,
  observeUserAcceptances,
  observeUserSupportTickets,
  observeUsers,
  observeAnnouncements,
  observePollVotes,
  recordLegalAcceptances,
  replyToStory,
  sendChatMessage,
  sendSupportMessage,
  setPostPromoted,
  setUserOnlineStatus,
  sharePostToUser,
  signInWithGoogle,
  softDeleteChatMessage,
  submitDataRequest,
  submitModerationAppeal,
  submitReport,
  toggleBlockUser,
  toggleFollow,
  togglePostCommentLike,
  togglePostCommentReaction,
  togglePostLike,
  togglePostPinned,
  toggleReelLike,
  toggleStoryHighlight,
  incrementPromoViews,
  incrementPromoClicks,
  updateOwnProfile,
  voteOnPoll
} from "./data.js";
import { renderAppShell, renderAuthScreen, renderModal, renderRestrictedScreen } from "./ui.js";
import { DEFAULT_LEGAL_SUMMARIES } from "./utils.js";

const DRAFT_KEY = "zuppy_web_consent_draft";
const THEME_KEY = "zuppy_web_theme";
const POST_DRAFTS_KEY = "zuppy_web_post_drafts_v1";
const RECENT_ACCOUNTS_KEY = "zuppy_web_recent_accounts_v1";

function loadRecentAccounts() {
  try {
    const raw = localStorage.getItem(RECENT_ACCOUNTS_KEY);
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed.slice(0, 8) : [];
  } catch {
    return [];
  }
}

function saveRecentAccounts(list) {
  try {
    localStorage.setItem(RECENT_ACCOUNTS_KEY, JSON.stringify((list || []).slice(0, 8)));
  } catch {}
}

function recordRecentAccount(user, profile) {
  const uid = String(user?.uid || "").trim();
  const email = String(user?.email || "").trim().toLowerCase();
  if (!uid && !email) return loadRecentAccounts();
  const list = loadRecentAccounts();
  const prev = list.find((a) => (uid && a.uid === uid) || (email && a.email === email));
  const badgeType = profile?.verified
    ? profile.badgeType || "VERIFIED"
    : prev?.badgeType || "NONE";
  const merged = {
    uid: uid || prev?.uid || "",
    email: email || prev?.email || "",
    displayName: (profile?.displayName || user?.displayName || prev?.displayName || "Conta Zuppy").trim(),
    handle: String(profile?.handle || prev?.handle || "").replace(/^@/, ""),
    avatarKey: profile?.avatarKey || prev?.avatarKey || "mascot",
    badgeType,
    lastUsedAt: Date.now()
  };
  const next = [
    merged,
    ...list.filter((a) => !(uid && a.uid === uid) && !(email && a.email === email))
  ].slice(0, 8);
  saveRecentAccounts(next);
  return next;
}

function removeRecentAccount(uid, email) {
  const cleanEmail = String(email || "").trim().toLowerCase();
  const next = loadRecentAccounts().filter(
    (a) => !(uid && a.uid === uid) && !(cleanEmail && String(a.email || "").toLowerCase() === cleanEmail)
  );
  saveRecentAccounts(next);
  return next;
}

function loadPostDrafts() {
  try {
    const raw = localStorage.getItem(POST_DRAFTS_KEY);
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed.slice(0, 12) : [];
  } catch {
    return [];
  }
}

function savePostDrafts(list) {
  try {
    localStorage.setItem(POST_DRAFTS_KEY, JSON.stringify((list || []).slice(0, 12)));
  } catch {}
}

const state = {
  booting: true,
  theme: localStorage.getItem(THEME_KEY) === "light" ? "light" : "dark",
  route: "feed",
  profileTargetUid: null,
  authUser: null,
  profile: null,
  authBusy: false,
  authError: "",
  authConsent: { terms: false, privacy: false, optional: false },
  legalDocs: { ...DEFAULT_LEGAL_SUMMARIES },
  acceptances: [],
  acceptancesLoaded: false,
  users: [],
  posts: [],
  stories: [],
  reels: [],
  follows: [],
  chats: [],
  notifications: [],
  activeChatId: null,
  chatMessages: [],
  chatSearch: "",
  blockedIds: [],
  replyingTo: null,
  replyingComment: null,
  recentAccounts: loadRecentAccounts(),
  isRecordingAudio: false,
  supportTickets: [],
  activeSupportTicketId: null,
  supportMessages: [],
  activeComments: [],
  likedPosts: {},
  likedReels: {},
  carouselIndex: {},
  activeHashtag: "",
  feedTab: "for-you",
  pollsFilter: "all",
  notifFilter: "all",
  reactingCommentId: null,
  exploreCategory: "ALL",
  exploreOnlyVerified: false,
  announcements: [],
  dismissedAnnouncementIds: [],
  pollVotesByPost: {},
  moderationAppeals: [],
  drafts: loadPostDrafts(),
  searchQuery: "",
  modal: null
};

let unsubs = [];
let chatMsgUnsub = null;
let supportMsgUnsub = null;
let commentsUnsub = null;
const pollUnsubs = new Map();
let mediaRecorder = null;
let audioChunks = [];
let audioStartMs = 0;

function applyTheme(theme) {
  state.theme = theme === "light" ? "light" : "dark";
  document.documentElement.setAttribute("data-theme", state.theme);
  localStorage.setItem(THEME_KEY, state.theme);
}

function toast(message) {
  const root = document.getElementById("toast-root");
  if (!root) return;
  const el = document.createElement("div");
  el.className = "toast";
  el.textContent = message;
  root.appendChild(el);
  setTimeout(() => el.remove(), 3500);
}

function saveConsentDraft() {
  const terms = state.legalDocs.terms_of_use || DEFAULT_LEGAL_SUMMARIES.terms_of_use;
  const privacy = state.legalDocs.privacy_policy || DEFAULT_LEGAL_SUMMARIES.privacy_policy;
  localStorage.setItem(
    DRAFT_KEY,
    JSON.stringify({
      termsAccepted: state.authConsent.terms,
      termsVersion: terms.version || "1.0",
      termsVersionNumber: Number(terms.versionNumber || 1),
      privacyAcknowledged: state.authConsent.privacy,
      privacyVersion: privacy.version || "1.0",
      privacyVersionNumber: Number(privacy.versionNumber || 1),
      optional: Boolean(state.authConsent.optional)
    })
  );
}

async function flushConsentDraft(user) {
  const raw = localStorage.getItem(DRAFT_KEY);
  if (!raw) return;
  try {
    const draft = JSON.parse(raw);
    const termsDoc = draft.termsAccepted
      ? {
          docId: "terms_of_use",
          version: draft.termsVersion,
          versionNumber: draft.termsVersionNumber
        }
      : null;
    const privacyDoc = draft.privacyAcknowledged
      ? {
          docId: "privacy_policy",
          version: draft.privacyVersion,
          versionNumber: draft.privacyVersionNumber
        }
      : null;
    await recordLegalAcceptances({
      user,
      termsDoc,
      privacyDoc,
      optionalGranted: Boolean(draft.optional),
      optionalDocVersion: privacyDoc
    });
    localStorage.removeItem(DRAFT_KEY);
  } catch (err) {
    console.warn("flushConsentDraft:", err?.message || err);
  }
}

function computePendingReacceptance() {
  if (!state.acceptancesLoaded) return [];
  const required = [
    { docId: "terms_of_use", kind: "REQUIRED_TERMS" },
    { docId: "privacy_policy", kind: "PRIVACY_ACKNOWLEDGMENT" }
  ];
  return required
    .map(({ docId, kind }) => {
      const docData = state.legalDocs[docId];
      if (!docData || !docData.requiresReacceptance) return null;
      const accepted = state.acceptances.some(
        (acc) =>
          acc.docId === docId &&
          acc.kind === kind &&
          Number(acc.versionNumber || 1) >= Number(docData.versionNumber || 1) &&
          acc.version === docData.version
      );
      return accepted ? null : docData;
    })
    .filter(Boolean);
}

function checkReacceptanceGate() {
  if (!state.authUser || !state.acceptancesLoaded) return;
  if (state.modal && state.modal.type === "legal") return;
  const pending = computePendingReacceptance();
  if (pending.length) {
    state.modal = { type: "reacceptance", docs: pending };
  } else if (state.modal && state.modal.type === "reacceptance") {
    state.modal = null;
  }
}

function parseHashRoute() {
  const hash = window.location.hash.replace(/^#\/?/, "");
  if (!hash) {
    state.route = "feed";
    state.profileTargetUid = null;
    return;
  }
  const [segment, param] = hash.split("/");
  if (segment === "reels") {
    state.route = "enquetes";
    state.profileTargetUid = null;
    return;
  }
  const valid = ["feed", "explorar", "enquetes", "mensagens", "notificacoes", "perfil"];
  if (valid.includes(segment)) {
    state.route = segment;
    state.profileTargetUid = segment === "perfil" && param ? decodeURIComponent(param) : null;
  } else {
    state.route = "feed";
    state.profileTargetUid = null;
  }
}

function navigate(route, param = "") {
  const nextHash = param ? `#/${route}/${encodeURIComponent(param)}` : `#/${route}`;
  if (window.location.hash !== nextHash) {
    window.location.hash = nextHash;
  } else {
    parseHashRoute();
    render();
  }
}

let presenceHeartbeatId = null;

function stopPresenceHeartbeat() {
  if (presenceHeartbeatId) {
    clearInterval(presenceHeartbeatId);
    presenceHeartbeatId = null;
  }
}

function startPresenceHeartbeat(uid) {
  stopPresenceHeartbeat();
  if (!uid) return;
  presenceHeartbeatId = setInterval(() => {
    if (document.visibilityState === "visible" && state.authUser?.uid === uid) {
      setUserOnlineStatus(uid, true);
    }
  }, 90_000);
}

function clearSubscriptions() {
  stopPresenceHeartbeat();
  unsubs.forEach((fn) => typeof fn === "function" && fn());
  unsubs = [];
  if (chatMsgUnsub) {
    chatMsgUnsub();
    chatMsgUnsub = null;
  }
  if (commentsUnsub) {
    commentsUnsub();
    commentsUnsub = null;
  }
  if (supportMsgUnsub) {
    supportMsgUnsub();
    supportMsgUnsub = null;
  }
  pollUnsubs.forEach((fn) => typeof fn === "function" && fn());
  pollUnsubs.clear();
}

function syncPollListeners(posts) {
  const activePollIds = new Set(
    (posts || [])
      .filter((p) => p.pollQuestion && Array.isArray(p.pollOptions) && p.pollOptions.length >= 2)
      .map((p) => p.id)
  );
  for (const [postId, fn] of pollUnsubs.entries()) {
    if (!activePollIds.has(postId)) {
      if (typeof fn === "function") fn();
      pollUnsubs.delete(postId);
    }
  }
  activePollIds.forEach((postId) => {
    if (!pollUnsubs.has(postId)) {
      pollUnsubs.set(
        postId,
        observePollVotes(postId, (votes) => {
          state.pollVotesByPost[postId] = votes;
          render();
        })
      );
    }
  });
}

async function hydrateLikeStates(uid) {
  await Promise.all(
    state.posts.slice(0, 30).map(async (p) => {
      if (state.likedPosts[p.id] === undefined) {
        try {
          state.likedPosts[p.id] = await isPostLikedBy(p.id, uid);
        } catch {
          state.likedPosts[p.id] = false;
        }
      }
    })
  );
  await Promise.all(
    state.reels.slice(0, 20).map(async (r) => {
      if (state.likedReels[r.id] === undefined) {
        try {
          state.likedReels[r.id] = await isReelLikedBy(r.id, uid);
        } catch {
          state.likedReels[r.id] = false;
        }
      }
    })
  );
}

function startUserSubscriptions(uid) {
  clearSubscriptions();
  startPresenceHeartbeat(uid);

  unsubs.push(
    observeUsers((users) => {
      state.users = users;
      const freshMe = users.find((u) => u.uid === uid);
      if (freshMe) state.profile = freshMe;
      render();
    }),
    observeMyModerationAppeals(uid, (appeals) => {
      state.moderationAppeals = appeals;
      render();
    }),
    observePosts(async (posts) => {
      state.posts = posts;
      syncPollListeners(posts);
      await hydrateLikeStates(uid);
      render();
    }),
    observeAnnouncements((announcements) => {
      state.announcements = announcements;
      render();
    }),
    observeStories((stories) => {
      state.stories = stories;
      render();
    }),
    observeReels(async (reels) => {
      state.reels = reels;
      await hydrateLikeStates(uid);
      render();
    }),
    observeFollows((follows) => {
      state.follows = follows;
      render();
    }),
    observeChats(uid, (chats) => {
      state.chats = chats;
      render();
    }),
    observeNotifications(uid, (notifs) => {
      state.notifications = notifs;
      render();
    }),
    observeUserAcceptances(uid, (acceptances) => {
      state.acceptances = acceptances;
      state.acceptancesLoaded = true;
      checkReacceptanceGate();
      render();
    }),
    observePrivateInfo(uid, (info) => {
      state.blockedIds = Array.isArray(info?.blockedUserIds) ? info.blockedUserIds : [];
      render();
    }),
    observeUserSupportTickets(uid, (tickets) => {
      state.supportTickets = tickets;
      if (state.modal?.type === "support") renderModalOnly();
      render();
    })
  );
}

function attachSupportMessages(ticketId) {
  if (supportMsgUnsub) {
    supportMsgUnsub();
    supportMsgUnsub = null;
  }
  state.activeSupportTicketId = ticketId;
  state.supportMessages = [];
  if (!ticketId || !state.authUser) {
    if (state.modal?.type === "support") renderModalOnly();
    return;
  }
  const ticket = state.supportTickets.find((t) => t.id === ticketId);
  if (ticket) markSupportTicketRead(ticket);
  supportMsgUnsub = observeSupportMessages(ticketId, ticket?.userId || state.authUser.uid, (msgs) => {
    state.supportMessages = msgs;
    if (state.modal?.type === "support") renderModalOnly();
    const box = document.getElementById("support-chat-scroll");
    if (box) box.scrollTop = box.scrollHeight;
  });
}

function attachChatMessages(chatId) {
  if (chatMsgUnsub) {
    chatMsgUnsub();
    chatMsgUnsub = null;
  }
  state.activeChatId = chatId;
  state.chatMessages = [];
  if (!chatId || !state.authUser) {
    render();
    return;
  }
  const chat = state.chats.find((c) => c.id === chatId);
  if (chat) markChatRead(chat, state.authUser.uid);

  chatMsgUnsub = observeChatMessages(chatId, state.authUser.uid, (msgs) => {
    state.chatMessages = msgs;
    render();
    const box = document.getElementById("chat-messages-scroll");
    if (box) box.scrollTop = box.scrollHeight;
  });
}

function openCommentsModal(targetType, targetId) {
  if (commentsUnsub) {
    commentsUnsub();
    commentsUnsub = null;
  }
  state.activeComments = [];
  state.modal = { type: "comments", targetType, targetId };
  render();
  const fn = targetType === "reel" ? observeReelComments : observePostComments;
  commentsUnsub = fn(targetId, (comments) => {
    state.activeComments = comments;
    renderModalOnly();
  });
}

function closeModal() {
  if (commentsUnsub) {
    commentsUnsub();
    commentsUnsub = null;
  }
  state.modal = null;
  checkReacceptanceGate();
  render();
}

function renderModalOnly() {
  const modalRoot = document.getElementById("modal-root");
  if (modalRoot) modalRoot.innerHTML = renderModal(state);
}

function render() {
  const app = document.getElementById("app");
  if (!app) return;

  if (state.booting) return;

  const activeId = document.activeElement?.id;
  const preserveFocusId =
    activeId === "explore-search-input" || activeId === "chat-search-input" ? activeId : null;
  const searchPos = preserveFocusId ? document.activeElement.selectionStart : null;

  if (!state.authUser || !state.profile) {
    app.className = "";
    app.innerHTML = renderAuthScreen(state);
  } else if (
    (state.profile.suspended || state.profile.banned) &&
    String(state.authUser.email || "").toLowerCase() !== "weslleyizidro0@gmail.com"
  ) {
    app.className = "";
    app.innerHTML = renderRestrictedScreen(state);
  } else {
    app.className = "";
    app.innerHTML = renderAppShell(state);
    if (state.route === "feed" && Array.isArray(state.posts)) {
      if (!window.__zuppyTrackedPromoViews) window.__zuppyTrackedPromoViews = new Set();
      const myUid = state.authUser?.uid || "";
      state.posts.forEach((p) => {
        if (!p || !p.promoted || p.authorId === myUid) return;
        const until = p.promotedUntil ? (p.promotedUntil.toDate ? p.promotedUntil.toDate() : new Date(p.promotedUntil)) : null;
        if (until && until.getTime() <= Date.now()) return;
        if (!window.__zuppyTrackedPromoViews.has(p.id)) {
          window.__zuppyTrackedPromoViews.add(p.id);
          incrementPromoViews(p.id);
        }
      });
    }
  }

  renderModalOnly();

  if (preserveFocusId) {
    const input = document.getElementById(preserveFocusId);
    if (input) {
      input.focus();
      if (searchPos !== null) input.setSelectionRange(searchPos, searchPos);
    }
  }
}

/* ---------------- Event Delegation ---------------- */

document.addEventListener("change", (e) => {
  const target = e.target;
  if (!(target instanceof HTMLInputElement)) return;
  if (target.id === "chk-terms") {
    state.authConsent.terms = target.checked;
    render();
  } else if (target.id === "chk-privacy") {
    state.authConsent.privacy = target.checked;
    render();
  } else if (target.id === "chk-optional") {
    state.authConsent.optional = target.checked;
  }
});

document.addEventListener("input", (e) => {
  const target = e.target;
  if (!(target instanceof HTMLInputElement)) return;
  if (target.id === "explore-search-input") {
    state.searchQuery = target.value;
    render();
  } else if (target.id === "chat-search-input") {
    state.chatSearch = target.value;
    render();
  }
});

document.addEventListener("click", async (e) => {
  const el = e.target instanceof Element ? e.target.closest("[data-action]") : null;
  if (!el) return;
  const action = el.getAttribute("data-action");

  try {
    switch (action) {
      case "toggle-theme":
        applyTheme(state.theme === "dark" ? "light" : "dark");
        render();
        break;

      case "open-legal":
        state.modal = { type: "legal", docId: el.getAttribute("data-doc") || "terms_of_use" };
        renderModalOnly();
        break;

      case "close-modal":
        closeModal();
        break;

      case "close-modal-bg":
        if (e.target === el) closeModal();
        break;

      case "google-signin":
        if (!state.authConsent.terms || !state.authConsent.privacy) {
          state.authError = "Aceite os Termos de Uso e declare ciência da Política de Privacidade para continuar.";
          render();
          return;
        }
        state.authError = "";
        state.authBusy = true;
        saveConsentDraft();
        render();
        try {
          await signInWithGoogle();
        } catch (err) {
          localStorage.removeItem(DRAFT_KEY);
          const code = err?.code || "";
          if (code === "auth/unauthorized-domain") {
            state.authError = `Domínio "${window.location.hostname}" não autorizado. Adicione exatamente "${window.location.hostname}" (sem https:// e sem barra) em Firebase Console → Authentication → Settings → Authorized domains. (${code})`;
          } else if (code === "auth/operation-not-allowed") {
            state.authError = `O login com Google está desativado no Firebase. Ative em Authentication → Sign-in method → Google. (${code})`;
          } else if (code === "auth/api-key-not-valid" || code === "auth/invalid-api-key") {
            state.authError = `A chave Web do Firebase precisa de um App Web registrado. Em Firebase Console → Configurações do projeto → Seus apps → Adicionar Web (</>), copie a configuração para web-app/firebase-config.js. (${code})`;
          } else if (code === "auth/popup-closed-by-user") {
            state.authError = "Login cancelado.";
          } else {
            state.authError = `${err?.message || "Não foi possível entrar com Google."}${code ? ` (${code})` : ""}`;
          }
        } finally {
          state.authBusy = false;
          render();
        }
        break;

      case "open-account-switcher":
        state.modal = { type: "account-switcher" };
        renderModalOnly();
        break;

      case "switch-google-account": {
        const emailHint = el.getAttribute("data-email") || "";
        if (!state.authUser && (!state.authConsent.terms || !state.authConsent.privacy)) {
          state.authError = "Aceite os Termos de Uso e declare ciência da Política de Privacidade para continuar.";
          render();
          return;
        }
        state.authError = "";
        state.authBusy = true;
        if (!state.authUser) saveConsentDraft();
        render();
        const previousUid = state.authUser?.uid || "";
        try {
          if (previousUid) await setUserOnlineStatus(previousUid, false);
          await signInWithGoogle(emailHint);
          state.modal = null;
        } catch (err) {
          if (previousUid && state.authUser?.uid === previousUid) {
            setUserOnlineStatus(previousUid, true);
          }
          const code = err?.code || "";
          if (code === "auth/popup-closed-by-user") {
            toast("Troca de conta cancelada.");
          } else {
            toast(`Falha ao trocar de conta: ${err?.message || code || "tente novamente."}`);
          }
        } finally {
          state.authBusy = false;
          render();
        }
        break;
      }

      case "remove-saved-account": {
        const uid = el.getAttribute("data-uid") || "";
        const email = el.getAttribute("data-email") || "";
        state.recentAccounts = removeRecentAccount(uid, email);
        if (state.modal?.type === "account-switcher") renderModalOnly();
        else render();
        break;
      }

      case "logout": {
        const previousUid = state.authUser?.uid || "";
        clearSubscriptions();
        if (previousUid) await setUserOnlineStatus(previousUid, false);
        await logoutUser();
        state.authUser = null;
        state.profile = null;
        state.modal = null;
        state.activeChatId = null;
        state.replyingComment = null;
        state.likedPosts = {};
        state.likedReels = {};
        state.acceptancesLoaded = false;
        render();
        break;
      }

      case "open-route":
        navigate(el.getAttribute("data-route") || "feed");
        break;

      case "open-profile": {
        const uid = el.getAttribute("data-uid");
        if (uid) {
          state.modal = null;
          navigate("perfil", uid === state.authUser?.uid ? "" : uid);
        }
        break;
      }

      case "open-create-post": {
        const mode = el.getAttribute("data-mode") || "post";
        state.modal = {
          type: "create-post",
          mediaKeys: [],
          withPoll: mode === "poll",
          showDrafts: mode === "drafts",
          caption: "",
          location: "",
          pollQuestion: "",
          pollOptions: ["", ""]
        };
        renderModalOnly();
        break;
      }

      case "toggle-composer-mode": {
        const mode = el.getAttribute("data-mode") || "post";
        const caption = document.getElementById("post-caption")?.value ?? state.modal?.caption ?? "";
        const location = document.getElementById("post-location")?.value ?? state.modal?.location ?? "";
        const pollQuestion = document.getElementById("poll-question")?.value ?? state.modal?.pollQuestion ?? "";
        const pollOptions = [0, 1, 2, 3].map(
          (i) => document.getElementById(`poll-opt-${i}`)?.value ?? state.modal?.pollOptions?.[i] ?? ""
        );
        state.modal = {
          ...state.modal,
          caption,
          location,
          pollQuestion,
          pollOptions,
          withPoll: mode === "poll",
          showDrafts: mode === "drafts"
        };
        renderModalOnly();
        break;
      }

      case "save-draft": {
        const caption = (document.getElementById("post-caption")?.value || "").trim();
        const location = (document.getElementById("post-location")?.value || "").trim();
        const pollQuestion = (document.getElementById("poll-question")?.value || "").trim();
        const pollOptions = [0, 1, 2, 3].map((i) => (document.getElementById(`poll-opt-${i}`)?.value || "").trim());
        const mediaKeys = state.modal?.mediaKeys || ["rooftop"];
        if (!caption && !pollQuestion) {
          toast("Escreva uma legenda ou pergunta para salvar o rascunho.");
          return;
        }
        const newDraft = {
          id: `d_${Date.now()}`,
          caption,
          location,
          mediaKeys,
          withPoll: Boolean(state.modal?.withPoll),
          pollQuestion,
          pollOptions,
          savedAt: Date.now()
        };
        state.drafts = [newDraft, ...(state.drafts || [])].slice(0, 12);
        savePostDrafts(state.drafts);
        toast("Rascunho salvo!");
        renderModalOnly();
        break;
      }

      case "load-draft": {
        const draftId = el.getAttribute("data-id");
        const found = (state.drafts || []).find((d) => d.id === draftId);
        if (found) {
          state.modal = {
            type: "create-post",
            mediaKeys: found.mediaKeys?.length ? found.mediaKeys : ["rooftop"],
            caption: found.caption || "",
            location: found.location || "",
            withPoll: Boolean(found.withPoll || found.pollQuestion),
            pollQuestion: found.pollQuestion || "",
            pollOptions: Array.isArray(found.pollOptions) ? found.pollOptions : ["", ""],
            showDrafts: false
          };
          renderModalOnly();
        }
        break;
      }

      case "delete-draft": {
        const draftId = el.getAttribute("data-id");
        state.drafts = (state.drafts || []).filter((d) => d.id !== draftId);
        savePostDrafts(state.drafts);
        toast("Rascunho removido.");
        renderModalOnly();
        break;
      }

      case "dismiss-announcement": {
        const id = el.getAttribute("data-id");
        if (id && !state.dismissedAnnouncementIds.includes(id)) {
          state.dismissedAnnouncementIds = [...state.dismissedAnnouncementIds, id];
          render();
        }
        break;
      }

      case "filter-explore-cat":
        state.exploreCategory = el.getAttribute("data-cat") || "ALL";
        render();
        break;

      case "toggle-explore-verified":
        state.exploreOnlyVerified = !state.exploreOnlyVerified;
        render();
        break;

      case "toggle-pin-post": {
        const post = state.posts.find((p) => p.id === el.getAttribute("data-id"));
        if (!post) return;
        const nextPinned = !Boolean(post.pinned);
        await togglePostPinned(post.id, nextPinned);
        toast(nextPinned ? "Post fixado no topo do perfil!" : "Post desafixado.");
        break;
      }

      case "vote-poll": {
        const postId = el.getAttribute("data-id");
        const optionIndex = Number(el.getAttribute("data-index") || 0);
        if (!postId || !state.authUser) return;
        await voteOnPoll(postId, state.authUser.uid, optionIndex);
        toast("Voto registrado!");
        break;
      }

      case "story-react": {
        const storyId = el.getAttribute("data-id");
        const emoji = el.getAttribute("data-emoji") || "";
        const story = state.stories.find((s) => s.id === storyId);
        if (!story || !emoji) return;
        const targetUser = state.users.find((u) => (u.uid || u.id) === story.authorId) || null;
        await replyToStory({ story, actor: state.profile, targetUser, reactionEmoji: emoji });
        toast(`Reação ${emoji} enviada!`);
        break;
      }

      case "toggle-post-media": {
        const key = el.getAttribute("data-key");
        const caption = document.getElementById("post-caption")?.value ?? state.modal?.caption ?? "";
        const location = document.getElementById("post-location")?.value ?? state.modal?.location ?? "";
        const pollQuestion = document.getElementById("poll-question")?.value ?? state.modal?.pollQuestion ?? "";
        const pollOptions = [0, 1, 2, 3].map(
          (i) => document.getElementById(`poll-opt-${i}`)?.value ?? state.modal?.pollOptions?.[i] ?? ""
        );
        const list = [...(state.modal?.mediaKeys || [])];
        if (list.includes(key)) {
          if (list.length > 1) list.splice(list.indexOf(key), 1);
        } else if (list.length < 5) {
          list.push(key);
        }
        state.modal = { ...state.modal, mediaKeys: list, caption, location, pollQuestion, pollOptions };
        renderModalOnly();
        break;
      }

      case "open-create-story":
        state.modal = { type: "create-story", mediaKey: "" };
        renderModalOnly();
        break;

      case "select-story-media":
        state.modal = { ...state.modal, mediaKey: el.getAttribute("data-key") || "" };
        renderModalOnly();
        break;

      case "open-story":
        state.modal = { type: "story-viewer", storyId: el.getAttribute("data-id") };
        renderModalOnly();
        break;

      case "open-create-reel":
        state.modal = { type: "create-reel", mediaKey: "" };
        renderModalOnly();
        break;

      case "select-reel-media":
        state.modal = { ...state.modal, mediaKey: el.getAttribute("data-key") || "" };
        renderModalOnly();
        break;

      case "carousel-dot": {
        const postId = el.getAttribute("data-id");
        const idx = Number(el.getAttribute("data-index") || 0);
        state.carouselIndex[postId] = idx;
        render();
        break;
      }

      case "filter-tag":
        state.activeHashtag = el.getAttribute("data-tag") || "";
        if (state.route !== "feed" && state.route !== "explorar") {
          navigate("feed");
        } else {
          render();
        }
        break;

      case "clear-tag":
        state.activeHashtag = "";
        render();
        break;

      case "toggle-like-post": {
        const post = state.posts.find((p) => p.id === el.getAttribute("data-id"));
        if (!post) return;
        const nowLiked = await togglePostLike(post, state.profile);
        state.likedPosts[post.id] = nowLiked;
        render();
        break;
      }

      case "toggle-like-reel": {
        const reel = state.reels.find((r) => r.id === el.getAttribute("data-id"));
        if (!reel) return;
        const nowLiked = await toggleReelLike(reel, state.profile);
        state.likedReels[reel.id] = nowLiked;
        render();
        break;
      }

      case "set-feed-tab": {
        state.feedTab = el.getAttribute("data-tab") === "following" ? "following" : "for-you";
        render();
        break;
      }

      case "set-polls-filter": {
        const f = el.getAttribute("data-filter") || "all";
        state.pollsFilter = ["all", "polls", "debates"].includes(f) ? f : "all";
        render();
        break;
      }

      case "set-notif-filter": {
        const f = el.getAttribute("data-filter") || "all";
        state.notifFilter = ["all", "likes", "comments", "follows", "messages"].includes(f) ? f : "all";
        render();
        break;
      }

      case "open-promote-post": {
        const postId = el.getAttribute("data-id");
        if (!postId) return;
        const ok = Boolean(state.profile?.verified) && ["VERIFIED", "CREATOR", "OFFICIAL"].includes(String(state.profile?.badgeType || "VERIFIED").toUpperCase());
        if (!ok) {
          toast("Apenas contas verificadas (selo azul ou amarelo) podem promover publicações.");
          return;
        }
        state.modal = { type: "promote-post", postId };
        renderModalOnly();
        break;
      }

      case "stop-post-promotion": {
        const postId = el.getAttribute("data-id");
        if (!postId) return;
        await setPostPromoted(postId, false);
        state.modal = null;
        renderModalOnly();
        toast("Promoção encerrada.");
        break;
      }

      case "refresh-view": {
        toast("Atualizado em tempo real!");
        render();
        break;
      }

      case "toggle-comment-like": {
        const postId = el.getAttribute("data-post-id");
        const commentId = el.getAttribute("data-comment-id");
        const comment = (state.activeComments || []).find((c) => c.id === commentId);
        if (!postId || !comment) return;
        await togglePostCommentLike(postId, comment, state.authUser.uid);
        break;
      }

      case "toggle-comment-picker": {
        const commentId = el.getAttribute("data-comment-id");
        state.reactingCommentId = state.reactingCommentId === commentId ? null : commentId;
        renderModalOnly();
        break;
      }

      case "react-comment": {
        const postId = el.getAttribute("data-post-id");
        const commentId = el.getAttribute("data-comment-id");
        const emoji = el.getAttribute("data-emoji") || "";
        const comment = (state.activeComments || []).find((c) => c.id === commentId);
        if (!postId || !comment || !emoji) return;
        await togglePostCommentReaction(postId, comment, state.authUser.uid, emoji);
        state.reactingCommentId = null;
        renderModalOnly();
        break;
      }

      case "share-post": {
        const postId = el.getAttribute("data-id");
        if (!postId) return;
        state.modal = { type: "share-post", postId };
        renderModalOnly();
        break;
      }

      case "send-post-dm": {
        const postId = el.getAttribute("data-post-id");
        const targetUid = el.getAttribute("data-uid");
        const post = state.posts.find((p) => p.id === postId);
        const targetUser = state.users.find((u) => u.uid === targetUid);
        if (!post || !targetUser) return;
        const note = document.getElementById("share-post-note")?.value || "";
        await sharePostToUser(post, state.profile, targetUser, note);
        toast(`Publicação enviada para @${targetUser.handle}!`);
        el.textContent = "Enviado";
        el.disabled = true;
        break;
      }

      case "copy-post-link": {
        const postId = el.getAttribute("data-id") || "";
        const url = `${window.location.origin}${window.location.pathname}#/feed`;
        if (navigator.clipboard?.writeText) {
          await navigator.clipboard.writeText(url);
          toast(`Link da publicação (${postId.slice(0, 6)}) copiado!`);
        } else {
          toast("Copie o endereço da barra do navegador para compartilhar.");
        }
        state.modal = null;
        renderModalOnly();
        break;
      }

      case "delete-post": {
        const post = state.posts.find((p) => p.id === el.getAttribute("data-id"));
        if (!post) return;
        if (!window.confirm("Deseja excluir esta publicação?")) return;
        await deletePost(post);
        toast("Publicação excluída.");
        break;
      }

      case "delete-reel": {
        const reel = state.reels.find((r) => r.id === el.getAttribute("data-id"));
        if (!reel) return;
        if (!window.confirm("Deseja excluir este Reel?")) return;
        await deleteReel(reel);
        toast("Reel excluído.");
        break;
      }

      case "open-post-viewer": {
        const postId = el.getAttribute("data-id") || "";
        if (postId) {
          state.modal = { type: "post-viewer", postId };
          renderModalOnly();
        }
        break;
      }

      case "open-comments":
        openCommentsModal(
          el.getAttribute("data-type") || "post",
          el.getAttribute("data-id") || ""
        );
        break;

      case "reply-comment": {
        const handle = el.getAttribute("data-handle") || "";
        const commentId = el.getAttribute("data-comment-id") || "";
        if (handle) {
          state.replyingComment = { id: commentId, handle };
          renderModalOnly();
          const input = document.getElementById("comment-input");
          if (input) {
            const prefix = `@${handle} `;
            if (!input.value.toLowerCase().startsWith(prefix.toLowerCase())) {
              input.value = prefix + input.value.trimStart();
            }
            input.focus();
          }
        }
        break;
      }

      case "cancel-comment-reply": {
        const prevHandle = state.replyingComment?.handle || "";
        const prevVal = document.getElementById("comment-input")?.value || "";
        state.replyingComment = null;
        renderModalOnly();
        const input = document.getElementById("comment-input");
        if (input) {
          const prefix = `@${prevHandle} `;
          input.value = prevVal.toLowerCase().startsWith(prefix.toLowerCase())
            ? prevVal.slice(prefix.length)
            : prevVal;
          input.focus();
        }
        break;
      }

      case "delete-comment": {
        const postId = el.getAttribute("data-post-id");
        const commentId = el.getAttribute("data-comment-id");
        const post = state.posts.find((p) => p.id === postId);
        if (post && commentId) {
          await deletePostComment(post, commentId);
          toast("Comentário removido.");
        }
        break;
      }

      case "toggle-follow": {
        const uid = el.getAttribute("data-uid");
        const target = state.users.find((u) => u.uid === uid);
        if (!target) return;
        const nowFollowing = await toggleFollow(state.profile, target);
        toast(nowFollowing ? `Seguindo @${target.handle}` : `Deixou de seguir @${target.handle}`);
        break;
      }

      case "open-follow-list":
        state.modal = {
          type: "follow-list",
          kind: el.getAttribute("data-kind") || "followers",
          uid: el.getAttribute("data-uid") || state.authUser.uid
        };
        renderModalOnly();
        break;

      case "open-new-chat":
        state.modal = { type: "new-chat" };
        renderModalOnly();
        break;

      case "start-chat-with": {
        const other = state.users.find((u) => u.uid === el.getAttribute("data-uid"));
        if (!other) return;
        const chat = await getOrCreateChat(state.profile, other);
        state.modal = null;
        navigate("mensagens");
        attachChatMessages(chat.id);
        break;
      }

      case "select-chat":
        attachChatMessages(el.getAttribute("data-id"));
        break;

      case "close-chat":
        state.replyingTo = null;
        attachChatMessages(null);
        break;

      case "open-chat-photo":
        state.modal = { type: "photo-viewer", src: el.getAttribute("data-src") || "" };
        renderModalOnly();
        break;

      case "reply-msg": {
        const msgId = el.getAttribute("data-id");
        const found = state.chatMessages.find((m) => m.id === msgId);
        if (found) {
          state.replyingTo = found;
          render();
        }
        break;
      }

      case "cancel-reply":
        state.replyingTo = null;
        render();
        break;

      case "delete-msg": {
        const chatId = el.getAttribute("data-chat-id");
        const msgId = el.getAttribute("data-id");
        if (chatId && msgId && confirm("Apagar esta mensagem?")) {
          await softDeleteChatMessage(chatId, msgId);
          toast("Mensagem apagada.");
        }
        break;
      }

      case "toggle-block-user": {
        const targetUid = el.getAttribute("data-uid");
        const currentlyBlocked = el.getAttribute("data-blocked") === "1";
        const handle = el.getAttribute("data-handle") || "usuário";
        if (!targetUid) break;
        const ok = confirm(
          currentlyBlocked
            ? `Desbloquear @${handle}? Vocês poderão voltar a trocar mensagens.`
            : `Bloquear @${handle}? O envio de mensagens nesta conversa ficará suspenso.`
        );
        if (!ok) break;
        await toggleBlockUser(state.authUser.uid, targetUid, currentlyBlocked);
        toast(currentlyBlocked ? "Usuário desbloqueado." : "Usuário bloqueado.");
        break;
      }

      case "open-chat-report": {
        const chatId = el.getAttribute("data-chat-id") || "";
        const handle = el.getAttribute("data-handle") || "";
        state.modal = { type: "report", targetType: "CHAT", targetId: chatId, handle };
        renderModalOnly();
        break;
      }

      case "open-msg-report": {
        const chatId = el.getAttribute("data-chat-id") || "";
        const msgId = el.getAttribute("data-id") || "";
        const handle = el.getAttribute("data-handle") || "";
        const msg = state.chatMessages.find((m) => m.id === msgId);
        const snippet = msg ? (msg.messageType === "AUDIO" ? "Áudio" : msg.messageType === "PHOTO" ? "Foto" : msg.text.slice(0, 90)) : "";
        state.modal = {
          type: "report",
          targetType: "MESSAGE",
          targetId: `${chatId}__${msgId}`.slice(0, 128),
          handle,
          snippet
        };
        renderModalOnly();
        break;
      }

      case "open-support":
        state.modal = { type: "support" };
        renderModalOnly();
        break;

      case "select-support-ticket":
        attachSupportMessages(el.getAttribute("data-id"));
        break;

      case "close-support-ticket":
        attachSupportMessages(null);
        break;

      case "toggle-web-audio": {
        if (!state.activeChatId) break;
        if (state.isRecordingAudio && mediaRecorder) {
          state.isRecordingAudio = false;
          mediaRecorder.stop();
          break;
        }
        if (!navigator.mediaDevices?.getUserMedia || typeof MediaRecorder === "undefined") {
          toast("Seu navegador não suporta gravação de áudio.");
          break;
        }
        try {
          const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
          audioChunks = [];
          audioStartMs = Date.now();
          mediaRecorder = new MediaRecorder(stream);
          mediaRecorder.ondataavailable = (ev) => {
            if (ev.data && ev.data.size > 0) audioChunks.push(ev.data);
          };
          mediaRecorder.onstop = async () => {
            stream.getTracks().forEach((t) => t.stop());
            const durationSec = Math.max(1, Math.min(30, Math.round((Date.now() - audioStartMs) / 1000)));
            const blob = new Blob(audioChunks, { type: mediaRecorder?.mimeType || "audio/webm" });
            mediaRecorder = null;
            audioChunks = [];
            if (blob.size > 140000) {
              toast("Áudio muito grande. Grave até 30 segundos.");
              render();
              return;
            }
            const reader = new FileReader();
            reader.onloadend = async () => {
              const dataUrl = String(reader.result || "");
              const chat = state.chats.find((c) => c.id === state.activeChatId);
              if (chat && dataUrl.startsWith("data:audio/") && dataUrl.length <= 200000) {
                const otherUid = (chat.participantIds || []).find((id) => id !== state.authUser.uid) || state.authUser.uid;
                await sendChatMessage(chat, state.profile, otherUid, "Mensagem de voz", {
                  messageType: "AUDIO",
                  audioDurationSec: durationSec,
                  audioDataUrl: dataUrl
                });
              }
              render();
            };
            reader.readAsDataURL(blob);
          };
          mediaRecorder.start();
          state.isRecordingAudio = true;
          render();
        } catch {
          toast("Permissão de microfone negada.");
          state.isRecordingAudio = false;
          render();
        }
        break;
      }

      case "open-notif": {
        const notifId = el.getAttribute("data-id");
        const actorId = el.getAttribute("data-actor");
        const type = el.getAttribute("data-type");
        const targetId = el.getAttribute("data-target");
        const handle = el.getAttribute("data-handle");
        const message = el.getAttribute("data-message") || "";
        if (notifId) markNotificationRead(notifId);
        if (type === "MESSAGE" && (handle === "suportezuppy" || message.startsWith("Suporte Zuppy:"))) {
          state.modal = { type: "support" };
          renderModalOnly();
          if (targetId) attachSupportMessages(targetId);
        } else if (type === "MESSAGE" && targetId) {
          navigate("mensagens");
          attachChatMessages(targetId);
        } else if (actorId) {
          navigate("perfil", actorId);
        }
        break;
      }

      case "open-edit-profile":
        state.modal = { type: "edit-profile" };
        renderModalOnly();
        break;

      case "open-profile-qr":
        state.modal = { type: "profile-qr", uid: el.getAttribute("data-uid") || state.authUser?.uid };
        renderModalOnly();
        break;

      case "copy-profile-link": {
        const url = el.getAttribute("data-url") || "";
        if (url) {
          try {
            await navigator.clipboard.writeText(url);
            toast("Link do perfil copiado!");
          } catch {
            toast("Copie o link exibido acima.");
          }
        }
        break;
      }

      case "open-creator-insights":
        state.modal = { type: "creator-insights" };
        renderModalOnly();
        break;

      case "open-highlights-manager":
        state.modal = { type: "highlights-manager" };
        renderModalOnly();
        break;

      case "toggle-story-highlight": {
        const storyId = el.getAttribute("data-id") || "";
        const permanent = el.getAttribute("data-permanent") === "1";
        if (!storyId) return;
        let title = "";
        if (permanent) {
          const current = (state.stories || []).find((s) => s.id === storyId);
          const input = window.prompt("Título do Destaque (até 30 caracteres):", current?.highlightTitle || "Novidades");
          if (input === null) return;
          title = input.trim().slice(0, 30) || "Destaque";
        }
        await toggleStoryHighlight(storyId, title, permanent);
        toast(permanent ? "Story fixado nos Destaques!" : "Removido dos Destaques.");
        render();
        break;
      }

      case "open-report":
        state.modal = {
          type: "report",
          targetType: el.getAttribute("data-type") || "POST",
          targetId: el.getAttribute("data-id") || "",
          handle: el.getAttribute("data-handle") || "",
          snippet: el.getAttribute("data-snippet") || ""
        };
        renderModalOnly();
        break;

      case "open-lgpd":
        state.modal = { type: "lgpd" };
        renderModalOnly();
        break;

      case "submit-reacceptance": {
        const docs = state.modal?.docs || [];
        const checks = [...document.querySelectorAll(".reaccept-chk")];
        if (!checks.every((c) => c.checked)) {
          toast("Confirme todos os documentos obrigatórios para continuar.");
          return;
        }
        const termsDoc = docs.find((d) => d.docId === "terms_of_use") || null;
        const privacyDoc = docs.find((d) => d.docId === "privacy_policy") || null;
        await recordLegalAcceptances({
          user: state.authUser,
          termsDoc,
          privacyDoc,
          optionalGranted: false,
          optionalDocVersion: null
        });
        toast("Aceite atualizado com sucesso!");
        state.modal = null;
        render();
        break;
      }

      default:
        break;
    }
  } catch (err) {
    console.error("Action error:", action, err);
    toast(err?.message || "Não foi possível concluir a ação.");
  }
});

document.addEventListener("submit", async (e) => {
  const form = e.target;
  if (!(form instanceof HTMLFormElement)) return;
  e.preventDefault();

  try {
    if (form.id === "create-post-form") {
      const caption = document.getElementById("post-caption")?.value || "";
      const location = document.getElementById("post-location")?.value || "";
      const rawUrls = (document.getElementById("post-media-url")?.value || "")
        .split(",")
        .map((s) => s.trim())
        .filter((s) => /^https?:\/\//i.test(s))
        .slice(0, 5);
      const mediaKeys = rawUrls.length ? rawUrls : (state.modal?.mediaKeys || []).filter((k) => /^https?:\/\//i.test(k));
      if (!mediaKeys.length) {
        toast("Informe a URL de uma imagem sua para publicar.");
        return;
      }
      const pollQuestion = state.modal?.withPoll ? (document.getElementById("poll-question")?.value || "") : "";
      const pollOptions = state.modal?.withPoll
        ? [0, 1, 2, 3].map((i) => document.getElementById(`poll-opt-${i}`)?.value || "")
        : [];
      if (state.modal?.withPoll) {
        const filledOpts = pollOptions.map((o) => o.trim()).filter(Boolean);
        if (pollQuestion.trim().length < 3 || filledOpts.length < 2) {
          toast("Para enquete, informe uma pergunta e pelo menos 2 opções.");
          return;
        }
      }
      await createPost({ author: state.profile, caption, location, mediaKeys, pollQuestion, pollOptions });
      state.modal = null;
      toast(pollQuestion.trim() ? "Enquete publicada!" : "Publicação enviada!");
      navigate("feed");
    } else if (form.id === "story-reply-form") {
      const storyId = form.getAttribute("data-story-id");
      const input = document.getElementById("story-reply-input");
      const text = (input?.value || "").trim();
      const story = state.stories.find((s) => s.id === storyId);
      if (story && text) {
        const targetUser = state.users.find((u) => (u.uid || u.id) === story.authorId) || null;
        if (input) input.value = "";
        await replyToStory({ story, actor: state.profile, targetUser, text });
        toast("Resposta enviada na conversa!");
      }
    } else if (form.id === "create-story-form") {
      const caption = document.getElementById("story-caption")?.value || "";
      const highlightTitle = document.getElementById("story-highlight")?.value || "";
      const mediaKey = (document.getElementById("story-media-url")?.value || "").trim();
      if (!/^https?:\/\//i.test(mediaKey)) {
        toast("Informe uma URL de imagem válida para o Story.");
        return;
      }
      await createStory({ author: state.profile, mediaKey, caption, highlightTitle });
      state.modal = null;
      toast("Story publicado por 24h!");
      render();
    } else if (form.id === "create-reel-form") {
      const caption = document.getElementById("reel-caption")?.value || "";
      const musicTitle = document.getElementById("reel-music")?.value || "Som Original";
      const musicArtist = document.getElementById("reel-artist")?.value || state.profile.displayName;
      const mediaKey = (document.getElementById("reel-media-url")?.value || "").trim();
      if (!/^https?:\/\//i.test(mediaKey)) {
        toast("Informe uma URL de imagem válida para a capa do Reel.");
        return;
      }
      await createReel({ author: state.profile, mediaKey, caption, musicTitle, musicArtist });
      state.modal = null;
      toast("Reel publicado!");
      navigate("reels");
    } else if (form.id === "comment-form") {
      const input = document.getElementById("comment-input");
      const text = input?.value || "";
      if (!text.trim()) return;
      if (state.modal?.targetType === "reel") {
        const reel = state.reels.find((r) => r.id === state.modal.targetId);
        if (reel) await addReelComment(reel, state.profile, text);
      } else {
        const post = state.posts.find((p) => p.id === state.modal.targetId);
        if (post) await addPostComment(post, state.profile, text);
      }
      state.replyingComment = null;
      if (input) input.value = "";
      renderModalOnly();
    } else if (form.id === "chat-send-form") {
      const input = document.getElementById("chat-msg-input");
      const text = input?.value || "";
      if (!text.trim() || !state.activeChatId) return;
      const chat = state.chats.find((c) => c.id === state.activeChatId);
      if (!chat) return;
      const otherUid = (chat.participantIds || []).find((id) => id !== state.authUser.uid) || state.authUser.uid;
      if (state.blockedIds.includes(otherUid)) return;
      const rep = state.replyingTo;
      state.replyingTo = null;
      if (input) input.value = "";
      await sendChatMessage(chat, state.profile, otherUid, text, {
        replyToMessageId: rep?.id || "",
        replyToText: rep ? (rep.text || (rep.messageType === "AUDIO" ? "Áudio" : "Foto")).slice(0, 200) : "",
        replyToSenderId: rep?.senderId || ""
      });
    } else if (form.id === "edit-profile-form") {
      const avatarInput = (document.getElementById("prof-avatar")?.value || "").trim();
      const coverInput = (document.getElementById("prof-cover")?.value || "").trim();
      const bioLinkInput = (document.getElementById("prof-biolink")?.value || "").trim();
      await updateOwnProfile(state.authUser.uid, {
        displayName: document.getElementById("prof-name")?.value,
        handle: document.getElementById("prof-handle")?.value,
        bio: document.getElementById("prof-bio")?.value,
        bioLink: bioLinkInput,
        avatarKey: avatarInput || state.profile?.avatarKey || "mascot",
        coverKey: coverInput || state.profile?.coverKey || "cover",
        privateAccount: Boolean(document.getElementById("prof-private")?.checked)
      });
      state.modal = null;
      toast("Perfil atualizado!");
      render();
    } else if (form.id === "promote-post-form") {
      const postId = form.getAttribute("data-post-id");
      const label = document.getElementById("promote-label")?.value || "Destaque";
      const hours = Number(document.getElementById("promote-duration")?.value || 72);
      await setPostPromoted(postId, true, label, hours);
      state.modal = null;
      renderModalOnly();
      toast("Publicação promovida com sucesso!");
    } else if (form.id === "report-form") {
      const reasonInput = document.getElementById("report-reason")?.value || "";
      const targetType = state.modal?.targetType || "POST";
      const targetId = state.modal?.targetId || "";
      const handle = state.modal?.handle || "";
      const snippet = state.modal?.snippet || "";
      const openSupport = Boolean(document.getElementById("report-open-support")?.checked);
      const formattedReason =
        targetType === "CHAT" || targetType === "MESSAGE"
          ? `[${targetType === "CHAT" ? "Conversa" : "Mensagem"} com @${handle}] ${reasonInput}${snippet ? ` · "${snippet}"` : ""}`
          : targetType === "COMMENT"
            ? `[Comentário de @${handle}] ${reasonInput}${snippet ? ` · "${snippet}"` : ""}`
            : reasonInput;
      await submitReport({
        reporterId: state.authUser.uid,
        targetType,
        targetId,
        reason: formattedReason
      });
      if (openSupport && (targetType === "CHAT" || targetType === "MESSAGE")) {
        const ticketId = await createSupportTicket({
          user: state.profile,
          subject: targetType === "CHAT" ? `Análise de conversa com @${handle}` : `Análise de mensagem de @${handle}`,
          category: "DENUNCIA",
          firstMessage: `Enviei um relato para análise.\nMotivo: ${reasonInput}\n${snippet ? `Conteúdo: "${snippet}"\n` : ""}Alvo: ${targetId}`
        });
        state.modal = { type: "support" };
        renderModalOnly();
        attachSupportMessages(ticketId);
        toast("Relato enviado e chamado aberto no suporte!");
      } else {
        state.modal = null;
        toast("Denúncia registrada para moderação.");
        render();
      }
    } else if (form.id === "support-new-form") {
      const ticketId = await createSupportTicket({
        user: state.profile,
        category: document.getElementById("support-category")?.value || "PROBLEMA",
        subject: document.getElementById("support-subject")?.value || "",
        firstMessage: document.getElementById("support-message")?.value || ""
      });
      attachSupportMessages(ticketId);
      toast("Atendimento iniciado!");
    } else if (form.id === "support-msg-form") {
      const input = document.getElementById("support-msg-input");
      const text = input?.value || "";
      const ticket = state.supportTickets.find((t) => t.id === state.activeSupportTicketId);
      if (ticket && text.trim()) {
        if (input) input.value = "";
        await sendSupportMessage({ ticket, sender: state.profile, text });
      }
    } else if (form.id === "lgpd-form") {
      await submitDataRequest({
        user: state.authUser,
        requestType: document.getElementById("lgpd-type")?.value || "PRIVACY_CONTACT",
        details: document.getElementById("lgpd-details")?.value
      });
      state.modal = null;
      toast("Solicitação LGPD registrada com sucesso!");
      render();
    } else if (form.id === "moderation-appeal-form") {
      const msg = document.getElementById("appeal-message-input")?.value || "";
      await submitModerationAppeal({ user: state.profile, message: msg });
      toast("Apelação enviada! Nossa equipe irá analisar em breve.");
      render();
    }
  } catch (err) {
    console.error("Form error:", form.id, err);
    toast(err?.message || "Erro ao enviar formulário.");
  }
});

window.addEventListener("hashchange", () => {
  parseHashRoute();
  render();
});

/* ---------------- Boot ---------------- */

(async function init() {
  applyTheme(state.theme);
  parseHashRoute();

  observeLegalDocuments((docs) => {
    state.legalDocs = { ...DEFAULT_LEGAL_SUMMARIES, ...docs };
    checkReacceptanceGate();
    render();
  });

  await consumeRedirectAuth();

  observeAuth(async (user) => {
    state.booting = false;
    if (!user) {
      clearSubscriptions();
      state.authUser = null;
      state.profile = null;
      state.acceptances = [];
      state.acceptancesLoaded = false;
      render();
      return;
    }

    state.authUser = user;
    try {
      state.profile = await ensureUserProfile(user);
      state.recentAccounts = recordRecentAccount(user, state.profile);
      await flushConsentDraft(user);
      startUserSubscriptions(user.uid);
    } catch (err) {
      console.error("Profile init error:", err);
      toast(`Erro ao carregar perfil: ${err?.message || "verifique a conexão."}`);
    }
    render();
  });

  document.addEventListener("visibilitychange", () => {
    const uid = state.authUser?.uid;
    if (!uid) return;
    setUserOnlineStatus(uid, document.visibilityState === "visible");
  });

  window.addEventListener("pagehide", () => {
    const uid = state.authUser?.uid;
    if (!uid) return;
    setUserOnlineStatus(uid, false);
  });
})();
