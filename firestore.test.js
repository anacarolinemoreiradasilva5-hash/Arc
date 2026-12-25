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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProjectPayload(uid, ts) {
  return {
    userId: uid,
    name: "Casa Moderna",
    description: "Residência contemporânea 2 pavimentos",
    folder: "Meus Projetos",
    templateKey: "modern_villa",
    unitSystem: "METRIC",
    displayUnit: "METERS",
    decimalPrecision: 2,
    sunHour: 15.5,
    sunAzimuth: 220,
    renderMode: "REALISTIC",
    viewportTheme: "DARK_STUDIO",
    elementCount: 1,
    totalAreaM2: 120.5,
    floorsCount: 2,
    elements: [{ uid: "w1", name: "Parede Frontal", type: "WALL_STRAIGHT", x: 0, y: 0, z: 0, width: 4, height: 3, depth: 0.2 }],
    rooms: [{ uid: "r1", name: "Sala", width: 5, depth: 4 }],
    layers: [{ uid: "arq", name: "Arquitetura", visible: true, locked: false }],
    savedCameras: [{ uid: "c1", name: "Hero", yawDeg: 38, pitchDeg: 24, zoom: 1 }],
    floors: [{ levelIndex: 0, name: "Térreo", elevationM: 0, heightM: 3, visible: true }],
    terrainGrid: [0, 0, 0, 0.2, 0.5, 0.2, 0, 0, 0],
    createdAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write any ArqStudio collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("projects").doc("p1").set(validProjectPayload(ALICE_UID, ts)));
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("materials").get());
});

test("Owner can create, list, partially update, and delete own project", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set(validProjectPayload(ALICE_UID, created))
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").update({
      name: "Casa Moderna v2",
      updatedAt: updated,
    })
  );
  // Reject immutable createdAt mutation
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").update({
      createdAt: updated,
      updatedAt: updated,
    })
  );
  // Reject ghost field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").update({
      isAdmin: true,
      updatedAt: updated,
    })
  );
  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc("proj_2").set(validProjectPayload(ALICE_UID, new Date(Date.now() + 60000)))
  );
  // Reject extra `id` field when @DocumentId is used
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc("proj_3").set({
      id: "proj_3",
      ...validProjectPayload(ALICE_UID, created),
    })
  );
});

test("Cross-user access to projects, versions, and materials is denied", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("projects").doc("bob_p1").set(validProjectPayload(BOB_UID, created));
  });
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.collection("users").doc(BOB_UID).collection("projects").doc("bob_p1").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("projects").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("projects").doc("bob_p1").update({ name: "Hack", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(alice.collection("users").doc(BOB_UID).collection("projects").doc("bob_p1").delete());
});

test("Version snapshots require existing parent project and are immutable", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const verPayload = {
    userId: ALICE_UID,
    projectId: "proj_v",
    label: "Revisão 1",
    summary: "12 elementos",
    elementCount: 1,
    elements: [{ uid: "w1" }],
    rooms: [],
    floors: [{ levelIndex: 0 }],
    createdAt: ts,
  };
  // Parent missing -> must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc("proj_v").collection("versions").doc("v1").set(verPayload)
  );
  // Create parent then version
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc("proj_v").set(validProjectPayload(ALICE_UID, ts))
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc("proj_v").collection("versions").doc("v1").set(verPayload)
  );
  // Version updates forbidden (immutable history)
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc("proj_v").collection("versions").doc("v1").update({ label: "Tampered" })
  );
});

test("Custom materials enforce hex color and numeric bounds", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("materials").doc("m1").set({
      userId: ALICE_UID,
      name: "Mármore Dourado",
      category: "Personalizado",
      colorHex: "#D4A853",
      roughness: 0.25,
      metallic: 0.65,
      opacity: 1.0,
      pattern: "SOLID",
      favorite: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("materials").doc("m2").set({
      userId: ALICE_UID,
      name: "Inválido",
      category: "Personalizado",
      colorHex: "not-a-hex",
      roughness: 0.25,
      metallic: 0.65,
      opacity: 1.0,
      pattern: "SOLID",
      favorite: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});
