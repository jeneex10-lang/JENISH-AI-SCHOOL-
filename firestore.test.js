const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const rulesUnitPath = require.resolve('@firebase/rules-unit-testing');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require(rulesUnitPath);
const {
  doc,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  collection,
  query,
  where,
  getDocs,
  serverTimestamp,
  Timestamp,
} = require(require.resolve('firebase/firestore', { paths: [rulesUnitPath] }));

const PROJECT_ID = 'gen-lang-client-0593629768';
const SCHOOL_ID = 'baravala_baval_pri';

let testEnv;

test.before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: '127.0.0.1',
      port: 8085,
      rules: fs.readFileSync('firestore.rules', 'utf8'),
    },
  });
});

test.after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

test.beforeEach(async () => {
  await testEnv.clearFirestore();
});

function baseStudent(uid, overrides = {}) {
  return {
    schoolId: SCHOOL_ID,
    legacyId: 101,
    name: 'Jenish',
    rollNo: 1,
    classLevel: 4,
    parentName: 'Rameshbhai',
    isPresentToday: true,
    attendanceHistoryCsv: '',
    lastAttendanceDate: '',
    createdByUid: uid,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

function baseTeacher(uid, overrides = {}) {
  return {
    schoolId: SCHOOL_ID,
    legacyId: 201,
    username: 'Ms. Patel',
    assignedClass: 4,
    createdByUid: uid,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

function baseMark(uid, overrides = {}) {
  return {
    schoolId: SCHOOL_ID,
    legacyId: 301,
    studentId: 101,
    classLevel: 4,
    examType: 'TEST',
    subject: 'Gujarati',
    marksObtained: 74,
    maxMarks: 80,
    createdByUid: uid,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

function baseNotice(uid, overrides = {}) {
  return {
    schoolId: SCHOOL_ID,
    legacyId: 401,
    title: 'Annual Sports Day',
    message: 'All students assemble at 8:00 AM.',
    authorName: 'Ms. Patel',
    authorRole: 'Teacher',
    category: 'Event',
    createdAtMillis: 1734500000000,
    dateLabel: '18 Dec 2026',
    createdByUid: uid,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

function basePhoto(uid, overrides = {}) {
  return {
    schoolId: SCHOOL_ID,
    legacyId: 501,
    title: 'Science Activity',
    caption: 'Class 4 solar model',
    photoBase64: '/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAAgGBgcGBQgHBwcJCQgKDBQNDAsLDBkSEw8UHRof',
    teacherName: 'Ms. Patel',
    dateLabel: '18 Dec, 10:30 AM',
    createdAtMillis: 1734500000000,
    createdByUid: uid,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

test('unauthenticated users are rejected for all reads, queries, and writes', async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'students', 'st_101'), baseStudent('teacher_1'));
    await setDoc(doc(db, 'notices', 'notice_1'), baseNotice('teacher_1'));
  });

  const anonDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(getDoc(doc(anonDb, 'students', 'st_101')));
  await assertFails(getDocs(query(collection(anonDb, 'students'), where('schoolId', '==', SCHOOL_ID))));
  await assertFails(getDocs(query(collection(anonDb, 'notices'), where('schoolId', '==', SCHOOL_ID))));
  await assertFails(setDoc(doc(anonDb, 'students', 'st_999'), baseStudent('anon')));
  await assertFails(setDoc(doc(anonDb, 'notices', 'n_999'), baseNotice('anon')));
});

test('unfiltered collection queries are rejected and schoolId-scoped queries succeed across devices', async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'students', 'st_101'), baseStudent('teacher_uid'));
    await setDoc(doc(db, 'notices', 'n_1'), baseNotice('teacher_uid'));
    await setDoc(doc(db, 'shared_photos', 'p_1'), basePhoto('teacher_uid'));
  });

  const phoneB = testEnv.authenticatedContext('student_phone_b_uid', {
    email: 'student@gmail.com',
    email_verified: true,
  }).firestore();

  // Unfiltered list queries MUST fail
  await assertFails(getDocs(collection(phoneB, 'students')));
  await assertFails(getDocs(collection(phoneB, 'notices')));
  await assertFails(getDocs(collection(phoneB, 'shared_photos')));

  // Scoped schoolId queries MUST succeed on second device
  const studentsSnap = await assertSucceeds(
    getDocs(query(collection(phoneB, 'students'), where('schoolId', '==', SCHOOL_ID))),
  );
  assert.equal(studentsSnap.size, 1);

  const noticesSnap = await assertSucceeds(
    getDocs(query(collection(phoneB, 'notices'), where('schoolId', '==', SCHOOL_ID))),
  );
  assert.equal(noticesSnap.size, 1);

  const photosSnap = await assertSucceeds(
    getDocs(query(collection(phoneB, 'shared_photos'), where('schoolId', '==', SCHOOL_ID))),
  );
  assert.equal(photosSnap.size, 1);
});

test('cross-device first-time student password setup works once and blocks subsequent hijack attempts', async () => {
  const teacherDb = testEnv.authenticatedContext('teacher_uid').firestore();
  await assertSucceeds(setDoc(doc(teacherDb, 'students', 'st_jenish'), baseStudent('teacher_uid')));

  // Phone B signs in as Jenish and sets custom password for the first time
  const jenishPhoneB = testEnv.authenticatedContext('jenish_uid').firestore();
  await assertSucceeds(
    updateDoc(doc(jenishPhoneB, 'students', 'st_jenish'), {
      customPassword: 'mySecretPassword',
      claimedByUid: 'jenish_uid',
      updatedAt: serverTimestamp(),
    }),
  );

  // Attacker on another UID tries to overwrite Jenish's custom password -> MUST FAIL
  const attackerDb = testEnv.authenticatedContext('attacker_uid').firestore();
  await assertFails(
    updateDoc(doc(attackerDb, 'students', 'st_jenish'), {
      customPassword: 'hackedPassword',
      claimedByUid: 'attacker_uid',
      updatedAt: serverTimestamp(),
    }),
  );

  // Attacker tries to delete Jenish -> MUST FAIL
  await assertFails(deleteDoc(doc(attackerDb, 'students', 'st_jenish')));
});

test('claimed teacher session authorizes attendance and mark updates across devices, and blocks forgery', async () => {
  const adminDb = testEnv
    .authenticatedContext('admin_uid', {
      email: 'padayajenish@gmail.com',
      email_verified: true,
    })
    .firestore();

  // Admin creates teacher & student & mark
  await assertSucceeds(setDoc(doc(adminDb, 'teachers', 't_patel'), baseTeacher('admin_uid')));
  await assertSucceeds(setDoc(doc(adminDb, 'students', 'st_101'), baseStudent('admin_uid')));
  await assertSucceeds(setDoc(doc(adminDb, 'marks', 'm_101_test_guj'), baseMark('admin_uid')));

  // Attacker tries to forge teacher_sessions before claiming teacher -> MUST FAIL
  const attackerDb = testEnv.authenticatedContext('attacker_uid').firestore();
  await assertFails(
    setDoc(doc(attackerDb, 'teacher_sessions', 'attacker_uid'), {
      schoolId: SCHOOL_ID,
      teacherDocId: 't_patel',
      updatedAt: serverTimestamp(),
    }),
  );

  // Teacher claims t_patel and binds teacher_sessions
  const teacherDb = testEnv.authenticatedContext('teacher_b_uid').firestore();
  await assertSucceeds(
    updateDoc(doc(teacherDb, 'teachers', 't_patel'), {
      customPassword: 'teacherPass99',
      claimedByUid: 'teacher_b_uid',
      updatedAt: serverTimestamp(),
    }),
  );
  await assertSucceeds(
    setDoc(doc(teacherDb, 'teacher_sessions', 'teacher_b_uid'), {
      schoolId: SCHOOL_ID,
      teacherDocId: 't_patel',
      updatedAt: serverTimestamp(),
    }),
  );

  // Claimed teacher can update attendance & marks created by Admin
  await assertSucceeds(
    updateDoc(doc(teacherDb, 'students', 'st_101'), {
      isPresentToday: false,
      attendanceHistoryCsv: '18 Dec:A',
      lastAttendanceDate: '18 Dec 2026',
      updatedAt: serverTimestamp(),
    }),
  );
  await assertSucceeds(
    updateDoc(doc(teacherDb, 'marks', 'm_101_test_guj'), {
      marksObtained: 78,
      maxMarks: 80,
      updatedAt: serverTimestamp(),
    }),
  );

  // Attacker still cannot modify student marks or attendance
  await assertFails(
    updateDoc(doc(attackerDb, 'marks', 'm_101_test_guj'), {
      marksObtained: 80,
      maxMarks: 80,
      updatedAt: serverTimestamp(),
    }),
  );
});

test('validation rejects ghost fields, oversized strings, future timestamps, and immutable updates', async () => {
  const teacherDb = testEnv.authenticatedContext('teacher_uid').firestore();

  // Ghost field rejected
  await assertFails(
    setDoc(doc(teacherDb, 'students', 'st_ghost'), {
      ...baseStudent('teacher_uid'),
      extraHackerField: true,
    }),
  );

  // Oversized name rejected (> 100 chars)
  await assertFails(
    setDoc(
      doc(teacherDb, 'students', 'st_long'),
      baseStudent('teacher_uid', { name: 'A'.repeat(120) }),
    ),
  );

  // Future client-forged timestamp rejected
  const futureDate = new Date(Date.now() + 24 * 60 * 60 * 1000);
  await assertFails(
    setDoc(
      doc(teacherDb, 'notices', 'n_future'),
      baseNotice('teacher_uid', { updatedAt: Timestamp.fromDate(futureDate) }),
    ),
  );

  // Valid notice & photo succeed, and updates to immutable logs/notices/photos fail
  await assertSucceeds(setDoc(doc(teacherDb, 'notices', 'n_valid'), baseNotice('teacher_uid')));
  await assertSucceeds(setDoc(doc(teacherDb, 'shared_photos', 'p_valid'), basePhoto('teacher_uid')));
  await assertFails(
    updateDoc(doc(teacherDb, 'notices', 'n_valid'), { title: 'Edited', updatedAt: serverTimestamp() }),
  );
  await assertFails(
    updateDoc(doc(teacherDb, 'shared_photos', 'p_valid'), { title: 'Edited', updatedAt: serverTimestamp() }),
  );
});

test('jenish_ai_calls enforces auth, schoolId scoping, ownership updates, and schema validation', async () => {
  const baseCall = (uid, overrides = {}) => ({
    schoolId: SCHOOL_ID,
    contactName: 'Rameshbhai Patel',
    phoneNumber: '9876543210',
    topic: 'Tomorrow parent meeting at 9 AM',
    language: 'Gujarati',
    aiScript: 'Namaste Rameshbhai, kaale savare 9 vage meeting che.',
    status: 'QUEUED',
    replyText: '',
    aiSummary: '',
    sentiment: 'Pending',
    transcript: '',
    createdAtMillis: 1734500000000,
    createdByUid: uid,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  });

  const anonDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(setDoc(doc(anonDb, 'jenish_ai_calls', 'c_1'), baseCall('anon')));

  const ownerDb = testEnv.authenticatedContext('teacher_owner_uid').firestore();
  await assertSucceeds(setDoc(doc(ownerDb, 'jenish_ai_calls', 'c_1'), baseCall('teacher_owner_uid')));

  // Invalid status rejected
  await assertFails(
    setDoc(
      doc(ownerDb, 'jenish_ai_calls', 'c_bad'),
      baseCall('teacher_owner_uid', { status: 'INVALID_STATUS' }),
    ),
  );

  // Ghost field rejected
  await assertFails(
    setDoc(
      doc(ownerDb, 'jenish_ai_calls', 'c_ghost'),
      { ...baseCall('teacher_owner_uid'), extraField: true },
    ),
  );

  // Other signed-in user can read scoped school calls but cannot edit or delete someone else's call
  const otherDb = testEnv.authenticatedContext('other_uid').firestore();
  await assertFails(getDocs(collection(otherDb, 'jenish_ai_calls')));
  const scopedSnap = await assertSucceeds(
    getDocs(query(collection(otherDb, 'jenish_ai_calls'), where('schoolId', '==', SCHOOL_ID))),
  );
  assert.equal(scopedSnap.size, 1);
  await assertFails(
    updateDoc(doc(otherDb, 'jenish_ai_calls', 'c_1'), {
      status: 'COMPLETED',
      updatedAt: serverTimestamp(),
    }),
  );
  await assertFails(deleteDoc(doc(otherDb, 'jenish_ai_calls', 'c_1')));

  // Owner can save reply and summary
  await assertSucceeds(
    updateDoc(doc(ownerDb, 'jenish_ai_calls', 'c_1'), {
      status: 'COMPLETED',
      replyText: 'Haa, hu savare 9 vage aavish.',
      aiSummary: 'Confirmed attendance for 9 AM meeting.',
      sentiment: 'Positive',
      updatedAt: serverTimestamp(),
    }),
  );
  await assertSucceeds(deleteDoc(doc(ownerDb, 'jenish_ai_calls', 'c_1')));
});
