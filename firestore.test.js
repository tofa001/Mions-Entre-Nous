const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_mions";
const BOB_UID = "bob_toussieu";
const ADMIN_EMAIL = "cevatechnology68@gmail.com";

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

test("Unauthenticated users cannot read or write any Mions collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("posts").where("visibility", "==", "COMMUNITY").get());
  await assertFails(unauth.collection("services").where("visibility", "==", "COMMUNITY").get());
  await assertFails(unauth.collection("profiles").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
});

test("Private PII isolation: Bob cannot read Alice's private /users doc", async () => {
  const ts = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.fr",
      city: "Mions",
      neighborhood: "Centre-Ville",
      language: "FR",
      locationSharing: true,
      gdprConsent: true,
      notificationsEnabled: true,
      suspended: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob blocked from reading or updating Alice's private PII doc
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ suspended: true, updatedAt: new Date(Date.now() - 1000) }));

  // Alice cannot self-suspend or escalate role
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ suspended: true, updatedAt: new Date(Date.now() - 1000) }));

  // Alice can update her own language preference
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({ language: "AR", updatedAt: new Date(Date.now() - 1000) }));
});

test("Public profiles: community query aligns, self-verify blocked, admin verify allowed", async () => {
  const ts = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();

  await assertSucceeds(
    aliceDb.collection("profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Martin",
      city: "Mions",
      neighborhood: "Les Tilleuls",
      bio: "Voisine à Mions",
      servicesOffered: "Jardinage",
      photoUrl: "",
      verified: false,
      completedServices: 0,
      ratingSum: 0,
      ratingCount: 0,
      followerCount: 0,
      visibility: "COMMUNITY",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("profiles").where("visibility", "==", "COMMUNITY").get());
  await assertFails(aliceDb.collection("profiles").get());

  // Alice cannot self-verify
  await assertFails(aliceDb.collection("profiles").doc(ALICE_UID).update({ verified: true, updatedAt: new Date(Date.now() - 1000) }));

  // Unverified spoofed email cannot verify Alice
  await assertFails(spoofAdminDb.collection("profiles").doc(ALICE_UID).update({ verified: true, updatedAt: new Date(Date.now() - 1000) }));

  // Verified admin can verify Alice
  await assertSucceeds(adminDb.collection("profiles").doc(ALICE_UID).update({ verified: true, updatedAt: new Date(Date.now() - 1000) }));
});

test("Posts: valid Kotlin payload, future timestamp rejected, comments & likes work", async () => {
  const ts = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice Martin",
      authorNeighborhood: "Centre-Ville",
      authorVerified: false,
      city: "Mions",
      neighborhood: "Centre-Ville",
      category: "jardinage",
      content: "Des boutures disponibles samedi au Parc de Mions !",
      mediaType: "NONE",
      approxLat: 45.6644,
      approxLng: 4.9539,
      likeCount: 0,
      commentCount: 0,
      shareCount: 0,
      visibility: "COMMUNITY",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject ghost field `id`
  await assertFails(
    aliceDb.collection("posts").doc("post_bad_id").set({
      id: "post_bad_id",
      authorId: ALICE_UID,
      authorName: "Alice",
      authorNeighborhood: "Centre-Ville",
      authorVerified: false,
      city: "Mions",
      neighborhood: "Centre-Ville",
      category: "entraide",
      content: "Test",
      mediaType: "NONE",
      likeCount: 0,
      commentCount: 0,
      shareCount: 0,
      visibility: "COMMUNITY",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("posts").doc("post_future").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorNeighborhood: "Centre-Ville",
      authorVerified: false,
      city: "Mions",
      neighborhood: "Centre-Ville",
      category: "entraide",
      content: "Future",
      mediaType: "NONE",
      likeCount: 0,
      commentCount: 0,
      shareCount: 0,
      visibility: "COMMUNITY",
      status: "ACTIVE",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Bob can like & comment & update counter
  await assertSucceeds(bobDb.collection("posts").doc("post_1").collection("likes").doc(BOB_UID).set({ userId: BOB_UID, createdAt: ts }));
  await assertSucceeds(bobDb.collection("posts").doc("post_1").update({ likeCount: 1, updatedAt: new Date(Date.now() - 1000) }));
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c1").set({
      postId: "post_1",
      authorId: BOB_UID,
      authorName: "Bob",
      authorNeighborhood: "Bourg",
      content: "Super initiative !",
      createdAt: ts,
    })
  );
  // Bob cannot edit Alice's post text
  await assertFails(bobDb.collection("posts").doc("post_1").update({ content: "Hacked", updatedAt: new Date(Date.now() - 1000) }));
});

test("Private messaging & verified anti-fake-review rules", async () => {
  const ts = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_stranger").firestore();

  const convId = `${ALICE_UID}__${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).set({
      participantIds: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      lastMessage: "Bonjour !",
      lastSenderId: ALICE_UID,
      unreadBy: [BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Charlie cannot read Alice & Bob's conversation
  await assertFails(charlieDb.collection("conversations").doc(convId).get());
  await assertSucceeds(bobDb.collection("conversations").where("participantIds", "array-contains", BOB_UID).get());

  // Fake review with bogus interactionId is rejected
  await assertFails(
    aliceDb.collection("reviews").doc("rev_fake").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      targetUserId: BOB_UID,
      interactionId: "non_existent_interaction",
      rating: 5,
      comment: "Fake review attempt",
      visibility: "COMMUNITY",
      createdAt: ts,
    })
  );

  // Real review linked to Alice & Bob's real conversation succeeds
  await assertSucceeds(
    aliceDb.collection("reviews").doc("rev_real").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      targetUserId: BOB_UID,
      interactionId: convId,
      rating: 5,
      comment: "Très réactif et sympathique !",
      visibility: "COMMUNITY",
      createdAt: ts,
    })
  );

  // Self-review rejected
  await assertFails(
    aliceDb.collection("reviews").doc("rev_self").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      targetUserId: ALICE_UID,
      interactionId: convId,
      rating: 5,
      comment: "Meilleur voisin moi-même",
      visibility: "COMMUNITY",
      createdAt: ts,
    })
  );
});
