/* ==========================================================================
   ZUPPY WEB — Renderizadores de telas e modais (todos os campos escapados)
   ========================================================================== */

import { OFFICIAL_SITE_URL } from "./firebase-config.js";
import {
  DEFAULT_LEGAL_SUMMARIES,
  MEDIA_PRESETS,
  escapeHtml,
  formatRelativeTime,
  getIcon,
  renderRichText,
  resolveAvatar,
  resolveCover,
  resolveMedia,
  verifiedBadgeHtml,
  verifiedBadgePillHtml
} from "./utils.js";

function userById(state, uid) {
  return state.users.find((u) => (u.uid || u.id) === uid) || null;
}

function isFollowing(state, targetUid) {
  const myUid = state.authUser?.uid;
  return state.follows.some((f) => f.followerId === myUid && f.targetId === targetUid);
}

export function renderAuthScreen(state) {
  const termsDoc = state.legalDocs.terms_of_use || DEFAULT_LEGAL_SUMMARIES.terms_of_use;
  const privacyDoc = state.legalDocs.privacy_policy || DEFAULT_LEGAL_SUMMARIES.privacy_policy;
  const canProceed = state.authConsent.terms && state.authConsent.privacy;

  return `
    <div class="auth-page">
      <section class="auth-hero">
        <div class="auth-hero-brand">
          <img src="assets/zuppy-logo.jpg" alt="Logotipo oficial do Zuppy" />
          <span>Zuppy</span>
        </div>
        <div>
          <h1>Sua rede social em qualquer navegador.</h1>
          <p>
            Conectado ao mesmo banco de dados Firebase do aplicativo Android. Compartilhe fotos,
            Stories e Reels, siga criadores e converse em tempo real com privacidade.
          </p>
          <div class="auth-hero-preview" aria-hidden="true">
            <img src="assets/zuppy-rooftop.jpg" alt="" />
            <img src="assets/zuppy-studio.jpg" alt="" />
            <img src="assets/zuppy-cover.jpg" alt="" />
          </div>
        </div>
        <div class="small" style="color:#94a3b8;">
          <a href="${escapeHtml(OFFICIAL_SITE_URL)}" style="color:#7dd3fc;font-weight:600;">Conhecer o site oficial →</a>
        </div>
      </section>

      <section class="auth-panel">
        <div class="auth-card">
          <h2>Entrar no Zuppy</h2>
          <p class="muted">Use sua Conta Google para entrar ou criar sua conta gratuitamente.</p>

          ${state.authError ? `<div class="alert-box">${escapeHtml(state.authError)}</div>` : ""}

          <div class="consent-box">
            <label class="consent-item">
              <input type="checkbox" id="chk-terms" ${state.authConsent.terms ? "checked" : ""} />
              <span>
                Li e aceito os
                <button type="button" class="link-inline" data-action="open-legal" data-doc="terms_of_use">
                  Termos de Uso (v${escapeHtml(termsDoc.version || "1.0")})
                </button>.
              </span>
            </label>
            <label class="consent-item">
              <input type="checkbox" id="chk-privacy" ${state.authConsent.privacy ? "checked" : ""} />
              <span>
                Declaro ciência da
                <button type="button" class="link-inline" data-action="open-legal" data-doc="privacy_policy">
                  Política de Privacidade (v${escapeHtml(privacyDoc.version || "1.0")})
                </button>.
              </span>
            </label>
            <label class="consent-item">
              <input type="checkbox" id="chk-optional" ${state.authConsent.optional ? "checked" : ""} />
              <span class="muted">
                (Opcional) Desejo receber novidades e comunicações do Zuppy.
              </span>
            </label>
          </div>

          <button
            type="button"
            class="btn-primary btn-block"
            data-action="google-signin"
            ${!canProceed || state.authBusy ? "disabled" : ""}
          >
            ${state.authBusy ? "Conectando…" : "Continuar com Google"}
          </button>

          ${
            (state.recentAccounts || []).length
              ? `<div class="recent-accounts-list">
                   <div class="muted small" style="font-weight:600;margin-top:6px;">Contas já logadas neste dispositivo</div>
                   ${state.recentAccounts
                     .map(
                       (acc) => `
                     <div class="saved-account-card">
                       <button type="button" class="saved-account-main" data-action="switch-google-account" data-email="${escapeHtml(acc.email || "")}" ${state.authBusy ? "disabled" : ""}>
                         <img class="avatar avatar-sm" src="${escapeHtml(resolveAvatar({ avatarKey: acc.avatarKey }))}" alt="" />
                         <div class="saved-account-meta">
                           <div class="saved-account-name">
                             <span>${escapeHtml(acc.displayName || acc.handle || "Conta Zuppy")}</span>
                             ${verifiedBadgeHtml({ verified: acc.badgeType && acc.badgeType !== "NONE", badgeType: acc.badgeType }, 13)}
                           </div>
                           <div class="saved-account-sub">${acc.handle ? `@${escapeHtml(acc.handle)} · ` : ""}${escapeHtml(acc.email || "")}</div>
                         </div>
                       </button>
                       <button type="button" class="icon-btn" data-action="remove-saved-account" data-uid="${escapeHtml(acc.uid || "")}" data-email="${escapeHtml(acc.email || "")}" aria-label="Remover conta da lista">${getIcon("close", 15)}</button>
                     </div>`
                     )
                     .join("")}
                 </div>`
              : ""
          }

          <div class="auth-footer">
            <span class="muted">Verificação sempre gratuita</span>
            <button type="button" class="btn-ghost btn-sm" data-action="toggle-theme">
              ${state.theme === "dark" ? getIcon("sun", 16) : getIcon("moon", 16)}
              <span>${state.theme === "dark" ? "Claro" : "Escuro"}</span>
            </button>
          </div>
        </div>
      </section>
    </div>
  `;
}

export function renderAppShell(state) {
  const me = state.profile;
  const unreadNotifs = state.notifications.filter((n) => !n.read).length;
  const unreadChats = state.chats.filter((c) => (c.unreadBy || []).includes(me.uid)).length;
  const navItems = [
    { id: "feed", label: "Início", icon: "home", badge: 0 },
    { id: "explorar", label: "Explorar", icon: "compass", badge: 0 },
    { id: "reels", label: "Reels", icon: "reels", badge: 0 },
    { id: "mensagens", label: "Mensagens", icon: "chat", badge: unreadChats },
    { id: "notificacoes", label: "Notificações", icon: "bell", badge: unreadNotifs },
    { id: "perfil", label: "Perfil", icon: "user", badge: 0 }
  ];

  const mainContent = renderMainRoute(state);
  const suggestions = state.users
    .filter((u) => u.uid !== me.uid && !u.banned)
    .slice(0, 5);

  return `
    <div class="topbar-mobile">
      <div class="brand-row">
        <img src="assets/zuppy-logo.jpg" alt="Zuppy" />
        <span>Zuppy</span>
      </div>
      <div style="display:flex;align-items:center;gap:6px;">
        <button type="button" class="icon-btn" data-action="open-create-post" aria-label="Criar publicação">
          ${getIcon("plus", 20)}
        </button>
        <button type="button" class="icon-btn" data-action="open-route" data-route="notificacoes" aria-label="Notificações">
          ${getIcon("bell", 20)}
        </button>
        <button type="button" class="icon-btn" data-action="toggle-theme" aria-label="Alternar tema">
          ${state.theme === "dark" ? getIcon("sun", 19) : getIcon("moon", 19)}
        </button>
      </div>
    </div>

    <div class="shell">
      <aside class="sidebar" aria-label="Navegação principal">
        <div class="brand-row">
          <img src="assets/zuppy-logo.jpg" alt="Logotipo Zuppy" />
          <span>Zuppy</span>
        </div>

        ${navItems
          .map(
            (item) => `
          <button
            type="button"
            class="nav-item ${state.route === item.id && !(item.id === "perfil" && state.profileTargetUid && state.profileTargetUid !== me.uid) ? "active" : ""}"
            data-action="open-route"
            data-route="${item.id}"
          >
            ${getIcon(item.icon, 20)}
            <span>${item.label}</span>
            ${item.badge > 0 ? `<span class="count-badge">${item.badge > 99 ? "99+" : item.badge}</span>` : ""}
          </button>`
          )
          .join("")}

        <button type="button" class="btn-primary btn-block" style="margin-top:8px;" data-action="open-create-post">
          ${getIcon("plus", 18)}
          <span>Criar publicação</span>
        </button>

        <div class="sidebar-footer">
          <div class="mini-user">
            <img src="${escapeHtml(resolveAvatar(me))}" alt="${escapeHtml(me.displayName)}" />
            <div class="mini-user-meta">
              <div class="mini-user-name">
                <span>${escapeHtml(me.displayName)}</span>
                ${verifiedBadgeHtml(me, 14)}
              </div>
              <div class="mini-user-handle">@${escapeHtml(me.handle)}</div>
            </div>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <button type="button" class="btn-ghost btn-sm" style="flex:1;" data-action="toggle-theme">
              ${state.theme === "dark" ? getIcon("sun", 16) : getIcon("moon", 16)}
              <span>${state.theme === "dark" ? "Claro" : "Escuro"}</span>
            </button>
            <button type="button" class="btn-ghost btn-sm" data-action="open-account-switcher" aria-label="Alterar conta">
              ${getIcon("user", 16)}
              <span>Trocar</span>
            </button>
            <button type="button" class="btn-ghost btn-sm" data-action="logout" aria-label="Sair">
              ${getIcon("logout", 16)}
              <span>Sair</span>
            </button>
          </div>
        </div>
      </aside>

      <main class="main-col">${mainContent}</main>

      <aside class="right-panel" aria-label="Sugestões e links">
        <div class="panel-card">
          <h3>Pessoas no Zuppy</h3>
          ${
            suggestions.length
              ? suggestions
                  .map((u) => {
                    const following = isFollowing(state, u.uid);
                    return `
                <div class="user-row">
                  <button type="button" class="user-row-click" data-action="open-profile" data-uid="${escapeHtml(u.uid)}">
                    <img class="avatar avatar-sm" src="${escapeHtml(resolveAvatar(u))}" alt="${escapeHtml(u.displayName)}" />
                    <div style="min-width:0;flex:1;">
                      <div class="user-name-line">
                        <span>${escapeHtml(u.displayName)}</span>
                        ${verifiedBadgeHtml(u, 14)}
                      </div>
                      <div class="muted small">@${escapeHtml(u.handle)}</div>
                    </div>
                  </button>
                  <button
                    type="button"
                    class="${following ? "btn-secondary" : "btn-primary"} btn-sm"
                    data-action="toggle-follow"
                    data-uid="${escapeHtml(u.uid)}"
                  >
                    ${following ? "Seguindo" : "Seguir"}
                  </button>
                </div>`;
                  })
                  .join("")
              : `<p class="muted small">Ainda não há outros perfis carregados.</p>`
          }
        </div>

        <div class="panel-card">
          <h3>Zuppy</h3>
          <p class="muted small" style="margin:0 0 12px;line-height:1.5;">
            Selo azul identifica contas Verificadas e Criadores. Selo amarelo identifica Empresas e Oficiais. A verificação é sempre gratuita.
          </p>
          <div style="display:flex;flex-wrap:wrap;gap:8px;">
            <button type="button" class="btn-ghost btn-sm" data-action="open-support">
              Suporte${state.supportTickets?.filter((t) => t.unreadByUser).length ? ` (${state.supportTickets.filter((t) => t.unreadByUser).length})` : ""}
            </button>
            <button type="button" class="btn-ghost btn-sm" data-action="open-legal" data-doc="terms_of_use">Termos</button>
            <button type="button" class="btn-ghost btn-sm" data-action="open-legal" data-doc="privacy_policy">Privacidade</button>
            <a class="btn-ghost btn-sm" href="${escapeHtml(OFFICIAL_SITE_URL)}">Site oficial</a>
          </div>
        </div>
      </aside>
    </div>

    <nav class="bottom-nav" aria-label="Navegação inferior">
      ${[
        { id: "feed", label: "Início", icon: "home", badge: 0 },
        { id: "explorar", label: "Explorar", icon: "compass", badge: 0 },
        { id: "reels", label: "Reels", icon: "reels", badge: 0 },
        { id: "mensagens", label: "Chat", icon: "chat", badge: unreadChats },
        { id: "perfil", label: "Perfil", icon: "user", badge: 0 }
      ]
        .map(
          (item) => `
        <button
          type="button"
          class="nav-btn ${state.route === item.id ? "active" : ""}"
          data-action="open-route"
          data-route="${item.id}"
        >
          ${getIcon(item.icon, 21)}
          <span>${item.label}</span>
          ${item.badge > 0 ? `<span class="count-badge">${item.badge}</span>` : ""}
        </button>`
        )
        .join("")}
    </nav>
  `;
}

function renderMainRoute(state) {
  switch (state.route) {
    case "explorar":
      return renderExploreView(state);
    case "reels":
      return renderReelsView(state);
    case "mensagens":
      return renderMessagesView(state);
    case "notificacoes":
      return renderNotificationsView(state);
    case "perfil":
      return renderProfileView(state);
    default:
      return renderFeedView(state);
  }
}

function renderFeedView(state) {
  const me = state.profile;
  const activeTag = state.activeHashtag;
  const posts = activeTag
    ? state.posts.filter((p) => (p.hashtags || []).includes(activeTag) || String(p.caption || "").toLowerCase().includes(`#${activeTag}`))
    : state.posts;

  const stories = state.stories;
  const dismissed = new Set(state.dismissedAnnouncementIds || []);
  const activeAnnouncements = (state.announcements || []).filter((a) => a.active !== false && !dismissed.has(a.id));
  const draftsCount = (state.drafts || []).length;

  return `
    <div class="page-header">
      <h1>Início</h1>
      <button type="button" class="btn-secondary btn-sm" data-action="open-create-story">
        ${getIcon("plus", 15)}
        <span>Novo Story</span>
      </button>
    </div>

    ${
      activeAnnouncements.length
        ? activeAnnouncements
            .slice(0, 2)
            .map((a) => {
              const sev = a.severity === "ALERT" ? "ALERT" : a.severity === "UPDATE" ? "UPDATE" : "INFO";
              const tagLabel = sev === "ALERT" ? "Alerta Oficial" : sev === "UPDATE" ? "Novidade Zuppy" : "Aviso Oficial";
              return `
                <div class="announcement-banner severity-${sev}">
                  <div style="min-width:0;flex:1;">
                    <span class="announcement-tag">${tagLabel}</span>
                    <div style="font-size:14px;font-weight:700;">${escapeHtml(a.title || "Zuppy")}</div>
                    <div class="small muted" style="margin-top:2px;line-height:1.45;">${escapeHtml(a.message || "")}</div>
                  </div>
                  <button type="button" class="icon-btn" data-action="dismiss-announcement" data-id="${escapeHtml(a.id)}" aria-label="Dispensar aviso">
                    ${getIcon("close", 16)}
                  </button>
                </div>`;
            })
            .join("")
        : ""
    }

    <div class="feed-shortcuts" aria-label="Atalhos rápidos">
      <button type="button" class="shortcut-chip" data-action="open-create-post" data-mode="post">${getIcon("plus", 14)}<span>Novo post</span></button>
      <button type="button" class="shortcut-chip" data-action="open-create-post" data-mode="poll">📊<span>Enquete</span></button>
      <button type="button" class="shortcut-chip" data-action="open-create-story">✨<span>Story</span></button>
      <button type="button" class="shortcut-chip" data-action="open-create-post" data-mode="drafts">📝<span>Rascunhos${draftsCount > 0 ? ` (${draftsCount})` : ""}</span></button>
    </div>

    <div class="stories-strip" aria-label="Stories">
      <button type="button" class="story-chip" data-action="open-create-story">
        <div class="story-ring add-ring">
          <img src="${escapeHtml(resolveAvatar(me))}" alt="Seu Story" />
          <span class="story-plus">+</span>
        </div>
        <span class="story-label">Seu story</span>
      </button>

      ${stories
        .map(
          (story) => `
        <button type="button" class="story-chip" data-action="open-story" data-id="${escapeHtml(story.id)}">
          <div class="story-ring">
            <img src="${escapeHtml(resolveMedia(story.mediaKey, "rooftop"))}" alt="Story de ${escapeHtml(story.authorName)}" />
          </div>
          <span class="story-label">${escapeHtml(story.highlightTitle || story.authorName)}</span>
        </button>`
        )
        .join("")}
    </div>

    ${
      activeTag
        ? `<div class="info-box" style="display:flex;align-items:center;justify-content:space-between;">
            <span>Filtrando por <strong>#${escapeHtml(activeTag)}</strong></span>
            <button type="button" class="btn-ghost btn-sm" data-action="clear-tag">Limpar filtro</button>
          </div>`
        : ""
    }

    ${
      posts.length
        ? posts.map((post) => renderPostCard(state, post)).join("")
        : `<div class="empty-state">
            <h3>Nenhuma publicação encontrada</h3>
            <p>${activeTag ? "Tente limpar o filtro de hashtag." : "Publique sua primeira foto para inaugurar o feed!"}</p>
            <button type="button" class="btn-primary" style="margin-top:12px;" data-action="open-create-post">Criar publicação</button>
          </div>`
    }
  `;
}

function renderPostCard(state, post) {
  const author = userById(state, post.authorId) || {
    uid: post.authorId,
    displayName: post.authorName || "Usuário Zuppy",
    handle: post.authorHandle || "zuppy",
    avatarKey: post.authorAvatarKey || "mascot",
    verified: false,
    badgeType: "NONE"
  };
  const slides = Array.isArray(post.mediaKeys) && post.mediaKeys.length ? post.mediaKeys : ["rooftop"];
  const idx = state.carouselIndex[post.id] || 0;
  const activeSlide = slides[Math.min(idx, slides.length - 1)];
  const liked = Boolean(state.likedPosts[post.id]);
  const isMine = post.authorId === state.authUser?.uid;
  const pollOptions = Array.isArray(post.pollOptions) ? post.pollOptions.filter(Boolean) : [];
  const hasPoll = Boolean(post.pollQuestion && pollOptions.length >= 2);
  const pollVotes = hasPoll ? state.pollVotesByPost?.[post.id] || [] : [];
  const totalVotes = pollVotes.length;
  const myVote = hasPoll ? pollVotes.find((v) => v.userId === state.authUser?.uid) : null;

  return `
    <article class="post-card">
      <div class="post-head">
        <button type="button" class="post-author-btn" data-action="open-profile" data-uid="${escapeHtml(author.uid)}">
          <img class="avatar" src="${escapeHtml(resolveAvatar(author))}" alt="${escapeHtml(author.displayName)}" />
          <div style="min-width:0;flex:1;">
            <div class="user-name-line">
              <span>${escapeHtml(author.displayName)}</span>
              ${verifiedBadgeHtml(author, 15)}
              ${post.pinned ? `<span class="pin-badge">📌 Fixado</span>` : ""}
            </div>
            <div class="muted small">@${escapeHtml(author.handle)} · ${escapeHtml(formatRelativeTime(post.createdAt))}${post.location ? ` · ${escapeHtml(post.location)}` : ""}</div>
          </div>
        </button>
        ${
          isMine
            ? `<div style="display:flex;align-items:center;gap:2px;">
                <button type="button" class="btn-ghost btn-sm" data-action="toggle-pin-post" data-id="${escapeHtml(post.id)}" title="${post.pinned ? "Desafixar do perfil" : "Fixar no topo do perfil"}">${post.pinned ? "Desafixar" : "📌 Fixar"}</button>
                <button type="button" class="icon-btn" data-action="delete-post" data-id="${escapeHtml(post.id)}" aria-label="Excluir publicação" title="Excluir">${getIcon("trash", 18)}</button>
              </div>`
            : `<button type="button" class="icon-btn" data-action="open-report" data-type="POST" data-id="${escapeHtml(post.id)}" aria-label="Denunciar" title="Denunciar">${getIcon("flag", 17)}</button>`
        }
      </div>

      <div class="post-media">
        <img src="${escapeHtml(resolveMedia(activeSlide, "rooftop"))}" alt="${escapeHtml(post.caption || "Publicação Zuppy")}" />
        ${
          slides.length > 1
            ? `<div class="carousel-controls">
                ${slides
                  .map(
                    (_, i) => `
                  <button
                    type="button"
                    class="carousel-dot ${i === idx ? "active" : ""}"
                    data-action="carousel-dot"
                    data-id="${escapeHtml(post.id)}"
                    data-index="${i}"
                    aria-label="Foto ${i + 1}"
                  ></button>`
                  )
                  .join("")}
              </div>`
            : ""
        }
      </div>

      <div class="post-actions">
        <button type="button" class="icon-btn ${liked ? "liked" : ""}" data-action="toggle-like-post" data-id="${escapeHtml(post.id)}" aria-label="Curtir">
          ${getIcon(liked ? "heartFill" : "heart", 22)}
        </button>
        <button type="button" class="icon-btn" data-action="open-comments" data-type="post" data-id="${escapeHtml(post.id)}" aria-label="Comentar">
          ${getIcon("comment", 21)}
        </button>
        <button type="button" class="icon-btn" data-action="share-post" data-id="${escapeHtml(post.id)}" aria-label="Compartilhar">
          ${getIcon("share", 20)}
        </button>
        <span class="spacer"></span>
        ${
          slides.length > 1
            ? `<span class="pill">${idx + 1}/${slides.length}</span>`
            : ""
        }
      </div>

      <div class="post-body">
        <div class="post-stats">
          ${Number(post.likesCount || 0)} curtida${Number(post.likesCount || 0) === 1 ? "" : "s"}
          · ${Number(post.commentsCount || 0)} comentário${Number(post.commentsCount || 0) === 1 ? "" : "s"}
        </div>
        ${post.caption ? `<p class="post-caption"><strong>@${escapeHtml(author.handle)}</strong> ${renderRichText(post.caption)}</p>` : ""}
        ${
          hasPoll
            ? `<div class="poll-card">
                <div class="poll-question">📊 ${escapeHtml(post.pollQuestion)}</div>
                ${pollOptions
                  .map((opt, optIdx) => {
                    const count = pollVotes.filter((v) => Number(v.optionIndex) === optIdx).length;
                    const pct = totalVotes > 0 ? Math.round((count / totalVotes) * 100) : 0;
                    const selected = myVote && Number(myVote.optionIndex) === optIdx;
                    return `
                      <button type="button" class="poll-option ${selected ? "selected" : ""}" data-action="vote-poll" data-id="${escapeHtml(post.id)}" data-index="${optIdx}">
                        ${myVote ? `<span class="poll-bar" style="width:${pct}%;"></span>` : ""}
                        <span class="poll-option-label">${selected ? "✓ " : ""}${escapeHtml(opt)}</span>
                        ${myVote ? `<span class="poll-option-pct">${pct}%</span>` : ""}
                      </button>`;
                  })
                  .join("")}
                <div class="poll-meta">${totalVotes} voto${totalVotes === 1 ? "" : "s"}${myVote ? " · Toque para alterar" : " · Toque para votar"}</div>
              </div>`
            : ""
        }
        <button type="button" class="btn-ghost btn-sm" style="padding-left:0;margin-top:4px;" data-action="open-comments" data-type="post" data-id="${escapeHtml(post.id)}">
          Ver comentários (${Number(post.commentsCount || 0)})
        </button>
      </div>
    </article>
  `;
}

function renderExploreView(state) {
  const q = state.searchQuery.trim().toLowerCase();
  const tagCounts = {};
  state.posts.forEach((p) => {
    (p.hashtags || []).forEach((t) => {
      tagCounts[t] = (tagCounts[t] || 0) + 1;
    });
  });
  const topTags = Object.entries(tagCounts)
    .sort((a, b) => b[1] - a[1])
    .slice(0, 8)
    .map(([t]) => t);

  const cat = state.exploreCategory || "ALL";
  const onlyVerified = Boolean(state.exploreOnlyVerified);

  const matchedUsers = state.users
    .filter((u) => {
      if (u.banned) return false;
      if (onlyVerified && !u.verified) return false;
      if (!q) return true;
      return (
        String(u.displayName || "").toLowerCase().includes(q) ||
        String(u.handle || "").toLowerCase().includes(q)
      );
    })
    .slice(0, q ? 30 : 6);

  const matchedPosts = state.posts.filter((p) => {
    const author = userById(state, p.authorId);
    if (onlyVerified && !(author && author.verified)) return false;
    if (cat === "PHOTO" && (p.mediaKeys || []).length > 1) return false;
    if (cat === "CAROUSEL" && (p.mediaKeys || []).length <= 1) return false;
    if (cat === "POLL" && !(p.pollQuestion && Array.isArray(p.pollOptions) && p.pollOptions.length >= 2)) return false;
    if (state.activeHashtag && !(p.hashtags || []).includes(state.activeHashtag)) return false;
    if (!q) return true;
    return (
      String(p.caption || "").toLowerCase().includes(q) ||
      String(p.authorHandle || "").toLowerCase().includes(q) ||
      String(p.authorName || "").toLowerCase().includes(q) ||
      String(p.location || "").toLowerCase().includes(q) ||
      String(p.pollQuestion || "").toLowerCase().includes(q)
    );
  });

  return `
    <div class="page-header">
      <h1>Explorar</h1>
    </div>

    <div class="search-bar">
      ${getIcon("search", 18)}
      <input
        type="search"
        id="explore-search-input"
        placeholder="Buscar pessoas, @usuário, enquetes, legendas ou hashtags…"
        value="${escapeHtml(state.searchQuery)}"
      />
    </div>

    <div class="chip-row">
      ${[
        ["ALL", "Tudo"],
        ["PHOTO", "Fotos"],
        ["CAROUSEL", "Carrossel"],
        ["POLL", "Enquetes"]
      ]
        .map(
          ([key, label]) =>
            `<button type="button" class="chip ${cat === key ? "active" : ""}" data-action="filter-explore-cat" data-cat="${key}">${label}</button>`
        )
        .join("")}
      <button type="button" class="chip ${onlyVerified ? "active" : ""}" data-action="toggle-explore-verified">✓ Verificados</button>
    </div>

    ${
      topTags.length
        ? `<div class="chip-row">
            <button type="button" class="chip ${!state.activeHashtag ? "active" : ""}" data-action="clear-tag">Todas hashtags</button>
            ${topTags
              .map(
                (t) => `<button type="button" class="chip ${state.activeHashtag === t ? "active" : ""}" data-action="filter-tag" data-tag="${escapeHtml(t)}">#${escapeHtml(t)}</button>`
              )
              .join("")}
          </div>`
        : ""
    }

    <div class="panel-card" style="margin-bottom:16px;">
      <h3>Perfis</h3>
      ${
        matchedUsers.length
          ? matchedUsers
              .map(
                (u) => `
            <div class="user-row">
              <button type="button" class="user-row-click" data-action="open-profile" data-uid="${escapeHtml(u.uid)}">
                <img class="avatar avatar-sm" src="${escapeHtml(resolveAvatar(u))}" alt="${escapeHtml(u.displayName)}" />
                <div style="min-width:0;flex:1;">
                  <div class="user-name-line">
                    <span>${escapeHtml(u.displayName)}</span>
                    ${verifiedBadgeHtml(u, 14)}
                  </div>
                  <div class="muted small">@${escapeHtml(u.handle)}</div>
                </div>
                ${getIcon("chevronRight", 16)}
              </button>
            </div>`
              )
              .join("")
          : `<p class="muted small">Nenhum perfil encontrado.</p>`
      }
    </div>

    ${
      matchedPosts.length
        ? `<div class="explore-grid">
            ${matchedPosts
              .map(
                (p) => `
              <button type="button" class="grid-tile" data-action="open-comments" data-type="post" data-id="${escapeHtml(p.id)}">
                <img src="${escapeHtml(resolveMedia((p.mediaKeys || [])[0] || "rooftop"))}" alt="${escapeHtml(p.caption || "Post")}" />
                <div class="grid-tile-overlay">
                  <span>@${escapeHtml(p.authorHandle)}</span>
                  <span>♥ ${Number(p.likesCount || 0)}</span>
                </div>
              </button>`
              )
              .join("")}
          </div>`
        : `<div class="empty-state"><h3>Nenhum conteúdo encontrado</h3><p>Tente buscar por outro termo ou hashtag.</p></div>`
    }
  `;
}

function renderReelsView(state) {
  return `
    <div class="page-header">
      <h1>Zuppy Reels</h1>
      <button type="button" class="btn-primary btn-sm" data-action="open-create-reel">
        ${getIcon("plus", 16)}
        <span>Publicar Reel</span>
      </button>
    </div>

    ${
      state.reels.length
        ? `<div class="reels-list">
            ${state.reels
              .map((reel) => {
                const author = userById(state, reel.authorId) || {
                  uid: reel.authorId,
                  displayName: reel.authorName || "Usuário Zuppy",
                  handle: reel.authorHandle || "zuppy",
                  avatarKey: reel.authorAvatarKey || "mascot"
                };
                const liked = Boolean(state.likedReels[reel.id]);
                return `
              <article class="reel-card">
                <img class="reel-bg" src="${escapeHtml(resolveMedia(reel.mediaKey, "studio"))}" alt="${escapeHtml(reel.caption || "Reel")}" />
                <div class="reel-overlay">
                  <div class="reel-meta">
                    <button type="button" class="post-author-btn" style="color:#fff;" data-action="open-profile" data-uid="${escapeHtml(author.uid)}">
                      <img class="avatar avatar-sm" src="${escapeHtml(resolveAvatar(author))}" alt="" />
                      <div class="user-name-line">
                        <span>@${escapeHtml(author.handle)}</span>
                        ${verifiedBadgeHtml(author, 14)}
                      </div>
                    </button>
                    <p style="margin:8px 0 0;font-size:14px;line-height:1.4;">${escapeHtml(reel.caption || "")}</p>
                    <div class="reel-music">
                      ${getIcon("music", 13)}
                      <span>${escapeHtml(reel.musicTitle || "Som Original")} — ${escapeHtml(reel.musicArtist || author.displayName)}</span>
                    </div>
                  </div>
                  <div class="reel-side-actions">
                    <button type="button" class="reel-action-btn ${liked ? "liked" : ""}" data-action="toggle-like-reel" data-id="${escapeHtml(reel.id)}" aria-label="Curtir Reel">
                      ${getIcon(liked ? "heartFill" : "heart", 22)}
                    </button>
                    <span class="small">${Number(reel.likesCount || 0)}</span>
                    <button type="button" class="reel-action-btn" data-action="open-comments" data-type="reel" data-id="${escapeHtml(reel.id)}" aria-label="Comentar Reel">
                      ${getIcon("comment", 20)}
                    </button>
                    <span class="small">${Number(reel.commentsCount || 0)}</span>
                    <button type="button" class="reel-action-btn" data-action="open-report" data-type="REEL" data-id="${escapeHtml(reel.id)}" aria-label="Denunciar Reel">
                      ${getIcon("flag", 18)}
                    </button>
                  </div>
                </div>
              </article>`;
              })
              .join("")}
          </div>`
        : `<div class="empty-state">
            <h3>Nenhum Reel publicado ainda</h3>
            <p>Compartilhe o primeiro Zuppy Reel com trilha sonora.</p>
            <button type="button" class="btn-primary" style="margin-top:12px;" data-action="open-create-reel">Publicar Reel</button>
          </div>`
    }
  `;
}

function renderMessagesView(state) {
  const myUid = state.authUser.uid;
  const blockedSet = new Set(state.blockedIds || []);
  const activeChat = state.chats.find((c) => c.id === state.activeChatId) || null;
  const otherUid = activeChat
    ? (activeChat.participantIds || []).find((id) => id !== myUid) || myUid
    : null;
  const isBlocked = Boolean(otherUid && blockedSet.has(otherUid));
  const otherProfile = otherUid ? userById(state, otherUid) : null;
  const otherName =
    otherProfile?.displayName ||
    (activeChat?.userAId === myUid ? activeChat?.userBName : activeChat?.userAName) ||
    "Usuário Zuppy";
  const otherHandle =
    otherProfile?.handle ||
    (activeChat?.userAId === myUid ? activeChat?.userBHandle : activeChat?.userAHandle) ||
    "zuppy";

  const q = String(state.chatSearch || "").trim().toLowerCase();
  const filteredChats = q
    ? state.chats.filter((chat) => {
        const partnerId = (chat.participantIds || []).find((id) => id !== myUid) || myUid;
        const partner = userById(state, partnerId);
        const name = (
          partner?.displayName ||
          (chat.userAId === myUid ? chat.userBName : chat.userAName) ||
          ""
        ).toLowerCase();
        const handle = (
          partner?.handle ||
          (chat.userAId === myUid ? chat.userBHandle : chat.userAHandle) ||
          ""
        ).toLowerCase();
        return (
          name.includes(q) ||
          handle.includes(q) ||
          String(chat.lastMessageText || "").toLowerCase().includes(q)
        );
      })
    : state.chats;

  return `
    <div class="page-header">
      <h1>Mensagens</h1>
      <button type="button" class="btn-primary btn-sm" data-action="open-new-chat">
        ${getIcon("plus", 16)}
        <span>Nova conversa</span>
      </button>
    </div>

    <div class="chat-layout">
      <div class="chat-list ${activeChat ? "hide-mobile" : ""}">
        <div class="chat-list-head">
          <strong>Conversas (${filteredChats.length})</strong>
        </div>
        <div class="chat-search-box">
          <input
            type="search"
            id="chat-search-input"
            placeholder="Buscar nome, @usuário ou mensagem…"
            value="${escapeHtml(state.chatSearch || "")}"
          />
        </div>
        ${
          filteredChats.length
            ? filteredChats
                .map((chat) => {
                  const partnerId = (chat.participantIds || []).find((id) => id !== myUid) || myUid;
                  const partner = userById(state, partnerId);
                  const partnerBlocked = blockedSet.has(partnerId);
                  const name =
                    partner?.displayName ||
                    (chat.userAId === myUid ? chat.userBName : chat.userAName) ||
                    "Conversa";
                  const unread = (chat.unreadBy || []).includes(myUid);
                  return `
                <button
                  type="button"
                  class="chat-thread-btn ${chat.id === state.activeChatId ? "active" : ""}"
                  data-action="select-chat"
                  data-id="${escapeHtml(chat.id)}"
                >
                  <img class="avatar avatar-sm" src="${escapeHtml(resolveAvatar(partner || { avatarKey: chat.userAId === myUid ? chat.userBAvatarKey : chat.userAAvatarKey }))}" alt="" />
                  <div style="min-width:0;flex:1;">
                    <div class="user-name-line">
                      <span>${escapeHtml(name)}</span>
                      ${verifiedBadgeHtml(partner, 13)}
                    </div>
                    <div class="muted small" style="white-space:nowrap;overflow:hidden;text-overflow:ellipsis;${partnerBlocked ? "color:#ff6b81;" : ""}">
                      ${partnerBlocked ? "Usuário bloqueado" : escapeHtml(chat.lastMessageText || "Toque para conversar")}
                    </div>
                  </div>
                  ${unread ? `<span class="count-badge">•</span>` : ""}
                </button>`;
                })
                .join("")
            : `<div style="padding:20px;text-align:center;" class="muted small">
                ${state.chats.length ? "Nenhuma conversa encontrada." : "Nenhuma conversa ainda. Clique em \"Nova conversa\"."}
              </div>`
        }
      </div>

      <div class="chat-pane ${!activeChat ? "hide-mobile" : ""}">
        ${
          activeChat
            ? `
          <div class="chat-pane-head">
            <button type="button" class="btn-ghost btn-sm" data-action="close-chat">←</button>
            <button type="button" class="user-row-click" data-action="open-profile" data-uid="${escapeHtml(otherUid || "")}">
              <img class="avatar avatar-sm" src="${escapeHtml(resolveAvatar(otherProfile))}" alt="" />
              <div>
                <div class="user-name-line">
                  <span>${escapeHtml(otherName)}</span>
                  ${verifiedBadgeHtml(otherProfile, 15)}
                </div>
                <div class="muted small" style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;${isBlocked ? "color:#ff6b81;" : ""}">
                  <span>${isBlocked ? "Bloqueado" : `@${escapeHtml(otherHandle)}`}</span>
                  ${!isBlocked ? verifiedBadgePillHtml(otherProfile) : ""}
                </div>
              </div>
            </button>
            <div class="chat-head-actions">
              <button
                type="button"
                class="btn-ghost btn-sm"
                title="Relatar conversa"
                data-action="open-chat-report"
                data-chat-id="${escapeHtml(activeChat.id)}"
                data-handle="${escapeHtml(otherHandle)}"
              >Relatar</button>
              <button
                type="button"
                class="btn-ghost btn-sm"
                style="color:#ff6b81;"
                data-action="toggle-block-user"
                data-uid="${escapeHtml(otherUid || "")}"
                data-blocked="${isBlocked ? "1" : "0"}"
                data-handle="${escapeHtml(otherHandle)}"
              >${isBlocked ? "Desbloquear" : "Bloquear"}</button>
              <button type="button" class="btn-ghost btn-sm" data-action="open-support">Suporte</button>
            </div>
          </div>

          <div class="chat-messages" id="chat-messages-scroll">
            ${
              state.chatMessages.length
                ? state.chatMessages
                    .map((m) => {
                      const mine = m.senderId === myUid;
                      const safeAudio =
                        m.audioDataUrl && String(m.audioDataUrl).startsWith("data:audio/")
                          ? String(m.audioDataUrl)
                          : "";
                      let inner = "";
                      if (m.hiddenByAdmin) {
                        inner = `<div><strong>Mensagem ocultada pela moderação</strong></div>${m.moderationReason ? `<div class="small muted">${escapeHtml(m.moderationReason)}</div>` : ""}`;
                      } else if (m.deleted) {
                        inner = `<div>Mensagem apagada</div>`;
                      } else {
                        const quote = m.replyToText
                          ? `<div class="msg-quote">${escapeHtml(m.replyToText)}</div>`
                          : "";
                        let body = "";
                        if (m.messageType === "PHOTO" && m.mediaKey) {
                          const src = resolveMedia(m.mediaKey);
                          body = `<img class="chat-photo-thumb" src="${escapeHtml(src)}" alt="Foto enviada" data-action="open-chat-photo" data-src="${escapeHtml(src)}" />`;
                        } else if (m.messageType === "AUDIO") {
                          body = safeAudio
                            ? `<audio controls preload="metadata" style="max-width:210px;height:32px;" src="${escapeHtml(safeAudio)}"></audio><div class="small muted">Áudio · ${escapeHtml(String(m.audioDurationSec || 0))}s</div>`
                            : `<div>🎤 Áudio · ${escapeHtml(String(m.audioDurationSec || 0))}s</div>`;
                        } else {
                          body = `<div>${escapeHtml(m.text || "")}</div>`;
                        }
                        inner = `${quote}${body}`;
                      }
                      const bubbleCls = [
                        "msg-bubble",
                        mine ? "mine" : "theirs",
                        m.hiddenByAdmin ? "moderated" : "",
                        m.deleted ? "deleted" : ""
                      ].filter(Boolean).join(" ");
                      const actions =
                        !m.deleted && !m.hiddenByAdmin
                          ? `<div class="msg-actions">
                              <button type="button" class="msg-action-btn" data-action="reply-msg" data-id="${escapeHtml(m.id)}">Responder</button>
                              ${
                                mine
                                  ? `<button type="button" class="msg-action-btn danger" data-action="delete-msg" data-chat-id="${escapeHtml(activeChat.id)}" data-id="${escapeHtml(m.id)}">Apagar</button>`
                                  : `<button type="button" class="msg-action-btn danger" data-action="open-msg-report" data-chat-id="${escapeHtml(activeChat.id)}" data-id="${escapeHtml(m.id)}" data-handle="${escapeHtml(otherHandle)}">Relatar</button>`
                              }
                            </div>`
                          : "";
                      return `
                        <div class="msg-wrap ${mine ? "mine" : "theirs"}">
                          <div class="${bubbleCls}">
                            ${inner}
                            <div class="msg-time">${escapeHtml(formatRelativeTime(m.createdAt))}</div>
                          </div>
                          ${actions}
                        </div>`;
                    })
                    .join("")
                : `<p class="muted small" style="text-align:center;margin:auto;">Diga oi para começar a conversa!</p>`
            }
          </div>

          ${
            state.replyingTo && !isBlocked
              ? `<div class="reply-preview">
                  <div style="min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">
                    <strong>Respondendo:</strong> ${escapeHtml(state.replyingTo.text || (state.replyingTo.messageType === "AUDIO" ? "Áudio" : "Foto"))}
                  </div>
                  <button type="button" class="btn-ghost btn-sm" data-action="cancel-reply">✕</button>
                </div>`
              : ""
          }

          ${
            isBlocked
              ? `<div class="blocked-banner">
                  <span>Você bloqueou @${escapeHtml(otherHandle)}. Desbloqueie para voltar a conversar.</span>
                  <button
                    type="button"
                    class="btn-secondary btn-sm"
                    data-action="toggle-block-user"
                    data-uid="${escapeHtml(otherUid || "")}"
                    data-blocked="1"
                    data-handle="${escapeHtml(otherHandle)}"
                  >Desbloquear</button>
                </div>`
              : `<form class="chat-composer" id="chat-send-form">
                  <button
                    type="button"
                    class="btn-secondary btn-sm btn-record ${state.isRecordingAudio ? "recording" : ""}"
                    data-action="toggle-web-audio"
                    title="${state.isRecordingAudio ? "Parar e enviar áudio" : "Gravar áudio"}"
                  >${state.isRecordingAudio ? "■ Enviar" : "🎤"}</button>
                  <input type="text" id="chat-msg-input" placeholder="${state.isRecordingAudio ? "Gravando áudio…" : "Escreva uma mensagem…"}" maxlength="1000" autocomplete="off" ${state.isRecordingAudio ? "disabled" : ""} />
                  <button type="submit" class="btn-primary btn-sm" aria-label="Enviar mensagem" ${state.isRecordingAudio ? "disabled" : ""}>${getIcon("send", 16)}</button>
                </form>`
          }`
            : `<div style="margin:auto;padding:30px;text-align:center;" class="muted">
                <p>Selecione uma conversa ou inicie uma nova para enviar mensagens privadas.</p>
                <button type="button" class="btn-primary btn-sm" style="margin-top:8px;" data-action="open-new-chat">Nova conversa</button>
              </div>`
        }
      </div>
    </div>
  `;
}

function renderNotificationsView(state) {
  return `
    <div class="page-header">
      <h1>Notificações</h1>
    </div>

    ${
      state.notifications.length
        ? state.notifications
            .map(
              (n) => `
          <button
            type="button"
            class="notif-row ${n.read ? "" : "unread"}"
            data-action="open-notif"
            data-id="${escapeHtml(n.id)}"
            data-actor="${escapeHtml(n.actorId || "")}"
            data-type="${escapeHtml(n.type || "")}"
            data-target="${escapeHtml(n.targetId || "")}"
            data-handle="${escapeHtml(n.actorHandle || "")}"
            data-message="${escapeHtml(n.message || "")}"
          >
            <img class="avatar" src="${escapeHtml(resolveAvatar({ avatarKey: n.actorAvatarKey }))}" alt="" />
            <div style="min-width:0;flex:1;">
              <div style="font-size:14px;font-weight:${n.read ? "500" : "700"};">${escapeHtml(n.message)}</div>
              <div class="muted small">@${escapeHtml(n.actorHandle || "zuppy")} · ${escapeHtml(formatRelativeTime(n.createdAt))}</div>
            </div>
            ${getIcon("chevronRight", 16)}
          </button>`
            )
            .join("")
        : `<div class="empty-state"><h3>Tudo tranquilo por aqui</h3><p>Suas curtidas, comentários, seguidores e mensagens aparecerão aqui.</p></div>`
    }
  `;
}

function renderProfileView(state) {
  const me = state.profile;
  const targetUid = state.profileTargetUid || me.uid;
  const profile = userById(state, targetUid) || me;
  const isMe = profile.uid === me.uid;
  const following = !isMe && isFollowing(state, profile.uid);

  const userPosts = state.posts
    .filter((p) => p.authorId === profile.uid)
    .sort((a, b) => Number(Boolean(b.pinned)) - Number(Boolean(a.pinned)));
  const followersCount = state.follows.filter((f) => f.targetId === profile.uid).length;
  const followingCount = state.follows.filter((f) => f.followerId === profile.uid).length;

  return `
    <div class="page-header">
      <h1>${isMe ? "Meu perfil" : escapeHtml(profile.displayName)}</h1>
      ${
        !isMe
          ? `<button type="button" class="btn-ghost btn-sm" data-action="open-route" data-route="feed">← Voltar</button>`
          : `<button type="button" class="btn-ghost btn-sm" data-action="open-lgpd">${getIcon("shield", 16)} <span>Privacidade / LGPD</span></button>`
      }
    </div>

    <section class="profile-card">
      <img class="profile-cover" src="${escapeHtml(resolveCover(profile))}" alt="Capa de ${escapeHtml(profile.displayName)}" />
      <div class="profile-body">
        <div class="profile-top">
          <img class="avatar avatar-lg" src="${escapeHtml(resolveAvatar(profile))}" alt="${escapeHtml(profile.displayName)}" />
          <div style="display:flex;gap:8px;flex-wrap:wrap;">
            ${
              isMe
                ? `<button type="button" class="btn-secondary btn-sm" data-action="open-edit-profile">${getIcon("edit", 15)} <span>Editar perfil</span></button>
                   <button type="button" class="btn-ghost btn-sm" data-action="open-account-switcher">${getIcon("user", 15)} <span>Alterar conta</span></button>
                   <button type="button" class="btn-ghost btn-sm" data-action="logout">${getIcon("logout", 15)} <span>Sair</span></button>`
                : `<button type="button" class="${following ? "btn-secondary" : "btn-primary"} btn-sm" data-action="toggle-follow" data-uid="${escapeHtml(profile.uid)}">${following ? "Seguindo" : "Seguir"}</button>
                   <button type="button" class="btn-secondary btn-sm" data-action="start-chat-with" data-uid="${escapeHtml(profile.uid)}">${getIcon("chat", 15)} <span>Mensagem</span></button>
                   <button type="button" class="icon-btn" data-action="open-report" data-type="USER" data-id="${escapeHtml(profile.uid)}" aria-label="Denunciar perfil">${getIcon("flag", 17)}</button>`
            }
          </div>
        </div>

        <div class="user-name-line" style="font-size:21px;">
          <span>${escapeHtml(profile.displayName)}</span>
          ${verifiedBadgeHtml(profile, 19)}
        </div>
        <div class="muted">@${escapeHtml(profile.handle)}</div>
        ${profile.bio ? `<p style="margin:10px 0 0;font-size:14px;line-height:1.5;">${escapeHtml(profile.bio)}</p>` : ""}

        <div class="profile-stats">
          <span class="stat-btn"><strong>${userPosts.length}</strong> publicações</span>
          <button type="button" class="stat-btn" data-action="open-follow-list" data-kind="followers" data-uid="${escapeHtml(profile.uid)}">
            <strong>${Math.max(followersCount, Number(profile.followersCount || 0))}</strong> seguidores
          </button>
          <button type="button" class="stat-btn" data-action="open-follow-list" data-kind="following" data-uid="${escapeHtml(profile.uid)}">
            <strong>${Math.max(followingCount, Number(profile.followingCount || 0))}</strong> seguindo
          </button>
        </div>
      </div>
    </section>

    <h3 style="margin:0 0 12px;">Publicações${isMe ? " <span class=\"muted small\" style=\"font-weight:400;\">(clique no alfinete para fixar no topo)</span>" : ""}</h3>
    ${
      userPosts.length
        ? `<div class="explore-grid">
            ${userPosts
              .map(
                (p) => `
              <div style="position:relative;">
                ${p.pinned ? `<span class="grid-pin-pill">📌 Fixado</span>` : ""}
                ${
                  isMe
                    ? `<button type="button" data-action="toggle-pin-post" data-id="${escapeHtml(p.id)}" title="${p.pinned ? "Desafixar" : "Fixar no topo"}" style="position:absolute;top:6px;right:6px;z-index:3;border:none;border-radius:999px;background:rgba(15,23,42,0.72);color:#fff;width:28px;height:28px;font-size:13px;">${p.pinned ? "✕" : "📌"}</button>`
                    : ""
                }
                <button type="button" class="grid-tile" style="width:100%;" data-action="open-comments" data-type="post" data-id="${escapeHtml(p.id)}">
                  <img src="${escapeHtml(resolveMedia((p.mediaKeys || [])[0] || "rooftop"))}" alt="" />
                  <div class="grid-tile-overlay">
                    <span>♥ ${Number(p.likesCount || 0)}</span>
                    <span>💬 ${Number(p.commentsCount || 0)}</span>
                  </div>
                </button>
              </div>`
              )
              .join("")}
          </div>`
        : `<div class="empty-state"><h3>Sem publicações ainda</h3><p>${isMe ? "Compartilhe sua primeira foto!" : "Este perfil ainda não publicou."}</p></div>`
    }
  `;
}

export function renderModal(state) {
  const modal = state.modal;
  if (!modal) return "";

  if (modal.type === "reacceptance") {
    const docs = modal.docs || [];
    return `
      <div class="modal-backdrop">
        <div class="modal-card">
          <div class="modal-head"><h3>Atualização de Termos e Privacidade</h3></div>
          <div class="modal-body">
            <p class="muted small">Para continuar usando o Zuppy Web, leia e confirme os documentos atualizados.</p>
            <div class="consent-box">
              ${docs
                .map(
                  (d) => `
                <label class="consent-item">
                  <input type="checkbox" class="reaccept-chk" data-doc="${escapeHtml(d.docId)}" />
                  <span>
                    Confirmo leitura de
                    <button type="button" class="link-inline" data-action="open-legal" data-doc="${escapeHtml(d.docId)}">
                      ${escapeHtml(d.title)} (v${escapeHtml(d.version)})
                    </button>
                  </span>
                </label>`
                )
                .join("")}
            </div>
            <div style="display:flex;gap:10px;justify-content:flex-end;">
              <button type="button" class="btn-ghost btn-sm" data-action="logout">Sair</button>
              <button type="button" class="btn-primary btn-sm" data-action="submit-reacceptance">Aceitar e continuar</button>
            </div>
          </div>
        </div>
      </div>
    `;
  }

  if (modal.type === "legal") {
    const docData =
      state.legalDocs[modal.docId] ||
      DEFAULT_LEGAL_SUMMARIES[modal.docId] ||
      DEFAULT_LEGAL_SUMMARIES.terms_of_use;
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <div class="modal-card">
          <div class="modal-head">
            <h3>${escapeHtml(docData.title)} (v${escapeHtml(docData.version || "1.0")})</h3>
            <button type="button" class="icon-btn" data-action="close-modal">${getIcon("close", 18)}</button>
          </div>
          <div class="modal-body">
            <div class="legal-pre">${escapeHtml(docData.content || "")}</div>
          </div>
        </div>
      </div>
    `;
  }

  if (modal.type === "create-post") {
    const selected = modal.mediaKeys || ["rooftop"];
    const withPoll = Boolean(modal.withPoll);
    const showDrafts = Boolean(modal.showDrafts);
    const drafts = state.drafts || [];
    const pollOptions = modal.pollOptions || ["", ""];
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <div class="modal-card">
          <div class="modal-head">
            <h3>${withPoll ? "Nova enquete" : "Nova publicação"}</h3>
            <button type="button" class="icon-btn" data-action="close-modal">${getIcon("close", 18)}</button>
          </div>
          <form class="modal-body" id="create-post-form">
            <div class="chip-row" style="margin-bottom:12px;">
              <button type="button" class="chip ${!withPoll && !showDrafts ? "active" : ""}" data-action="toggle-composer-mode" data-mode="post">Post</button>
              <button type="button" class="chip ${withPoll && !showDrafts ? "active" : ""}" data-action="toggle-composer-mode" data-mode="poll">📊 Enquete</button>
              <button type="button" class="chip ${showDrafts ? "active" : ""}" data-action="toggle-composer-mode" data-mode="drafts">Rascunhos (${drafts.length})</button>
            </div>

            ${
              showDrafts
                ? `<div class="draft-list">
                    ${
                      drafts.length
                        ? drafts
                            .map(
                              (d) => `
                              <div class="draft-item">
                                <div style="min-width:0;flex:1;">
                                  <div style="font-size:13px;font-weight:700;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${escapeHtml(d.caption || d.pollQuestion || "Rascunho sem texto")}</div>
                                  <div class="muted small">${d.pollQuestion ? "Enquete · " : ""}${escapeHtml(d.location || "Sem local")}</div>
                                </div>
                                <div style="display:flex;gap:6px;">
                                  <button type="button" class="btn-secondary btn-sm" data-action="load-draft" data-id="${escapeHtml(d.id)}">Usar</button>
                                  <button type="button" class="btn-danger btn-sm" data-action="delete-draft" data-id="${escapeHtml(d.id)}">Excluir</button>
                                </div>
                              </div>`
                            )
                            .join("")
                        : `<p class="muted small">Nenhum rascunho salvo ainda neste navegador.</p>`
                    }
                  </div>`
                : `
                  <div class="form-field">
                    <label>Escolha até 5 artes (toque para marcar/desmarcar)</label>
                    <div class="preset-grid">
                      ${MEDIA_PRESETS.map(
                        (p) => `
                        <button
                          type="button"
                          class="preset-btn ${selected.includes(p.key) ? "selected" : ""}"
                          data-action="toggle-post-media"
                          data-key="${p.key}"
                          title="${escapeHtml(p.label)}"
                        >
                          <img src="${p.src}" alt="${escapeHtml(p.label)}" />
                        </button>`
                      ).join("")}
                    </div>
                  </div>
                  <div class="form-field">
                    <label for="post-caption">Legenda</label>
                    <textarea id="post-caption" rows="3" maxlength="1000" placeholder="Conte o que está acontecendo… use #hashtags!">${escapeHtml(modal.caption || "")}</textarea>
                  </div>
                  <div class="form-field">
                    <label for="post-location">Localização (opcional)</label>
                    <input id="post-location" maxlength="80" placeholder="Ex.: São Paulo, Brasil" value="${escapeHtml(modal.location || "")}" />
                  </div>
                  ${
                    withPoll
                      ? `<div class="poll-builder">
                          <div class="form-field">
                            <label for="poll-question">Pergunta da enquete</label>
                            <input id="poll-question" maxlength="160" placeholder="Ex.: Qual foto você prefere?" value="${escapeHtml(modal.pollQuestion || "")}" />
                          </div>
                          ${[0, 1, 2, 3]
                            .map(
                              (i) => `
                              <div class="form-field" style="margin-bottom:${i === 3 ? "0" : "8px"};">
                                <input id="poll-opt-${i}" maxlength="60" placeholder="Opção ${i + 1}${i >= 2 ? " (opcional)" : ""}" value="${escapeHtml(pollOptions[i] || "")}" />
                              </div>`
                            )
                            .join("")}
                        </div>`
                      : ""
                  }
                  <div style="display:flex;gap:8px;">
                    <button type="button" class="btn-secondary" data-action="save-draft">Salvar rascunho</button>
                    <button type="submit" class="btn-primary" style="flex:1;">Publicar agora</button>
                  </div>`
            }
          </form>
        </div>
      </div>
    `;
  }

  if (modal.type === "create-story") {
    const selected = modal.mediaKey || "rooftop";
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <div class="modal-card">
          <div class="modal-head">
            <h3>Novo Story (24h)</h3>
            <button type="button" class="icon-btn" data-action="close-modal">${getIcon("close", 18)}</button>
          </div>
          <form class="modal-body" id="create-story-form">
            <div class="form-field">
              <label>Arte do Story</label>
              <div class="preset-grid">
                ${MEDIA_PRESETS.map(
                  (p) => `
                  <button type="button" class="preset-btn ${selected === p.key ? "selected" : ""}" data-action="select-story-media" data-key="${p.key}">
                    <img src="${p.src}" alt="${escapeHtml(p.label)}" />
                  </button>`
                ).join("")}
              </div>
            </div>
            <div class="form-field">
              <label for="story-caption">Legenda</label>
              <input id="story-caption" maxlength="240" placeholder="Momento do dia…" />
            </div>
            <div class="form-field">
              <label for="story-highlight">Fixar em Destaque (opcional)</label>
              <input id="story-highlight" maxlength="40" placeholder="Ex.: Viagens" />
            </div>
            <button type="submit" class="btn-primary btn-block">Publicar Story</button>
          </form>
        </div>
      </div>
    `;
  }

  if (modal.type === "create-reel") {
    const selected = modal.mediaKey || "studio";
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <div class="modal-card">
          <div class="modal-head">
            <h3>Novo Zuppy Reel</h3>
            <button type="button" class="icon-btn" data-action="close-modal">${getIcon("close", 18)}</button>
          </div>
          <form class="modal-body" id="create-reel-form">
            <div class="form-field">
              <label>Capa do Reel</label>
              <div class="preset-grid">
                ${MEDIA_PRESETS.map(
                  (p) => `
                  <button type="button" class="preset-btn ${selected === p.key ? "selected" : ""}" data-action="select-reel-media" data-key="${p.key}">
                    <img src="${p.src}" alt="${escapeHtml(p.label)}" />
                  </button>`
                ).join("")}
              </div>
            </div>
            <div class="form-field">
              <label for="reel-caption">Legenda</label>
              <textarea id="reel-caption" rows="2" maxlength="500" placeholder="Descreva seu Reel…"></textarea>
            </div>
            <div class="form-field">
              <label for="reel-music">Título da trilha</label>
              <input id="reel-music" maxlength="80" placeholder="Ex.: Neon Horizon" value="Som Original" />
            </div>
            <div class="form-field">
              <label for="reel-artist">Artista</label>
              <input id="reel-artist" maxlength="80" placeholder="Ex.: Zuppy Beats" value="${escapeHtml(state.profile.displayName)}" />
            </div>
            <button type="submit" class="btn-primary btn-block">Publicar Reel</button>
          </form>
        </div>
      </div>
    `;
  }

  if (modal.type === "story-viewer") {
    const story = state.stories.find((s) => s.id === modal.storyId);
    if (!story) return "";
    const isOwnStory = story.authorId === state.authUser?.uid;
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <div class="story-viewer">
          <img class="story-photo" src="${escapeHtml(resolveMedia(story.mediaKey, "rooftop"))}" alt="" />
          <div class="story-viewer-top">
            <img class="avatar avatar-sm" src="${escapeHtml(resolveAvatar({ avatarKey: story.authorAvatarKey }))}" alt="" />
            <div style="flex:1;min-width:0;">
              <strong>${escapeHtml(story.authorName)}</strong>
              <div class="small" style="opacity:0.85;">${escapeHtml(formatRelativeTime(story.createdAt))}</div>
            </div>
            <button type="button" class="icon-btn" style="color:#fff;" data-action="close-modal">${getIcon("close", 20)}</button>
          </div>
          <div class="story-viewer-bottom">
            ${story.caption ? `<div style="margin-bottom:8px;font-size:14px;">${escapeHtml(story.caption)}</div>` : ""}
            ${
              !isOwnStory
                ? `<div class="story-reactions">
                    ${["🔥", "❤️", "😂", "👏", "😮"]
                      .map(
                        (em) =>
                          `<button type="button" class="story-react-btn" data-action="story-react" data-id="${escapeHtml(story.id)}" data-emoji="${em}" aria-label="Reagir com ${em}">${em}</button>`
                      )
                      .join("")}
                  </div>
                  <form class="story-reply-form" id="story-reply-form" data-story-id="${escapeHtml(story.id)}">
                    <input type="text" id="story-reply-input" placeholder="Responder ao story…" maxlength="400" autocomplete="off" />
                    <button type="submit" class="btn-primary btn-sm" aria-label="Enviar resposta">${getIcon("send", 15)}</button>
                  </form>`
                : ""
            }
          </div>
        </div>
      </div>
    `;
  }

  if (modal.type === "comments") {
    const target =
      modal.targetType === "reel"
        ? state.reels.find((r) => r.id === modal.targetId)
        : state.posts.find((p) => p.id === modal.targetId);
    if (!target) return "";
    const comments = state.activeComments || [];
    const replyTarget = state.replyingComment || null;
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <div class="modal-card">
          <div class="modal-head">
            <h3>Comentários (${comments.length})</h3>
            <button type="button" class="icon-btn" data-action="close-modal">${getIcon("close", 18)}</button>
          </div>
          <div class="modal-body">
            ${
              comments.length
                ? comments
                    .map((c) => {
                      const handleLabel = c.authorHandle || c.authorName || "zuppy";
                      const authorUser = userById(state, c.authorId);
                      const isMine = c.authorId === state.authUser.uid;
                      return `
                  <div class="comment-row" style="align-items:flex-start;">
                    <img class="avatar avatar-sm" style="width:30px;height:30px;" src="${escapeHtml(resolveAvatar({ avatarKey: c.authorAvatarKey }))}" alt="" />
                    <div style="min-width:0;flex:1;">
                      <div class="comment-inline-line">
                        <span class="comment-inline-user">${escapeHtml(handleLabel)}${authorUser ? verifiedBadgeHtml(authorUser, 12) : ""}</span>${escapeHtml(c.text)}
                      </div>
                      <div class="comment-meta-row">
                        <span>${escapeHtml(formatRelativeTime(c.createdAt))}</span>
                        <button type="button" class="comment-action-link" data-action="reply-comment" data-handle="${escapeHtml(handleLabel)}" data-comment-id="${escapeHtml(c.id)}">Responder</button>
                        ${
                          !isMine
                            ? `<button type="button" class="comment-action-link danger" data-action="open-report" data-type="COMMENT" data-id="${escapeHtml(c.id)}" data-handle="${escapeHtml(handleLabel)}" data-snippet="${escapeHtml(String(c.text || "").slice(0, 80))}">Denunciar</button>`
                            : ""
                        }
                      </div>
                    </div>
                    ${
                      isMine && modal.targetType === "post"
                        ? `<button type="button" class="icon-btn" data-action="delete-comment" data-post-id="${escapeHtml(target.id)}" data-comment-id="${escapeHtml(c.id)}" aria-label="Excluir comentário">${getIcon("trash", 15)}</button>`
                        : ""
                    }
                  </div>`;
                    })
                    .join("")
                : `<p class="muted small">Seja a primeira pessoa a comentar!</p>`
            }
            ${
              replyTarget
                ? `<div class="replying-banner">
                     <span>Respondendo a <strong>@${escapeHtml(replyTarget.handle)}</strong></span>
                     <button type="button" class="icon-btn" data-action="cancel-comment-reply" aria-label="Cancelar resposta">${getIcon("close", 14)}</button>
                   </div>`
                : ""
            }
            <form id="comment-form" style="display:flex;gap:8px;margin-top:10px;">
              <input id="comment-input" maxlength="500" placeholder="${replyTarget ? `Responder a @${escapeHtml(replyTarget.handle)}…` : "Adicione um comentário…"}" autocomplete="off" style="flex:1;padding:10px 14px;border-radius:999px;border:1px solid var(--border);background:var(--bg);outline:none;" />
              <button type="submit" class="btn-primary btn-sm">Enviar</button>
            </form>
          </div>
        </div>
      </div>
    `;
  }

  if (modal.type === "follow-list") {
    const ids =
      modal.kind === "followers"
        ? state.follows.filter((f) => f.targetId === modal.uid).map((f) => f.followerId)
        : state.follows.filter((f) => f.followerId === modal.uid).map((f) => f.targetId);
    const people = ids.map((id) => userById(state, id)).filter(Boolean);
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <div class="modal-card">
          <div class="modal-head">
            <h3>${modal.kind === "followers" ? "Seguidores" : "Seguindo"} (${people.length})</h3>
            <button type="button" class="icon-btn" data-action="close-modal">${getIcon("close", 18)}</button>
          </div>
          <div class="modal-body">
            ${
              people.length
                ? people
                    .map(
                      (u) => `
                  <div class="user-row">
                    <button type="button" class="user-row-click" data-action="open-profile" data-uid="${escapeHtml(u.uid)}">
                      <img class="avatar avatar-sm" src="${escapeHtml(resolveAvatar(u))}" alt="" />
                      <div style="min-width:0;flex:1;">
                        <div class="user-name-line">
                          <span>${escapeHtml(u.displayName)}</span>
                          ${verifiedBadgeHtml(u, 14)}
                        </div>
                        <div class="muted small">@${escapeHtml(u.handle)}</div>
                      </div>
                      ${getIcon("chevronRight", 16)}
                    </button>
                  </div>`
                    )
                    .join("")
                : `<p class="muted small">Nenhum usuário nesta lista ainda.</p>`
            }
          </div>
        </div>
      </div>
    `;
  }

  if (modal.type === "new-chat") {
    const others = state.users.filter((u) => u.uid !== state.authUser.uid && !u.banned);
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <div class="modal-card">
          <div class="modal-head">
            <h3>Iniciar conversa</h3>
            <button type="button" class="icon-btn" data-action="close-modal">${getIcon("close", 18)}</button>
          </div>
          <div class="modal-body">
            ${
              others.length
                ? others
                    .map(
                      (u) => `
                  <div class="user-row">
                    <button type="button" class="user-row-click" data-action="start-chat-with" data-uid="${escapeHtml(u.uid)}">
                      <img class="avatar avatar-sm" src="${escapeHtml(resolveAvatar(u))}" alt="" />
                      <div style="min-width:0;flex:1;">
                        <div class="user-name-line">
                          <span>${escapeHtml(u.displayName)}</span>
                          ${verifiedBadgeHtml(u, 14)}
                        </div>
                        <div class="muted small">@${escapeHtml(u.handle)}</div>
                      </div>
                      <span class="pill">Conversar</span>
                    </button>
                  </div>`
                    )
                    .join("")
                : `<p class="muted small">Nenhum outro usuário encontrado.</p>`
            }
          </div>
        </div>
      </div>
    `;
  }

  if (modal.type === "edit-profile") {
    const me = state.profile;
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <div class="modal-card">
          <div class="modal-head">
            <h3>Editar perfil</h3>
            <button type="button" class="icon-btn" data-action="close-modal">${getIcon("close", 18)}</button>
          </div>
          <form class="modal-body" id="edit-profile-form">
            <div class="form-field">
              <label for="prof-name">Nome de exibição</label>
              <input id="prof-name" maxlength="60" value="${escapeHtml(me.displayName)}" required />
            </div>
            <div class="form-field">
              <label for="prof-handle">@usuário</label>
              <input id="prof-handle" maxlength="28" value="${escapeHtml(me.handle)}" required />
            </div>
            <div class="form-field">
              <label for="prof-bio">Biografia</label>
              <textarea id="prof-bio" rows="3" maxlength="240">${escapeHtml(me.bio || "")}</textarea>
            </div>
            <div class="form-field">
              <label for="prof-avatar">Avatar</label>
              <select id="prof-avatar">
                ${MEDIA_PRESETS.map((p) => `<option value="${p.key}" ${(me.avatarKey || "mascot") === p.key ? "selected" : ""}>${escapeHtml(p.label)}</option>`).join("")}
              </select>
            </div>
            <div class="form-field">
              <label for="prof-cover">Capa</label>
              <select id="prof-cover">
                ${MEDIA_PRESETS.map((p) => `<option value="${p.key}" ${(me.coverKey || "cover") === p.key ? "selected" : ""}>${escapeHtml(p.label)}</option>`).join("")}
              </select>
            </div>
            <label class="consent-item" style="margin-bottom:14px;">
              <input type="checkbox" id="prof-private" ${me.privateAccount ? "checked" : ""} />
              <span>Conta privada</span>
            </label>
            <button type="submit" class="btn-primary btn-block">Salvar alterações</button>
          </form>
        </div>
      </div>
    `;
  }

  if (modal.type === "account-switcher") {
    const accounts = state.recentAccounts || [];
    const currentUid = state.authUser?.uid || "";
    const activeAcc = accounts.find((a) => a.uid === currentUid);
    const otherAccs = accounts.filter((a) => a.uid !== currentUid);
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <div class="modal-card">
          <div class="modal-head">
            <h3>Alterar conta</h3>
            <button type="button" class="icon-btn" data-action="close-modal">${getIcon("close", 18)}</button>
          </div>
          <div class="modal-body">
            ${
              activeAcc
                ? `<div class="muted small" style="margin-bottom:6px;">Conta atual</div>
                   <div class="saved-account-card active" style="margin-bottom:14px;">
                     <div class="saved-account-main">
                       <img class="avatar avatar-sm" src="${escapeHtml(resolveAvatar({ avatarKey: activeAcc.avatarKey }))}" alt="" />
                       <div class="saved-account-meta">
                         <div class="saved-account-name">
                           <span>${escapeHtml(activeAcc.displayName || activeAcc.handle || "Conta atual")}</span>
                           ${verifiedBadgeHtml({ verified: activeAcc.badgeType && activeAcc.badgeType !== "NONE", badgeType: activeAcc.badgeType }, 13)}
                         </div>
                         <div class="saved-account-sub">${activeAcc.handle ? `@${escapeHtml(activeAcc.handle)} · ` : ""}${escapeHtml(activeAcc.email || "")}</div>
                       </div>
                     </div>
                     <span class="pill" style="font-size:11px;">Ativa</span>
                   </div>`
                : ""
            }
            <div class="muted small" style="margin-bottom:6px;">Contas já logadas (${otherAccs.length})</div>
            ${
              otherAccs.length
                ? `<div class="recent-accounts-list" style="margin-top:0;margin-bottom:14px;">
                     ${otherAccs
                       .map(
                         (acc) => `
                       <div class="saved-account-card">
                         <button type="button" class="saved-account-main" data-action="switch-google-account" data-email="${escapeHtml(acc.email || "")}">
                           <img class="avatar avatar-sm" src="${escapeHtml(resolveAvatar({ avatarKey: acc.avatarKey }))}" alt="" />
                           <div class="saved-account-meta">
                             <div class="saved-account-name">
                               <span>${escapeHtml(acc.displayName || acc.handle || "Conta Zuppy")}</span>
                               ${verifiedBadgeHtml({ verified: acc.badgeType && acc.badgeType !== "NONE", badgeType: acc.badgeType }, 13)}
                             </div>
                             <div class="saved-account-sub">${acc.handle ? `@${escapeHtml(acc.handle)} · ` : ""}${escapeHtml(acc.email || "")}</div>
                           </div>
                         </button>
                         <button type="button" class="icon-btn" data-action="remove-saved-account" data-uid="${escapeHtml(acc.uid || "")}" data-email="${escapeHtml(acc.email || "")}" aria-label="Remover conta">${getIcon("close", 15)}</button>
                       </div>`
                       )
                       .join("")}
                   </div>`
                : `<p class="muted small" style="margin:6px 0 14px;">Nenhuma outra conta entrou neste navegador ainda. Ao adicionar outra conta Google, ela aparecerá aqui.</p>`
            }
            <button type="button" class="btn-primary btn-block" data-action="switch-google-account" data-email="" style="margin-bottom:8px;">Adicionar ou usar outra conta Google</button>
            <button type="button" class="btn-ghost btn-block" style="color:#ef4444;" data-action="logout">Sair da conta atual</button>
          </div>
        </div>
      </div>
    `;
  }

  if (modal.type === "report") {
    const isChatReport = modal.targetType === "CHAT" || modal.targetType === "MESSAGE";
    const reportTitle =
      modal.targetType === "MESSAGE"
        ? "Relatar mensagem"
        : modal.targetType === "CHAT"
          ? "Relatar conversa"
          : modal.targetType === "COMMENT"
            ? "Denunciar comentário"
            : "Enviar denúncia";
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <div class="modal-card">
          <div class="modal-head">
            <h3>${reportTitle}</h3>
            <button type="button" class="icon-btn" data-action="close-modal">${getIcon("close", 18)}</button>
          </div>
          <form class="modal-body" id="report-form">
            ${modal.snippet ? `<div class="muted small" style="margin-bottom:8px;"><strong>Conteúdo:</strong> ${escapeHtml(modal.snippet)}</div>` : ""}
            <div class="form-field">
              <label for="report-reason">Motivo</label>
              <textarea id="report-reason" rows="3" maxlength="300" placeholder="Descreva o problema encontrado…" required></textarea>
            </div>
            ${
              isChatReport
                ? `<label class="consent-item" style="margin-bottom:12px;">
                    <input type="checkbox" id="report-open-support" checked />
                    <span>Também abrir atendimento na Central de Ajuda para acompanhar este caso</span>
                  </label>`
                : ""
            }
            <button type="submit" class="btn-danger btn-block">Registrar relato</button>
          </form>
        </div>
      </div>
    `;
  }

  if (modal.type === "photo-viewer") {
    return `
      <div class="photo-lightbox" data-action="close-modal">
        <img src="${escapeHtml(modal.src || "")}" alt="Foto em tela cheia" />
      </div>
    `;
  }

  if (modal.type === "support") {
    const activeTicket = state.supportTickets.find((t) => t.id === state.activeSupportTicketId) || null;
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <div class="modal-card" style="max-width:520px;">
          <div class="modal-head">
            <h3>${activeTicket ? escapeHtml(activeTicket.subject) : "Central de Ajuda Zuppy"}</h3>
            <button type="button" class="icon-btn" data-action="close-modal">${getIcon("close", 18)}</button>
          </div>
          <div class="modal-body">
            ${
              activeTicket
                ? `
                  <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
                    <button type="button" class="btn-ghost btn-sm" data-action="close-support-ticket">← Meus atendimentos</button>
                    <span class="muted small">${escapeHtml(activeTicket.status === "RESOLVED" ? "Resolvido" : activeTicket.status === "IN_PROGRESS" ? "Em atendimento" : "Pendente")}</span>
                  </div>
                  <div class="support-chat-log" id="support-chat-scroll">
                    ${
                      state.supportMessages.length
                        ? state.supportMessages
                            .map((m) => {
                              const isMine = m.senderRole === "USER";
                              return `
                                <div class="msg-bubble ${isMine ? "mine" : "theirs"}">
                                  <div class="small" style="font-weight:700;opacity:0.85;">${escapeHtml(isMine ? m.senderName : `Suporte Zuppy · ${m.senderName}`)}</div>
                                  <div>${escapeHtml(m.text)}</div>
                                  <div class="msg-time">${escapeHtml(formatRelativeTime(m.createdAt))}</div>
                                </div>`;
                            })
                            .join("")
                        : `<p class="muted small">Envie uma mensagem para conversar com nossa equipe.</p>`
                    }
                  </div>
                  <form class="chat-composer" id="support-msg-form" style="margin-top:8px;">
                    <input type="text" id="support-msg-input" placeholder="Escreva para o suporte…" maxlength="1000" required />
                    <button type="submit" class="btn-primary btn-sm">${getIcon("send", 16)}</button>
                  </form>
                `
                : `
                  <form id="support-new-form" style="margin-bottom:16px;">
                    <div class="form-field">
                      <label for="support-category">Categoria</label>
                      <select id="support-category">
                        <option value="PROBLEMA">Problema</option>
                        <option value="CONTA">Conta e acesso</option>
                        <option value="ERRO">Erro no app</option>
                        <option value="DENUNCIA">Denúncia</option>
                        <option value="OUTRO">Outro</option>
                      </select>
                    </div>
                    <div class="form-field">
                      <label for="support-subject">Assunto</label>
                      <input id="support-subject" maxlength="100" placeholder="Ex.: Problema em conversa" required />
                    </div>
                    <div class="form-field">
                      <label for="support-message">Mensagem</label>
                      <textarea id="support-message" rows="2" maxlength="1000" placeholder="Explique como podemos ajudar…" required></textarea>
                    </div>
                    <button type="submit" class="btn-primary btn-block">Iniciar atendimento</button>
                  </form>
                  ${
                    state.supportTickets.length
                      ? `<div class="muted small" style="margin-bottom:8px;"><strong>Meus atendimentos (${state.supportTickets.length})</strong></div>
                        ${state.supportTickets
                          .map(
                            (t) => `
                          <button type="button" class="support-ticket-card ${t.unreadByUser ? "unread" : ""}" data-action="select-support-ticket" data-id="${escapeHtml(t.id)}">
                            <div style="display:flex;justify-content:space-between;gap:8px;">
                              <strong>${escapeHtml(t.subject)}</strong>
                              <span class="muted small">${t.unreadByUser ? "Nova resposta" : escapeHtml(t.status === "RESOLVED" ? "Resolvido" : t.status === "IN_PROGRESS" ? "Em atendimento" : "Pendente")}</span>
                            </div>
                            <div class="muted small" style="margin-top:4px;">${escapeHtml(t.lastMessageText || "")}</div>
                          </button>`
                          )
                          .join("")}`
                      : `<p class="muted small">Você ainda não abriu atendimentos.</p>`
                  }
                `
            }
          </div>
        </div>
      </div>
    `;
  }

  if (modal.type === "lgpd") {
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <div class="modal-card">
          <div class="modal-head">
            <h3>Privacidade e Dados (LGPD)</h3>
            <button type="button" class="icon-btn" data-action="close-modal">${getIcon("close", 18)}</button>
          </div>
          <form class="modal-body" id="lgpd-form">
            <p class="muted small" style="margin-top:0;">
              Consulte nossos
              <button type="button" class="link-inline" data-action="open-legal" data-doc="terms_of_use">Termos</button>
              e
              <button type="button" class="link-inline" data-action="open-legal" data-doc="privacy_policy">Política de Privacidade</button>.
            </p>
            <div class="form-field">
              <label for="lgpd-type">Tipo de solicitação</label>
              <select id="lgpd-type">
                <option value="ACCESS_DATA">Solicitar meus dados</option>
                <option value="CORRECT_DATA">Corrigir meus dados</option>
                <option value="DELETE_ACCOUNT">Solicitar exclusão da conta</option>
                <option value="PRIVACY_CONTACT">Contato sobre privacidade</option>
              </select>
            </div>
            <div class="form-field">
              <label for="lgpd-details">Detalhes (mín. 10 caracteres)</label>
              <textarea id="lgpd-details" rows="3" maxlength="1000" required placeholder="Descreva sua solicitação…"></textarea>
            </div>
            <button type="submit" class="btn-primary btn-block">Enviar solicitação LGPD</button>
          </form>
        </div>
      </div>
    `;
  }

  return "";
}
