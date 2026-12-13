const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "elkorde163@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function tsPast(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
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

test("Unauthenticated users cannot read or write any ART CLUB collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("members").where("status", "==", "ACTIVE").get());
  await assertFails(unauth.collection("events").where("clubScope", "==", "ART_CLUB").get());
  await assertFails(unauth.collection("activity_logs").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      role: "MEMBER",
      permissions: [],
      accountStatus: "ACTIVE",
      createdAt: tsPast(),
      updatedAt: tsPast(),
    })
  );
});

test("Email spoofing with unverified admin email cannot create SUPER_ADMIN", async () => {
  const spoofed = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofed.collection("users").doc("spoof_uid").set({
      uid: "spoof_uid",
      email: ADMIN_EMAIL,
      displayName: "Spoof",
      role: "SUPER_ADMIN",
      permissions: ["VIEW_MEMBERS"],
      accountStatus: "ACTIVE",
      createdAt: tsPast(),
      updatedAt: tsPast(),
    })
  );
});

test("Bootstrapped Super Admin creates account, while Member cannot self-escalate role or permissions", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      email: ADMIN_EMAIL,
      displayName: "Club Founder",
      role: "SUPER_ADMIN",
      permissions: ["VIEW_MEMBERS", "ADD_MEMBERS", "ASSIGN_PERMISSIONS"],
      accountStatus: "ACTIVE",
      createdAt: tsPast(),
      updatedAt: tsPast(),
    })
  );

  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();

  // Member trying to self-create as SUPER_ADMIN or ADMINISTRATOR fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      role: "ADMINISTRATOR",
      permissions: ["VIEW_MEMBERS"],
      accountStatus: "ACTIVE",
      createdAt: tsPast(),
      updatedAt: tsPast(),
    })
  );

  // Member self-create as MEMBER succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      role: "MEMBER",
      permissions: [],
      accountStatus: "ACTIVE",
      createdAt: tsPast(),
      updatedAt: tsPast(),
    })
  );

  // Member attempting to escalate own role via update fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: tsPast(500),
    })
  );

  // Member attempting Shadow Update with ghost field fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Pro",
      isVerified: true,
      updatedAt: tsPast(500),
    })
  );
});

test("Monotonic membership counter & immutable membershipNumber and audit logs", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  // Counter starts at 1
  await assertSucceeds(
    adminDb.collection("counters").doc("members_seq").set({
      prefix: "ART",
      nextNumber: 1,
      updatedAt: tsPast(5000),
    })
  );

  // Jumping counter (+2) or decrementing fails
  await assertFails(
    adminDb.collection("counters").doc("members_seq").update({
      nextNumber: 5,
      updatedAt: tsPast(1000),
    })
  );

  // Increment by +1 succeeds
  await assertSucceeds(
    adminDb.collection("counters").doc("members_seq").update({
      nextNumber: 2,
      updatedAt: tsPast(1000),
    })
  );

  // Create member ART-000001
  const created = tsPast(5000);
  await assertSucceeds(
    adminDb.collection("members").doc("mem_1").set({
      membershipNumber: "ART-000001",
      fullName: "Layla Al-Mansoor",
      username: "layla_art",
      phone: "+966500000001",
      email: "layla@example.com",
      registrationDate: "2026-12-12",
      registrationTime: "10:30:00",
      membershipType: "VIP",
      status: "ACTIVE",
      archived: false,
      createdByUid: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Changing existing membershipNumber fails even for Super Admin
  await assertFails(
    adminDb.collection("members").doc("mem_1").update({
      membershipNumber: "ART-999999",
      updatedAt: tsPast(1000),
    })
  );

  // Activity log create succeeds; update/delete strictly denied
  await assertSucceeds(
    adminDb.collection("activity_logs").doc("log_1").set({
      actorUid: ADMIN_UID,
      actorName: "Club Founder",
      actorRole: "SUPER_ADMIN",
      actionType: "CREATE_MEMBER",
      targetType: "MEMBER",
      targetId: "mem_1",
      targetName: "Layla Al-Mansoor",
      newValue: "ART-000001",
      operationResult: "SUCCESS",
      dateText: "2026-12-12",
      timeText: "10:30:00",
      createdAt: created,
    })
  );

  await assertFails(
    adminDb.collection("activity_logs").doc("log_1").update({
      operationResult: "FAILURE",
    })
  );
  await assertFails(adminDb.collection("activity_logs").doc("log_1").delete());
});

test("Private chat enforces participant-only isolation (even admins cannot read private DMs)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const created = tsPast(4000);
  await assertSucceeds(
    aliceDb.collection("conversations").doc("dm_alice_bob").set({
      type: "PRIVATE",
      groupCategory: "PRIVATE_DM",
      title: "Alice & Bob",
      isPublicClubChannel: false,
      participantUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID],
      moderatorUids: [],
      mutedByUids: [],
      archivedByUids: [],
      restricted: false,
      createdByUid: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("conversations")
      .doc("dm_alice_bob")
      .collection("messages")
      .doc("msg_1")
      .set({
        conversationId: "dm_alice_bob",
        participantUids: [ALICE_UID, BOB_UID],
        isPublicClubChannel: false,
        senderUid: ALICE_UID,
        senderName: "Alice",
        text: "Private studio rehearsal notes",
        readByUids: [ALICE_UID],
        edited: false,
        deleted: false,
        pinned: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Bob can read using aligned participantUids query
  await assertSucceeds(
    bobDb
      .collection("conversations")
      .doc("dm_alice_bob")
      .collection("messages")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );

  // Unfiltered message query without participantUids or isPublicClubChannel must fail
  await assertFails(
    bobDb
      .collection("conversations")
      .doc("dm_alice_bob")
      .collection("messages")
      .where("conversationId", "==", "dm_alice_bob")
      .get()
  );

  // Charlie cannot read
  await assertFails(
    charlieDb.collection("conversations").doc("dm_alice_bob").collection("messages").doc("msg_1").get()
  );

  // Admin who is not a participant cannot read private DM contents
  await assertFails(
    adminDb.collection("conversations").doc("dm_alice_bob").collection("messages").doc("msg_1").get()
  );
});

test("Club events, announcements, and PII isolation on members list", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      role: "MEMBER",
      permissions: [],
      accountStatus: "ACTIVE",
      createdAt: tsPast(5000),
      updatedAt: tsPast(5000),
    });
  });

  // Regular member cannot list PII members collection
  await assertFails(aliceDb.collection("members").get());

  // Admin creates event
  const created = tsPast(3000);
  await assertSucceeds(
    adminDb.collection("events").doc("evt_1").set({
      clubScope: "ART_CLUB",
      title: "Golden Gala Night",
      description: "Annual music and fine arts showcase.",
      category: "Music Events",
      publicationDate: "2026-12-12",
      eventDate: "2026-12-20",
      startTime: "19:00",
      endTime: "22:00",
      location: "Grand Theater",
      onlineMeeting: false,
      publisherUid: ADMIN_UID,
      publisherName: "Club Founder",
      approvalRequired: false,
      maxCapacity: 100,
      registeredCount: 0,
      interestedUids: [],
      favoriteUids: [],
      status: "PUBLISHED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Member can query club events using clubScope filter
  await assertSucceeds(
    aliceDb.collection("events").where("clubScope", "==", "ART_CLUB").get()
  );

  // Unfiltered query on events must fail
  await assertFails(aliceDb.collection("events").get());
});

test("Founder session bootstrap succeeds end-to-end including non-existent official_art_club get check", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const now = tsPast(2000);
  await assertSucceeds(adminDb.collection("users").doc(ADMIN_UID).get());
  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      email: ADMIN_EMAIL,
      displayName: "Founder",
      username: "elkorde163",
      photoUrl: "",
      phone: "",
      role: "SUPER_ADMIN",
      permissions: ["VIEW_MEMBERS", "ADD_MEMBERS", "ASSIGN_PERMISSIONS"],
      departmentId: "",
      accountStatus: "ACTIVE",
      communityRestricted: false,
      messagingRestricted: false,
      failedLoginAttempts: 0,
      lastLoginAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(adminDb.collection("community_profiles").doc(ADMIN_UID).get());
  await assertSucceeds(
    adminDb.collection("community_profiles").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      clubScope: "ART_CLUB",
      fullName: "Founder",
      membershipNumber: "",
      departmentName: "Administration",
      membershipCategory: "Founder",
      accountStatus: "ACTIVE",
      assignedSupervisorName: "",
      photoUrl: "",
      bio: "",
      online: true,
      showLastSeen: true,
      lastSeenAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Checking non-existent official_art_club before creation must succeed cleanly
  const officialRef = adminDb.collection("conversations").doc("official_art_club");
  await assertSucceeds(officialRef.get());
  await assertSucceeds(
    officialRef.set({
      type: "GROUP",
      groupCategory: "OFFICIAL_CLUB",
      title: "ART CLUB Official",
      description: "Official channel",
      photoUrl: "",
      departmentId: "dept_general",
      isPublicClubChannel: true,
      participantUids: [ADMIN_UID],
      adminUids: [ADMIN_UID],
      moderatorUids: [ADMIN_UID],
      mutedByUids: [],
      archivedByUids: [],
      restricted: false,
      pinnedMessageId: "",
      pinnedMessageText: "",
      lastMessageText: "Ready",
      lastMessageSenderName: "Founder",
      createdByUid: ADMIN_UID,
      lastMessageAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Daily attendance records enforce staff RBAC, valid statuses, and clubScope query filter", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      role: "MEMBER",
      permissions: [],
      accountStatus: "ACTIVE",
      createdAt: tsPast(5000),
      updatedAt: tsPast(5000),
    });
  });

  const now = tsPast(2000);
  const recId = "mem_1_2026-12-12";
  // Member cannot create or list attendance records
  await assertFails(
    aliceDb.collection("attendance_records").doc(recId).set({
      clubScope: "ART_CLUB",
      memberId: "mem_1",
      membershipNumber: "ART-000001",
      memberName: "Layla Al-Mansoor",
      departmentName: "Fine Arts",
      attendanceDate: "2026-12-12",
      attendanceTime: "18:05:00",
      status: "PRESENT",
      notes: "",
      recordedByUid: ALICE_UID,
      recordedByName: "Alice",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("attendance_records").where("clubScope", "==", "ART_CLUB").get()
  );

  // Invalid attendance status is rejected even for Admin
  await assertFails(
    adminDb.collection("attendance_records").doc(recId).set({
      clubScope: "ART_CLUB",
      memberId: "mem_1",
      membershipNumber: "ART-000001",
      memberName: "Layla Al-Mansoor",
      departmentName: "Fine Arts",
      attendanceDate: "2026-12-12",
      attendanceTime: "18:05:00",
      status: "UNKNOWN_STATUS",
      notes: "",
      recordedByUid: ADMIN_UID,
      recordedByName: "Founder",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin records daily attendance
  await assertSucceeds(
    adminDb.collection("attendance_records").doc(recId).set({
      clubScope: "ART_CLUB",
      memberId: "mem_1",
      membershipNumber: "ART-000001",
      memberName: "Layla Al-Mansoor",
      departmentName: "Fine Arts",
      attendanceDate: "2026-12-12",
      attendanceTime: "18:05:00",
      status: "PRESENT",
      notes: "Arrived on time",
      recordedByUid: ADMIN_UID,
      recordedByName: "Founder",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin can update status & time
  await assertSucceeds(
    adminDb.collection("attendance_records").doc(recId).update({
      status: "EXCUSED",
      attendanceTime: "18:10:00",
      notes: "Updated note",
      recordedByUid: ADMIN_UID,
      recordedByName: "Founder",
      updatedAt: tsPast(1000),
    })
  );

  // Filtered query succeeds, unfiltered query denied
  await assertSucceeds(
    adminDb.collection("attendance_records").where("clubScope", "==", "ART_CLUB").get()
  );
  await assertFails(adminDb.collection("attendance_records").get());
});

test("Events can be edited and deleted by admin/staff", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const created = tsPast(3000);
  await assertSucceeds(
    adminDb.collection("events").doc("evt_edit").set({
      clubScope: "ART_CLUB",
      title: "Sculpture Workshop",
      description: "Clay sculpting fundamentals",
      category: "Workshops",
      publicationDate: "2026-12-12",
      eventDate: "2026-12-25",
      startTime: "17:00",
      endTime: "19:00",
      location: "Studio A",
      onlineMeeting: false,
      publisherUid: ADMIN_UID,
      publisherName: "Founder",
      approvalRequired: false,
      maxCapacity: 30,
      registeredCount: 0,
      interestedUids: [],
      favoriteUids: [],
      status: "PUBLISHED",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    adminDb.collection("events").doc("evt_edit").update({
      title: "Advanced Sculpture Workshop",
      location: "Main Studio",
      updatedAt: tsPast(1000),
    })
  );

  await assertSucceeds(adminDb.collection("events").doc("evt_edit").delete());
});


