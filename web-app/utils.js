/* ==========================================================================
   ZUPPY WEB — Utilitários puros e seguros (escape XSS, mídia, selos e datas)
   ========================================================================== */

export const MEDIA_PRESETS = [
  { key: "rooftop", label: "Pôr do Sol", src: "assets/zuppy-rooftop.jpg" },
  { key: "studio", label: "Estúdio Neon", src: "assets/zuppy-studio.jpg" },
  { key: "cover", label: "Aurora Zuppy", src: "assets/zuppy-cover.jpg" },
  { key: "mascot", label: "Mascote Zuppy", src: "assets/zuppy-mascot.jpg" },
  { key: "icon", label: "Emblema Zuppy", src: "assets/zuppy-logo.jpg" }
];

const MEDIA_MAP = Object.fromEntries(MEDIA_PRESETS.map((p) => [p.key, p.src]));

export function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

export function safeUrl(raw) {
  const value = String(raw ?? "").trim();
  if (!value) return "";
  if (value.startsWith("assets/")) return value;
  try {
    const parsed = new URL(value, window.location.origin);
    if (parsed.protocol === "https:" || parsed.protocol === "http:") {
      return parsed.href;
    }
  } catch {
    return "";
  }
  return "";
}

export function resolveMedia(key, fallback = "rooftop") {
  const raw = String(key ?? "").trim();
  if (MEDIA_MAP[raw]) return MEDIA_MAP[raw];
  const checked = safeUrl(raw);
  if (checked && (checked.startsWith("https://") || checked.startsWith("http://"))) {
    return checked;
  }
  return MEDIA_MAP[fallback] || "assets/zuppy-mascot.jpg";
}

export function resolveAvatar(user) {
  return resolveMedia(user?.avatarKey || "mascot", "mascot");
}

export function resolveCover(user) {
  return resolveMedia(user?.coverKey || "cover", "cover");
}

export function normalizeHandle(raw, fallback = "zuppy") {
  const clean = String(raw ?? "")
    .toLowerCase()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/[^a-z0-9._]/g, "")
    .slice(0, 28);
  return clean.length >= 2 ? clean : fallback;
}

export function sanitizeDocId(raw, maxLen = 64) {
  return String(raw ?? "")
    .replace(/[^a-zA-Z0-9_]/g, "_")
    .slice(0, maxLen) || "id";
}

export function deterministicFollowId(followerId, targetId) {
  return `${sanitizeDocId(followerId, 58)}_${sanitizeDocId(targetId, 58)}`;
}

export function deterministicChatId(uidA, uidB) {
  const pair = [sanitizeDocId(uidA, 58), sanitizeDocId(uidB, 58)].sort();
  return `${pair[0]}__${pair[1]}`;
}

export function acceptanceDocId(docId, uid, kind, versionNumber) {
  const cleanUid = sanitizeDocId(uid, 64);
  const cleanDoc = sanitizeDocId(docId, 24);
  const cleanKind =
    kind === "REQUIRED_TERMS"
      ? "terms"
      : kind === "PRIVACY_ACKNOWLEDGMENT"
        ? "privacy"
        : "opt";
  return `${cleanDoc}_${cleanKind}_${cleanUid}_v${versionNumber}`;
}

export function toDate(ts) {
  if (!ts) return null;
  if (typeof ts.toDate === "function") return ts.toDate();
  if (ts instanceof Date) return ts;
  if (typeof ts.seconds === "number") return new Date(ts.seconds * 1000);
  return null;
}

export function formatRelativeTime(ts) {
  const date = toDate(ts);
  if (!date) return "agora";
  const diffSec = Math.max(0, Math.floor((Date.now() - date.getTime()) / 1000));
  if (diffSec < 60) return "agora";
  if (diffSec < 3600) return `${Math.floor(diffSec / 60)} min`;
  if (diffSec < 86400) return `${Math.floor(diffSec / 3600)} h`;
  if (diffSec < 604800) return `${Math.floor(diffSec / 86400)} d`;
  return date.toLocaleDateString("pt-BR", { day: "2-digit", month: "short" });
}

export function effectiveBadgeType(user) {
  if (!user || !user.verified) return "NONE";
  if (user.badgeType && ["VERIFIED", "CREATOR", "OFFICIAL"].includes(user.badgeType)) {
    return user.badgeType;
  }
  return "VERIFIED";
}

export function badgeMetaForType(type) {
  if (type === "OFFICIAL") {
    return {
      shortLabel: "Oficial",
      title: "Selo Oficial",
      cls: "badge-official",
      meaning: "Empresas, marcas ou organizações cuja representação oficial foi confirmada pelo Zuppy."
    };
  }
  if (type === "CREATOR") {
    return {
      shortLabel: "Criador",
      title: "Selo Criador",
      cls: "badge-blue",
      meaning: "Criadores de conteúdo digital autênticos avaliados e aprovados pela equipe do Zuppy."
    };
  }
  return {
    shortLabel: "Verificado",
    title: "Selo Verificado",
    cls: "badge-blue",
    meaning: "Identidade confirmada pela equipe autorizada de autenticidade do Zuppy."
  };
}

/* Mesmo ícone oficial de autenticidade para todos os selos:
   Azul para Verificado/Criador e Amarelo para Empresa/Oficial. */
export function verifiedBadgeHtml(user, size = 16) {
  const type = effectiveBadgeType(user);
  if (type === "NONE") return "";
  const meta = badgeMetaForType(type);
  const label = `${meta.title} — ${meta.meaning}`;
  return `<span class="verified-badge ${meta.cls}" title="${escapeHtml(label)}" aria-label="${escapeHtml(label)}">
    <svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
      <path d="M12 2l2.39 2.09 3.16-.27.86 3.06 2.75 1.56-.86 3.06.86 3.06-2.75 1.56-.86 3.06-3.16-.27L12 22l-2.39-2.09-3.16.27-.86-3.06L2.84 15.56l.86-3.06-.86-3.06 2.75-1.56.86-3.06 3.16.27L12 2zm-1.15 13.9l5.35-5.35-1.41-1.41-3.94 3.94-1.76-1.76-1.41 1.41 3.17 3.17z"/>
    </svg>
  </span>`;
}

export function verifiedBadgePillHtml(user) {
  const type = effectiveBadgeType(user);
  if (type === "NONE") return "";
  const meta = badgeMetaForType(type);
  const label = `${meta.title} — ${meta.meaning}`;
  return `<span class="verified-badge-pill ${meta.cls}" title="${escapeHtml(label)}" aria-label="${escapeHtml(label)}">
    <svg width="12" height="12" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
      <path d="M12 2l2.39 2.09 3.16-.27.86 3.06 2.75 1.56-.86 3.06.86 3.06-2.75 1.56-.86 3.06-3.16-.27L12 22l-2.39-2.09-3.16.27-.86-3.06L2.84 15.56l.86-3.06-.86-3.06 2.75-1.56.86-3.06 3.16.27L12 2zm-1.15 13.9l5.35-5.35-1.41-1.41-3.94 3.94-1.76-1.76-1.41 1.41 3.17 3.17z"/>
    </svg>
    <span>${escapeHtml(meta.title)}</span>
  </span>`;
}

export function extractHashtags(text) {
  const matches = String(text ?? "").match(/#([\p{L}\p{N}_]{2,30})/gu) || [];
  return [...new Set(matches.map((m) => m.slice(1).toLowerCase()))].slice(0, 15);
}

export function renderRichText(text) {
  const escaped = escapeHtml(text);
  return escaped.replace(/#([\p{L}\p{N}_]{2,30})/gu, (match, tag) => {
    return `<button type="button" class="inline-hashtag" data-action="filter-tag" data-tag="${escapeHtml(tag.toLowerCase())}">${match}</button>`;
  });
}

export function getIcon(name, size = 20) {
  const icons = {
    home: `<path d="M3 10.5L12 3l9 7.5V20a1 1 0 0 1-1 1h-5.5v-6h-5v6H4a1 1 0 0 1-1-1v-9.5z" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/>`,
    compass: `<circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" stroke-width="2"/><polygon points="15.8 8.2 13.6 13.6 8.2 15.8 10.4 10.4 15.8 8.2" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/>`,
    reels: `<rect x="3" y="4" width="18" height="16" rx="4" fill="none" stroke="currentColor" stroke-width="2"/><path d="M10 9.5l5 2.5-5 2.5v-5z" fill="currentColor"/>`,
    poll: `<rect x="3" y="4" width="18" height="16" rx="4" fill="none" stroke="currentColor" stroke-width="2"/><path d="M8 15v-3M12 15V9M16 15v-5" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>`,
    chat: `<path d="M21 11.5a8.5 8.5 0 0 1-12.3 7.6L3 20.5l1.4-5.7A8.5 8.5 0 1 1 21 11.5z" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/>`,
    bell: `<path d="M18 8a6 6 0 0 0-12 0c0 7-3 8.5-3 8.5h18s-3-1.5-3-8.5zM13.73 20a2 2 0 0 1-3.46 0" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>`,
    user: `<circle cx="12" cy="8" r="4" fill="none" stroke="currentColor" stroke-width="2"/><path d="M4 20c0-4.2 3.6-7 8-7s8 2.8 8 7" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>`,
    plus: `<path d="M12 5v14M5 12h14" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"/>`,
    heart: `<path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.6l-1-1a5.5 5.5 0 0 0-7.8 7.8l1 1L12 21l7.8-7.6 1-1a5.5 5.5 0 0 0 0-7.8z" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/>`,
    heartFill: `<path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.6l-1-1a5.5 5.5 0 0 0-7.8 7.8l1 1L12 21l7.8-7.6 1-1a5.5 5.5 0 0 0 0-7.8z" fill="currentColor"/>`,
    comment: `<path d="M21 15a2 2 0 0 1-2 2H8l-5 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/>`,
    share: `<path d="M4 12v7a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-7M16 6l-4-4-4 4M12 2v13" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>`,
    bookmark: `<path d="M6 3h12a1 1 0 0 1 1 1v17l-7-4.5L5 21V4a1 1 0 0 1 1-1z" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/>`,
    flag: `<path d="M4 22V4h14l-2 5 2 5H4" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/>`,
    trash: `<path d="M3 6h18M8 6V4h8v2M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>`,
    send: `<path d="M22 2L11 13M22 2l-7 20-4-9-9-4 20-7z" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/>`,
    search: `<circle cx="11" cy="11" r="7" fill="none" stroke="currentColor" stroke-width="2"/><path d="M21 21l-4.35-4.35" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>`,
    sun: `<circle cx="12" cy="12" r="4" fill="none" stroke="currentColor" stroke-width="2"/><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M4.93 19.07l1.41-1.41M17.66 6.34l1.41-1.41" stroke="currentColor" stroke-width="2" stroke-linecap="round"/>`,
    moon: `<path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/>`,
    logout: `<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4M16 17l5-5-5-5M21 12H9" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>`,
    music: `<path d="M9 18V5l12-2v13" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/><circle cx="6" cy="18" r="3" fill="none" stroke="currentColor" stroke-width="2"/><circle cx="18" cy="16" r="3" fill="none" stroke="currentColor" stroke-width="2"/>`,
    close: `<path d="M18 6L6 18M6 6l12 12" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"/>`,
    edit: `<path d="M12 20h9M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4 12.5-12.5z" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/>`,
    shield: `<path d="M12 2l8 4v6c0 5.5-3.4 9.5-8 10-4.6-.5-8-4.5-8-10V6l8-4z" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"/>`,
    chevronRight: `<path d="M9 18l6-6-6-6" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/>`
  };
  return `<svg width="${size}" height="${size}" viewBox="0 0 24 24" aria-hidden="true">${icons[name] || ""}</svg>`;
}

export const DEFAULT_LEGAL_SUMMARIES = {
  terms_of_use: {
    docId: "terms_of_use",
    title: "Termos de Uso do Zuppy",
    version: "1.0",
    versionNumber: 1,
    requiresReacceptance: true,
    content:
      "Ao usar o Zuppy Web, você concorda em respeitar os demais usuários, não publicar conteúdo ilegal, spam ou golpes e utilizar apenas sua própria Conta Google. Todas as interações são protegidas pelas regras do servidor Firebase Firestore."
  },
  privacy_policy: {
    docId: "privacy_policy",
    title: "Política de Privacidade do Zuppy (LGPD)",
    version: "1.0",
    versionNumber: 1,
    requiresReacceptance: true,
    content:
      "O Zuppy utiliza Firebase Authentication (Conta Google) e Cloud Firestore para armazenar seu perfil, publicações, Stories, Reels, seguidores e conversas privadas (visíveis apenas aos participantes). Não vendemos dados pessoais nem exibimos anúncios de rastreamento."
  }
};
