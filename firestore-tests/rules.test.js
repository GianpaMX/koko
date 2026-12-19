// Tests for ../firestore.rules, run against the Firestore emulator by `npm test` (needs Java 21).
// The writes here are the batches the Firestore*Repository classes in :data send.
import assert from 'node:assert/strict';
import { after, before, beforeEach, test } from 'node:test';
import { readFileSync } from 'node:fs';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import {
  Timestamp,
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  limit,
  orderBy,
  query,
  serverTimestamp,
  setDoc,
  setLogLevel,
  updateDoc,
  where,
  writeBatch,
} from 'firebase/firestore';

const TOKEN = 'a-token-of-twenty-chars';
let env;

before(async () => {
  setLogLevel('error');
  env = await initializeTestEnvironment({
    projectId: 'demo-koko',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
});
after(() => env.cleanup());

/** Group g, owned by "owner" (Ana), with "member" (Luis) in it and "new" who joined but hasn't said who they are. */
beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(doc(db, 'groups/g'), { name: 'Oaxaca', ownerUid: 'owner', inviteToken: TOKEN, participantIds: ['ana', 'luis'] });
    await setDoc(doc(db, 'groups/g/members/owner'), { invite: TOKEN, participantId: 'ana', joinedAt: 1 });
    await setDoc(doc(db, 'groups/g/members/member'), { invite: TOKEN, participantId: 'luis', joinedAt: 2 });
    await setDoc(doc(db, 'groups/g/members/new'), { invite: TOKEN, participantId: '', joinedAt: 3 });
    await setDoc(doc(db, 'groups/g/expenses/dinner'), { groupId: 'g', name: 'Dinner' });
    await setDoc(doc(db, 'groups/g/settlements/s1'), { groupId: 'g', amount: 100 });
    await setDoc(doc(db, 'groups/g/activity/old'), { uid: 'owner', type: 'GroupCreated', at: 1, recordedAt: Timestamp.now() });
  });
});

const as = (uid) => env.authenticatedContext(uid).firestore();

const entry = (uid, fields = {}) => ({ uid, type: 'ExpenseAdded', at: Date.now(), recordedAt: serverTimestamp(), ...fields });

/** Commits what [fill] puts in a batch along with a history [entry]. */
function commit(db, data, fill = () => {}, id = 'e1') {
  const batch = writeBatch(db);
  fill(batch);
  batch.set(doc(db, `groups/g/activity/${id}`), data);
  return batch.commit();
}

test('creating a group records it in the same batch', async () => {
  const db = as('creator');
  const batch = writeBatch(db);
  batch.set(doc(db, 'groups/h'), { name: 'Flat', ownerUid: 'creator', inviteToken: TOKEN, participantIds: ['p'] });
  for (let i = 0; i < 30; i++) batch.set(doc(db, `groups/h/participants/p${i}`), { name: 'Eva', color: 'Pink' });
  batch.set(doc(db, 'groups/h/members/creator'), { invite: TOKEN, participantId: 'p', joinedAt: 1 });
  batch.set(doc(db, 'groups/h/activity/e'), entry('creator', { type: 'GroupCreated', participantId: 'p', name: 'Flat' }));
  await assertSucceeds(batch.commit());
});

test('every change a member makes can be recorded with it', async () => {
  const db = as('member');
  const expense = doc(db, 'groups/g/expenses/taxi');
  const mine = (type, fields) => entry('member', { participantId: 'luis', type, ...fields });
  await assertSucceeds(
    commit(db, mine('ExpenseAdded', { expenseId: 'taxi', name: 'Taxi', amount: 100, currency: 'MXN' }), (batch) =>
      batch.set(expense, { groupId: 'g', name: 'Taxi' }), '1'),
  );
  await assertSucceeds(
    commit(db, mine('ExpenseChanged', { expenseId: 'taxi', name: 'Cab', changes: [{ kind: 'Name', from: 'Taxi', to: 'Cab' }] }), (batch) =>
      batch.set(expense, { groupId: 'g', name: 'Cab' }), '2'),
  );
  await assertSucceeds(commit(db, mine('ExpenseDeleted', { expenseId: 'taxi' }), (batch) => batch.delete(expense), '3'));
  await assertSucceeds(
    commit(db, mine('PaymentRecorded', { amount: 5, currency: 'MXN', from: 'Luis', to: 'Ana' }), (batch) =>
      batch.set(doc(db, 'groups/g/settlements/s2'), { groupId: 'g', amount: 5 }), '4'),
  );
  await assertSucceeds(commit(db, mine('PaymentUndone'), (batch) => batch.delete(doc(db, 'groups/g/settlements/s2')), '5'));
  await assertSucceeds(commit(db, mine('GroupChanged'), (batch) => batch.update(doc(db, 'groups/g'), { name: 'Puebla' }), '6'));
});

test('joining is recorded with the membership, then who they are', async () => {
  const db = as('joiner');
  const membership = doc(db, 'groups/g/members/joiner');
  const join = (invite) =>
    commit(db, entry('joiner', { type: 'Joined' }), (batch) => batch.set(membership, { invite, participantId: '', joinedAt: 1 }));
  await assertFails(join('not-the-right-token-at-all'));
  await assertSucceeds(join(TOKEN));
  // In the batch that says it, the entry already goes by the new person.
  await assertSucceeds(
    commit(db, entry('joiner', { type: 'IdentityChanged', participantId: 'luis' }), (batch) =>
      batch.update(membership, { participantId: 'luis' }), 'e2'),
  );
});

test('leaving is recorded by who they were', async () => {
  const db = as('member');
  const leave = (participantId) =>
    commit(db, entry('member', { type: 'Left', participantId }), (batch) => batch.delete(doc(db, 'groups/g/members/member')));
  await assertFails(leave('ana'));
  await assertSucceeds(leave('luis'));
  // Out now: no more entries, and no more history to read.
  await assertFails(commit(db, entry('member'), undefined, 'e2'));
  await assertFails(getDocs(collection(db, 'groups/g/activity')));
});

test('the owner records removing someone and resetting the link', async () => {
  const db = as('owner');
  await assertSucceeds(
    commit(db, entry('owner', { type: 'MemberRemoved', participantId: 'ana', name: 'Luis' }), (batch) =>
      batch.delete(doc(db, 'groups/g/members/member'))),
  );
  await assertSucceeds(
    commit(db, entry('owner', { type: 'LinkReset', participantId: 'ana' }), (batch) =>
      batch.update(doc(db, 'groups/g'), { inviteToken: 'another-token-of-twenty' }), 'e2'),
  );
});

test('nobody signs as someone else', async () => {
  await assertFails(commit(as('member'), entry('owner')));
  await assertFails(commit(as('member'), entry('member', { participantId: 'ana' })));
  await assertFails(commit(as('new'), entry('new', { participantId: 'ana' })));
  // Not saying who is fine: the account is still theirs.
  await assertSucceeds(commit(as('new'), entry('new')));
  await assertSucceeds(commit(as('member'), entry('member'), undefined, 'e2'));
});

test('the time recorded is the server’s', async () => {
  const db = as('member');
  await assertFails(commit(db, entry('member', { recordedAt: Timestamp.fromMillis(0) })));
  await assertFails(commit(db, entry('member', { recordedAt: null })));
  const { recordedAt, ...without } = entry('member');
  await assertFails(commit(db, without));
});

test('only takes the fields it knows', async () => {
  await assertFails(commit(as('member'), entry('member', { note: 'hi' })));
  await assertFails(commit(as('member'), entry('member', { at: 'yesterday' })));
});

test('nobody changes or deletes an entry, the owner included', async () => {
  for (const uid of ['owner', 'member']) {
    const old = doc(as(uid), 'groups/g/activity/old');
    await assertFails(updateDoc(old, { type: 'Joined' }));
    await assertFails(deleteDoc(old));
    await assertFails(setDoc(old, entry(uid)));
  }
});

test('a rejected entry takes the change down with it', async () => {
  const db = as('member');
  await assertFails(commit(db, entry('owner'), (batch) => batch.delete(doc(db, 'groups/g/expenses/dinner'))));
  await assertSucceeds(getDoc(doc(db, 'groups/g/expenses/dinner')).then((found) => found.exists() || Promise.reject(new Error('gone'))));
});

test('members read the history, nobody else does', async () => {
  const latest = (db) => getDocs(query(collection(db, 'groups/g/activity'), orderBy('recordedAt', 'desc'), limit(50)));
  const ofExpense = (db) => getDocs(query(collection(db, 'groups/g/activity'), where('expenseId', '==', 'dinner')));
  await assertSucceeds(latest(as('member')));
  await assertSucceeds(ofExpense(as('member')));
  await assertFails(latest(as('outsider')));
  await assertFails(latest(env.unauthenticatedContext().firestore()));
  await assertFails(commit(as('outsider'), entry('outsider')));
});

test('apps from before the history still work', async () => {
  const db = as('member');
  await assertSucceeds(setDoc(doc(db, 'groups/g/expenses/taxi'), { groupId: 'g', name: 'Taxi' }));
  await assertSucceeds(deleteDoc(doc(db, 'groups/g/settlements/s1')));
  await assertSucceeds(updateDoc(doc(db, 'groups/g/members/member'), { participantId: 'ana' }));
  await assertSucceeds(deleteDoc(doc(db, 'groups/g/members/member')));
});

test('anyone can check whether they are still a member, and nothing else', async () => {
  const outsider = as('outsider');
  const own = await assertSucceeds(getDoc(doc(outsider, 'groups/g/members/outsider')));
  assert.equal(own.exists(), false);
  await assertSucceeds(getDoc(doc(outsider, 'groups/nowhere/members/outsider')));
  await assertFails(getDoc(doc(outsider, 'groups/g/members/owner')));
  await assertFails(getDocs(collection(outsider, 'groups/g/members')));
  await assertFails(getDoc(doc(outsider, 'groups/g')));

  const member = await assertSucceeds(getDoc(doc(as('member'), 'groups/g/members/member')));
  assert.equal(member.exists(), true);
  await assertFails(getDoc(doc(env.unauthenticatedContext().firestore(), 'groups/g/members/member')));
});
