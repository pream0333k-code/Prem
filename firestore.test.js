const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_proedu_01";
const BOB_UID = "bob_proedu_02";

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

function validProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Alex Rivera",
    email: "alex@example.com",
    wallpaperId: "aurora",
    country: "Australia",
    locale: "en-AU",
    language: "English (United States)",
    timeZoneId: "Australia/Sydney",
    dateFormat: "MM/DD/YYYY",
    use24Hour: false,
    currencyCode: "USD",
    tempUnit: "Fahrenheit",
    measurementSystem: "AUS Customary",
    numberFormat: "1,234.56",
    soundEnabled: true,
    darkMode: true,
    frameMode: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user cannot read or write profiles or subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, past)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("contacts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
});

test("UserDeviceProfile: owner create, partial update, immutable guards, shadow field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, past))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      wallpaperId: "sydney",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      wallpaperId: "sydney",
      country: "United States",
      timeZoneId: "America/New_York",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost/shadow field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      wallpaperId: "obsidian",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject listing /users root
  await assertFails(aliceDb.collection("users").get());
});

test("Notes & Contacts: owner CRUD, list, cross-user denial, and @DocumentId id rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  const noteRef = aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1");
  await assertSucceeds(
    noteRef.set({
      userId: ALICE_UID,
      title: "Architecture",
      content: "Pro Edu Virtual OS Notes",
      category: "Work",
      pinned: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    noteRef.update({
      title: "Architecture v2",
      pinned: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").get());

  // Reject extra `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_bad").set({
      id: "note_bad",
      userId: ALICE_UID,
      title: "Bad",
      content: "Has id",
      category: "General",
      pinned: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Contacts CRUD
  const contactRef = aliceDb.collection("users").doc(ALICE_UID).collection("contacts").doc("c_1");
  await assertSucceeds(
    contactRef.set({
      userId: ALICE_UID,
      name: "Jordan Lee",
      phone: "+1-555-0192",
      email: "jordan@proedu.dev",
      company: "Pro Edu",
      favorite: true,
      notes: "Lead Engineer",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    contactRef.update({
      favorite: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("contacts").doc("c_1").get());
  await assertSucceeds(contactRef.delete());
});

test("Bookmarks, CalcHistory, CalendarEvents, Alarms, Files, CallLogs, Messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Bookmarks
  const bmRef = aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("bm_1");
  await assertSucceeds(
    bmRef.set({
      userId: ALICE_UID,
      title: "Wikipedia",
      url: "https://en.wikipedia.org",
      folder: "Installed Apps",
      pinnedToHome: true,
      createdAt: past,
    })
  );
  await assertSucceeds(bmRef.update({ pinnedToHome: false }));

  // Calc History
  const calcRef = aliceDb.collection("users").doc(ALICE_UID).collection("calc_history").doc("ch_1");
  await assertSucceeds(
    calcRef.set({
      userId: ALICE_UID,
      expression: "sin(30) + 2^3",
      result: "8.5",
      mode: "SCIENTIFIC",
      createdAt: past,
    })
  );
  await assertFails(calcRef.update({ result: "99" })); // immutable history

  // Events
  const evRef = aliceDb.collection("users").doc(ALICE_UID).collection("events").doc("ev_1");
  await assertSucceeds(
    evRef.set({
      userId: ALICE_UID,
      title: "Design Review",
      dateIso: "2026-11-26",
      timeLabel: "10:00 AM",
      description: "Virtual OS demo",
      reminderMinutes: 15,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("events").doc("ev_bad").set({
      userId: ALICE_UID,
      title: "Bad Date",
      dateIso: "invalid",
      timeLabel: "10:00 AM",
      reminderMinutes: 15,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alarms
  const alRef = aliceDb.collection("users").doc(ALICE_UID).collection("alarms").doc("al_1");
  await assertSucceeds(
    alRef.set({
      userId: ALICE_UID,
      hour: 7,
      minute: 30,
      label: "Morning Study",
      enabled: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    alRef.update({ enabled: false, updatedAt: new Date(Date.now() - 1000) })
  );

  // Virtual Files
  const fileRef = aliceDb.collection("users").doc(ALICE_UID).collection("files").doc("f_1");
  await assertSucceeds(
    fileRef.set({
      userId: ALICE_UID,
      name: "readme.txt",
      folderPath: "/Documents",
      entryType: "FILE",
      mimeType: "text/plain",
      sizeBytes: 128,
      contentText: "Hello Pro Edu",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    fileRef.update({ name: "notes.txt", updatedAt: new Date(Date.now() - 1000) })
  );

  // Call Logs
  const callRef = aliceDb.collection("users").doc(ALICE_UID).collection("call_logs").doc("cl_1");
  await assertSucceeds(
    callRef.set({
      userId: ALICE_UID,
      contactName: "Pro Edu Support",
      phoneNumber: "+61-2-5550-1234",
      direction: "OUTGOING",
      durationSec: 45,
      createdAt: past,
    })
  );

  // Messages
  const msgRef = aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("m_1");
  await assertSucceeds(
    msgRef.set({
      userId: ALICE_UID,
      threadKey: "sms_+15550192",
      recipientName: "Jordan Lee",
      recipientAddress: "+1-555-0192",
      body: "Testing Pro Edu Messages",
      channel: "SMS_SIM",
      outgoing: true,
      createdAt: past,
    })
  );

  // Cross-user isolation checks
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("files").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("messages").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("alarms").get());
});
