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
  deletePost,
  deletePostComment,
  ensureUserProfile,
  getOrCreateChat,
  isPostLikedBy,
  isReelLikedBy,
  logoutUser,
  markChatRead,
  markNotificationRead,
  observeAuth,
  observeChatMessages,
  observeChats,
  observeFollows,
  observeLegalDocuments,
  observeNotifications,
  observePostComments,
  observePosts,
  observeReelComments,
  observeReels,
  observeStories,
  observeUserAcceptances,
  observeUsers,
  recordLegalAcceptances,
  sendChatMessage,
  signInWithGoogle,
  submitDataRequest,
  submitReport,
  toggleFollow,
  togglePostLike,
  toggleReelLike,
  updateOwnProfile
} from "./data.js";
import { renderAppShell, renderAuthScreen, renderModal } from "./ui.js";
import { DEFAULT_LEGAL_SUMMARIES } from "./utils.js";

const DRAFT_KEY = "zuppy_web_consent_draft";
const THEME_KEY = "zuppy_web_theme";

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
  activeComments: [],
  likedPosts: {},
  likedReels: {},
  carouselIndex: {},
  activeHashtag: "",
  searchQuery: "",
  modal: null
};

let unsubs = [];
let chatMsgUnsub = null;
let commentsUnsub = null;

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
  const valid = ["feed", "explorar", "reels", "mensagens", "notificacoes", "perfil"];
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

function clearSubscriptions() {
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

  unsubs.push(
    observeUsers((users) => {
      state.users = users;
      const freshMe = users.find((u) => u.uid === uid);
      if (freshMe) state.profile = freshMe;
      render();
    }),
    observePosts(async (posts) => {
      state.posts = posts;
      await hydrateLikeStates(uid);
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
    })
  );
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

  const searchFocused = document.activeElement?.id === "explore-search-input";
  const searchPos = searchFocused ? document.activeElement.selectionStart : null;

  if (!state.authUser || !state.profile) {
    app.className = "";
    app.innerHTML = renderAuthScreen(state);
  } else {
    app.className = "";
    app.innerHTML = renderAppShell(state);
  }

  renderModalOnly();

  if (searchFocused) {
    const input = document.getElementById("explore-search-input");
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
  if (target instanceof HTMLInputElement && target.id === "explore-search-input") {
    state.searchQuery = target.value;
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
          state.authError =
            err?.code === "auth/unauthorized-domain"
              ? "Este domínio Web ainda não foi autorizado em Firebase Authentication → Authorized domains."
              : err?.code === "auth/popup-closed-by-user"
                ? "Login cancelado."
                : err?.message || "Não foi possível entrar com Google.";
        } finally {
          state.authBusy = false;
          render();
        }
        break;

      case "logout":
        clearSubscriptions();
        await logoutUser();
        state.authUser = null;
        state.profile = null;
        state.modal = null;
        state.activeChatId = null;
        state.likedPosts = {};
        state.likedReels = {};
        state.acceptancesLoaded = false;
        render();
        break;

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

      case "open-create-post":
        state.modal = { type: "create-post", mediaKeys: ["rooftop"] };
        renderModalOnly();
        break;

      case "toggle-post-media": {
        const key = el.getAttribute("data-key");
        const list = [...(state.modal?.mediaKeys || [])];
        if (list.includes(key)) {
          if (list.length > 1) list.splice(list.indexOf(key), 1);
        } else if (list.length < 5) {
          list.push(key);
        }
        state.modal = { ...state.modal, mediaKeys: list };
        renderModalOnly();
        break;
      }

      case "open-create-story":
        state.modal = { type: "create-story", mediaKey: "rooftop" };
        renderModalOnly();
        break;

      case "select-story-media":
        state.modal = { ...state.modal, mediaKey: el.getAttribute("data-key") || "rooftop" };
        renderModalOnly();
        break;

      case "open-story":
        state.modal = { type: "story-viewer", storyId: el.getAttribute("data-id") };
        renderModalOnly();
        break;

      case "open-create-reel":
        state.modal = { type: "create-reel", mediaKey: "studio" };
        renderModalOnly();
        break;

      case "select-reel-media":
        state.modal = { ...state.modal, mediaKey: el.getAttribute("data-key") || "studio" };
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

      case "share-post": {
        const postId = el.getAttribute("data-id");
        const url = `${window.location.origin}${window.location.pathname}#/feed`;
        if (navigator.clipboard?.writeText) {
          await navigator.clipboard.writeText(url);
          toast(`Link da publicação (${postId.slice(0, 6)}) copiado!`);
        } else {
          toast("Copie o endereço da barra do navegador para compartilhar.");
        }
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

      case "open-comments":
        openCommentsModal(
          el.getAttribute("data-type") || "post",
          el.getAttribute("data-id") || ""
        );
        break;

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
        attachChatMessages(null);
        break;

      case "open-notif": {
        const notifId = el.getAttribute("data-id");
        const actorId = el.getAttribute("data-actor");
        if (notifId) markNotificationRead(notifId);
        if (actorId) navigate("perfil", actorId);
        break;
      }

      case "open-edit-profile":
        state.modal = { type: "edit-profile" };
        renderModalOnly();
        break;

      case "open-report":
        state.modal = {
          type: "report",
          targetType: el.getAttribute("data-type") || "POST",
          targetId: el.getAttribute("data-id") || ""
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
      const mediaKeys = state.modal?.mediaKeys || ["rooftop"];
      await createPost({ author: state.profile, caption, location, mediaKeys });
      state.modal = null;
      toast("Publicação enviada!");
      navigate("feed");
    } else if (form.id === "create-story-form") {
      const caption = document.getElementById("story-caption")?.value || "";
      const highlightTitle = document.getElementById("story-highlight")?.value || "";
      const mediaKey = state.modal?.mediaKey || "rooftop";
      await createStory({ author: state.profile, mediaKey, caption, highlightTitle });
      state.modal = null;
      toast("Story publicado por 24h!");
      render();
    } else if (form.id === "create-reel-form") {
      const caption = document.getElementById("reel-caption")?.value || "";
      const musicTitle = document.getElementById("reel-music")?.value || "Som Original";
      const musicArtist = document.getElementById("reel-artist")?.value || state.profile.displayName;
      const mediaKey = state.modal?.mediaKey || "studio";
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
      if (input) input.value = "";
    } else if (form.id === "chat-send-form") {
      const input = document.getElementById("chat-msg-input");
      const text = input?.value || "";
      if (!text.trim() || !state.activeChatId) return;
      const chat = state.chats.find((c) => c.id === state.activeChatId);
      if (!chat) return;
      const otherUid = (chat.participantIds || []).find((id) => id !== state.authUser.uid) || state.authUser.uid;
      if (input) input.value = "";
      await sendChatMessage(chat, state.profile, otherUid, text);
    } else if (form.id === "edit-profile-form") {
      await updateOwnProfile(state.authUser.uid, {
        displayName: document.getElementById("prof-name")?.value,
        handle: document.getElementById("prof-handle")?.value,
        bio: document.getElementById("prof-bio")?.value,
        avatarKey: document.getElementById("prof-avatar")?.value,
        coverKey: document.getElementById("prof-cover")?.value,
        privateAccount: Boolean(document.getElementById("prof-private")?.checked)
      });
      state.modal = null;
      toast("Perfil atualizado!");
      render();
    } else if (form.id === "report-form") {
      await submitReport({
        reporterId: state.authUser.uid,
        targetType: state.modal?.targetType || "POST",
        targetId: state.modal?.targetId || "",
        reason: document.getElementById("report-reason")?.value
      });
      state.modal = null;
      toast("Denúncia registrada para moderação.");
      render();
    } else if (form.id === "lgpd-form") {
      await submitDataRequest({
        user: state.authUser,
        requestType: document.getElementById("lgpd-type")?.value || "PRIVACY_CONTACT",
        details: document.getElementById("lgpd-details")?.value
      });
      state.modal = null;
      toast("Solicitação LGPD registrada com sucesso!");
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
      await flushConsentDraft(user);
      startUserSubscriptions(user.uid);
    } catch (err) {
      console.error("Profile init error:", err);
      toast(`Erro ao carregar perfil: ${err?.message || "verifique a conexão."}`);
    }
    render();
  });
})();
