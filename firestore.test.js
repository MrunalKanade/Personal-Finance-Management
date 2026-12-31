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

const pastTs = (ms = 5000) => new Date(Date.now() - ms);

test("Unauthenticated users cannot read or write any user records", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("properties").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("t1")
      .set({
        userId: ALICE_UID,
        txnType: "INCOME",
        category: "Salary",
        amount: 50000,
        txnDate: "2026-12-01",
        paymentMethod: "Bank Transfer",
        recurring: true,
        createdAt: pastTs(),
        updatedAt: pastTs(),
      })
  );
});

test("User profile creation, update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTs(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Sharma",
      email: "alice@example.com",
      baseCurrency: "INR",
      savingsBalance: 250000,
      hideBalances: false,
      aiConsentAccepted: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      savingsBalance: 310000,
      hideBalances: true,
      updatedAt: pastTs(1000),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      savingsBalance: 0,
      updatedAt: pastTs(1000),
    })
  );

  // Cannot mutate immutable createdAt or inject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastTs(500),
      updatedAt: pastTs(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: pastTs(500),
    })
  );
});

test("Properties, Fixed Deposits, Investments CRUD and validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTs(10000);

  // Valid property create (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("properties")
      .doc("prop_1")
      .set({
        userId: ALICE_UID,
        name: "Baner Apartment",
        propertyType: "APARTMENT",
        address: "Baner Road",
        city: "Pune",
        purchaseDate: "2022-05-15",
        purchasePrice: 8500000,
        currentValue: 11200000,
        ownershipType: "JOINT",
        ownershipPct: 50,
        area: 1450,
        areaUnit: "SQFT",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("properties")
      .doc("prop_1")
      .update({
        currentValue: 11800000,
        updatedAt: pastTs(1000),
      })
  );

  // Reject ghost `id` field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("properties")
      .doc("prop_2")
      .set({
        id: "prop_2",
        userId: ALICE_UID,
        name: "Ghost Id",
        propertyType: "LAND",
        city: "Nashik",
        purchaseDate: "2023-01-01",
        purchasePrice: 1000000,
        currentValue: 1200000,
        ownershipType: "SOLE",
        ownershipPct: 100,
        area: 2000,
        areaUnit: "SQFT",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("properties")
      .doc("prop_future")
      .set({
        userId: ALICE_UID,
        name: "Future Plot",
        propertyType: "LAND",
        city: "Nashik",
        purchaseDate: "2023-01-01",
        purchasePrice: 1000000,
        currentValue: 1200000,
        ownershipType: "SOLE",
        ownershipPct: 100,
        area: 2000,
        areaUnit: "SQFT",
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  // Cross-user list denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("properties").get()
  );

  // Valid list on owner subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("properties").get()
  );

  // Valid FD create
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("fixedDeposits")
      .doc("fd_1")
      .set({
        userId: ALICE_UID,
        bankName: "HDFC Bank",
        referenceNo: "FD-88412",
        principal: 500000,
        interestRate: 7.25,
        startDate: "2025-01-10",
        maturityDate: "2027-01-10",
        durationMonths: 24,
        fdType: "CUMULATIVE",
        compoundingFreq: "QUARTERLY",
        payoutFreq: "ON_MATURITY",
        status: "ACTIVE",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Invalid interest rate (>50) rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("fixedDeposits")
      .doc("fd_bad")
      .set({
        userId: ALICE_UID,
        bankName: "HDFC Bank",
        referenceNo: "FD-BAD",
        principal: 500000,
        interestRate: 99,
        startDate: "2025-01-10",
        maturityDate: "2027-01-10",
        durationMonths: 24,
        fdType: "CUMULATIVE",
        compoundingFreq: "QUARTERLY",
        payoutFreq: "ON_MATURITY",
        status: "ACTIVE",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Valid Investment create
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("investments")
      .doc("inv_1")
      .set({
        userId: ALICE_UID,
        name: "Nifty 50 Index Fund",
        category: "MUTUAL_FUND",
        provider: "UTI AMC",
        investmentDate: "2024-03-01",
        investedAmount: 300000,
        units: 2150.5,
        currentValue: 365000,
        status: "ACTIVE",
        createdAt: ts,
        updatedAt: ts,
      })
  );
});

test("Transactions, Liabilities, Documents, Reminders, and Immutable Audit Logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastTs(8000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("txn_1")
      .set({
        userId: ALICE_UID,
        txnType: "EXPENSE",
        category: "Household",
        amount: 14500,
        txnDate: "2026-12-20",
        paymentMethod: "UPI",
        description: "Monthly groceries",
        recurring: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("liabilities")
      .doc("loan_1")
      .set({
        userId: ALICE_UID,
        name: "Home Loan",
        category: "HOME_LOAN",
        lender: "SBI",
        originalAmount: 6000000,
        outstandingAmount: 4850000,
        interestRate: 8.5,
        startDate: "2022-06-01",
        emiAmount: 52000,
        paymentFreq: "MONTHLY",
        nextEmiDate: "2027-01-05",
        status: "ACTIVE",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("documents")
      .doc("doc_1")
      .set({
        userId: ALICE_UID,
        title: "Sale Deed - Baner",
        category: "SALE_DEED",
        linkedType: "PROPERTY",
        linkedId: "prop_1",
        linkedName: "Baner Apartment",
        fileName: "sale_deed_baner.pdf",
        mimeType: "application/pdf",
        fileSizeBytes: 1048576,
        uploadDate: "2026-12-29",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reminders")
      .doc("rem_1")
      .set({
        userId: ALICE_UID,
        title: "Property Tax Due",
        category: "PROPERTY_TAX",
        dueDate: "2027-01-15",
        advanceDays: 7,
        recurringFreq: "YEARLY",
        amount: 12000,
        completed: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Audit log create succeeds, update fails (immutable)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("auditLogs")
      .doc("log_1")
      .set({
        userId: ALICE_UID,
        action: "CREATE",
        entityType: "PROPERTY",
        entitySummary: "Added Baner Apartment",
        createdAt: ts,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("auditLogs")
      .doc("log_1")
      .update({
        entitySummary: "Tampered",
      })
  );

  // List queries succeed for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("liabilities").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("documents").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("auditLogs").get()
  );
});

test("SIP status history is immutable and isolated per owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTs(6000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sipStatusHistory")
      .doc("hist_1")
      .set({
        userId: ALICE_UID,
        sipId: "sip_1",
        previousStatus: "ACTIVE",
        newStatus: "PAUSED",
        effectiveDate: "2026-12-30",
        reason: "Temporary cashflow pause",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Immutable: update denied
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sipStatusHistory")
      .doc("hist_1")
      .update({ reason: "Tampered", updatedAt: pastTs(1000) })
  );

  // Cross-user read denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sipStatusHistory")
      .doc("hist_1")
      .get()
  );
});

test("Recycle Bin supports create/read/delete, forbids update, and isolates users", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTs(5000);

  const binRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("recycleBin")
    .doc("bin_1");

  await assertSucceeds(
    binRef.set({
      userId: ALICE_UID,
      entityType: "PROPERTY",
      originalCollection: "properties",
      originalId: "prop_1",
      title: "Baner Apartment",
      summary: "Pune • ₹1.12 Cr",
      payloadJson: JSON.stringify({ name: "Baner Apartment", city: "Pune" }),
      deletedAt: "2026-12-30",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Update denied
  await assertFails(binRef.update({ title: "Modified", updatedAt: pastTs(500) }));

  // Cross-user read/delete denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("recycleBin")
      .doc("bin_1")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("recycleBin")
      .doc("bin_1")
      .delete()
  );

  // Invalid target collection denied
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("recycleBin")
      .doc("bin_bad")
      .set({
        userId: ALICE_UID,
        entityType: "AUDIT",
        originalCollection: "auditLogs",
        originalId: "log_1",
        title: "Bad restore",
        payloadJson: "{}",
        deletedAt: "2026-12-30",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Owner permanent delete allowed
  await assertSucceeds(binRef.delete());
});

test("Document localUri allows content:// and rejects file://, javascript:, and traversal", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastTs(4000);
  const baseDoc = {
    userId: ALICE_UID,
    title: "Policy PDF",
    category: "INSURANCE",
    linkedType: "NONE",
    fileName: "policy.pdf",
    mimeType: "application/pdf",
    fileSizeBytes: 20480,
    uploadDate: "2026-12-30",
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("documents")
      .doc("doc_ok")
      .set({
        ...baseDoc,
        localUri: "content://com.android.providers.downloads.documents/document/42",
      })
  );

  for (const [id, uri] of [
    ["doc_file", "file:///data/data/com.example/shared_prefs/secret.xml"],
    ["doc_js", "javascript:alert(1)"],
    ["doc_trav", "content://authority/docs/../secret.pdf"],
  ]) {
    await assertFails(
      aliceDb
        .collection("users")
        .doc(ALICE_UID)
        .collection("documents")
        .doc(id)
        .set({ ...baseDoc, localUri: uri })
    );
  }
});

test("WEEKLY SIP, extended Property/Investment fields, and new Reminder categories pass rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastTs(4000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sipPlans")
      .doc("sip_weekly")
      .set({
        userId: ALICE_UID,
        name: "Weekly Nifty SIP",
        fundName: "UTI Nifty 50 Index Direct",
        provider: "UTI AMC",
        monthlyAmount: 2000,
        startMonth: "2027-01",
        startDate: "2027-01-04",
        installmentDay: 4,
        frequency: "WEEKLY",
        currentValue: 0,
        status: "UPCOMING",
        schemeCategory: "Index Fund",
        folioNumber: "12345678",
        totalInstallments: 24,
        nominee: "Spouse",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sipInstallments")
      .doc("sip_weekly_2027-01-04")
      .set({
        userId: ALICE_UID,
        sipId: "sip_weekly",
        sipName: "Weekly Nifty SIP",
        monthKey: "2027-01",
        dueDate: "2027-01-04",
        amount: 2000,
        status: "PAID",
        paidDate: "2027-01-04",
        installmentNumber: 1,
        actualAmountPaid: 1995.5,
        txnRef: "UTR998877",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("properties")
      .doc("prop_ext")
      .set({
        userId: ALICE_UID,
        name: "Wakad Flat",
        propertyType: "APARTMENT",
        city: "Pune",
        purchaseDate: "2021-04-10",
        purchasePrice: 5000000,
        currentValue: 7000000,
        ownershipType: "SOLE",
        ownershipPct: 100,
        area: 1100,
        areaUnit: "SQFT",
        registrationCharges: 300000,
        additionalCosts: 200000,
        outstandingLoanAmount: 2000000,
        monthlyRentalIncome: 25000,
        annualMaintenance: 25000,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("investments")
      .doc("inv_ext")
      .set({
        userId: ALICE_UID,
        name: "Reliance Industries",
        category: "STOCK",
        provider: "Zerodha",
        investmentDate: "2024-02-01",
        investedAmount: 100000,
        units: 40,
        currentValue: 120000,
        status: "ACTIVE",
        tickerSymbol: "RELIANCE",
        exchange: "NSE",
        purchasePrice: 2500,
        currentPrice: 3000,
        brokerageCharges: 150,
        nominee: "Spouse",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  for (const [id, category] of [
    ["rem_cc", "CREDIT_CARD"],
    ["rem_util", "UTILITY"],
    ["rem_ppf", "PPF"],
  ]) {
    await assertSucceeds(
      aliceDb
        .collection("users")
        .doc(ALICE_UID)
        .collection("reminders")
        .doc(id)
        .set({
          userId: ALICE_UID,
          title: `${category} reminder`,
          category,
          dueDate: "2027-01-20",
          advanceDays: 5,
          recurringFreq: "MONTHLY",
          amount: 5000,
          completed: false,
          createdAt: ts,
          updatedAt: ts,
        })
    );
  }
});

test("Extended UserProfile settings, TOTP metadata limits, and photoLocalUri safety", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTs(6000);

  const hashes8 = Array.from({ length: 8 }, (_, i) => `hash_${i}_0123456789abcdef`);
  const hashes13 = Array.from({ length: 13 }, (_, i) => `hash_${i}_0123456789abcdef`);

  const baseProfile = {
    userId: ALICE_UID,
    displayName: "Alice Sharma",
    email: "alice@example.com",
    phoneNumber: "+91 9876543210",
    dateOfBirth: "1992-08-15",
    address: "Baner, Pune",
    country: "India",
    photoLocalUri: "content://com.android.providers.media.documents/document/image%3A42",
    baseCurrency: "INR",
    numberFormat: "INDIAN",
    dateFormat: "DD/MM/YYYY",
    financialYearStart: "APRIL",
    defaultDashboardPeriod: "THIS_FY",
    themeMode: "DARK",
    sidebarCompact: true,
    dashShowCharts: true,
    dashShowQuickActions: true,
    dashShowRecentActivity: false,
    notifSip: true,
    notifFd: true,
    notifEmi: true,
    notifBills: false,
    notifTax: true,
    notifInvestments: false,
    notifSecurity: true,
    totpEnabled: true,
    totpRecoveryHashes: hashes8,
    totpLastUsedStep: 59000000,
    totpFailedAttempts: 0,
    totpLockoutUntilMs: 0,
    totpEnrolledAt: "2026-12-30",
    savingsBalance: 250000,
    hideBalances: false,
    aiConsentAccepted: true,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(baseProfile)
  );

  // Accept USD and EUR currencies on update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      baseCurrency: "USD",
      updatedAt: pastTs(2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      baseCurrency: "EUR",
      updatedAt: pastTs(1000),
    })
  );

  // Reject unsupported currency
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      baseCurrency: "GBP",
      updatedAt: pastTs(500),
    })
  );

  // Reject unsafe photoLocalUri schemes
  for (const badUri of [
    "file:///data/user/0/com.example/files/avatar.png",
    "javascript:alert(1)",
    "content://authority/media/../secret.png",
  ]) {
    await assertFails(
      aliceDb.collection("users").doc(ALICE_UID).update({
        photoLocalUri: badUri,
        updatedAt: pastTs(500),
      })
    );
  }

  // Reject > 12 recovery hashes
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totpRecoveryHashes: hashes13,
      updatedAt: pastTs(500),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      totpEnabled: false,
      updatedAt: pastTs(500),
    })
  );
});

test("loginSessions supports owner CRUD, enforces deviceId immutability, and isolates users", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTs(6000);

  const sessionRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("loginSessions")
    .doc("dev_0123456789abcdef");

  await assertSucceeds(
    sessionRef.set({
      userId: ALICE_UID,
      deviceId: "dev_0123456789abcdef",
      deviceName: "Pixel 9 Pro",
      platform: "Android 15",
      appVersion: "1.0",
      lastActiveIso: "2026-12-31",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner can revoke session
  await assertSucceeds(
    sessionRef.update({
      status: "REVOKED",
      updatedAt: pastTs(1000),
    })
  );

  // Cannot mutate immutable deviceId
  await assertFails(
    sessionRef.update({
      deviceId: "dev_9999999999999999",
      updatedAt: pastTs(500),
    })
  );

  // Reject invalid status
  await assertFails(
    sessionRef.update({
      status: "SUSPENDED",
      updatedAt: pastTs(500),
    })
  );

  // Cross-user read/list/write denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("loginSessions")
      .doc("dev_0123456789abcdef")
      .get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("loginSessions").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("loginSessions")
      .doc("dev_0123456789abcdef")
      .update({ status: "REVOKED", updatedAt: pastTs(500) })
  );

  // Owner list & delete succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("loginSessions").get()
  );
  await assertSucceeds(sessionRef.delete());
});
