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
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "wishvajithdulan19@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => { if (testEnv) await testEnv.cleanup(); });
beforeEach(async () => { if (testEnv) await testEnv.clearFirestore(); });

test("Unauthenticated user: denied all reads and writes", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("catalogMovies").where("published", "==", true).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("watchlist").get());
  await assertFails(
    db.collection("catalogMovies").doc("m1").set({
      title: "Hacked", overview: "No auth", mediaType: "movie", licenseType: "Public Domain",
      featured: false, published: true, createdBy: "anon",
      createdAt: new Date(Date.now() - 1000), updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile: owner CRUD, no role escalation, no cross-user PII read", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 5000);

  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID, displayName: "Alice", email: "alice@example.com", role: "admin", createdAt: now, updatedAt: now,
  }));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID, displayName: "Alice", email: "alice@example.com", photoUrl: "https://example.com/alice.jpg",
    role: "user", preferredLanguage: "en", preferredQuality: "auto", autoplayTrailers: true, createdAt: now, updatedAt: now,
  }));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({
    displayName: "Alice Cinema", preferredLanguage: "ko", preferredQuality: "1080p", autoplayTrailers: false,
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ role: "admin", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Watchlist, favorites & continueWatching: owner scoped and rejects bad URLs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("cc_sintel").set({
    userId: ALICE_UID, movieId: "cc_sintel", mediaType: "movie", title: "Sintel",
    posterUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/Sintel.jpg",
    backdropUrl: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/Sintel.jpg",
    releaseYear: "2010", rating: 8.1, createdAt: now,
  }));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("watchlist").get());
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("cc_sintel").set({
    userId: ALICE_UID, movieId: "cc_sintel", mediaType: "movie", title: "Sintel", createdAt: new Date(Date.now() + 60000),
  }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("continueWatching").doc("cc_sintel").set({
    userId: ALICE_UID, movieId: "cc_sintel", mediaType: "movie", title: "Sintel",
    videoUrl: "http://insecure.example.com/video.mp4", progressMs: 1200, durationMs: 60000, createdAt: now, updatedAt: now,
  }));
});

test("Admin catalog: email spoofing blocked, verified admin allowed, filtered query matches rules", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const userDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 5000);
  const moviePayload = {
    title: "Authorized Short Film", overview: "Verified Creative Commons release.", mediaType: "movie",
    posterUrl: "https://example.com/poster.jpg", backdropUrl: "https://example.com/backdrop.jpg",
    releaseYear: "2024", runtimeMinutes: 18, rating: 8.5, language: "en", genres: ["Sci-Fi"],
    castNames: ["Actor One"], videoUrl: "https://example.com/movie.mp4", subtitleUrl: "", trailerUrl: "",
    officialLink: "https://example.com", licenseType: "Creative Commons", qualityOptions: ["Auto", "1080p"],
    featured: true, published: true, createdBy: ADMIN_UID, createdAt: now, updatedAt: now,
  };

  await assertFails(spoofDb.collection("catalogMovies").doc("auth_short").set({ ...moviePayload, createdBy: "spoof" }));
  await assertFails(userDb.collection("catalogMovies").doc("auth_short").set({ ...moviePayload, createdBy: ALICE_UID }));
  await assertSucceeds(adminDb.collection("catalogMovies").doc("auth_short").set(moviePayload));
  await assertSucceeds(userDb.collection("catalogMovies").where("published", "==", true).get());
  await assertFails(userDb.collection("catalogMovies").get());
  await assertSucceeds(adminDb.collection("users").get());
});
