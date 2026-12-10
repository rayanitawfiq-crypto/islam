// Firebase Auth (Google Sign-In) & Firestore SDK integration for Web Zakat Portal

const FIREBASE_CONFIG = {
  apiKey: "AIzaSyDWIDthoUd_HalvQ9aupEjTN_CZDFleHeU",
  authDomain: "gen-lang-client-0050801144.firebaseapp.com",
  projectId: "gen-lang-client-0050801144",
  storageBucket: "gen-lang-client-0050801144.firebasestorage.app",
  messagingSenderId: "422147388369",
  appId: "1:422147388369:android:d1feeaae018438dfd166f0"
};

const FIRESTORE_DB_ID = "ai-studio-android-islam-55475f2c-fd13-4ca1-b2ef-e0f6c2275809";
const SDK_BASE = "https://www.gstatic.com/firebasejs/11.3.1";
const ADMIN_EMAILS = new Set([
  "malik.iismat87@gmail.com",
  "rayanitawfiq@gmail.com"
]);

let sdkPromise = null;
let firebaseCtx = null;

async function ensureSdk() {
  if (typeof window === "undefined") {
    throw new Error("Firebase browser SDK requires DOM environment");
  }
  if (!sdkPromise) {
    sdkPromise = Promise.all([
      import(`${SDK_BASE}/firebase-app.js`),
      import(`${SDK_BASE}/firebase-auth.js`),
      import(`${SDK_BASE}/firebase-firestore.js`)
    ]).then(([appMod, authMod, fsMod]) => {
      const existingApps = appMod.getApps();
      const app = existingApps.length ? existingApps[0] : appMod.initializeApp(FIREBASE_CONFIG);
      const auth = authMod.getAuth(app);
      const db = fsMod.getFirestore(app, FIRESTORE_DB_ID);
      firebaseCtx = { app, auth, db, appMod, authMod, fsMod };
      return firebaseCtx;
    }).catch((err) => {
      sdkPromise = null;
      throw err;
    });
  }
  return sdkPromise;
}

export function isZakatAdmin(user) {
  if (!user || !user.email) return false;
  if (user.emailVerified === false) return false;
  return ADMIN_EMAILS.has(String(user.email).trim().toLowerCase());
}

export function getZakatImageUrl(raw) {
  if (!raw) return "";
  if (raw.startsWith("data:")) return raw;
  return `data:image/jpeg;base64,${raw}`;
}

export async function initZakatFirebase(onUserChanged) {
  try {
    const { auth, authMod } = await ensureSdk();
    authMod.getRedirectResult(auth).catch(() => null);
    return authMod.onAuthStateChanged(auth, (user) => {
      if (onUserChanged) onUserChanged(user || null);
    });
  } catch {
    return null;
  }
}

export async function signInZakatGoogle() {
  const { auth, authMod } = await ensureSdk();
  const provider = new authMod.GoogleAuthProvider();
  provider.setCustomParameters({ prompt: "select_account" });

  try {
    const res = await authMod.signInWithPopup(auth, provider);
    return res.user;
  } catch (err) {
    const code = err?.code || "";
    if (
      code === "auth/popup-blocked" ||
      code === "auth/operation-not-supported-in-this-environment"
    ) {
      await authMod.signInWithRedirect(auth, provider);
      return null;
    }
    throw err;
  }
}

export async function signOutZakat() {
  const { auth, authMod } = await ensureSdk();
  await authMod.signOut(auth);
}

function loadImageElement(src) {
  return new Promise((resolve, reject) => {
    const img = new Image();
    img.onload = () => resolve(img);
    img.onerror = () => reject(new Error("Invalid image file"));
    img.src = src;
  });
}

function drawResizedJpegBase64(img, maxDim, quality) {
  const w = img.naturalWidth || img.width;
  const h = img.naturalHeight || img.height;
  if (!w || !h) throw new Error("Empty image");
  const longest = Math.max(w, h);
  const ratio = longest > maxDim ? maxDim / longest : 1;
  const targetW = Math.max(1, Math.round(w * ratio));
  const targetH = Math.max(1, Math.round(h * ratio));

  const canvas = document.createElement("canvas");
  canvas.width = targetW;
  canvas.height = targetH;
  const c2d = canvas.getContext("2d");
  if (!c2d) throw new Error("Canvas unavailable");
  c2d.fillStyle = "#FFFFFF";
  c2d.fillRect(0, 0, targetW, targetH);
  c2d.drawImage(img, 0, 0, targetW, targetH);

  const dataUrl = canvas.toDataURL("image/jpeg", quality);
  const idx = dataUrl.indexOf(",");
  return idx >= 0 ? dataUrl.slice(idx + 1) : dataUrl;
}

export async function compressReceiptToBase64(file) {
  const objUrl = URL.createObjectURL(file);
  try {
    const img = await loadImageElement(objUrl);
    let b64 = drawResizedJpegBase64(img, 960, 0.74);
    if (b64.length > 520000) {
      b64 = drawResizedJpegBase64(img, 960, 0.56);
    }
    if (b64.length > 520000) {
      b64 = drawResizedJpegBase64(img, 680, 0.50);
    }
    if (b64.length < 100 || b64.length > 580000) {
      throw new Error("Image size out of supported range");
    }
    return b64;
  } finally {
    URL.revokeObjectURL(objUrl);
  }
}

function normalizeSubmissionDoc(docSnap) {
  const d = docSnap.data() || {};
  const createdMs = typeof d.createdAt?.toMillis === "function" ? d.createdAt.toMillis() : 0;
  return {
    id: docSnap.id,
    userId: d.userId || "",
    donorName: d.donorName || "",
    amountIqd: Number(d.amountIqd || 0),
    note: d.note || "",
    screenshotBase64: d.screenshotBase64 || "",
    status: d.status || "PENDING",
    createdMs
  };
}

export async function fetchFundSummarySdk() {
  const { db, fsMod } = await ensureSdk();
  const snap = await fsMod.getDoc(fsMod.doc(db, "zakat_fund", "summary"));
  if (!snap.exists()) {
    return { loaded: true, totalAmountIqd: 0, approvedCount: 0, ramadanNote: "" };
  }
  const d = snap.data() || {};
  return {
    loaded: true,
    totalAmountIqd: Number(d.totalAmountIqd || 0),
    approvedCount: Number(d.approvedCount || 0),
    ramadanNote: d.ramadanNote || ""
  };
}

export async function submitZakatReceipt({ donorName, amountIqd, note, screenshotBase64 }) {
  const { auth, db, fsMod } = await ensureSdk();
  const user = auth.currentUser;
  if (!user) throw new Error("Sign in required");

  const cleanName = String(donorName || "").trim().slice(0, 80);
  const intAmount = Math.round(Number(amountIqd));
  if (!cleanName) throw new Error("Donor name is required");
  if (!Number.isFinite(intAmount) || intAmount <= 0 || intAmount > 1000000000) {
    throw new Error("Invalid amount");
  }
  if (!screenshotBase64 || screenshotBase64.length < 100 || screenshotBase64.length > 600000) {
    throw new Error("Invalid screenshot");
  }

  const payload = {
    userId: user.uid,
    donorName: cleanName,
    amountIqd: intAmount,
    screenshotBase64,
    status: "PENDING",
    createdAt: fsMod.serverTimestamp(),
    updatedAt: fsMod.serverTimestamp()
  };
  const cleanNote = String(note || "").trim().slice(0, 300);
  if (cleanNote) payload.note = cleanNote;

  const ref = fsMod.doc(fsMod.collection(db, "zakat_submissions"));
  await fsMod.setDoc(ref, payload);
  return ref.id;
}

export async function fetchMySubmissions(uid) {
  const { db, fsMod } = await ensureSdk();
  const q = fsMod.query(fsMod.collection(db, "zakat_submissions"), fsMod.where("userId", "==", uid));
  const snap = await fsMod.getDocs(q);
  return snap.docs.map(normalizeSubmissionDoc).sort((a, b) => b.createdMs - a.createdMs);
}

export async function deletePendingSubmission(submissionId) {
  const { auth, db, fsMod } = await ensureSdk();
  if (!auth.currentUser) throw new Error("Sign in required");
  await fsMod.deleteDoc(fsMod.doc(db, "zakat_submissions", submissionId));
}

export async function fetchAdminSubmissions() {
  const { auth, db, fsMod } = await ensureSdk();
  if (!isZakatAdmin(auth.currentUser)) throw new Error("Admin access required");
  const snap = await fsMod.getDocs(fsMod.collection(db, "zakat_submissions"));
  const rank = { PENDING: 0, APPROVED: 1, REJECTED: 2 };
  return snap.docs
    .map(normalizeSubmissionDoc)
    .sort((a, b) => (rank[a.status] ?? 9) - (rank[b.status] ?? 9) || b.createdMs - a.createdMs);
}

export async function approveZakatSubmission(submissionId) {
  const { auth, db, fsMod } = await ensureSdk();
  const user = auth.currentUser;
  if (!isZakatAdmin(user)) throw new Error("Admin access required");

  const subRef = fsMod.doc(db, "zakat_submissions", submissionId);
  const summaryRef = fsMod.doc(db, "zakat_fund", "summary");

  await fsMod.runTransaction(db, async (tx) => {
    const subSnap = await tx.get(subRef);
    if (!subSnap.exists()) throw new Error("Submission not found");
    const subData = subSnap.data() || {};
    if ((subData.status || "PENDING") !== "PENDING") {
      throw new Error("Already reviewed");
    }
    const amountToAdd = Math.max(0, Math.round(Number(subData.amountIqd || 0)));
    const sumSnap = await tx.get(summaryRef);

    if (!sumSnap.exists()) {
      tx.set(summaryRef, {
        totalAmountIqd: amountToAdd,
        approvedCount: 1,
        updatedAt: fsMod.serverTimestamp(),
        updatedByUid: user.uid
      });
    } else {
      const sd = sumSnap.data() || {};
      const prevTotal = Number(sd.totalAmountIqd || 0);
      const prevCount = Number(sd.approvedCount || 0);
      tx.update(summaryRef, {
        totalAmountIqd: Math.min(100000000000, prevTotal + amountToAdd),
        approvedCount: prevCount + 1,
        updatedAt: fsMod.serverTimestamp(),
        updatedByUid: user.uid
      });
    }

    tx.update(subRef, {
      status: "APPROVED",
      reviewedByUid: user.uid,
      updatedAt: fsMod.serverTimestamp()
    });
  });
}

export async function rejectZakatSubmission(submissionId) {
  const { auth, db, fsMod } = await ensureSdk();
  const user = auth.currentUser;
  if (!isZakatAdmin(user)) throw new Error("Admin access required");
  await fsMod.updateDoc(fsMod.doc(db, "zakat_submissions", submissionId), {
    status: "REJECTED",
    reviewedByUid: user.uid,
    updatedAt: fsMod.serverTimestamp()
  });
}

export async function deleteAdminSubmission(submissionId) {
  const { auth, db, fsMod } = await ensureSdk();
  if (!isZakatAdmin(auth.currentUser)) throw new Error("Admin access required");
  await fsMod.deleteDoc(fsMod.doc(db, "zakat_submissions", submissionId));
}

export async function updateFundSummary({ addAmountIqd = null, exactTotalIqd = null, ramadanNote = null }) {
  const { auth, db, fsMod } = await ensureSdk();
  const user = auth.currentUser;
  if (!isZakatAdmin(user)) throw new Error("Admin access required");

  const summaryRef = fsMod.doc(db, "zakat_fund", "summary");
  const cleanNote = ramadanNote !== null && ramadanNote !== undefined ? String(ramadanNote).trim().slice(0, 500) : null;

  await fsMod.runTransaction(db, async (tx) => {
    const snap = await tx.get(summaryRef);
    const sd = snap.exists() ? snap.data() || {} : {};
    const oldTotal = Number(sd.totalAmountIqd || 0);
    const oldCount = Number(sd.approvedCount || 0);

    let nextTotal = oldTotal;
    if (exactTotalIqd !== null && Number.isFinite(Number(exactTotalIqd))) {
      nextTotal = Math.max(0, Math.min(100000000000, Math.round(Number(exactTotalIqd))));
    } else if (addAmountIqd !== null && Number.isFinite(Number(addAmountIqd))) {
      nextTotal = Math.max(0, Math.min(100000000000, oldTotal + Math.round(Number(addAmountIqd))));
    }
    const nextCount = addAmountIqd !== null && Number(addAmountIqd) > 0 ? oldCount + 1 : oldCount;

    const payload = {
      totalAmountIqd: nextTotal,
      approvedCount: nextCount,
      updatedAt: fsMod.serverTimestamp(),
      updatedByUid: user.uid
    };
    if (!snap.exists()) {
      if (cleanNote) payload.ramadanNote = cleanNote;
      tx.set(summaryRef, payload);
    } else {
      if (cleanNote !== null) payload.ramadanNote = cleanNote;
      tx.update(summaryRef, payload);
    }
  });
}
