const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_EMAIL = "weslleyizidro0@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

test("Unauthenticated user: denied across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").get());
  await assertFails(db.collection("posts").where("hidden", "==", false).get());
  await assertFails(db.collection("reels").get());
  await assertFails(db.collection("stories").get());
  await assertFails(db.collection("reports").get());
});

test("User profile creation, PII isolation, and self-elevation denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  // Valid public profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice Silva",
      handle: "alicesilva",
      bio: "Criadora no Zuppy",
      avatarKey: "mascot",
      coverKey: "cover",
      privateAccount: false,
      verified: false,
      online: true,
      suspended: false,
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Self-elevation (verified=true) denied
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob",
      handle: "bobfake",
      privateAccount: false,
      verified: true,
      online: true,
      suspended: false,
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Private PII doc
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      email: "alice@example.com",
      blockedUserIds: [],
      restrictedUserIds: [],
      savedPostIds: [],
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's private PII doc
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get()
  );

  // Owner cannot self-suspend
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      suspended: true,
      updatedAt: pastDate(1000),
    })
  );

  // Owner can edit bio
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Nova bio no Zuppy!",
      updatedAt: pastDate(1000),
    })
  );
});

test("Posts: create, carousel, filtered query, engagement update, and ownership delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice Silva",
      authorHandle: "alicesilva",
      authorAvatarKey: "mascot",
      caption: "Pôr do sol incrível! #zuppy #sunset",
      hashtags: ["zuppy", "sunset"],
      taggedUsers: ["bob"],
      location: "Rio de Janeiro",
      mediaKeys: ["rooftop", "studio"],
      mediaType: "CAROUSEL",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      hidden: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost `id` field
  await assertFails(
    aliceDb.collection("posts").doc("post_bad").set({
      id: "post_bad",
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alice",
      mediaKeys: ["rooftop"],
      mediaType: "PHOTO",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      hidden: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Aligned query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("posts").where("hidden", "==", false).get()
  );
  await assertFails(bobDb.collection("posts").get());

  // Bob can increment likesCount, cannot edit Alice's caption, cannot delete Alice's post
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      caption: "Hacked caption",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("posts").doc("post_1").delete());

  // Alice can add comment, edit own caption, delete own post
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("likes").doc(BOB_UID).set({
      userId: BOB_UID,
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      authorId: BOB_UID,
      authorName: "Bob",
      authorHandle: "bob",
      authorAvatarKey: "icon",
      text: "Que foto linda!",
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").update({
      caption: "Legenda atualizada!",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(aliceDb.collection("posts").doc("post_1").delete());
});

test("Stories, views, Reels, Chats, and Notifications enforce strict isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext("eve_789").firestore();
  const now = pastDate();
  const expires = new Date(Date.now() + 24 * 3600 * 1000);

  // Story
  await assertSucceeds(
    aliceDb.collection("stories").doc("story_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alice",
      authorAvatarKey: "mascot",
      mediaKey: "rooftop",
      caption: "Bom dia!",
      highlightTitle: "Viagens",
      permanentHighlight: true,
      viewsCount: 0,
      expiresAt: expires,
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("stories").doc("story_1").collection("views").doc(BOB_UID).set({
      userId: BOB_UID,
      viewerName: "Bob",
      viewerHandle: "bob",
      reactionEmoji: "🔥",
      viewedAt: pastDate(1000),
    })
  );

  // Reel
  await assertSucceeds(
    aliceDb.collection("reels").doc("reel_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alice",
      authorAvatarKey: "mascot",
      mediaKey: "studio",
      caption: "Bastidores no estúdio #reels",
      musicTitle: "Neon Horizon",
      musicArtist: "Zuppy Beats",
      viewsCount: 0,
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      createdAt: now,
    })
  );

  // Checking a brand-new deterministic chat ID before creating it MUST succeed (returns !exists)
  const preCreateSnap = await assertSucceeds(
    aliceDb.collection("chats").doc("chat_ab").get()
  );
  if (preCreateSnap.exists) {
    throw new Error("Expected chat_ab not to exist before creation");
  }

  // Chat isolated strictly to participants
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_ab").set({
      participantIds: [ALICE_UID, BOB_UID],
      userAId: ALICE_UID,
      userAName: "Alice",
      userAHandle: "alice",
      userAAvatarKey: "mascot",
      userBId: BOB_UID,
      userBName: "Bob",
      userBHandle: "bob",
      userBAvatarKey: "icon",
      lastMessageText: "Oi Bob!",
      lastMessageType: "TEXT",
      lastSenderId: ALICE_UID,
      unreadBy: [BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_ab").collection("messages").doc("m_1").set({
      participantIds: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      text: "Oi Bob!",
      messageType: "TEXT",
      seen: false,
      audioDurationSec: 0,
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").where("participantIds", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(bobDb.collection("chats").doc("chat_ab").get());
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_ab").collection("messages").where("participantIds", "array-contains", BOB_UID).get()
  );
  await assertFails(eveDb.collection("chats").doc("chat_ab").get());
  await assertFails(
    eveDb.collection("chats").doc("chat_ab").collection("messages").doc("m_1").get()
  );

  // Notifications strictly scoped to recipient
  await assertSucceeds(
    aliceDb.collection("notifications").doc("n_1").set({
      recipientId: BOB_UID,
      actorId: ALICE_UID,
      actorName: "Alice",
      actorHandle: "alice",
      actorAvatarKey: "mascot",
      type: "MESSAGE",
      message: "Alice enviou uma mensagem",
      targetId: "chat_ab",
      read: false,
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("notifications").where("recipientId", "==", BOB_UID).get()
  );
  await assertFails(eveDb.collection("notifications").doc("n_1").get());
});

test("Admin RBAC: email spoofing blocked; verified admin manages reports and suspensions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      targetType: "POST",
      targetId: "post_1",
      reason: "Conteúdo impróprio",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unverified spoof email MUST fail admin reads/updates
  await assertFails(spoofAdminDb.collection("reports").get());
  await assertFails(
    spoofAdminDb.collection("reports").doc("rep_1").update({
      status: "REMOVED",
      resolvedBy: "spoof_uid",
      updatedAt: pastDate(500),
    })
  );

  // Verified admin succeeds
  await assertSucceeds(realAdminDb.collection("reports").get());
  await assertSucceeds(
    realAdminDb.collection("reports").doc("rep_1").update({
      status: "REMOVED",
      resolvedBy: "admin_uid",
      updatedAt: pastDate(500),
    })
  );

  // Verified admin can add another admin
  await assertSucceeds(
    realAdminDb.collection("admins").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice Moderadora",
      role: "MODERATOR",
      addedBy: "admin_uid",
      createdAt: pastDate(500),
    })
  );
});

test("Verification requests: owner create/query, cross-user denied, only verified admin approves", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const realAdminDb = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate();

  // Owner cannot self-approve on create
  await assertFails(
    aliceDb.collection("verificationRequests").doc("vr_bad").set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "alice_z",
      category: "CRIADOR",
      justification: "Quero meu selo de criadora verificada no Zuppy!",
      status: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner creates valid PENDING request
  await assertSucceeds(
    aliceDb.collection("verificationRequests").doc("vr_1").set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "alice_z",
      avatarKey: "mascot",
      category: "CRIADOR",
      justification: "Produzo conteúdo original de arte digital diariamente.",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner can query own requests
  await assertSucceeds(
    aliceDb.collection("verificationRequests").where("userId", "==", ALICE_UID).get()
  );

  // Cross-user read & non-admin approval denied
  await assertFails(bobDb.collection("verificationRequests").doc("vr_1").get());
  await assertFails(bobDb.collection("verificationRequests").get());
  await assertFails(
    aliceDb.collection("verificationRequests").doc("vr_1").update({
      status: "APPROVED",
      reviewedBy: ALICE_UID,
      updatedAt: pastDate(500),
    })
  );

  // Verified admin lists and approves
  await assertSucceeds(realAdminDb.collection("verificationRequests").get());
  await assertSucceeds(
    realAdminDb.collection("verificationRequests").doc("vr_1").update({
      status: "APPROVED",
      reviewedBy: "admin_uid",
      updatedAt: pastDate(500),
    })
  );
});

test("User settings & saved collections: owner-only privacy and schema validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  const validSettings = {
    commentsControl: "SEGUIDORES",
    tagsControl: "TODOS",
    messagesControl: "SEGUIDORES",
    followerApprovalRequired: true,
    hideStoryFromUserIds: [],
    notificationsEnabled: true,
    notifyLikes: true,
    notifyComments: true,
    notifyFollows: true,
    notifyMessages: true,
    dailyTimeLimitMinutes: 60,
    contentPreferences: ["arte", "musica"],
    language: "pt-BR",
    themeMode: "LIGHT",
    twoFactorEnabled: true,
    securityAlertsEnabled: true,
    favoriteUserIds: [BOB_UID],
    savedReelIds: [],
    archivedPostIds: [],
    archivedStoryIds: [],
    likedPostIds: [],
    commentedHistory: [],
    searchHistory: ["#zuppy"],
    visitedLinks: [],
    loginHistory: ["Android • Google"],
    deactivated: false,
    updatedAt: now,
  };

  // Owner writes valid settings
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").set(validSettings)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").get()
  );

  // Cross-user read & write denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").set(validSettings)
  );

  // Invalid themeMode enum denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").set({
      ...validSettings,
      themeMode: "NEON",
    })
  );

  // Custom saved collections
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("collections").doc("col_1").set({
      name: "Inspirações",
      postIds: ["post_1"],
      reelIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("collections").doc("col_1").get()
  );
});

test("Principal admin: case-insensitive verified email works, self-elevation blocked, auditLogs immutable", async () => {
  const mixedCaseAdminDb = testEnv.authenticatedContext("main_admin_any_uid", {
    email: "WeslleyIzidro0@gmail.com",
    email_verified: true,
  }).firestore();
  const otherEmailDb = testEnv.authenticatedContext("other_email_uid", {
    email: "eumariaemanuelly221@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = pastDate();

  // Regular user cannot self-elevate or read other admins
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      role: "SUPER_ADMIN",
      addedBy: ALICE_UID,
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("admins").doc("main_admin_any_uid").get());
  await assertFails(aliceDb.collection("auditLogs").get());

  // Mixed-case verified principal admin works without fixed UID
  await assertSucceeds(
    mixedCaseAdminDb.collection("admins").doc("main_admin_any_uid").set({
      uid: "main_admin_any_uid",
      displayName: "Admin Principal",
      role: "SUPER_ADMIN",
      addedBy: "main_admin_any_uid",
      createdAt: now,
    })
  );

  // Even if a legacy SUPER_ADMIN doc exists in Firestore for the removed email, access MUST be denied
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc("other_email_uid").set({
      uid: "other_email_uid",
      displayName: "Legacy Admin",
      email: "eumariaemanuelly221@gmail.com",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      permissions: ["MANAGE_USERS", "MANAGE_REPORTS"],
      addedBy: "other_email_uid",
      createdAt: now,
    });
  });
  await assertFails(otherEmailDb.collection("admins").get());
  await assertFails(otherEmailDb.collection("auditLogs").get());
  await assertFails(otherEmailDb.collection("reports").get());

  // Admin creates audit log, cannot update or delete it
  await assertSucceeds(
    mixedCaseAdminDb.collection("auditLogs").doc("log_1").set({
      adminUid: "main_admin_any_uid",
      adminName: "Admin Principal",
      adminEmail: "weslleyizidro0@gmail.com",
      action: "VERIFY_USER",
      targetType: "USER",
      targetId: ALICE_UID,
      details: "Selo concedido para @alice_z",
      createdAt: now,
    })
  );
  await assertSucceeds(mixedCaseAdminDb.collection("auditLogs").get());
  await assertFails(
    mixedCaseAdminDb.collection("auditLogs").doc("log_1").update({ details: "Alterado" })
  );
  await assertFails(mixedCaseAdminDb.collection("auditLogs").doc("log_1").delete());
});

test("Dual principal admins: weslleyizidro0@gmail.com works when verified; unverified spoof blocked", async () => {
  const weslleyVerifiedDb = testEnv.authenticatedContext("weslley_uid", {
    email: "WeslleyIzidro0@gmail.com",
    email_verified: true,
  }).firestore();
  const weslleySpoofDb = testEnv.authenticatedContext("weslley_spoof", {
    email: "weslleyizidro0@gmail.com",
    email_verified: false,
  }).firestore();
  const now = pastDate();

  // Unverified spoof MUST be denied
  await assertFails(weslleySpoofDb.collection("admins").get());
  await assertFails(weslleySpoofDb.collection("auditLogs").get());

  // Verified emulator owner account succeeds as SUPER_ADMIN
  await assertSucceeds(
    weslleyVerifiedDb.collection("admins").doc("weslley_uid").set({
      uid: "weslley_uid",
      displayName: "Weslley Principal",
      email: "weslleyizidro0@gmail.com",
      avatarKey: "mascot",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      permissions: [
        "MANAGE_USERS", "MANAGE_REPORTS", "MANAGE_POSTS", "HIDE_CONTENT",
        "MANAGE_COMMENTS", "MANAGE_STORIES_REELS", "MANAGE_VERIFICATIONS",
        "VIEW_STATS", "MANAGE_TEAM", "VIEW_AUDIT_LOGS",
      ],
      addedBy: "weslley_uid",
      createdAt: now,
      lastAccessAt: now,
    })
  );
  await assertSucceeds(weslleyVerifiedDb.collection("adminInvites").get());
  await assertSucceeds(weslleyVerifiedDb.collection("auditLogs").get());
});

test("Multi-admin RBAC: invites, duplicate block, ADMIN vs MODERATOR permissions, and principal protection", async () => {
  const superDb = testEnv.authenticatedContext("super_uid", {
    email: "weslleyizidro0@gmail.com",
    email_verified: true,
  }).firestore();
  const secEmail = "maria.sec@example.com";
  const secInviteId = "inv_maria_sec_example_com";
  const modEmail = "carlos.mod@example.com";
  const modInviteId = "inv_carlos_mod_example_com";

  const secDb = testEnv.authenticatedContext("sec_uid", {
    email: secEmail,
    email_verified: true,
  }).firestore();
  const modDb = testEnv.authenticatedContext("mod_uid", {
    email: modEmail,
    email_verified: true,
  }).firestore();
  const authorDb = testEnv.authenticatedContext("author_uid", {
    email: "author@example.com",
    email_verified: true,
  }).firestore();
  const now = pastDate();

  // Seed principal admin record + author post + comment + report
  await assertSucceeds(
    superDb.collection("admins").doc("super_uid").set({
      uid: "super_uid",
      displayName: "Weslley",
      email: "weslleyizidro0@gmail.com",
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      permissions: ["MANAGE_TEAM", "VIEW_AUDIT_LOGS"],
      addedBy: "super_uid",
      createdAt: now,
    })
  );
  await assertSucceeds(
    authorDb.collection("posts").doc("p_mod").set({
      authorId: "author_uid",
      authorName: "Author",
      authorHandle: "author",
      caption: "Post de teste",
      mediaKeys: ["rooftop"],
      mediaType: "PHOTO",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      hidden: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    authorDb.collection("posts").doc("p_mod").collection("comments").doc("c_mod").set({
      authorId: "author_uid",
      authorName: "Author",
      authorHandle: "author",
      text: "Comentário para moderar",
      createdAt: now,
    })
  );
  await assertSucceeds(
    authorDb.collection("reports").doc("rep_mod").set({
      reporterId: "author_uid",
      targetType: "POST",
      targetId: "p_mod",
      reason: "Teste de moderação",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  const secPerms = [
    "MANAGE_USERS", "MANAGE_REPORTS", "MANAGE_POSTS", "HIDE_CONTENT",
    "MANAGE_COMMENTS", "MANAGE_STORIES_REELS", "MANAGE_VERIFICATIONS", "VIEW_STATS",
  ];
  const modPerms = ["MANAGE_REPORTS", "HIDE_CONTENT", "MANAGE_COMMENTS"];

  // SUPER_ADMIN sends invites (duplicate ID with wrong key MUST fail)
  await assertFails(
    superDb.collection("adminInvites").doc("random_dup_id").set({
      email: secEmail,
      inviteeName: "Maria",
      role: "ADMIN",
      permissions: secPerms,
      status: "PENDING",
      invitedBy: "super_uid",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    superDb.collection("adminInvites").doc(secInviteId).set({
      email: secEmail,
      inviteeName: "Maria Sec",
      role: "ADMIN",
      permissions: secPerms,
      status: "PENDING",
      invitedBy: "super_uid",
      invitedByName: "Weslley",
      acceptedByUid: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Duplicate invite to same email MUST fail
  await assertFails(
    superDb.collection("adminInvites").doc(secInviteId).set({
      email: secEmail,
      inviteeName: "Maria Dup",
      role: "ADMIN",
      permissions: secPerms,
      status: "PENDING",
      invitedBy: "super_uid",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    superDb.collection("adminInvites").doc(modInviteId).set({
      email: modEmail,
      inviteeName: "Carlos Mod",
      role: "MODERATOR",
      permissions: modPerms,
      status: "PENDING",
      invitedBy: "super_uid",
      invitedByName: "Weslley",
      acceptedByUid: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Moderator cannot tamper with invite role/permissions on accept (self-elevation blocked!)
  await assertFails(
    modDb.collection("admins").doc("mod_uid").set({
      uid: "mod_uid",
      displayName: "Carlos",
      email: modEmail,
      role: "SUPER_ADMIN",
      status: "ACTIVE",
      permissions: secPerms,
      addedBy: "super_uid",
      createdAt: now,
    })
  );

  // Invited ADMIN & MODERATOR accept their invites with EXACT role and permissions
  await assertSucceeds(
    secDb.collection("admins").doc("sec_uid").set({
      uid: "sec_uid",
      displayName: "Maria Sec",
      email: secEmail,
      role: "ADMIN",
      status: "ACTIVE",
      permissions: secPerms,
      addedBy: "super_uid",
      createdAt: now,
      lastAccessAt: now,
    })
  );
  await assertSucceeds(
    secDb.collection("adminInvites").doc(secInviteId).update({
      status: "ACCEPTED",
      acceptedByUid: "sec_uid",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    modDb.collection("admins").doc("mod_uid").set({
      uid: "mod_uid",
      displayName: "Carlos Mod",
      email: modEmail,
      role: "MODERATOR",
      status: "ACTIVE",
      permissions: modPerms,
      addedBy: "super_uid",
      createdAt: now,
      lastAccessAt: now,
    })
  );
  await assertSucceeds(
    modDb.collection("adminInvites").doc(modInviteId).update({
      status: "ACCEPTED",
      acceptedByUid: "mod_uid",
      updatedAt: pastDate(500),
    })
  );

  // MODERATOR CAN resolve reports, hide posts, delete comments, and write audit logs
  await assertSucceeds(
    modDb.collection("reports").doc("rep_mod").update({
      status: "REVIEWED",
      resolvedBy: "mod_uid",
      updatedAt: pastDate(200),
    })
  );
  await assertSucceeds(
    modDb.collection("posts").doc("p_mod").update({
      hidden: true,
      updatedAt: pastDate(200),
    })
  );
  await assertSucceeds(
    modDb.collection("posts").doc("p_mod").collection("comments").doc("c_mod").delete()
  );

  // MODERATOR CANNOT delete posts, CANNOT read auditLogs, CANNOT promote self, CANNOT delete SUPER_ADMIN
  await assertFails(modDb.collection("posts").doc("p_mod").delete());
  await assertFails(modDb.collection("auditLogs").get());
  await assertFails(
    modDb.collection("admins").doc("mod_uid").update({
      role: "ADMIN",
      permissions: secPerms,
    })
  );
  await assertFails(modDb.collection("admins").doc("super_uid").delete());

  // Secondary ADMIN CAN delete posts & CANNOT delete SUPER_ADMIN or read auditLogs (not granted)
  await assertFails(secDb.collection("admins").doc("super_uid").delete());
  await assertFails(secDb.collection("auditLogs").get());
  await assertSucceeds(secDb.collection("posts").doc("p_mod").delete());

  // SUPER_ADMIN CANNOT be deleted even via direct delete
  await assertFails(superDb.collection("admins").doc("super_uid").delete());

  // SUPER_ADMIN suspends moderator -> moderator loses report access immediately!
  await assertSucceeds(
    superDb.collection("admins").doc("mod_uid").update({
      status: "SUSPENDED",
    })
  );
  await assertFails(modDb.collection("reports").get());

  // SUPER_ADMIN can cancel a pending invite for a third email
  await assertSucceeds(
    superDb.collection("adminInvites").doc("inv_temp_example_com").set({
      email: "temp@example.com",
      inviteeName: "Temp",
      role: "MODERATOR",
      permissions: modPerms,
      status: "PENDING",
      invitedBy: "super_uid",
      invitedByName: "Weslley",
      acceptedByUid: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    superDb.collection("adminInvites").doc("inv_temp_example_com").update({
      status: "CANCELLED",
      updatedAt: pastDate(100),
    })
  );
});

test("Legal documents, immutable versions archive, acceptances, and LGPD dataRequests", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const superDb = testEnv.authenticatedContext("super_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate();

  const docPayload = {
    docId: "terms_of_use",
    title: "Termos de Uso do Zuppy",
    version: "1.0",
    versionNumber: 1,
    summary: "Versão inicial",
    content: "Conteúdo oficial completo dos Termos de Uso do Zuppy.",
    changelog: "Publicação inicial",
    requiresReacceptance: true,
    updatedByUid: "super_uid",
    updatedByName: "Admin Principal",
    updatedByEmail: ADMIN_EMAIL,
    publishedAt: now,
    updatedAt: now,
  };

  // Common users CANNOT publish or edit legal documents
  await assertFails(aliceDb.collection("legalDocuments").doc("terms_of_use").set(docPayload));

  // Principal Admin CAN publish and archive v1.0
  await assertSucceeds(superDb.collection("legalDocuments").doc("terms_of_use").set(docPayload));
  await assertSucceeds(
    superDb.collection("legalDocuments").doc("terms_of_use").collection("versions").doc("v1_1_0").set({
      docId: "terms_of_use",
      title: docPayload.title,
      version: "1.0",
      versionNumber: 1,
      content: docPayload.content,
      requiresReacceptance: true,
      updatedByUid: "super_uid",
      updatedByName: "Admin Principal",
      publishedAt: now,
    })
  );

  // Public (unauthenticated) read allowed for AuthScreen transparency
  await assertSucceeds(unauthDb.collection("legalDocuments").doc("terms_of_use").get());
  await assertSucceeds(unauthDb.collection("legalDocuments").doc("terms_of_use").collection("versions").get());

  // Old version CANNOT be edited or deleted even by Principal Admin (immutable history)
  await assertFails(
    superDb.collection("legalDocuments").doc("terms_of_use").collection("versions").doc("v1_1_0").update({
      content: "Tentativa de alterar histórico",
    })
  );
  await assertFails(
    superDb.collection("legalDocuments").doc("terms_of_use").collection("versions").doc("v1_1_0").delete()
  );
  await assertFails(superDb.collection("legalDocuments").doc("terms_of_use").delete());

  // User acceptance record: Alice creates own, cannot spoof Bob, cannot edit/delete
  const accId = "terms_of_use_terms_alice_123_v1";
  await assertSucceeds(
    aliceDb.collection("legalAcceptances").doc(accId).set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice",
      docId: "terms_of_use",
      version: "1.0",
      versionNumber: 1,
      kind: "REQUIRED_TERMS",
      optionalConsentGranted: false,
      acceptedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("legalAcceptances").doc("spoof_acc").set({
      userId: BOB_UID,
      docId: "terms_of_use",
      version: "1.0",
      versionNumber: 1,
      kind: "REQUIRED_TERMS",
      optionalConsentGranted: false,
      acceptedAt: now,
    })
  );
  await assertFails(bobDb.collection("legalAcceptances").doc(accId).get());
  await assertFails(aliceDb.collection("legalAcceptances").doc(accId).update({ version: "2.0" }));
  await assertFails(aliceDb.collection("legalAcceptances").doc(accId).delete());
  // Re-submitting set() on an existing deterministic doc ID evaluates as an update and MUST fail
  await assertFails(
    aliceDb.collection("legalAcceptances").doc(accId).set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice",
      docId: "terms_of_use",
      version: "1.0",
      versionNumber: 1,
      kind: "REQUIRED_TERMS",
      optionalConsentGranted: false,
      acceptedAt: now,
    })
  );
  // Owner CAN list own acceptances to skip existing immutable doc IDs before batch writes
  const aliceAccSnap = await assertSucceeds(
    aliceDb.collection("legalAcceptances").where("userId", "==", ALICE_UID).get()
  );
  if (!aliceAccSnap.docs.some((d) => d.id === accId)) {
    throw new Error("Expected Alice's existing acceptance doc ID in list query");
  }
  await assertFails(
    bobDb.collection("legalAcceptances").where("userId", "==", ALICE_UID).get()
  );
  // Principal Admin CAN read acceptances for version counts
  await assertSucceeds(superDb.collection("legalAcceptances").get());

  // LGPD dataRequests: Alice creates & reads own; Bob blocked; Admin updates status
  await assertSucceeds(
    aliceDb.collection("dataRequests").doc("dreq_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice",
      requestType: "ACCESS_DATA",
      details: "Gostaria de receber uma cópia dos dados da minha conta Zuppy.",
      status: "OPEN",
      responseNote: "",
      resolvedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("dataRequests").doc("dreq_1").get());
  await assertFails(
    aliceDb.collection("dataRequests").doc("dreq_1").update({
      status: "COMPLETED",
      responseNote: "fake",
      resolvedBy: ALICE_UID,
      updatedAt: pastDate(50),
    })
  );
  await assertSucceeds(
    superDb.collection("dataRequests").doc("dreq_1").update({
      status: "COMPLETED",
      responseNote: "Dados disponibilizados.",
      resolvedBy: "super_uid",
      updatedAt: pastDate(50),
    })
  );
});

test("Verification seal v2: badgeType protection, private LGPD evidence, NEEDS_INFO resubmission, history immutability, and revoke", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate();
  const futureExpiry = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000);

  // 1. User cannot self-grant badgeType on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      handle: "alice_v2",
      privateAccount: false,
      verified: false,
      badgeType: "OFFICIAL",
      online: true,
      suspended: false,
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Create valid unverified Alice profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      handle: "alice_v2",
      privateAccount: false,
      verified: false,
      badgeType: "NONE",
      online: true,
      suspended: false,
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // User cannot alter own badgeType on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      badgeType: "CREATOR",
      updatedAt: pastDate(100),
    })
  );

  // 2. User cannot spoof reviewerName/decisionReason on create
  await assertFails(
    aliceDb.collection("verificationRequests").doc("vr_spoof").set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "alice_v2",
      fullName: "Alice Souza",
      badgeType: "OFFICIAL",
      category: "ORGANIZACAO",
      justification: "Sou uma organização oficial e quero selo imediato.",
      status: "PENDING",
      reviewerName: "Fake Admin",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid v2 PENDING request
  await assertSucceeds(
    aliceDb.collection("verificationRequests").doc("vr_v2").set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "alice_v2",
      avatarKey: "mascot",
      fullName: "Alice Souza",
      badgeType: "OFFICIAL",
      category: "ORGANIZACAO",
      justification: "Representação oficial comprovada da marca Alice Studio.",
      contactEmail: "alice@example.com",
      emailVerified: true,
      contactPhone: "+55 11 98888-7777",
      officialLinks: ["https://alicestudio.com.br"],
      hasEvidence: true,
      evidenceStatus: "ATTACHED",
      evidenceRetentionDays: 30,
      status: "PENDING",
      userResponse: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 3. Private evidence doc: owner creates valid image, invalid MIME blocked, Bob blocked, admin reads, update blocked
  await assertFails(
    aliceDb.collection("verificationRequests").doc("vr_v2").collection("evidence").doc("bad_mime").set({
      ownerUid: ALICE_UID,
      fileName: "malware.exe",
      mimeType: "application/octet-stream",
      sizeBytes: 1024,
      dataBase64: "AAAA",
      retentionDays: 30,
      retentionExpiresAt: futureExpiry,
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("verificationRequests").doc("vr_v2").collection("evidence").doc("doc").set({
      ownerUid: ALICE_UID,
      fileName: "comprovante.png",
      mimeType: "image/png",
      sizeBytes: 4096,
      dataBase64: "iVBORw0KGgo=",
      retentionDays: 30,
      retentionExpiresAt: futureExpiry,
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("verificationRequests").doc("vr_v2").collection("evidence").doc("doc").get()
  );
  await assertFails(
    bobDb.collection("verificationRequests").doc("vr_v2").collection("evidence").get()
  );
  await assertSucceeds(
    adminDb.collection("verificationRequests").doc("vr_v2").collection("evidence").doc("doc").get()
  );
  await assertFails(
    aliceDb.collection("verificationRequests").doc("vr_v2").collection("evidence").doc("doc").update({
      fileName: "changed.png",
    })
  );

  // 4. History subcollection: owner records SUBMITTED only, cannot spoof APPROVED, immutable
  await assertSucceeds(
    aliceDb.collection("verificationRequests").doc("vr_v2").collection("history").doc("h_1").set({
      requestOwnerUid: ALICE_UID,
      actorUid: ALICE_UID,
      actorName: "Alice",
      actorRole: "USER",
      action: "SUBMITTED",
      previousStatus: "NONE",
      newStatus: "PENDING",
      badgeType: "OFFICIAL",
      note: "Enviado para análise.",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("verificationRequests").doc("vr_v2").collection("history").doc("h_fake").set({
      requestOwnerUid: ALICE_UID,
      actorUid: ALICE_UID,
      actorName: "Alice",
      actorRole: "ADMIN",
      action: "APPROVED",
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("verificationRequests").doc("vr_v2").collection("history").doc("h_1").get()
  );
  await assertFails(
    adminDb.collection("verificationRequests").doc("vr_v2").collection("history").doc("h_1").delete()
  );

  // 5. Admin requests NEEDS_INFO -> Alice responds to PENDING (cannot jump to APPROVED)
  await assertSucceeds(
    adminDb.collection("verificationRequests").doc("vr_v2").update({
      status: "NEEDS_INFO",
      badgeType: "OFFICIAL",
      reviewedBy: "admin_uid",
      reviewerName: "Admin Principal",
      reviewedAt: pastDate(50),
      decisionReason: "Envie link institucional adicional.",
      additionalInfoRequested: "Envie link institucional adicional.",
      reviewChecklist: ["IDENTITY_CONFIRMED"],
      updatedAt: pastDate(50),
    })
  );
  await assertFails(
    aliceDb.collection("verificationRequests").doc("vr_v2").update({
      status: "APPROVED",
      userResponse: "tentando auto aprovar",
      updatedAt: pastDate(20),
    })
  );
  await assertSucceeds(
    aliceDb.collection("verificationRequests").doc("vr_v2").update({
      status: "PENDING",
      userResponse: "Adicionei o site oficial com CNPJ público.",
      officialLinks: ["https://alicestudio.com.br", "https://cnpj.alicestudio.com.br"],
      contactPhone: "+55 11 98888-7777",
      hasEvidence: true,
      evidenceStatus: "ATTACHED",
      updatedAt: pastDate(20),
    })
  );

  // 6. Admin approves OFFICIAL badge, purges doc (LGPD), and updates user profile
  await assertSucceeds(
    adminDb.collection("verificationRequests").doc("vr_v2").collection("evidence").doc("doc").delete()
  );
  await assertSucceeds(
    adminDb.collection("verificationRequests").doc("vr_v2").update({
      status: "APPROVED",
      badgeType: "OFFICIAL",
      reviewedBy: "admin_uid",
      reviewerName: "Admin Principal",
      reviewedAt: pastDate(10),
      decisionReason: "Representação oficial confirmada.",
      reviewChecklist: ["IDENTITY_CONFIRMED", "PROFILE_NAME_DATA", "EMAIL_PHONE_CHECK", "FAKE_PROFILE_CHECK", "REPORTS_HISTORY", "AUTHENTICITY_REVIEW", "JUSTIFICATION_REVIEW"],
      hasEvidence: false,
      evidenceStatus: "DELETED_LGPD",
      updatedAt: pastDate(10),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      verified: true,
      badgeType: "OFFICIAL",
      updatedAt: pastDate(10),
    })
  );

  // 7. Admin revokes seal -> user profile updated to verified: false, badgeType: 'NONE'
  await assertSucceeds(
    adminDb.collection("verificationRequests").doc("vr_v2").update({
      status: "REVOKED",
      reviewedBy: "admin_uid",
      reviewerName: "Admin Principal",
      reviewedAt: pastDate(5),
      decisionReason: "Violação das diretrizes de representação.",
      updatedAt: pastDate(5),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      verified: false,
      badgeType: "NONE",
      updatedAt: pastDate(5),
    })
  );
});

test("Admin Panel overhaul: platformSettings, ban fields, moderationReason, and report decisions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = pastDate(5000);

  // Seed user, post, and report
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      handle: "alice",
      privateAccount: false,
      verified: false,
      online: true,
      suspended: false,
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("p_mod").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alice",
      caption: "Teste",
      mediaKeys: ["rooftop"],
      mediaType: "PHOTO",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      hidden: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      targetType: "POST",
      targetId: "p_mod",
      reason: "Golpe ou fraude detectada",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // platformSettings: regular user cannot write, super admin can, public can read
  const settingsPayload = {
    appName: "Zuppy",
    tagline: "Rede social oficial",
    logoKey: "mascot",
    primaryColorHex: "#1D9BF0",
    accentColorHex: "#2563EB",
    registrationsEnabled: true,
    maintenanceMode: false,
    requireLegalAcceptance: true,
    updatedByUid: "admin_uid",
    updatedByName: "Proprietária",
    updatedAt: pastDate(1000),
  };
  await assertFails(aliceDb.collection("platformSettings").doc("global").set({ ...settingsPayload, updatedByUid: ALICE_UID }));
  await assertSucceeds(adminDb.collection("platformSettings").doc("global").set(settingsPayload));
  await assertSucceeds(unauthDb.collection("platformSettings").doc("global").get());

  // User cannot self-ban or alter banReason / moderationReason
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ banned: true, banReason: "x", updatedAt: pastDate(500) }));
  await assertFails(aliceDb.collection("posts").doc("p_mod").update({ moderationReason: "hack", updatedAt: pastDate(500) }));
  await assertFails(aliceDb.collection("reports").doc("rep_1").update({ status: "APPROVED", priority: "HIGH", resolutionNote: "self", updatedAt: pastDate(500) }));

  // Super admin can ban with justification, hide post with moderationReason, and decide report with priority & note
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).update({
    suspended: true,
    banned: true,
    banReason: "Violação grave dos Termos de Uso.",
    bannedAt: pastDate(400),
    updatedAt: pastDate(400),
  }));
  await assertSucceeds(adminDb.collection("posts").doc("p_mod").update({
    hidden: true,
    moderationReason: "Conteúdo fraudulento.",
    updatedAt: pastDate(300),
  }));
  await assertSucceeds(adminDb.collection("reports").doc("rep_1").update({
    status: "APPROVED",
    priority: "HIGH",
    resolutionNote: "Denúncia procedente; publicação ocultada.",
    resolvedBy: "admin_uid",
    updatedAt: pastDate(200),
  }));
});

test("Help Center supportTickets & live chat: isolation, anti-spoofing, admin reply, and immutable messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate(1000);

  // 1. Alice cannot assign an admin or spoof senderRole on ticket create
  await assertFails(
    aliceDb.collection("supportTickets").doc("tkt_spoof").set({
      userId: ALICE_UID,
      userName: "Alice",
      userHandle: "alice",
      subject: "Ajuda urgente",
      category: "PROBLEMA",
      status: "OPEN",
      lastMessageText: "Oi",
      lastSenderRole: "ADMIN",
      unreadByAdmin: true,
      unreadByUser: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("supportTickets").doc("tkt_spoof2").set({
      userId: ALICE_UID,
      userName: "Alice",
      userHandle: "alice",
      subject: "Ajuda urgente",
      category: "PROBLEMA",
      status: "OPEN",
      lastMessageText: "Oi",
      lastSenderRole: "USER",
      unreadByAdmin: true,
      unreadByUser: false,
      assignedAdminUid: "admin_uid",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Alice opens a valid support ticket and posts the first message
  await assertSucceeds(
    aliceDb.collection("supportTickets").doc("tkt_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      userHandle: "alice",
      userAvatarKey: "mascot",
      subject: "Erro ao abrir perfil",
      category: "ERRO",
      status: "OPEN",
      lastMessageText: "Meu perfil não está carregando.",
      lastSenderRole: "USER",
      unreadByAdmin: true,
      unreadByUser: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("supportTickets").doc("tkt_1").collection("messages").doc("m_1").set({
      ticketOwnerUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderRole: "USER",
      text: "Meu perfil não está carregando.",
      createdAt: now,
    })
  );

  // 3. Alice cannot spoof senderRole ADMIN inside messages
  await assertFails(
    aliceDb.collection("supportTickets").doc("tkt_1").collection("messages").doc("m_spoof").set({
      ticketOwnerUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Fake Admin",
      senderRole: "ADMIN",
      text: "Sou admin!",
      createdAt: pastDate(900),
    })
  );

  // 4. Bob cannot read Alice's ticket, list Alice's tickets, or read/write messages
  await assertFails(bobDb.collection("supportTickets").doc("tkt_1").get());
  await assertFails(bobDb.collection("supportTickets").where("userId", "==", ALICE_UID).get());
  await assertFails(
    bobDb.collection("supportTickets").doc("tkt_1").collection("messages").where("ticketOwnerUid", "==", ALICE_UID).get()
  );
  await assertFails(
    bobDb.collection("supportTickets").doc("tkt_1").collection("messages").doc("m_bob").set({
      ticketOwnerUid: BOB_UID,
      senderId: BOB_UID,
      senderName: "Bob",
      senderRole: "USER",
      text: "Intrusão",
      createdAt: pastDate(850),
    })
  );

  // 5. Admin can list all tickets, read messages, reply as ADMIN, and assign/update status
  await assertSucceeds(adminDb.collection("supportTickets").get());
  await assertSucceeds(adminDb.collection("supportTickets").doc("tkt_1").collection("messages").get());
  await assertSucceeds(
    adminDb.collection("supportTickets").doc("tkt_1").collection("messages").doc("m_2").set({
      ticketOwnerUid: ALICE_UID,
      senderId: "admin_uid",
      senderName: "Admin Zuppy",
      senderRole: "ADMIN",
      text: "Olá Alice! Já estamos verificando seu caso.",
      createdAt: pastDate(800),
    })
  );
  await assertSucceeds(
    adminDb.collection("supportTickets").doc("tkt_1").update({
      status: "IN_PROGRESS",
      lastMessageText: "Olá Alice! Já estamos verificando seu caso.",
      lastSenderRole: "ADMIN",
      unreadByAdmin: false,
      unreadByUser: true,
      assignedAdminUid: "admin_uid",
      assignedAdminName: "Admin Zuppy",
      updatedAt: pastDate(800),
    })
  );

  // 6. Alice can list her own messages, mark ticket read, reply, and cannot alter assignedAdminUid
  await assertSucceeds(
    aliceDb.collection("supportTickets").doc("tkt_1").collection("messages").where("ticketOwnerUid", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("supportTickets").doc("tkt_1").update({
      unreadByUser: false,
      updatedAt: pastDate(700),
    })
  );
  await assertFails(
    aliceDb.collection("supportTickets").doc("tkt_1").update({
      assignedAdminUid: ALICE_UID,
      updatedAt: pastDate(650),
    })
  );
  await assertSucceeds(
    aliceDb.collection("supportTickets").doc("tkt_1").collection("messages").doc("m_3").set({
      ticketOwnerUid: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderRole: "USER",
      text: "Obrigado, voltou a funcionar!",
      createdAt: pastDate(600),
    })
  );
  await assertSucceeds(
    aliceDb.collection("supportTickets").doc("tkt_1").update({
      status: "RESOLVED",
      lastMessageText: "Obrigado, voltou a funcionar!",
      lastSenderRole: "USER",
      unreadByAdmin: true,
      unreadByUser: false,
      updatedAt: pastDate(600),
    })
  );

  // 7. Messages are immutable even for admins
  await assertFails(
    adminDb.collection("supportTickets").doc("tkt_1").collection("messages").doc("m_2").update({ text: "editado" })
  );
  await assertFails(
    adminDb.collection("supportTickets").doc("tkt_1").collection("messages").doc("m_2").delete()
  );

  // 8. Users can report CHAT and MESSAGE targets for analysis by Zuppy support/moderation
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_chat_1").set({
      reporterId: ALICE_UID,
      targetType: "CHAT",
      targetId: "chat_alice_bob",
      reason: "[Conversa com @bob] Assédio ou ofensas",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_msg_1").set({
      reporterId: ALICE_UID,
      targetType: "MESSAGE",
      targetId: "chat_alice_bob_msg_9",
      reason: "[Mensagem com @bob] Golpe ou fraude · \"Clique neste link\"",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Chat messages: reply fields, audioDataUrl, anti-spoofing, sender soft-delete, and admin hide", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const eveDb = testEnv.authenticatedContext("eve_789", { email: "eve@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate(1000);
  const chatId = "chat_alice_bob_v2";

  // Seed chat doc
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).set({
      participantIds: [ALICE_UID, BOB_UID],
      userAId: ALICE_UID,
      userAName: "Alice",
      userAHandle: "alice",
      userAAvatarKey: "mascot",
      userBId: BOB_UID,
      userBName: "Bob",
      userBHandle: "bob",
      userBAvatarKey: "icon",
      lastMessageText: "Oi",
      lastMessageType: "TEXT",
      lastSenderId: ALICE_UID,
      unreadBy: [BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // 1. Sender creates message with reply metadata + bounded audioDataUrl
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_audio").set({
      participantIds: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      text: "Mensagem de voz",
      messageType: "AUDIO",
      seen: false,
      audioDurationSec: 5,
      audioDataUrl: "data:audio/mp4;base64,AAAA",
      replyToMessageId: "msg_0",
      replyToText: "Tudo bem?",
      replyToSenderId: BOB_UID,
      deleted: false,
      createdAt: now,
    })
  );

  // 2. Anti-spoofing: user CANNOT create message pre-marked deleted or hiddenByAdmin
  await assertFails(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_spoof_del").set({
      participantIds: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      text: "Spoof",
      messageType: "TEXT",
      seen: false,
      audioDurationSec: 0,
      deleted: true,
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_spoof_admin").set({
      participantIds: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      text: "Spoof",
      messageType: "TEXT",
      seen: false,
      audioDurationSec: 0,
      hiddenByAdmin: true,
      moderationReason: "Fake",
      createdAt: now,
    })
  );

  // 3. Soft-delete: other participant CANNOT delete sender's message; sender CAN soft-delete own
  await assertFails(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_audio").update({
      deleted: true,
      text: "",
      mediaKey: "",
      audioDataUrl: "",
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_audio").update({
      deleted: true,
      text: "",
      mediaKey: "",
      audioDataUrl: "",
    })
  );

  // 4. Create second message for admin moderation test
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_reported").set({
      participantIds: [ALICE_UID, BOB_UID],
      senderId: BOB_UID,
      text: "Link suspeito",
      messageType: "TEXT",
      seen: false,
      audioDurationSec: 0,
      deleted: false,
      createdAt: now,
    })
  );

  // Non-participant & participants CANNOT set hiddenByAdmin or read unauthorized messages
  await assertFails(
    eveDb.collection("chats").doc(chatId).collection("messages").doc("msg_reported").get()
  );
  await assertFails(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_reported").update({
      hiddenByAdmin: true,
      moderationReason: "Tentativa indevida",
    })
  );

  // Verified admin with MANAGE_REPORTS CAN get and hide the reported message
  await assertSucceeds(
    adminDb.collection("chats").doc(chatId).collection("messages").doc("msg_reported").get()
  );
  await assertSucceeds(
    adminDb.collection("chats").doc(chatId).collection("messages").doc("msg_reported").update({
      hiddenByAdmin: true,
      moderationReason: "Removida pela moderação por violação de segurança.",
    })
  );
});

test("Posts pinned & polls, pollVotes ownership, and announcements restricted to principal admin", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const removedEmailDb = testEnv.authenticatedContext("removed_uid", {
    email: "eumariaemanuelly221@gmail.com",
    email_verified: true,
  }).firestore();
  const superDb = testEnv.authenticatedContext("super_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate(1000);

  // 1. Author creates post with pinned=false and valid poll
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_poll").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alice",
      caption: "Vote na melhor foto!",
      mediaKeys: ["rooftop"],
      mediaType: "PHOTO",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      hidden: false,
      pinned: false,
      pollQuestion: "Qual você prefere?",
      pollOptions: ["Rooftop", "Studio", "Sunset"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Author can pin own post; Bob cannot pin Alice's post
  await assertFails(
    bobDb.collection("posts").doc("post_poll").update({ pinned: true, updatedAt: pastDate(500) })
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_poll").update({ pinned: true, updatedAt: pastDate(500) })
  );

  // 2. Poll votes: signed-in read, owner vote/update, spoof and out-of-range optionIndex blocked
  await assertSucceeds(
    bobDb.collection("posts").doc("post_poll").collection("pollVotes").doc(BOB_UID).set({
      userId: BOB_UID,
      optionIndex: 1,
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_poll").collection("pollVotes").get()
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_poll").collection("pollVotes").doc(BOB_UID).set({
      userId: BOB_UID,
      optionIndex: 2,
      createdAt: pastDate(200),
    })
  );
  await assertFails(
    aliceDb.collection("posts").doc("post_poll").collection("pollVotes").doc(BOB_UID).set({
      userId: BOB_UID,
      optionIndex: 0,
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("posts").doc("post_poll").collection("pollVotes").doc(ALICE_UID).set({
      userId: ALICE_UID,
      optionIndex: 4,
      createdAt: now,
    })
  );

  // 3. Official announcements: only verified weslleyizidro0@gmail.com can create/update/delete; all signed-in can read
  const annPayload = {
    title: "Novidade no Zuppy",
    message: "Agora você pode criar enquetes e fixar posts no topo do perfil!",
    severity: "UPDATE",
    active: true,
    authorUid: "super_uid",
    authorName: "Weslley",
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(
    aliceDb.collection("announcements").doc("ann_1").set({ ...annPayload, authorUid: ALICE_UID })
  );
  await assertFails(
    removedEmailDb.collection("announcements").doc("ann_1").set({ ...annPayload, authorUid: "removed_uid" })
  );
  await assertSucceeds(superDb.collection("announcements").doc("ann_1").set(annPayload));
  await assertSucceeds(aliceDb.collection("announcements").doc("ann_1").get());
  await assertSucceeds(
    superDb.collection("announcements").doc("ann_1").update({ active: false, updatedAt: pastDate(100) })
  );
  await assertFails(aliceDb.collection("announcements").doc("ann_1").delete());
  await assertSucceeds(superDb.collection("announcements").doc("ann_1").delete());
});

test("Legacy null fields on users/{uid}: owner presence update, full edit, cross-user block, and principal admin update", async () => {
  const legacyUid = "legacy_user_1";
  const adminUid = "super_uid";
  const now = pastDate(1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(legacyUid).set({
      uid: legacyUid,
      displayName: "Weslley Legacy",
      handle: "weslley_leg",
      bio: null,
      avatarKey: null,
      coverKey: null,
      privateAccount: false,
      verified: true,
      badgeType: null,
      online: false,
      suspended: false,
      banned: null,
      banReason: null,
      suspendReason: null,
      bannedAt: null,
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      createdAt: pastDate(5000),
      updatedAt: pastDate(2000),
    });
  });

  const legacyOwnerDb = testEnv.authenticatedContext(legacyUid, {
    email: "legacy@example.com",
    email_verified: true,
  }).firestore();
  const otherDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const superDb = testEnv.authenticatedContext(adminUid, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Owner can update online + lastSeenAt + updatedAt even with legacy null fields
  await assertSucceeds(
    legacyOwnerDb.collection("users").doc(legacyUid).update({
      online: true,
      lastSeenAt: now,
      updatedAt: now,
    })
  );

  // Owner can mark self offline with lastSeenAt
  await assertSucceeds(
    legacyOwnerDb.collection("users").doc(legacyUid).update({
      online: false,
      lastSeenAt: pastDate(600),
      updatedAt: pastDate(600),
    })
  );

  // Owner can update allowed profile field while legacy null fields remain
  await assertSucceeds(
    legacyOwnerDb.collection("users").doc(legacyUid).update({
      displayName: "Weslley Updated",
      updatedAt: pastDate(500),
    })
  );

  // Non-owner cannot hijack online status or lastSeenAt
  await assertFails(
    otherDb.collection("users").doc(legacyUid).update({
      online: false,
      lastSeenAt: pastDate(300),
      updatedAt: pastDate(300),
    })
  );

  // Owner cannot self-ban via presence update
  await assertFails(
    legacyOwnerDb.collection("users").doc(legacyUid).update({
      online: true,
      lastSeenAt: pastDate(250),
      banned: false,
      updatedAt: pastDate(250),
    })
  );

  // Principal verified admin (weslleyizidro0@gmail.com) can update legacy user doc
  await assertSucceeds(
    superDb.collection("users").doc(legacyUid).update({
      verified: true,
      badgeType: "OFFICIAL",
      updatedAt: pastDate(100),
    })
  );
});

test("Comment likes, emoji reactions (owner-scoped), and POST_SHARE chat messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_react").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alice",
      authorAvatarKey: "mascot",
      caption: "Teste de comentários",
      hashtags: [],
      taggedUsers: [],
      location: "",
      mediaKeys: ["rooftop"],
      mediaType: "PHOTO",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      hidden: false,
      pinned: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  const commentRef = aliceDb.collection("posts").doc("post_react").collection("comments").doc("c1");
  await assertSucceeds(
    commentRef.set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alice",
      authorAvatarKey: "mascot",
      text: "Oi pessoal!",
      createdAt: now,
    })
  );

  // Bob can like & react with allowed emoji on Alice's comment (even when maps didn't exist yet)
  await assertSucceeds(
    bobDb.collection("posts").doc("post_react").collection("comments").doc("c1").update({
      likeUsers: { [BOB_UID]: true },
      reactionUsers: { [BOB_UID]: "🔥" },
    })
  );

  // Alice can add her own reaction without touching Bob's
  await assertSucceeds(
    commentRef.update({
      [`reactionUsers.${ALICE_UID}`]: "❤️",
    })
  );

  // Bob CANNOT overwrite Alice's reaction or edit comment text or use disallowed emoji
  await assertFails(
    bobDb.collection("posts").doc("post_react").collection("comments").doc("c1").update({
      [`reactionUsers.${ALICE_UID}`]: "😂",
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("post_react").collection("comments").doc("c1").update({
      text: "Editado",
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("post_react").collection("comments").doc("c1").update({
      [`reactionUsers.${BOB_UID}`]: "🚫",
    })
  );

  // Bob can unlike and remove his own reaction while preserving Alice's reaction
  await assertSucceeds(
    bobDb.collection("posts").doc("post_react").collection("comments").doc("c1").update({
      likeUsers: {},
      reactionUsers: { [ALICE_UID]: "❤️" },
    })
  );

  // POST_SHARE chat message allowed in participant chat
  const chatId = [ALICE_UID, BOB_UID].sort().join("__");
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).set({
      participantIds: [ALICE_UID, BOB_UID].sort(),
      userAId: ALICE_UID,
      userAName: "Alice",
      userAHandle: "alice",
      userAAvatarKey: "mascot",
      userBId: BOB_UID,
      userBName: "Bob",
      userBHandle: "bob",
      userBAvatarKey: "icon",
      lastMessageText: "Post compartilhado",
      lastMessageType: "POST_SHARE",
      lastSenderId: ALICE_UID,
      unreadBy: [BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("m_share").set({
      participantIds: [ALICE_UID, BOB_UID].sort(),
      senderId: ALICE_UID,
      text: "Olha esse post!",
      sharedPostId: "post_react",
      sharedPostAuthor: "@alice",
      sharedPostCaption: "Teste de comentários",
      mediaKey: "rooftop",
      messageType: "POST_SHARE",
      seen: false,
      audioDurationSec: 0,
      createdAt: now,
    })
  );
});

test("Promote post restricted strictly to verified blue (VERIFIED/CREATOR) or yellow (OFFICIAL) authors", async () => {
  const unverifiedUid = "unverified_u1";
  const creatorUid = "creator_blue_u1";
  const businessUid = "business_yellow_u1";
  const now = pastDate();
  const future = new Date(Date.now() + 24 * 60 * 60 * 1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(unverifiedUid).set({
      uid: unverifiedUid, displayName: "Comum", handle: "comum", verified: false, badgeType: "NONE",
      followersCount: 0, followingCount: 0, postsCount: 1, online: false, suspended: false, banned: false,
      createdAt: now, updatedAt: now,
    });
    await adminDb.collection("users").doc(creatorUid).set({
      uid: creatorUid, displayName: "Criador", handle: "criador", verified: true, badgeType: "CREATOR",
      followersCount: 100, followingCount: 5, postsCount: 1, online: false, suspended: false, banned: false,
      createdAt: now, updatedAt: now,
    });
    await adminDb.collection("users").doc(businessUid).set({
      uid: businessUid, displayName: "Empresa", handle: "empresa", verified: true, badgeType: "OFFICIAL",
      followersCount: 250, followingCount: 2, postsCount: 1, online: false, suspended: false, banned: false,
      createdAt: now, updatedAt: now,
    });
    const basePost = (authorId, handle) => ({
      authorId, authorName: handle, authorHandle: handle, authorAvatarKey: "mascot",
      caption: "Meu post", hashtags: [], taggedUsers: [], location: "",
      mediaKeys: ["rooftop"], mediaType: "PHOTO", likesCount: 0, commentsCount: 0, sharesCount: 0,
      hidden: false, pinned: false, createdAt: now, updatedAt: now,
    });
    await adminDb.collection("posts").doc("p_unverified").set(basePost(unverifiedUid, "comum"));
    await adminDb.collection("posts").doc("p_creator").set(basePost(creatorUid, "criador"));
    await adminDb.collection("posts").doc("p_business").set(basePost(businessUid, "empresa"));
  });

  const unverifiedDb = testEnv.authenticatedContext(unverifiedUid, { email: "u@example.com", email_verified: true }).firestore();
  const creatorDb = testEnv.authenticatedContext(creatorUid, { email: "c@example.com", email_verified: true }).firestore();
  const businessDb = testEnv.authenticatedContext(businessUid, { email: "b@example.com", email_verified: true }).firestore();

  // Unverified user CANNOT promote own post
  await assertFails(
    unverifiedDb.collection("posts").doc("p_unverified").update({
      promoted: true,
      promotedLabel: "Destaque",
      promotedUntil: future,
      updatedAt: pastDate(50),
    })
  );

  // Blue badge (CREATOR) CAN promote & cancel promotion on own post
  await assertSucceeds(
    creatorDb.collection("posts").doc("p_creator").update({
      promoted: true,
      promotedLabel: "Criador",
      promotedUntil: future,
      updatedAt: pastDate(50),
    })
  );
  await assertSucceeds(
    creatorDb.collection("posts").doc("p_creator").update({
      promoted: false,
      promotedLabel: "",
      promotedUntil: null,
      updatedAt: pastDate(20),
    })
  );

  // Yellow badge (OFFICIAL) CAN promote own post
  await assertSucceeds(
    businessDb.collection("posts").doc("p_business").update({
      promoted: true,
      promotedLabel: "Empresa",
      promotedUntil: future,
      updatedAt: pastDate(50),
    })
  );

  // Verified user CANNOT promote another user's post
  await assertFails(
    creatorDb.collection("posts").doc("p_business").update({
      promoted: true,
      promotedLabel: "Destaque",
      promotedUntil: future,
      updatedAt: pastDate(10),
    })
  );
});





test("Admin suspend/ban works on legacy user docs, self-action blocked, moderationAppeals lifecycle, and MODERATION notifications", async () => {
  const adminUid = "super_admin_mod";
  const targetUid = "legacy_target_user";
  const otherUid = "other_regular_user";
  const now = pastDate(2000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const seedDb = ctx.firestore();
    // Legacy user document missing bio/badgeType/lastSeenAt/bannedAt/createdAt
    await seedDb.collection("users").doc(targetUid).set({
      uid: targetUid,
      displayName: "Conta Antiga",
      handle: "conta_antiga",
      online: true,
      suspended: false,
      followersCount: 2,
      followingCount: 1,
      postsCount: 0,
    });
    await seedDb.collection("users").doc(adminUid).set({
      uid: adminUid,
      displayName: "Admin Principal",
      handle: "weslley",
      privateAccount: false,
      verified: true,
      badgeType: "OFFICIAL",
      online: true,
      suspended: false,
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      createdAt: now,
      updatedAt: now,
    });
  });

  const adminDb = testEnv.authenticatedContext(adminUid, {
    email: "weslleyizidro0@gmail.com",
    email_verified: true,
  }).firestore();
  const targetDb = testEnv.authenticatedContext(targetUid, {
    email: "legacy@example.com",
    email_verified: true,
  }).firestore();
  const otherDb = testEnv.authenticatedContext(otherUid, {
    email: "other@example.com",
    email_verified: true,
  }).firestore();

  // Regular user CANNOT suspend or ban another user
  await assertFails(
    otherDb.collection("users").doc(targetUid).update({
      suspended: true,
      suspendReason: "Tentativa indevida",
      online: false,
      updatedAt: pastDate(500),
    })
  );

  // Admin CANNOT self-suspend via direct moderation branch
  await assertFails(
    adminDb.collection("users").doc(adminUid).update({
      suspended: true,
      suspendReason: "Auto bloqueio",
      online: false,
      updatedAt: pastDate(500),
    })
  );

  // Admin CAN suspend legacy user doc (missing optional fields)
  await assertSucceeds(
    adminDb.collection("users").doc(targetUid).update({
      suspended: true,
      suspendReason: "Violação das diretrizes da comunidade.",
      online: false,
      updatedAt: pastDate(400),
    })
  );

  // Admin CAN ban legacy user doc
  await assertSucceeds(
    adminDb.collection("users").doc(targetUid).update({
      banned: true,
      suspended: true,
      banReason: "Reincidência grave em spam.",
      bannedAt: pastDate(300),
      online: false,
      updatedAt: pastDate(300),
    })
  );

  // Admin CAN send MODERATION notification to affected user
  await assertSucceeds(
    adminDb.collection("notifications").doc("notif_mod_1").set({
      recipientId: targetUid,
      actorId: adminUid,
      actorName: "Moderação Zuppy",
      actorHandle: "zuppy_admin",
      type: "MODERATION",
      message: "Sua conta foi suspensa. Envie uma apelação se discordar.",
      targetId: targetUid,
      read: false,
      createdAt: pastDate(250),
    })
  );

  // Affected user CAN create a PENDING moderation appeal
  await assertSucceeds(
    targetDb.collection("moderationAppeals").doc("appeal_1").set({
      userId: targetUid,
      userName: "Conta Antiga",
      userHandle: "conta_antiga",
      actionType: "BAN",
      originalReason: "Reincidência grave em spam.",
      appealMessage: "Acredito que houve um engano, minha conta foi usada normalmente sem spam.",
      status: "PENDING",
      createdAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );

  // User CANNOT self-approve own appeal
  await assertFails(
    targetDb.collection("moderationAppeals").doc("appeal_1").update({
      status: "APPROVED",
      adminResponse: "Aprovado por mim mesmo",
      updatedAt: pastDate(150),
    })
  );

  // Other user CANNOT read target's appeal
  await assertFails(
    otherDb.collection("moderationAppeals").doc("appeal_1").get()
  );

  // Admin CAN list and approve appeal
  await assertSucceeds(
    adminDb.collection("moderationAppeals").doc("appeal_1").get()
  );
  await assertSucceeds(
    adminDb.collection("moderationAppeals").doc("appeal_1").update({
      status: "APPROVED",
      adminResponse: "Revisado pela equipe: conta liberada novamente.",
      reviewedByUid: adminUid,
      reviewedByName: "Admin Principal",
      reviewedAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Admin CAN reactivate legacy user doc cleanly
  await assertSucceeds(
    adminDb.collection("users").doc(targetUid).update({
      suspended: false,
      suspendReason: "",
      banned: false,
      banReason: "",
      bannedAt: null,
      updatedAt: pastDate(50),
    })
  );
});


test("bioLink validation, suspension duration/warnings, and promoted post metrics counters", async () => {
  const adminUid = "super_admin_creator_tools";
  const creatorUid = "verified_creator_tools";
  const viewerUid = "viewer_tools";
  const now = pastDate(2000);
  const future = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const seedDb = ctx.firestore();
    await seedDb.collection("users").doc(creatorUid).set({
      uid: creatorUid,
      displayName: "Creator Pro",
      handle: "creator_pro",
      bio: "Criador oficial",
      privateAccount: false,
      verified: true,
      badgeType: "CREATOR",
      online: true,
      suspended: false,
      followersCount: 10,
      followingCount: 5,
      postsCount: 1,
      createdAt: now,
      updatedAt: now,
    });
    await seedDb.collection("posts").doc("p_promo_metrics").set({
      authorId: creatorUid,
      authorName: "Creator Pro",
      authorHandle: "creator_pro",
      caption: "Post promovido com métricas",
      mediaKeys: ["photo_1"],
      mediaType: "PHOTO",
      likesCount: 3,
      commentsCount: 1,
      sharesCount: 1,
      hidden: false,
      promoted: true,
      promotedLabel: "Criador",
      promotedUntil: future,
      createdAt: now,
      updatedAt: now,
    });
  });

  const adminDb = testEnv.authenticatedContext(adminUid, {
    email: "weslleyizidro0@gmail.com",
    email_verified: true,
  }).firestore();
  const creatorDb = testEnv.authenticatedContext(creatorUid, {
    email: "creator@example.com",
    email_verified: true,
  }).firestore();
  const viewerDb = testEnv.authenticatedContext(viewerUid, {
    email: "viewer@example.com",
    email_verified: true,
  }).firestore();

  // Owner CAN set valid https bioLink
  await assertSucceeds(
    creatorDb.collection("users").doc(creatorUid).update({
      bioLink: "https://zuppy.example.com/creator",
      updatedAt: pastDate(400),
    })
  );

  // Owner CANNOT set javascript: bioLink
  await assertFails(
    creatorDb.collection("users").doc(creatorUid).update({
      bioLink: "javascript:alert(1)",
      updatedAt: pastDate(350),
    })
  );

  // Viewer CAN increment promoViewsCount and promoClicksCount
  await assertSucceeds(
    viewerDb.collection("posts").doc("p_promo_metrics").update({
      promoViewsCount: 1,
      promoClicksCount: 1,
      updatedAt: pastDate(300),
    })
  );

  // Admin CAN send warning and set suspension duration (suspendedUntil)
  await assertSucceeds(
    adminDb.collection("users").doc(creatorUid).update({
      warningsCount: 1,
      lastWarningReason: "Primeiro aviso por uso excessivo de hashtags.",
      lastWarningAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(creatorUid).update({
      suspended: true,
      suspendReason: "Suspensão temporária para revisão.",
      suspendedUntil: future,
      online: false,
      updatedAt: pastDate(100),
    })
  );
});
