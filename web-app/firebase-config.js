/* ==========================================================================
   ZUPPY WEB — Configuração pública do Firebase Client SDK
   Mesmo projeto e banco de dados Cloud Firestore do aplicativo Android.
   NENHUMA chave privada ou credencial administrativa fica aqui.
   Toda proteção de acesso é aplicada pelas regras de segurança do servidor.
   ========================================================================== */

export const FIREBASE_CONFIG = {
  apiKey: "AIzaSyCPjRRpuiXn_06Uat-Q0JjNQsfTkTYyMrQ",
  authDomain: "gen-lang-client-0150421316.firebaseapp.com",
  projectId: "gen-lang-client-0150421316",
  storageBucket: "gen-lang-client-0150421316.firebasestorage.app",
  messagingSenderId: "793078521268",
  // Opcional: caso registre um app Web no Firebase Console, preencha o appId abaixo.
  appId: ""
};

export const FIRESTORE_DATABASE_ID =
  "ai-studio-android-zuppy-7e1c8b85-6a58-47de-8a0a-4ce2e09b9726";

export const OFFICIAL_SITE_URL =
  typeof window !== "undefined" && window.location.pathname.includes("/web-app/")
    ? "../official-site/index.html"
    : "./official-site/index.html";
