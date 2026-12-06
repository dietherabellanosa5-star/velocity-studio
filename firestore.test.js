const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_1";
const BOB_UID = "bob_creator_2";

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

function buildClipPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Crazy 3AM Neighbor Encounter",
    sourcePlatform: "YOUTUBE",
    sourceUrl: "https://youtube.com/watch?v=abc123",
    viralityScore: 92,
    hookReason: "High curiosity opening hook in first 2.1s",
    captionStyle: "VELOCITY_ICE",
    captionsEnabled: true,
    startMs: 1200,
    endMs: 18500,
    segments: [
      { text: "Wait", startMs: 1200, endMs: 1500 },
      { text: "until", startMs: 1500, endMs: 1900 },
    ],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function buildStudioProjectPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Night Shift Convenience Store Twist",
    mode: "REMIX_FROM_LINK",
    promptText: "Keep the same suspense pacing in a haunted night shift store.",
    referenceUrl: "https://www.tiktok.com/@creator/video/12345",
    aspectRatio: "PORTRAIT_9_16",
    targetDurationSec: 60,
    voicePersona: "DEEP_STORYTELLER",
    visualStyle: "DARK_ANIME",
    captionStyle: "VELOCITY_ICE",
    scenes: [
      {
        narration: "At 3:14 AM the automatic doors opened by themselves.",
        visualPrompt: "dark anime convenience store interior neon blue rain",
        imageUrl: "https://image.pollinations.ai/prompt/dark%20anime%20store",
        durationSec: 6,
      },
    ],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write profiles, clips, or studioProjects", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("clips").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clips")
      .doc("clip_1")
      .set(buildClipPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("studioProjects")
      .doc("proj_1")
      .set(buildStudioProjectPayload(ALICE_UID))
  );
});

test("Owner can create, list, partially update, and delete saved clips", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const clipRef = aliceDb.collection("users").doc(ALICE_UID).collection("clips").doc("clip_1");

  await assertSucceeds(clipRef.set(buildClipPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("clips").get());

  await assertSucceeds(
    clipRef.update({
      title: "Updated Viral Hook",
      captionStyle: "HORMOZI_PUNCH",
      captionsEnabled: false,
      startMs: 1500,
      endMs: 17000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    clipRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject ghost/extra fields or @DocumentId 'id' leakage
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clips")
      .doc("clip_2")
      .set(buildClipPayload(ALICE_UID, { id: "clip_2" }))
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clips")
      .doc("clip_3")
      .set(buildClipPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  await assertSucceeds(clipRef.delete());
});

test("Owner can create, list, update, and delete studioProjects", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("studioProjects")
    .doc("proj_1");

  await assertSucceeds(projRef.set(buildStudioProjectPayload(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("studioProjects").get()
  );

  await assertSucceeds(
    projRef.update({
      visualStyle: "BLOCKY_3D",
      exportedVideoPath: "/data/user/0/app/files/exports/video_1.mp4",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid enum
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("studioProjects")
      .doc("proj_2")
      .set(buildStudioProjectPayload(ALICE_UID, { visualStyle: "INVALID_STYLE" }))
  );

  await assertSucceeds(projRef.delete());
});

test("All app-supported caption, voice, and visual presets are accepted", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projectRef = db.collection("users").doc(ALICE_UID).collection("studioProjects");
  const clipRef = db.collection("users").doc(ALICE_UID).collection("clips");

  const visualStyles = [
    "BLOCKY_3D", "STICKMAN_2D", "STORY_SPLIT", "DARK_ANIME", "STYLIZED_3D",
    "CINEMATIC_AI_STORY", "REALISTIC_FILM", "ILLUSTRATED_STORY", "COMIC_MOTION",
    "CLAY_STOP_MOTION", "PAPER_CUTOUT", "NARRATED_ANIMATED_STORY", "LOW_POLY_3D",
    "TOON_PUPPETS", "BATTLE_3D", "STICK_FIGURES", "FLAT_GLOW", "HD_2D_PIXEL",
    "THREE_D_MAP", "GLOSSY_SPACE", "SKETCHBOOK"
  ];
  const voicePersonas = [
    "ENERGETIC_MALE", "DEEP_STORYTELLER", "CASUAL_GENZ", "CINEMATIC_TRAILER",
    "WARM_FRIENDLY", "BRIGHT_EXPRESSIVE", "DOCUMENTARY", "MYSTERY_SUSPENSE",
    "PUNCHY_SHORTS"
  ];
  const captionStyles = [
    "VELOCITY_ICE", "HORMOZI_PUNCH", "FROSTED_GLASS", "KARAOKE_BOUNCE",
    "MINIMAL_CLEAN", "CREATOR_POP", "NEON_OUTLINE", "COMIC_IMPACT"
  ];

  for (const [index, visualStyle] of visualStyles.entries()) {
    await assertSucceeds(projectRef.doc(`visual_${index}`).set(
      buildStudioProjectPayload(ALICE_UID, { visualStyle })
    ));
  }
  for (const [index, voicePersona] of voicePersonas.entries()) {
    await assertSucceeds(projectRef.doc(`voice_${index}`).set(
      buildStudioProjectPayload(ALICE_UID, { voicePersona })
    ));
  }
  for (const [index, captionStyle] of captionStyles.entries()) {
    await assertSucceeds(projectRef.doc(`project_caption_${index}`).set(
      buildStudioProjectPayload(ALICE_UID, { captionStyle })
    ));
    await assertSucceeds(clipRef.doc(`clip_caption_${index}`).set(
      buildClipPayload(ALICE_UID, { captionStyle })
    ));
  }
});

test("Cross-user access to clips and studioProjects is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb
      .collection("users")
      .doc(BOB_UID)
      .collection("clips")
      .doc("bob_clip")
      .set(buildClipPayload(BOB_UID));
    await adminDb
      .collection("users")
      .doc(BOB_UID)
      .collection("studioProjects")
      .doc("bob_proj")
      .set(buildStudioProjectPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("clips").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("clips").doc("bob_clip").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("clips")
      .doc("bob_clip")
      .update({ title: "Hijacked" })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("studioProjects").doc("bob_proj").delete()
  );
});
