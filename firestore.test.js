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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function sampleInnings(teamName = "Royal Strikers") {
  return {
    teamName,
    runs: 0,
    wickets: 0,
    legalBalls: 0,
    wides: 0,
    noBalls: 0,
    byes: 0,
    legByes: 0,
    striker: "A. Verma",
    nonStriker: "R. Patel",
    bowler: "S. Khan",
    batsmen: [
      { name: "A. Verma", runs: 0, balls: 0, fours: 0, sixes: 0, outText: "not out", dismissed: false },
      { name: "R. Patel", runs: 0, balls: 0, fours: 0, sixes: 0, outText: "not out", dismissed: false },
    ],
    bowlers: [
      { name: "S. Khan", legalBalls: 0, maidens: 0, runsConceded: 0, wickets: 0 },
    ],
    fallOfWickets: [],
    balls: [],
  };
}

function sampleMatch(uid, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    teamA: "Royal Strikers",
    teamB: "City Titans",
    totalOvers: 20,
    playersPerTeam: 11,
    tossWinner: "Royal Strikers",
    tossDecision: "BAT",
    status: "LIVE",
    currentInnings: 1,
    target: 0,
    resultText: "",
    firstInnings: sampleInnings("Royal Strikers"),
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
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

test("Unauthenticated user cannot read or write matches", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("matches").doc("m1").set(sampleMatch(ALICE_UID))
  );
});

test("Owner can create, list, update live match, and delete match", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("matches");

  await assertSucceeds(col.doc("match_1").set(sampleMatch(ALICE_UID)));
  await assertSucceeds(col.orderBy("updatedAt", "desc").get());

  const updatedInn = sampleInnings("Royal Strikers");
  updatedInn.runs = 6;
  updatedInn.legalBalls = 1;
  updatedInn.balls = [{ overNum: 0, ballInOver: 1, label: "6", runsOffBat: 6, extraRuns: 0, extraType: "NONE", wicket: false, wicketType: "", batter: "A. Verma", bowler: "S. Khan", legal: true }];

  await assertSucceeds(
    col.doc("match_1").update({
      firstInnings: updatedInn,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / id field
  await assertFails(
    col.doc("match_2").set(sampleMatch(ALICE_UID, { id: "match_2" }))
  );
  // Reject future timestamp
  await assertFails(
    col.doc("match_3").set(sampleMatch(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Complete match then confirm terminal lock
  await assertSucceeds(
    col.doc("match_1").update({
      status: "COMPLETED",
      resultText: "Royal Strikers won by 10 runs",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    col.doc("match_1").update({
      resultText: "Tampered result",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertSucceeds(col.doc("match_1").delete());
});

test("Cross-user access is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("matches")
      .doc("bob_match")
      .set(sampleMatch(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobRef = aliceDb.collection("users").doc(BOB_UID).collection("matches").doc("bob_match");

  await assertFails(bobRef.get());
  await assertFails(bobRef.update({ resultText: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobRef.delete());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("matches").get());
});
