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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validChannelPayload(uid, platform = "TWITCH", overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    platform,
    username: "streampulse_test",
    displayName: "StreamPulse Test",
    avatarUrl: "https://example.com/avatar.png",
    currentViewers: 120,
    followers: 4500,
    live: true,
    streamTitle: "Jugando en directo",
    category: "Just Chatting",
    lastSyncedAt: Date.now() - 5000,
    lastError: "",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validSnapshotPayload(uid, platform = "KICK", overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    platform,
    channelName: "StreamPulse Test",
    viewers: 85,
    followers: 2100,
    live: true,
    streamTitle: "Sesión nocturna",
    category: "IRL",
    source: "API",
    timestamp: Date.now() - 5000,
    createdAt: now,
    ...overrides,
  };
}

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

test("Unauthenticated user cannot read or write channels or snapshots", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("channels").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("channels")
      .doc("TWITCH")
      .set(validChannelPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("snapshots").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("snapshots")
      .doc("snap_1")
      .set(validSnapshotPayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("global_items").get());
});

test("Owner can create, read, list, partially update, and delete channels", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const channelRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("channels")
    .doc("TWITCH");

  // Empty list query must succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("channels").get()
  );

  // Valid create (no `id` field)
  await assertSucceeds(channelRef.set(validChannelPayload(ALICE_UID, "TWITCH")));
  await assertSucceeds(channelRef.get());

  // Valid partial update (preserves createdAt, userId, platform)
  await assertSucceeds(
    channelRef.update({
      currentViewers: 250,
      followers: 4510,
      live: true,
      streamTitle: "Nuevo título",
      lastSyncedAt: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    channelRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mutating immutable platform
  await assertFails(
    channelRef.update({
      platform: "KICK",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid delete
  await assertSucceeds(channelRef.delete());
});

test("Owner can create, query ordered snapshots, and delete snapshots", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const snapsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("snapshots");

  // Empty ordered query matches repository observeSnapshots()
  await assertSucceeds(snapsCol.orderBy("timestamp", "desc").get());

  const snapRef = snapsCol.doc("snap_001");
  await assertSucceeds(snapRef.set(validSnapshotPayload(ALICE_UID, "KICK")));
  await assertSucceeds(snapsCol.orderBy("timestamp", "desc").get());
  await assertSucceeds(snapRef.delete());
});

test("Cross-user isolation: Alice cannot read or modify Bob's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb
      .collection("users")
      .doc(BOB_UID)
      .collection("channels")
      .doc("KICK")
      .set(validChannelPayload(BOB_UID, "KICK"));
    await adminDb
      .collection("users")
      .doc(BOB_UID)
      .collection("snapshots")
      .doc("bob_snap")
      .set(validSnapshotPayload(BOB_UID, "KICK"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("channels")
      .doc("KICK")
      .get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("channels").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("channels")
      .doc("KICK")
      .update({ currentViewers: 0, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("snapshots")
      .doc("bob_snap")
      .delete()
  );
});

test("Reject invalid fields, extra @DocumentId key, bad platform, negative counts, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const channelsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("channels");
  const snapsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("snapshots");

  // Extra `id` field forbidden
  await assertFails(
    channelsCol
      .doc("TWITCH")
      .set(validChannelPayload(ALICE_UID, "TWITCH", { id: "TWITCH" }))
  );

  // Mismatched platform vs doc ID
  await assertFails(
    channelsCol.doc("TWITCH").set(validChannelPayload(ALICE_UID, "KICK"))
  );

  // Valid YOUTUBE channel and snapshot
  await assertSucceeds(
    channelsCol.doc("YOUTUBE").set(validChannelPayload(ALICE_UID, "YOUTUBE"))
  );
  await assertSucceeds(
    snapsCol.doc("yt_snap").set(validSnapshotPayload(ALICE_UID, "YOUTUBE"))
  );

  // Valid INSTAGRAM channel and snapshot
  await assertSucceeds(
    channelsCol.doc("INSTAGRAM").set(validChannelPayload(ALICE_UID, "INSTAGRAM"))
  );
  await assertSucceeds(
    snapsCol.doc("ig_snap").set(validSnapshotPayload(ALICE_UID, "INSTAGRAM"))
  );

  // Unsupported channel ID
  await assertFails(
    channelsCol.doc("FACEBOOK").set(validChannelPayload(ALICE_UID, "FACEBOOK"))
  );

  // Negative viewers
  await assertFails(
    channelsCol
      .doc("TWITCH")
      .set(validChannelPayload(ALICE_UID, "TWITCH", { currentViewers: -5 }))
  );

  // Future timestamp
  await assertFails(
    channelsCol.doc("TWITCH").set(
      validChannelPayload(ALICE_UID, "TWITCH", {
        updatedAt: new Date(Date.now() + 60000),
      })
    )
  );

  // Invalid snapshot source
  await assertFails(
    snapsCol
      .doc("bad_source")
      .set(validSnapshotPayload(ALICE_UID, "KICK", { source: "SCRAPED" }))
  );

  // Empty channelName
  await assertFails(
    snapsCol
      .doc("empty_name")
      .set(validSnapshotPayload(ALICE_UID, "KICK", { channelName: "" }))
  );

  // Oversized streamTitle
  await assertFails(
    snapsCol.doc("huge_title").set(
      validSnapshotPayload(ALICE_UID, "KICK", {
        streamTitle: "x".repeat(301),
      })
    )
  );

  // Shadow path denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("other").doc("x").set({ a: 1 })
  );
});
