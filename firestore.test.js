const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validNotePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Release v1.0.0 Checklist",
    content: "Tag v1.0.0 on GitHub and attach signed APK.",
    colorKey: "SAGE",
    pinned: true,
    archived: false,
    tags: ["release", "github"],
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user cannot list, get, create, or delete notes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set(validNotePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").delete()
  );
});

test("Authenticated owner can create, list, get, partial-update, toggle pin/archive, and delete notes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const notesCol = aliceDb.collection("users").doc(ALICE_UID).collection("notes");

  // Empty subcollection list succeeds
  await assertSucceeds(notesCol.get());

  // Create valid Kotlin-aligned note (no @DocumentId `id` field)
  await assertSucceeds(notesCol.doc("note_1").set(validNotePayload(ALICE_UID)));

  // List & Get
  await assertSucceeds(notesCol.orderBy("updatedAt", "desc").get());
  await assertSucceeds(notesCol.doc("note_1").get());

  // Partial edit update (EditNoteAction)
  await assertSucceeds(
    notesCol.doc("note_1").update({
      title: "Release v1.1.0 Checklist",
      content: "Updated notes for v1.1.0",
      colorKey: "AMBER",
      tags: ["release", "v1.1"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Toggle pin (TogglePinAction)
  await assertSucceeds(
    notesCol.doc("note_1").update({
      pinned: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Toggle archive (ToggleArchiveAction)
  await assertSucceeds(
    notesCol.doc("note_1").update({
      archived: true,
      pinned: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Delete
  await assertSucceeds(notesCol.doc("note_1").delete());
});

test("Cross-user isolation blocks Bob from reading, creating, updating, or deleting Alice notes", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("notes")
      .doc("alice_note")
      .set(validNotePayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceNotes = bobDb.collection("users").doc(ALICE_UID).collection("notes");

  await assertFails(aliceNotes.get());
  await assertFails(aliceNotes.doc("alice_note").get());
  await assertFails(aliceNotes.doc("bob_inject").set(validNotePayload(BOB_UID)));
  await assertFails(aliceNotes.doc("alice_note").update({ title: "Hijacked", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(aliceNotes.doc("alice_note").delete());
});

test("Rejects @DocumentId ghost fields, shadow fields, future timestamps, empty notes, and immutable field mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const notesCol = aliceDb.collection("users").doc(ALICE_UID).collection("notes");

  // Ghost @DocumentId `id` field must fail
  await assertFails(notesCol.doc("note_bad_id").set({ ...validNotePayload(ALICE_UID), id: "note_bad_id" }));

  // Ghost shadow field must fail
  await assertFails(notesCol.doc("note_shadow").set({ ...validNotePayload(ALICE_UID), isAdmin: true }));

  // Future timestamp must fail
  await assertFails(
    notesCol.doc("note_future").set(validNotePayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Empty title AND empty content must fail
  await assertFails(
    notesCol.doc("note_empty").set(validNotePayload(ALICE_UID, { title: "", content: "" }))
  );

  // Invalid colorKey must fail
  await assertFails(
    notesCol.doc("note_bad_color").set(validNotePayload(ALICE_UID, { colorKey: "NEON_PINK" }))
  );

  // Oversized tags array (>10) must fail
  await assertFails(
    notesCol.doc("note_many_tags").set(
      validNotePayload(ALICE_UID, {
        tags: ["1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11"],
      })
    )
  );

  // Create valid note then try mutating immutable createdAt or userId
  await assertSucceeds(notesCol.doc("note_immutable").set(validNotePayload(ALICE_UID)));
  await assertFails(
    notesCol.doc("note_immutable").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    notesCol.doc("note_immutable").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
