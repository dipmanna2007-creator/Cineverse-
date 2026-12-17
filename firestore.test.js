const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_001";
const ADMIN_EMAIL = "dipmanna2007@gmail.com";
const VIEWER_UID = "viewer_uid_002";
const OTHER_UID = "other_uid_003";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validMoviePayload(uid = ADMIN_UID) {
  const now = new Date(Date.now() - 1000);
  return {
    title: "Shadow Horizon",
    description: "A sci-fi thriller across deep space.",
    category: "Movie",
    genre: "Sci-Fi",
    releaseYear: 2026,
    duration: "2h 14m",
    rating: 8.7,
    featured: true,
    thumbnailUrl: "https://example.com/poster.jpg",
    videoUrl: "https://example.com/movie.mp4",
    downloadUrl: "https://example.com/download.mp4",
    uploadedByUid: uid,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user cannot read or write movies or watchlists", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("movies").get());
  await assertFails(
    unauthDb.collection("movies").doc("movie_1").set(validMoviePayload())
  );
  await assertFails(
    unauthDb.collection("users").doc(VIEWER_UID).collection("watchlist").get()
  );
});

test("Strict Admin Isolation: only verified dipmanna2007@gmail.com can create/update/delete movies", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  const viewerDb = testEnv
    .authenticatedContext(VIEWER_UID, {
      email: "viewer@gmail.com",
      email_verified: true,
    })
    .firestore();

  // Verified admin create succeeds
  await assertSucceeds(
    adminDb.collection("movies").doc("movie_1").set(validMoviePayload(ADMIN_UID))
  );

  // Unverified spoofed admin fails
  await assertFails(
    spoofedAdminDb
      .collection("movies")
      .doc("movie_2")
      .set(validMoviePayload("spoof_uid"))
  );

  // Regular viewer cannot create, update, or delete
  await assertFails(
    viewerDb
      .collection("movies")
      .doc("movie_3")
      .set(validMoviePayload(VIEWER_UID))
  );
  await assertFails(
    viewerDb.collection("movies").doc("movie_1").update({
      rating: 10.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(viewerDb.collection("movies").doc("movie_1").delete());

  // Regular viewer CAN read catalog
  await assertSucceeds(viewerDb.collection("movies").get());

  // Admin partial update succeeds, ghost field fails, createdAt change fails
  await assertSucceeds(
    adminDb.collection("movies").doc("movie_1").update({
      rating: 9.2,
      featured: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    adminDb.collection("movies").doc("movie_1").update({
      ghostField: "hack",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    adminDb.collection("movies").doc("movie_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(adminDb.collection("movies").doc("movie_1").delete());
});

test("Per-user watchlist isolation: user can manage own My List only", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  await assertSucceeds(
    adminDb.collection("movies").doc("movie_1").set(validMoviePayload(ADMIN_UID))
  );

  const viewerDb = testEnv
    .authenticatedContext(VIEWER_UID, {
      email: "viewer@gmail.com",
      email_verified: true,
    })
    .firestore();
  const otherDb = testEnv
    .authenticatedContext(OTHER_UID, {
      email: "other@gmail.com",
      email_verified: true,
    })
    .firestore();

  const addedAt = new Date(Date.now() - 1000);
  await assertSucceeds(
    viewerDb
      .collection("users")
      .doc(VIEWER_UID)
      .collection("watchlist")
      .doc("movie_1")
      .set({ movieId: "movie_1", addedAt })
  );
  await assertSucceeds(
    viewerDb.collection("users").doc(VIEWER_UID).collection("watchlist").get()
  );

  // Cannot add non-existent movieId
  await assertFails(
    viewerDb
      .collection("users")
      .doc(VIEWER_UID)
      .collection("watchlist")
      .doc("missing_movie")
      .set({ movieId: "missing_movie", addedAt })
  );

  // Cross-user access denied
  await assertFails(
    otherDb.collection("users").doc(VIEWER_UID).collection("watchlist").get()
  );
  await assertFails(
    otherDb
      .collection("users")
      .doc(VIEWER_UID)
      .collection("watchlist")
      .doc("movie_1")
      .delete()
  );

  await assertSucceeds(
    viewerDb
      .collection("users")
      .doc(VIEWER_UID)
      .collection("watchlist")
      .doc("movie_1")
      .delete()
  );
});

test("APK release config: only admin can publish; viewers can read single release doc", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const viewerDb = testEnv
    .authenticatedContext(VIEWER_UID, {
      email: "viewer@gmail.com",
      email_verified: true,
    })
    .firestore();

  const payload = {
    apkUrl: "https://example.com/CineVerse-v1.0.apk",
    versionName: "1.0.0",
    releaseNotes: "Initial Android release",
    updatedByUid: ADMIN_UID,
    updatedAt: new Date(Date.now() - 1000),
  };

  await assertFails(viewerDb.collection("app_config").doc("release").set(payload));
  await assertSucceeds(adminDb.collection("app_config").doc("release").set(payload));
  await assertSucceeds(viewerDb.collection("app_config").doc("release").get());
  await assertFails(viewerDb.collection("app_config").get());
});

