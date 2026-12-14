// Pruebas de las reglas de Firestore con el emulador local:  npm test  (desde firebase/)
import { test, before, after, beforeEach } from 'node:test';
import { readFileSync } from 'node:fs';
import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import { doc, setDoc, getDoc, deleteDoc, updateDoc, collection, getDocs, query, where, serverTimestamp, writeBatch } from 'firebase/firestore';

let env;
before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-fitrank',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8'), host: '127.0.0.1', port: 8080 },
  });
});
after(async () => { await env.cleanup(); });
beforeEach(async () => { await env.clearFirestore(); });

const db = (uid) => env.authenticatedContext(uid).firestore();
const card = (code, extra = {}) => ({
  nickname: 'Nico', level: 15, rank: 'ORO', totalXp: 26000, weekId: 202651, weekXp: 420, streak: 3,
  title: 'El Imparable', code, updatedAt: serverTimestamp(), ...extra,
});
async function join(uid, code) {
  await assertSucceeds(setDoc(doc(db(uid), 'codes', code), { uid }));
  await assertSucceeds(setDoc(doc(db(uid), 'players', uid), card(code)));
}

test('un jugador se une con su código y su ficha', async () => {
  await join('ana', 'ABC234');
  await assertSucceeds(getDoc(doc(db('beto'), 'players', 'ana')));
  await assertSucceeds(getDoc(doc(db('beto'), 'codes', 'ABC234')));
});

test('sin sesión no se puede leer nada', async () => {
  await join('ana', 'ABC234');
  const anon = env.unauthenticatedContext().firestore();
  await assertFails(getDoc(doc(anon, 'players', 'ana')));
  await assertFails(getDoc(doc(anon, 'codes', 'ABC234')));
});

test('no se puede listar a todos los jugadores ni los códigos', async () => {
  await join('ana', 'ABC234');
  await assertFails(getDocs(collection(db('beto'), 'players')));
  await assertFails(getDocs(collection(db('beto'), 'codes')));
});

test('un código no se puede robar, reutilizar ni tener formato inválido', async () => {
  await join('ana', 'ABC234');
  await assertFails(setDoc(doc(db('beto'), 'codes', 'ABC234'), { uid: 'beto' }));       // ya es de ana
  await assertFails(setDoc(doc(db('beto'), 'codes', 'XYZ999'), { uid: 'ana' }));        // a nombre de otro
  await assertFails(setDoc(doc(db('beto'), 'codes', 'ABCO01'), { uid: 'beto' }));       // O, 0 y 1 no valen
  await assertFails(setDoc(doc(db('beto'), 'codes', 'abc234'), { uid: 'beto' }));
  await assertFails(deleteDoc(doc(db('beto'), 'codes', 'ABC234')));
});

test('solo el dueño edita su ficha, con un código suyo', async () => {
  await join('ana', 'ABC234');
  await assertFails(setDoc(doc(db('beto'), 'players', 'ana'), card('ABC234')));
  await assertFails(setDoc(doc(db('beto'), 'players', 'beto'), card('ABC234')));        // código de ana
  await assertFails(deleteDoc(doc(db('beto'), 'players', 'ana')));
  await assertSucceeds(setDoc(doc(db('ana'), 'players', 'ana'), card('ABC234', { weekXp: 500 })));
});

test('se rechazan valores imposibles o campos extra', async () => {
  await assertSucceeds(setDoc(doc(db('ana'), 'codes', 'ABC234'), { uid: 'ana' }));
  const bad = [
    { weekXp: 999999 }, { weekXp: -1 }, { totalXp: -5 }, { level: 0 }, { rank: 'DIOS' },
    { nickname: 'x' }, { nickname: 'a'.repeat(21) }, { streak: 5000 }, { weekXp: '100' },
    { updatedAt: new Date(0) }, { admin: true },
  ];
  for (const b of bad) await assertFails(setDoc(doc(db('ana'), 'players', 'ana'), card('ABC234', b)));
  const { title, ...missing } = card('ABC234');
  await assertFails(setDoc(doc(db('ana'), 'players', 'ana'), missing));
});

test('amistades: mutuas, solo entre jugadores existentes y solo las ven sus miembros', async () => {
  await join('ana', 'ABC234');
  await join('beto', 'DEF567');
  await join('caro', 'GHJ789');
  const f = { members: ['ana', 'beto'], createdAt: serverTimestamp() };
  await assertFails(setDoc(doc(db('caro'), 'friendships', 'ana_beto'), f));              // no es miembro
  await assertFails(setDoc(doc(db('ana'), 'friendships', 'beto_ana'), { members: ['beto', 'ana'], createdAt: serverTimestamp() })); // desordenado
  await assertFails(setDoc(doc(db('ana'), 'friendships', 'ana_zzz'), { members: ['ana', 'zzz'], createdAt: serverTimestamp() }));   // no existe
  await assertSucceeds(setDoc(doc(db('ana'), 'friendships', 'ana_beto'), f));
  await assertFails(updateDoc(doc(db('ana'), 'friendships', 'ana_beto'), { members: ['ana', 'caro'] }));

  await assertSucceeds(getDocs(query(collection(db('beto'), 'friendships'), where('members', 'array-contains', 'beto'))));
  await assertFails(getDocs(query(collection(db('caro'), 'friendships'), where('members', 'array-contains', 'ana'))));
  await assertFails(deleteDoc(doc(db('caro'), 'friendships', 'ana_beto')));
  await assertSucceeds(deleteDoc(doc(db('beto'), 'friendships', 'ana_beto')));            // cualquiera de los dos la borra
});

test('borrar la cuenta en un solo lote', async () => {
  await join('ana', 'ABC234');
  await join('beto', 'DEF567');
  await assertSucceeds(setDoc(doc(db('ana'), 'friendships', 'ana_beto'), { members: ['ana', 'beto'], createdAt: serverTimestamp() }));
  const d = db('ana');
  const b = writeBatch(d);
  b.delete(doc(d, 'friendships', 'ana_beto'));
  b.delete(doc(d, 'players', 'ana'));
  b.delete(doc(d, 'codes', 'ABC234'));
  await assertSucceeds(b.commit());
});
