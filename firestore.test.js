const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OFFICER_A = "officer_a_uid";
const OFFICER_B = "officer_b_uid";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function sampleFirCase(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    firNo: "272",
    year: 2026,
    date: "2026-11-23",
    ps: "PS ANTF SAS Nagar",
    localPs: "Mamdot",
    sections: "21-C NDPS Act",
    qtyType: "Commercial",
    stage: "UI",
    io: "SI Satpal 107/FZR",
    go: "Sh. Bhupinder Singh PPS",
    fslDate: "N.R.",
    ddcStatus: "FSL Pending",
    drugType: "Heroin",
    grossGms: 1020,
    sampleGms: 20,
    netPendingGms: 1000,
    vehicle: "Hero Splendor PB-05-AV-3460",
    vehicleStatus: "In PS Malkhana",
    accused: [
      {
        name: "Raj Singh @ Raju",
        address: "PS Mamdot, Ferozepur",
        role: "Main Accused",
        arrestDate: "23-11-2026",
        status: "Jail",
        jail: "Central Jail Ferozepur",
      },
    ],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function sampleHcPetition(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    crmNo: "CRM-M-60771-2026",
    petitioner: "Deepak Goria @ Sunny",
    fir: "FIR 36/20-02-2026",
    sections: "21 NDPS Act",
    category: "Regular Bail",
    nextDate: "09-12-2026",
    court: "Court 33 / Sr. 216",
    diary: "10875786 (15-Oct-2026)",
    advocate: "Kulbhushan Raheja",
    status: "Listed",
    replyStatus: "Vetted Status Report Ready",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function sampleWorkspaceMeta(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    seededVersion: 1,
    ediaryUrl: "https://prod.phhc.gov.in/?csrt=16591813867386531560",
    bridgeUrl: "http://127.0.0.1:8765/antf-ediary-sync",
    pollIntervalMinutes: 30,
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

test("Unauthenticated user: denied read and write across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${OFFICER_A}/firCases`).get());
  await assertFails(
    unauthDb
      .collection(`users/${OFFICER_A}/firCases`)
      .doc("2026-272")
      .set(sampleFirCase(OFFICER_A))
  );
  await assertFails(unauthDb.collection(`users/${OFFICER_A}/hcPetitions`).get());
  await assertFails(
    unauthDb
      .collection(`users/${OFFICER_A}/hcPetitions`)
      .doc("CRM-M-60771-2026")
      .set(sampleHcPetition(OFFICER_A))
  );
  await assertFails(
    unauthDb
      .collection(`users/${OFFICER_A}/metadata`)
      .doc("workspace")
      .set(sampleWorkspaceMeta(OFFICER_A))
  );
});

test("Authenticated owner: valid FIR create, list, partial updates, and delete succeed", async () => {
  const dbA = testEnv.authenticatedContext(OFFICER_A).firestore();
  const ref = dbA.collection(`users/${OFFICER_A}/firCases`).doc("2026-272");

  // Empty list query succeeds
  await assertSucceeds(dbA.collection(`users/${OFFICER_A}/firCases`).get());

  // Create
  await assertSucceeds(ref.set(sampleFirCase(OFFICER_A)));
  await assertSucceeds(ref.get());

  // Partial update: accused custody change
  await assertSucceeds(
    ref.update({
      accused: [
        {
          name: "Raj Singh @ Raju",
          address: "PS Mamdot, Ferozepur",
          role: "Main Accused",
          arrestDate: "23-11-2026",
          status: "Bail",
          jail: "Released on Bail",
        },
      ],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Partial update: mark disposed by DDC
  await assertSucceeds(
    ref.update({
      ddcStatus: "Disposed (DDC)",
      netPendingGms: 0,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Delete
  await assertSucceeds(ref.delete());
});

test("FIR security bounds: rejects shadow field, @DocumentId id key, future timestamp, invalid stage, immutable createdAt", async () => {
  const dbA = testEnv.authenticatedContext(OFFICER_A).firestore();
  const col = dbA.collection(`users/${OFFICER_A}/firCases`);

  // Extra id key forbidden
  await assertFails(
    col.doc("2026-901").set(sampleFirCase(OFFICER_A, { id: "2026-901" }))
  );

  // Ghost field forbidden
  await assertFails(
    col.doc("2026-902").set(sampleFirCase(OFFICER_A, { isAdmin: true }))
  );

  // Future timestamp forbidden
  await assertFails(
    col
      .doc("2026-903")
      .set(sampleFirCase(OFFICER_A, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Invalid stage enum forbidden
  await assertFails(
    col.doc("2026-904").set(sampleFirCase(OFFICER_A, { stage: "INVALID" }))
  );

  // Immutable createdAt mutation forbidden
  await assertSucceeds(col.doc("2026-905").set(sampleFirCase(OFFICER_A)));
  await assertFails(
    col.doc("2026-905").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Cross-user isolation: Officer B cannot read, list, update, or delete Officer A records", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb
      .collection(`users/${OFFICER_A}/firCases`)
      .doc("2026-272")
      .set(sampleFirCase(OFFICER_A));
    await adminDb
      .collection(`users/${OFFICER_A}/hcPetitions`)
      .doc("CRM-M-60771-2026")
      .set(sampleHcPetition(OFFICER_A));
    await adminDb
      .collection(`users/${OFFICER_A}/metadata`)
      .doc("workspace")
      .set(sampleWorkspaceMeta(OFFICER_A));
  });

  const dbB = testEnv.authenticatedContext(OFFICER_B).firestore();
  await assertFails(dbB.collection(`users/${OFFICER_A}/firCases`).get());
  await assertFails(
    dbB.collection(`users/${OFFICER_A}/firCases`).doc("2026-272").get()
  );
  await assertFails(
    dbB
      .collection(`users/${OFFICER_A}/firCases`)
      .doc("2026-272")
      .update({ ddcStatus: "Tampered", updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    dbB.collection(`users/${OFFICER_A}/firCases`).doc("2026-272").delete()
  );
  await assertFails(dbB.collection(`users/${OFFICER_A}/hcPetitions`).get());
  await assertFails(
    dbB.collection(`users/${OFFICER_A}/metadata`).doc("workspace").get()
  );
});

test("High Court Petitions & WorkspaceMeta: owner CRUD and eDiary update succeed, invalid ID fails", async () => {
  const dbA = testEnv.authenticatedContext(OFFICER_A).firestore();
  const hcRef = dbA
    .collection(`users/${OFFICER_A}/hcPetitions`)
    .doc("SLP_CRL_-16992-2025");

  await assertSucceeds(
    hcRef.set(sampleHcPetition(OFFICER_A, { crmNo: "SLP(CRL)-16992-2025" }))
  );
  await assertSucceeds(
    hcRef.update({
      nextDate: "15-12-2026",
      court: "Supreme Court Bench 2",
      status: "Listed",
      replyStatus: "Synced from eDiary",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Invalid docId with parentheses rejected by isValidId
  await assertFails(
    dbA
      .collection(`users/${OFFICER_A}/hcPetitions`)
      .doc("SLP(CRL)-16992-2025")
      .set(sampleHcPetition(OFFICER_A))
  );

  // WorkspaceMeta create & update
  const metaRef = dbA.collection(`users/${OFFICER_A}/metadata`).doc("workspace");
  await assertSucceeds(metaRef.set(sampleWorkspaceMeta(OFFICER_A)));
  await assertSucceeds(
    metaRef.update({
      ediaryUrl: "https://prod.phhc.gov.in/",
      pollIntervalMinutes: 15,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
