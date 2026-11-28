const { describe, it, before, after, beforeEach } = require('node:test');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'ai-studio-rules-test';
const DATABASE_ID = 'ai-studio-android-saniyain-2e45492b-742a-408f-9939-e9ce6629bf76';
const ADMIN_UID = 'principal-admin-uid';
const ADMIN_EMAIL = 'vikasmauraji15@gmail.com';
const STAFF_A_UID = 'staff-a-auth-uid';
const STAFF_B_UID = 'staff-b-auth-uid';
const UNKNOWN_UID = 'unknown-google-user-uid';

function nowTs() {
  return new Date(Date.now() - 1000);
}

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync('firestore.rules', 'utf8'),
      host: '127.0.0.1',
      port: 8085,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

function dbFor(ctx) {
  return ctx.firestore({ databaseId: DATABASE_ID });
}

function adminDb() {
  return dbFor(
    testEnv.authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
  );
}

describe('School Portal Firestore Rules', () => {
  it('Unauthenticated & unknown Google accounts: denied all reads and writes', async () => {
    const anonDb = dbFor(testEnv.unauthenticatedContext());
    const unknownDb = dbFor(
      testEnv.authenticatedContext(UNKNOWN_UID, {
        email: 'outsider@gmail.com',
        email_verified: true,
      })
    );
    const unverifiedAdminDb = dbFor(
      testEnv.authenticatedContext(ADMIN_UID, {
        email: ADMIN_EMAIL,
        email_verified: false,
      })
    );

    const ts = nowTs();
    const profilePayload = {
      userId: UNKNOWN_UID,
      displayName: 'Unauthorized User',
      email: 'outsider@gmail.com',
      activeRole: 'ADMIN',
      activeStaffId: '',
      activeParentMobile: '',
      demoSeeded: false,
      academicSession: '2026-27',
      twoFactorEnabled: false,
      createdAt: ts,
      updatedAt: ts,
    };

    await assertFails(anonDb.collection('users').doc(ADMIN_UID).get());
    await assertFails(unknownDb.collection('users').doc(UNKNOWN_UID).set(profilePayload));
    await assertFails(unknownDb.collection('users').doc(ADMIN_UID).collection('students').get());
    await assertFails(unverifiedAdminDb.collection('users').doc(ADMIN_UID).set({ ...profilePayload, userId: ADMIN_UID, email: ADMIN_EMAIL }));
  });

  it('Authorized Admin: profile, bilingual QUOTE CMS, students, staff activation/password reset, and salary slip editing succeed', async () => {
    const db = adminDb();
    const ts = nowTs();

    // Bilingual Homepage Quote in Public Content
    const quoteRef = db.collection('users').doc(ADMIN_UID).collection('public_content').doc('pub_homepage_quote');
    await assertSucceeds(
      quoteRef.set({
        userId: ADMIN_UID,
        contentType: 'QUOTE',
        title: 'Education is the most powerful weapon which you can use to change the world.',
        subtitle: '— Nelson Mandela',
        description: 'शिक्षा सबसे शक्तिशाली हथियार है।',
        meta: '— नेल्सन मंडेला',
        imageKey: '',
        displayOrder: 0,
        demoData: false,
        createdAt: ts,
        updatedAt: ts,
      })
    );
    await assertSucceeds(quoteRef.update({ title: 'Updated Quote', updatedAt: nowTs() }));

    // Staff record with My Profile fields + deactivation + password reset
    const staffRef = db.collection('users').doc(ADMIN_UID).collection('staff').doc('stf_01');
    await assertSucceeds(
      staffRef.set({
        userId: ADMIN_UID,
        staffCode: 'SIC-T01',
        name: 'Rakesh Mishra',
        mobile: '9811001101',
        email: 'rakesh@schoolportal.edu.in',
        address: 'Civil Lines',
        photoUri: '',
        joiningDate: '2022-04-01',
        lastLoginAt: '2026-11-28 09:15',
        designation: 'PGT Mathematics',
        subject: 'Mathematics',
        assignedClasses: ['Class 10', 'Class 12'],
        permAttendance: true,
        permNotices: true,
        permStudents: true,
        permResults: true,
        permFees: true,
        permCompleteClassData: true,
        monthlySalary: 45000,
        leaveBalanceCasual: 12,
        leaveBalanceSick: 8,
        leaveBalanceEarned: 10,
        linkedAuthUid: STAFF_A_UID,
        passwordHash: 'a'.repeat(64),
        passwordSalt: 'b'.repeat(32),
        active: true,
        demoData: false,
        createdAt: ts,
        updatedAt: ts,
      })
    );
    await assertSucceeds(staffRef.update({ active: false, updatedAt: nowTs() }));
    await assertSucceeds(staffRef.update({ active: true, passwordHash: 'c'.repeat(64), updatedAt: nowTs() }));

    // Salary slip create + Admin edit (basicPay, allowance, deduction, netPay, paidDate, status)
    const slipRef = db.collection('users').doc(ADMIN_UID).collection('salary_slips').doc('sal_2026_11_stf_01');
    await assertSucceeds(
      slipRef.set({
        userId: ADMIN_UID,
        staffId: 'stf_01',
        staffName: 'Rakesh Mishra',
        monthKey: '2026-11',
        basicPay: 45000,
        allowance: 3500,
        deduction: 1200,
        netPay: 47300,
        paidDate: '2026-11-30',
        status: 'PAID',
        demoData: false,
        createdAt: ts,
        updatedAt: ts,
      })
    );
    await assertSucceeds(
      slipRef.update({ basicPay: 46000, netPay: 48300, paidDate: '2026-11-29', updatedAt: nowTs() })
    );
  });

  it('Server-side Staff self-isolation: Staff A can read own salary, leave, documents, attendance & notifications, NEVER Staff B, and deactivated staff is blocked', async () => {
    const db = adminDb();
    const ts = nowTs();

    const makeStaff = (id, code, name, authUid, active) => ({
      userId: ADMIN_UID,
      staffCode: code,
      name,
      mobile: '9811001101',
      email: `${id}@schoolportal.edu.in`,
      address: 'Prayagraj',
      photoUri: '',
      joiningDate: '2023-04-01',
      lastLoginAt: '',
      designation: 'Teacher',
      subject: 'Science',
      assignedClasses: ['Class 10'],
      permAttendance: true,
      permNotices: true,
      permStudents: true,
      permResults: true,
      permFees: false,
      permCompleteClassData: false,
      monthlySalary: 40000,
      leaveBalanceCasual: 12,
      leaveBalanceSick: 8,
      leaveBalanceEarned: 10,
      linkedAuthUid: authUid,
      passwordHash: 'a'.repeat(64),
      passwordSalt: 'b'.repeat(32),
      active,
      demoData: false,
      createdAt: ts,
      updatedAt: ts,
    });

    await assertSucceeds(db.collection('users').doc(ADMIN_UID).collection('staff').doc('stf_a').set(makeStaff('stf_a', 'SIC-T01', 'Teacher A', STAFF_A_UID, true)));
    await assertSucceeds(db.collection('users').doc(ADMIN_UID).collection('staff').doc('stf_b').set(makeStaff('stf_b', 'SIC-T02', 'Teacher B', STAFF_B_UID, true)));

    // Seed salary slips, leaves, documents, staff attendance, notifications for both A and B
    await assertSucceeds(
      db.collection('users').doc(ADMIN_UID).collection('salary_slips').doc('slip_a').set({
        userId: ADMIN_UID, staffId: 'stf_a', staffName: 'Teacher A', monthKey: '2026-11',
        basicPay: 40000, allowance: 2000, deduction: 1000, netPay: 41000, paidDate: '2026-11-30',
        status: 'PAID', demoData: false, createdAt: ts, updatedAt: ts,
      })
    );
    await assertSucceeds(
      db.collection('users').doc(ADMIN_UID).collection('salary_slips').doc('slip_b').set({
        userId: ADMIN_UID, staffId: 'stf_b', staffName: 'Teacher B', monthKey: '2026-11',
        basicPay: 42000, allowance: 2000, deduction: 1000, netPay: 43000, paidDate: '2026-11-30',
        status: 'PAID', demoData: false, createdAt: ts, updatedAt: ts,
      })
    );

    await assertSucceeds(
      db.collection('users').doc(ADMIN_UID).collection('staff_documents').doc('doc_a').set({
        userId: ADMIN_UID, staffId: 'stf_a', staffName: 'Teacher A', docType: 'APPOINTMENT_LETTER',
        title: 'Appointment Letter', fileUri: '', issuedDate: '2023-04-01', uploadedBy: 'Admin',
        demoData: false, createdAt: ts, updatedAt: ts,
      })
    );
    await assertSucceeds(
      db.collection('users').doc(ADMIN_UID).collection('staff_documents').doc('doc_b').set({
        userId: ADMIN_UID, staffId: 'stf_b', staffName: 'Teacher B', docType: 'ID_CARD',
        title: 'Staff ID Card', fileUri: '', issuedDate: '2023-04-01', uploadedBy: 'Admin',
        demoData: false, createdAt: ts, updatedAt: ts,
      })
    );

    await assertSucceeds(
      db.collection('users').doc(ADMIN_UID).collection('leave_requests').doc('lv_a').set({
        userId: ADMIN_UID, requesterId: 'stf_a', requesterName: 'Teacher A', requesterRole: 'STAFF',
        leaveType: 'CASUAL', daysCount: 1, fromDate: '2026-12-01', toDate: '2026-12-01',
        reason: 'Personal', status: 'PENDING', demoData: false, createdAt: ts, updatedAt: ts,
      })
    );
    await assertSucceeds(
      db.collection('users').doc(ADMIN_UID).collection('leave_requests').doc('lv_b').set({
        userId: ADMIN_UID, requesterId: 'stf_b', requesterName: 'Teacher B', requesterRole: 'STAFF',
        leaveType: 'SICK', daysCount: 2, fromDate: '2026-12-02', toDate: '2026-12-03',
        reason: 'Fever', status: 'PENDING', demoData: false, createdAt: ts, updatedAt: ts,
      })
    );

    await assertSucceeds(
      db.collection('users').doc(ADMIN_UID).collection('staff_attendance').doc('sa_a').set({
        userId: ADMIN_UID, staffId: 'stf_a', staffName: 'Teacher A', dateStr: '2026-11-28',
        monthKey: '2026-11', status: 'PRESENT', markedBy: 'Admin', demoData: false, createdAt: ts, updatedAt: ts,
      })
    );
    await assertSucceeds(
      db.collection('users').doc(ADMIN_UID).collection('staff_notifications').doc('sn_a').set({
        userId: ADMIN_UID, staffId: 'stf_a', category: 'SALARY', title: 'Nov Salary Paid',
        message: 'Your November salary slip is available.', read: false, demoData: false, createdAt: ts,
      })
    );

    const staffADb = dbFor(testEnv.authenticatedContext(STAFF_A_UID, { email: 'teachera@school.in', email_verified: true }));

    // Staff A CAN read own profile, salary slip, document, leave, attendance, notification
    await assertSucceeds(staffADb.collection('users').doc(ADMIN_UID).collection('staff').doc('stf_a').get());
    await assertSucceeds(staffADb.collection('users').doc(ADMIN_UID).collection('salary_slips').doc('slip_a').get());
    await assertSucceeds(staffADb.collection('users').doc(ADMIN_UID).collection('staff_documents').doc('doc_a').get());
    await assertSucceeds(staffADb.collection('users').doc(ADMIN_UID).collection('leave_requests').doc('lv_a').get());
    await assertSucceeds(staffADb.collection('users').doc(ADMIN_UID).collection('staff_attendance').doc('sa_a').get());
    await assertSucceeds(staffADb.collection('users').doc(ADMIN_UID).collection('staff_notifications').doc('sn_a').get());

    // Staff A CAN edit ONLY own mobile/address/photo, NOT monthlySalary or permissions!
    await assertSucceeds(staffADb.collection('users').doc(ADMIN_UID).collection('staff').doc('stf_a').update({ mobile: '9999988888', address: 'New Address', updatedAt: nowTs() }));
    await assertFails(staffADb.collection('users').doc(ADMIN_UID).collection('staff').doc('stf_a').update({ monthlySalary: 99999, updatedAt: nowTs() }));
    await assertFails(staffADb.collection('users').doc(ADMIN_UID).collection('staff').doc('stf_a').update({ permFees: true, updatedAt: nowTs() }));

    // Staff A CAN mark own notification read, CANNOT modify salary slip or approve own leave
    await assertSucceeds(staffADb.collection('users').doc(ADMIN_UID).collection('staff_notifications').doc('sn_a').update({ read: true }));
    await assertFails(staffADb.collection('users').doc(ADMIN_UID).collection('salary_slips').doc('slip_a').update({ netPay: 99999, updatedAt: nowTs() }));
    await assertFails(staffADb.collection('users').doc(ADMIN_UID).collection('leave_requests').doc('lv_a').update({ status: 'APPROVED', updatedAt: nowTs() }));

    // Staff A is STRICTLY DENIED reading Staff B's profile, salary slip, document, or leave!
    await assertFails(staffADb.collection('users').doc(ADMIN_UID).collection('staff').doc('stf_b').get());
    await assertFails(staffADb.collection('users').doc(ADMIN_UID).collection('salary_slips').doc('slip_b').get());
    await assertFails(staffADb.collection('users').doc(ADMIN_UID).collection('staff_documents').doc('doc_b').get());
    await assertFails(staffADb.collection('users').doc(ADMIN_UID).collection('leave_requests').doc('lv_b').get());

    // Admin deactivates Staff A -> Staff A is IMMEDIATELY blocked from reading own salary/docs/leaves!
    await assertSucceeds(db.collection('users').doc(ADMIN_UID).collection('staff').doc('stf_a').update({ active: false, updatedAt: nowTs() }));
    await assertFails(staffADb.collection('users').doc(ADMIN_UID).collection('staff').doc('stf_a').get());
    await assertFails(staffADb.collection('users').doc(ADMIN_UID).collection('salary_slips').doc('slip_a').get());
    await assertFails(staffADb.collection('users').doc(ADMIN_UID).collection('staff_documents').doc('doc_a').get());
    await assertFails(staffADb.collection('users').doc(ADMIN_UID).collection('leave_requests').doc('lv_a').get());
  });

  it('Audit logs remain append-only and admissions terminal state remains locked', async () => {
    const db = adminDb();
    const ts = nowTs();

    const logRef = db.collection('users').doc(ADMIN_UID).collection('audit_logs').doc('log_admin_1');
    await assertSucceeds(
      logRef.set({
        userId: ADMIN_UID,
        actorName: 'Principal Admin',
        actorRole: 'ADMIN',
        action: 'ADMIN_REVERSE_FEE',
        targetEntity: 'fee_records/fee_01',
        details: 'Reversed fee payment entry',
        demoData: false,
        createdAt: ts,
      })
    );
    await assertFails(logRef.update({ details: 'Tampered' }));
    await assertFails(logRef.delete());

    const admRef = db.collection('users').doc(ADMIN_UID).collection('admissions').doc('adm_01');
    await assertSucceeds(
      admRef.set({
        userId: ADMIN_UID,
        applicantName: 'Shubham',
        applyingClass: 'Class 9',
        parentName: 'Mahesh',
        parentMobile: '9899112233',
        previousSchool: 'St. Xavier',
        documentLabel: 'tc.pdf',
        status: 'CONVERTED',
        demoData: false,
        createdAt: ts,
        updatedAt: ts,
      })
    );
    await assertFails(admRef.update({ status: 'PENDING', updatedAt: nowTs() }));
  });
});
