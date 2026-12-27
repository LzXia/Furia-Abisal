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
const CREATOR_UID = "creator_wolf";
const CREATOR_EMAIL = "solweywolfmusic@gmail.com";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function makeUserProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "TiburonAlfa",
    coins: 500,
    gems: 15,
    highScore: 1200,
    totalKills: 30,
    selectedSharkId: "reef_hunter",
    unlockedSharkIds: ["reef_hunter"],
    sharkLevels: { reef_hunter_bite: 1, reef_hunter_speed: 1, reef_hunter_boost: 1 },
    selectedMapId: "coral_reef",
    unlockedMapIds: ["coral_reef", "volcanic_bay"],
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users are denied all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("promo_codes").doc("LZ23-345-XAY__EQ__500000COINS").get());
  await assertFails(unauthDb.collection("admin_grants").where("targetUserId", "==", ALICE_UID).get());
});

test("User profile with maps & redeemed_codes works strictly for owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID, ts)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedMapId: "abyss_trench",
      unlockedMapIds: ["coral_reef", "volcanic_bay", "abyss_trench"],
      updatedAt: later,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("redeemed_codes").doc("LZ23-345-XAY__EQ__500000COINS").set({
      codeKey: "LZ23-345-XAY__EQ__500000COINS",
      rewardType: "COINS",
      amount: 500000,
      redeemedAt: later,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("redeemed_codes").get());
});

test("Promo codes: only verified creator email can create/list; spoofing and regular users denied", async () => {
  const creatorDb = testEnv.authenticatedContext(CREATOR_UID, {
    email: CREATOR_EMAIL,
    email_verified: true,
  }).firestore();
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: CREATOR_EMAIL,
    email_verified: false,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "player@example.com",
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 4000);
  const codePayload = {
    displayCode: "Lz23-345-xay=500000coins",
    rewardType: "COINS",
    amount: 500000,
    creatorUid: CREATOR_UID,
    maxUses: 1000,
    activeStatus: "ACTIVE",
    createdAt: ts,
    updatedAt: ts,
  };

  // Spoofed unverified creator email & normal user MUST fail
  await assertFails(spoofDb.collection("promo_codes").doc("LZ23-345-XAY__EQ__500000COINS").set({
    ...codePayload, creatorUid: "spoof_uid",
  }));
  await assertFails(aliceDb.collection("promo_codes").doc("LZ23-345-XAY__EQ__500000COINS").set({
    ...codePayload, creatorUid: ALICE_UID,
  }));

  // Verified creator succeeds
  await assertSucceeds(creatorDb.collection("promo_codes").doc("LZ23-345-XAY__EQ__500000COINS").set(codePayload));
  await assertSucceeds(creatorDb.collection("promo_codes").where("creatorUid", "==", CREATOR_UID).get());

  // Regular player can get exact code to redeem, but cannot list all codes
  await assertSucceeds(aliceDb.collection("promo_codes").doc("LZ23-345-XAY__EQ__500000COINS").get());
  await assertFails(aliceDb.collection("promo_codes").get());
});

test("DAR_ID admin_grants: creator sends gift, recipient claims once, cannot tamper amount", async () => {
  const creatorDb = testEnv.authenticatedContext(CREATOR_UID, {
    email: CREATOR_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 4000);
  const later = new Date(Date.now() - 1000);

  const grantPayload = {
    targetUserId: ALICE_UID,
    targetName: "yoserNOOB",
    coins: 2000,
    gems: 200,
    creatorUid: CREATOR_UID,
    claimStatus: "PENDING",
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(bobDb.collection("admin_grants").doc("grant_1").set({ ...grantPayload, creatorUid: BOB_UID }));
  await assertSucceeds(creatorDb.collection("admin_grants").doc("grant_1").set(grantPayload));

  // Bob cannot see or claim Alice's gift
  await assertFails(bobDb.collection("admin_grants").doc("grant_1").get());
  await assertFails(bobDb.collection("admin_grants").doc("grant_1").update({ claimStatus: "CLAIMED", updatedAt: later }));

  // Alice cannot tamper reward amount
  await assertFails(aliceDb.collection("admin_grants").doc("grant_1").update({
    claimStatus: "CLAIMED",
    coins: 999999,
    updatedAt: later,
  }));

  // Alice lists her grants and claims grant_1 once
  await assertSucceeds(aliceDb.collection("admin_grants").where("targetUserId", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("admin_grants").doc("grant_1").update({
    claimStatus: "CLAIMED",
    updatedAt: later,
  }));

  // Double-claim rejected
  await assertFails(aliceDb.collection("admin_grants").doc("grant_1").update({
    claimStatus: "CLAIMED",
    updatedAt: new Date(Date.now() - 200),
  }));
});

test("Daily 7-day streak & friend_requests enforce strict participant access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const ts = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID, ts)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({
    streakDays: 3,
    lastRewardDay: 20814,
    coins: 560,
    updatedAt: later,
  }));
  // Reject invalid streakDay > 7
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    streakDays: 9,
    updatedAt: later,
  }));

  const reqId = "alice_123_bob_456";
  const reqPayload = {
    users: [ALICE_UID, BOB_UID],
    fromUserId: ALICE_UID,
    fromName: "Alice",
    toUserId: BOB_UID,
    toName: "Bob",
    status: "PENDING",
    createdAt: ts,
    updatedAt: ts,
  };
  await assertSucceeds(aliceDb.collection("friend_requests").doc(reqId).set(reqPayload));
  // Charlie cannot read or accept Alice->Bob invite
  await assertFails(charlieDb.collection("friend_requests").doc(reqId).get());
  await assertFails(charlieDb.collection("friend_requests").doc(reqId).update({ status: "ACCEPTED", updatedAt: later }));
  // Sender cannot self-accept
  await assertFails(aliceDb.collection("friend_requests").doc(reqId).update({ status: "ACCEPTED", updatedAt: later }));
  // Recipient Bob lists and accepts
  await assertSucceeds(bobDb.collection("friend_requests").where("users", "array-contains", BOB_UID).get());
  await assertSucceeds(bobDb.collection("friend_requests").doc(reqId).update({ status: "ACCEPTED", updatedAt: later }));
  // Participant can remove friendship
  await assertSucceeds(aliceDb.collection("friend_requests").doc(reqId).delete());
});

test("Custom maps, configurable online_rooms, and infinite ocean coords", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  // Custom map create & read
  await assertSucceeds(aliceDb.collection("custom_maps").doc("map_1").set({
    name: "Ciudad Neón",
    themePreset: "abyss_trench",
    cityDensity: "METROPOLIS",
    goldMultiplier: 2.2,
    dangerBoost: 1.35,
    creatorUid: ALICE_UID,
    creatorName: "Solwey",
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bobDb.collection("custom_maps").doc("map_1").get());
  await assertFails(bobDb.collection("custom_maps").doc("map_1").delete());

  // Online room create with mode & maxPlayers
  await assertSucceeds(aliceDb.collection("online_rooms").doc("room_1").set({
    roomName: "Fiebre Pro",
    gameMode: "FIEBRE_ORO",
    maxPlayers: 8,
    mapId: "coral_reef",
    hostUserId: ALICE_UID,
    hostName: "Solwey",
    roomStatus: "OPEN",
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertFails(aliceDb.collection("online_rooms").doc("room_bad").set({
    roomName: "Mal",
    gameMode: "FIEBRE_ORO",
    maxPlayers: 50,
    mapId: "coral_reef",
    hostUserId: ALICE_UID,
    hostName: "Solwey",
    roomStatus: "OPEN",
    createdAt: ts,
    updatedAt: ts,
  }));

  // Infinite ocean negative & huge X coordinate allowed for hunter presence
  await assertSucceeds(aliceDb.collection("online_hunters").doc(ALICE_UID).set({
    userId: ALICE_UID,
    roomId: "room_1",
    playerName: "Solwey",
    sharkId: "reef_hunter",
    sharkRarity: "COMUN",
    worldX: -48500.5,
    worldY: 920.0,
    heading: 0.2,
    score: 5000,
    activeState: "HUNTING",
    createdAt: ts,
    updatedAt: ts,
  }));
});

test("Moderators RBAC: only creator manages mods, CREADOR/ADMIN tags locked, mods cannot mint money/gems", async () => {
  const creatorDb = testEnv.authenticatedContext(CREATOR_UID, {
    email: CREATOR_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 4000);
  const later = new Date(Date.now() - 1000);

  // Regular players cannot use CREADOR or ADMIN tag
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID, ts)));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ playerTag: "CREADOR", updatedAt: later }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ playerTag: "ADMIN", updatedAt: later }));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({ playerTag: "FAN", updatedAt: later }));

  // Non-creator cannot appoint moderators
  const modPayload = {
    userId: ALICE_UID,
    playerName: "ModAlice",
    canBan: true,
    canKick: true,
    canMute: false,
    canWarn: true,
    canCloseRooms: true,
    canManageMaps: false,
    active: true,
    grantedBy: CREATOR_UID,
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(aliceDb.collection("moderators").doc(ALICE_UID).set({ ...modPayload, grantedBy: ALICE_UID }));
  await assertSucceeds(creatorDb.collection("moderators").doc(ALICE_UID).set(modPayload));

  // Appointed moderator CAN wear ADMIN tag, CANNOT wear CREADOR tag
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({ playerTag: "ADMIN", updatedAt: later }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ playerTag: "CREADOR", updatedAt: later }));

  // Appointed moderator CANNOT create promo codes or DAR_ID grants (NO coins/gems generation!)
  await assertFails(aliceDb.collection("promo_codes").doc("MOD_CHEAT__EQ__9999COINS").set({
    displayCode: "MOD=9999coins",
    rewardType: "COINS",
    amount: 9999,
    creatorUid: ALICE_UID,
    maxUses: 100,
    activeStatus: "ACTIVE",
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertFails(aliceDb.collection("admin_grants").doc("mod_grant").set({
    targetUserId: ALICE_UID,
    targetName: "ModAlice",
    coins: 5000,
    gems: 500,
    creatorUid: ALICE_UID,
    claimStatus: "PENDING",
    createdAt: ts,
    updatedAt: ts,
  }));

  // Moderator WITH canBan CAN ban Bob; WITHOUT canMute CANNOT mute Bob
  await assertSucceeds(aliceDb.collection("moderation_actions").doc("ban_bob").set({
    actionType: "BAN",
    targetUserId: BOB_UID,
    targetName: "Bob",
    reason: "Trampas",
    actorUserId: ALICE_UID,
    actorName: "ModAlice",
    status: "ACTIVE",
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertFails(aliceDb.collection("moderation_actions").doc("mute_bob").set({
    actionType: "MUTE",
    targetUserId: BOB_UID,
    targetName: "Bob",
    reason: "Spam",
    actorUserId: ALICE_UID,
    actorName: "ModAlice",
    status: "ACTIVE",
    createdAt: ts,
    updatedAt: ts,
  }));

  // Bob CANNOT lift his own BAN, but CAN acknowledge a WARN
  await assertFails(bobDb.collection("moderation_actions").doc("ban_bob").update({
    status: "LIFTED",
    updatedAt: later,
  }));
  await assertSucceeds(aliceDb.collection("moderation_actions").doc("warn_bob").set({
    actionType: "WARN",
    targetUserId: BOB_UID,
    targetName: "Bob",
    reason: "Cuida el lenguaje",
    actorUserId: ALICE_UID,
    actorName: "ModAlice",
    status: "ACTIVE",
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bobDb.collection("moderation_actions").doc("warn_bob").update({
    status: "ACKNOWLEDGED",
    updatedAt: later,
  }));

  // Creator or mod with canBan can lift ban
  await assertSucceeds(aliceDb.collection("moderation_actions").doc("ban_bob").update({
    status: "LIFTED",
    updatedAt: later,
  }));

  // Room & map permission check
  await assertSucceeds(bobDb.collection("online_rooms").doc("bob_room").set({
    roomName: "Sala Bob",
    gameMode: "CLASICO",
    maxPlayers: 4,
    mapId: "coral_reef",
    hostUserId: BOB_UID,
    hostName: "Bob",
    roomStatus: "OPEN",
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(aliceDb.collection("online_rooms").doc("bob_room").delete()); // canCloseRooms == true

  await assertSucceeds(bobDb.collection("custom_maps").doc("bob_map").set({
    name: "Mapa Bob",
    themePreset: "coral_reef",
    cityDensity: "MEDIA",
    goldMultiplier: 1.5,
    dangerBoost: 1.1,
    creatorUid: BOB_UID,
    creatorName: "Bob",
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertFails(aliceDb.collection("custom_maps").doc("bob_map").delete()); // canManageMaps == false
});

test("Voice streams: owner-only writes, room listing allowed, oversized payloads and cross-user writes denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 3000);
  const later = new Date(Date.now() - 1000);

  const validPacket = {
    userId: ALICE_UID,
    roomId: "reef_global",
    playerName: "Alice",
    seq: 1,
    audioB64: "AAAA////BBBB",
    micEnabled: true,
    talking: true,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(unauthDb.collection("voice_streams").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("voice_streams").where("roomId", "==", "reef_global").get());

  // Alice creates her voice stream
  await assertSucceeds(aliceDb.collection("voice_streams").doc(ALICE_UID).set(validPacket));
  // Bob can list voice streams in the room, cannot modify or delete Alice's stream
  await assertSucceeds(bobDb.collection("voice_streams").where("roomId", "==", "reef_global").get());
  await assertFails(bobDb.collection("voice_streams").doc(ALICE_UID).update({
    talking: false,
    updatedAt: later,
  }));
  await assertFails(bobDb.collection("voice_streams").doc(ALICE_UID).delete());

  // Alice updates her rolling audio packet
  await assertSucceeds(aliceDb.collection("voice_streams").doc(ALICE_UID).update({
    seq: 2,
    audioB64: "CCCCDDDD",
    talking: true,
    updatedAt: later,
  }));

  // Oversized audio chunk rejected (> 16000 chars)
  await assertFails(aliceDb.collection("voice_streams").doc(ALICE_UID).update({
    seq: 3,
    audioB64: "A".repeat(16001),
    updatedAt: later,
  }));

  // Owner can clean up
  await assertSucceeds(aliceDb.collection("voice_streams").doc(ALICE_UID).delete());
});


