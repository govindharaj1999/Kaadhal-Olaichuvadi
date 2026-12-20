const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function validHistoryPayload(userId, collectionId, nowMs = Date.now() - 5000) {
  const ts = new Date(nowMs);
  return {
    userId,
    collectionId,
    lastVerseId: 1,
    voiceId: "ta-IN-Chirp3-HD-Aoede",
    playbackSpeed: 1.0,
    lastPart: "couplet",
    lastPositionMs: 0,
    autoPlayNext: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("tts_audio_cache").doc("thiruvalluvar__v1__couplet__ta-IN-Chirp3-HD-Aoede__0123456789abcdef").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("playback_history").doc("thiruvalluvar").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("playback_history").doc("thiruvalluvar").set(
      validHistoryPayload(ALICE_UID, "thiruvalluvar")
    )
  );
});

test("tts_audio_cache permits single-doc get for signed-in users, blocks list & all client writes", async () => {
  const cacheKey = "original_kaadhal__v1__couplet__ta-IN-Chirp3-HD-Aoede__0123456789abcdef";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("tts_audio_cache").doc(cacheKey).set({
      collectionId: "original_kaadhal",
      verseId: 1,
      part: "couplet",
      voiceId: "ta-IN-Chirp3-HD-Aoede",
      languageCode: "ta-IN",
      textHash: "0123456789abcdef",
      storagePath: "tts_audio/original_kaadhal/ta-IN-Chirp3-HD-Aoede/verse_0001/couplet_0123456789abcdef.mp3",
      mimeType: "audio/mpeg",
      sizeBytes: 12345,
      retentionPolicy: "permanent",
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("tts_audio_cache").doc(cacheKey).get());
  await assertFails(aliceDb.collection("tts_audio_cache").get());
  await assertFails(
    aliceDb.collection("tts_audio_cache").doc("spoofed_key").set({ collectionId: "original_kaadhal" })
  );
  await assertFails(
    aliceDb.collection("tts_audio_cache").doc(cacheKey).update({ sizeBytes: 1 })
  );
  await assertFails(aliceDb.collection("tts_audio_cache").doc(cacheKey).delete());
});

test("playback_history isolates users and collections, enforces Kotlin payload parity & immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const tvRef = aliceDb.collection("users").doc(ALICE_UID).collection("playback_history").doc("thiruvalluvar");
  const origRef = aliceDb.collection("users").doc(ALICE_UID).collection("playback_history").doc("original_kaadhal");

  await assertSucceeds(tvRef.set(validHistoryPayload(ALICE_UID, "thiruvalluvar")));
  await assertSucceeds(origRef.set({
    ...validHistoryPayload(ALICE_UID, "original_kaadhal"),
    voiceId: "ta-IN-Chirp3-HD-Charon",
    lastVerseId: 42,
    lastPart: "meaning",
  }));

  // Partial update succeeds
  await assertSucceeds(
    tvRef.update({
      lastVerseId: 2,
      lastPart: "meaning",
      lastPositionMs: 4200,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List own history succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("playback_history").get());

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("playback_history").doc("thiruvalluvar").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("playback_history").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("playback_history").doc("thiruvalluvar").update({ lastVerseId: 9 }));

  // Immutable field mutation rejected
  await assertFails(tvRef.update({ createdAt: new Date(Date.now() - 2000), updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(tvRef.update({ collectionId: "original_kaadhal", updatedAt: new Date(Date.now() - 1000) }));

  // Mixed/invalid collectionId, voiceId, ghost field, future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("playback_history").doc("mixed").set(
      validHistoryPayload(ALICE_UID, "mixed")
    )
  );
  await assertFails(
    tvRef.update({ voiceId: "ta-IN-Standard-A", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    tvRef.update({ isVerified: true, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    tvRef.update({ lastVerseId: 3, updatedAt: new Date(Date.now() + 60_000) })
  );
});

test("tts_usage allows owner single-doc get only; locks & metrics are fully locked", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(ALICE_UID).collection("tts_usage").doc("20261219").set({
      userId: ALICE_UID,
      dateKey: "20261219",
      synthesisCount: 2,
      requestCount: 5,
      updatedAt: new Date(Date.now() - 5000),
    });
    await adminDb.collection("tts_locks").doc("lock1").set({ status: "in_progress" });
    await adminDb.collection("tts_metrics").doc("daily_20261219").set({ synthesisCount: 10 });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("tts_usage").doc("20261219").get());
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("tts_usage").doc("20261219").set({ synthesisCount: 0 }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tts_usage").doc("20261219").get());
  await assertFails(aliceDb.collection("tts_locks").doc("lock1").get());
  await assertFails(aliceDb.collection("tts_metrics").doc("daily_20261219").get());
});

const ADMIN_UID = "admin_uid_001";
const ADMIN_EMAIL = "govindharaj716@gmail.com";

function validInstallPayload(userId, channel = "direct_shared_apk", nowMs = Date.now() - 5000) {
  const ts = new Date(nowMs);
  return {
    userId,
    installId: "550e8400-e29b-41d4-a716-446655440000",
    installChannel: channel,
    appVersion: "1.0",
    firstOpenDate: "2026-12-19",
    lastActiveDate: "2026-12-19",
    activeDates: ["2026-12-19"],
    openCount: 1,
    firstOpenAt: ts,
    lastOpenAt: ts,
    updatedAt: ts,
  };
}

test("analytics_installs allows owner create/increment/get and blocks cross-user read, list, spoofing & counter jumps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const aliceRef = aliceDb.collection("analytics_installs").doc(ALICE_UID);

  // Unauthenticated denied
  await assertFails(unauthDb.collection("analytics_installs").doc(ALICE_UID).set(validInstallPayload(ALICE_UID)));
  await assertFails(unauthDb.collection("analytics_installs").get());

  // Valid owner create succeeds (including direct_shared_apk)
  await assertSucceeds(aliceRef.set(validInstallPayload(ALICE_UID, "direct_shared_apk")));
  await assertSucceeds(aliceRef.get());

  // Valid +1 openCount partial update succeeds
  await assertSucceeds(
    aliceRef.update({
      appVersion: "1.0",
      lastActiveDate: "2026-12-19",
      activeDates: ["2026-12-19"],
      openCount: 2,
      lastOpenAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Counter jump (+10), immutable field change, ghost field, future timestamp all denied
  await assertFails(
    aliceRef.update({
      openCount: 12,
      lastOpenAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceRef.update({
      firstOpenDate: "2025-01-01",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceRef.update({
      openCount: 3,
      updatedAt: new Date(Date.now() + 60_000),
    })
  );

  // Normal user cannot list analytics_installs, read Bob/Alice docs, or delete own doc
  await assertFails(aliceDb.collection("analytics_installs").get());
  await assertFails(bobDb.collection("analytics_installs").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("analytics_installs").get());
  await assertFails(aliceRef.delete());

  // Invalid channel rejected on fresh doc
  await assertFails(
    bobDb.collection("analytics_installs").doc(BOB_UID).set(validInstallPayload(BOB_UID, "spoofed_channel"))
  );
});

test("Admin Dashboard collections permit ONLY verified govindharaj716@gmail.com and deny spoofed/unverified/normal emails", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("analytics_installs").doc(ALICE_UID).set(validInstallPayload(ALICE_UID, "direct_shared_apk"));
    await db.collection("analytics_installs").doc(BOB_UID).set(validInstallPayload(BOB_UID, "google_play"));
    await db.collection("analytics_historical").doc("summary_2026").set({
      periodLabel: "2026",
      source: "import",
      totalInstalls: 10,
      totalOpens: 25,
      notes: "test",
      importedAt: new Date(Date.now() - 5000),
    });
  });

  // 1. Authorized exact verified admin email -> ALLOWED
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(adminDb.collection("analytics_installs").get());
  await assertSucceeds(adminDb.collection("analytics_installs").doc(ALICE_UID).get());
  await assertSucceeds(adminDb.collection("analytics_historical").get());
  await assertSucceeds(adminDb.collection("analytics_historical").doc("summary_2026").get());
  // Even admin client cannot write historical summary directly (server-only)
  await assertFails(
    adminDb.collection("analytics_historical").doc("fake").set({
      periodLabel: "fake",
      source: "client",
      totalInstalls: 999,
      totalOpens: 999,
      importedAt: new Date(Date.now() - 1000),
    })
  );

  // 2. Spoofed matching email with email_verified = false -> DENIED
  const unverifiedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(unverifiedAdminDb.collection("analytics_installs").get());
  await assertFails(unverifiedAdminDb.collection("analytics_installs").doc(ALICE_UID).get());
  await assertFails(unverifiedAdminDb.collection("analytics_historical").get());

  // 3. Similar / modified email -> DENIED
  const similarDb = testEnv.authenticatedContext("similar_uid", {
    email: "govindharaj716+test@gmail.com",
    email_verified: true,
  }).firestore();
  await assertFails(similarDb.collection("analytics_installs").get());
  await assertFails(similarDb.collection("analytics_historical").get());

  // 4. Normal verified user -> DENIED
  const normalDb = testEnv.authenticatedContext("normal_uid", {
    email: "reader@example.com",
    email_verified: true,
  }).firestore();
  await assertFails(normalDb.collection("analytics_installs").get());
  await assertFails(normalDb.collection("analytics_installs").doc(ALICE_UID).get());
  await assertFails(normalDb.collection("analytics_historical").get());

  // 5. Unauthenticated user -> DENIED
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("analytics_installs").get());
  await assertFails(unauthDb.collection("analytics_historical").get());
});

