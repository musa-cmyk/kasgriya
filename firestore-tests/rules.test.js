// Uji hak akses Kasgriya di emulator Firestore. Jalankan: cd firestore-tests && npm ci && npm test
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { afterAll, beforeAll, beforeEach, describe, it } from "vitest";
import { assertFails, assertSucceeds, initializeTestEnvironment } from "@firebase/rules-unit-testing";
import { collection, deleteDoc, doc, getDoc, getDocs, serverTimestamp, setDoc, Timestamp, updateDoc, writeBatch } from "firebase/firestore";

let env;
const K = "keluarga/k1";
const KODE = "ABCD2345";
const db = (uid) => env.authenticatedContext(uid, { email: `${uid}@contoh.test` }).firestore();
const jamLalu = (n) => Timestamp.fromMillis(Date.now() - n * 3600_000);
const isi = (ubah = {}) => ({ jenis: "KELUAR", nominal: 25000, dompetId: "tunai", dompetTujuanId: null, kategori: "Belanja dapur", catatan: "", tanggal: "2026-12-25", dihapus: false, ...ubah });

async function tanam(path, data) {
  await env.withSecurityRulesDisabled((c) => setDoc(doc(c.firestore(), path), data));
}
const trx = (oleh, i, rid, ubah = {}) => ({ isi: i, dibuatOleh: oleh, dibuat: serverTimestamp(), diubahOleh: oleh, diubah: serverTimestamp(), riwayatId: rid, ...ubah });
const riw = (oleh, tid, aksi, sebelum, sesudah, ubah = {}) => ({ transaksiId: tid, aksi, sebelum, sesudah, oleh, waktu: serverTimestamp(), ...ubah });

function buat(uid, tid, rid, i = isi(), ubahT = {}, ubahR = {}) {
  const d = db(uid), b = writeBatch(d);
  b.set(doc(d, `${K}/transaksi/${tid}`), trx(uid, i, rid, ubahT));
  b.set(doc(d, `${K}/riwayat/${rid}`), riw(uid, tid, "BUAT", null, i, ubahR));
  return b.commit();
}
function ubah(uid, tid, rid, lama, baru, { aksi = "UBAH", tambahanT = {}, tambahanR = {} } = {}) {
  const d = db(uid), b = writeBatch(d);
  b.update(doc(d, `${K}/transaksi/${tid}`), { isi: baru, diubahOleh: uid, diubah: serverTimestamp(), riwayatId: rid, ...tambahanT });
  b.set(doc(d, `${K}/riwayat/${rid}`), riw(uid, tid, aksi, lama, baru, tambahanR));
  return b.commit();
}
function buatKeluarga(uid, kid) {
  const d = db(uid), b = writeBatch(d);
  b.set(doc(d, `keluarga/${kid}`), { nama: "Keluarga Contoh", kepalaUid: uid, dibuat: serverTimestamp() });
  b.set(doc(d, `keluarga/${kid}/anggota/${uid}`), { nama: "Budi", peran: "KEPALA", bergabung: serverTimestamp() });
  b.set(doc(d, `keluarga/${kid}/dompet/tunai`), { nama: "Tunai", jenis: "TUNAI", urutan: 0 });
  b.set(doc(d, `keluarga/${kid}/dompet/bank`), { nama: "Bank", jenis: "BANK", urutan: 1 });
  b.set(doc(d, `pengguna/${uid}`), { nama: "Budi", keluargaId: kid });
  return b.commit();
}
const mohon = (uid, kode, tambahan = {}) =>
  setDoc(doc(db(uid), `${K}/permohonan/${uid}`), { nama: "Tamu", email: `${uid}@contoh.test`, kode, diminta: serverTimestamp(), ...tambahan });

beforeAll(async () => {
  env = await initializeTestEnvironment({
    projectId: "demo-kas",
    firestore: { rules: readFileSync(fileURLToPath(new URL("../firestore.rules", import.meta.url)), "utf8") },
  });
});
afterAll(() => env.cleanup());
beforeEach(async () => {
  await env.clearFirestore();
  await tanam("izin/ayah", { nama: "Budi" });
  await tanam(K, { nama: "Keluarga Contoh", kepalaUid: "ayah", dibuat: jamLalu(100) });
  await tanam(`${K}/anggota/ayah`, { nama: "Budi", peran: "KEPALA", bergabung: jamLalu(100) });
  await tanam(`${K}/anggota/ibu`, { nama: "Ani", peran: "ISTRI", bergabung: jamLalu(99) });
  await tanam(`${K}/anggota/anak`, { nama: "Cici", peran: "ANAK", bergabung: jamLalu(98) });
  await tanam(`${K}/dompet/tunai`, { nama: "Tunai", jenis: "TUNAI", urutan: 0 });
  await tanam(`${K}/dompet/bank`, { nama: "Bank", jenis: "BANK", urutan: 1 });
  await tanam(`undangan/${KODE}`, { keluargaId: "k1", dibuatOleh: "ayah", dibuat: jamLalu(1) });
  await tanam(`${K}/transaksi/t0`, { isi: isi(), dibuatOleh: "ayah", dibuat: jamLalu(5), diubahOleh: "ayah", diubah: jamLalu(5), riwayatId: "r0" });
  await tanam(`${K}/riwayat/r0`, { transaksiId: "t0", aksi: "BUAT", sebelum: null, sesudah: isi(), oleh: "ayah", waktu: jamLalu(5) });
});

describe("orang luar dan undangan", () => {
  it("tanpa izin tidak bisa membuat keluarga", () => assertFails(buatKeluarga("tamu", "k2")));

  it("dengan izin membuat keluarga, anggota kepala, dan dompet dalam satu batch", async () => {
    await assertSucceeds(buatKeluarga("ayah", "k2"));
    await assertFails(setDoc(doc(db("ayah"), "keluarga/k3"), { nama: "X", kepalaUid: "ayah", dibuat: serverTimestamp() }));
  });

  it("orang luar tidak bisa membaca data keluarga", async () => {
    const d = db("tamu");
    await assertFails(getDoc(doc(d, K)));
    for (const k of ["dompet", "transaksi", "riwayat", "anggota", "permohonan"]) await assertFails(getDocs(collection(d, `${K}/${k}`)));
    await assertFails(getDoc(doc(env.unauthenticatedContext().firestore(), K)));
    await assertFails(getDoc(doc(d, "pengguna/ayah")));
    await assertFails(setDoc(doc(d, "izin/tamu"), { nama: "Tamu" }));
  });

  it("undangan bisa dibuka dengan kode, tidak bisa didaftar", async () => {
    await assertSucceeds(getDoc(doc(db("tamu"), `undangan/${KODE}`)));
    await assertFails(getDocs(collection(db("tamu"), "undangan")));
    await assertFails(setDoc(doc(db("ibu"), "undangan/WXYZ6789"), { keluargaId: "k1", dibuatOleh: "ibu", dibuat: serverTimestamp() }));
    await assertSucceeds(setDoc(doc(db("ayah"), "undangan/WXYZ6789"), { keluargaId: "k1", dibuatOleh: "ayah", dibuat: serverTimestamp() }));
  });

  it("permohonan dengan kode salah, kedaluwarsa, atau email orang lain ditolak", async () => {
    await tanam("undangan/BASJ2345", { keluargaId: "k1", dibuatOleh: "ayah", dibuat: jamLalu(25) });
    await tanam("undangan/DEFG2345", { keluargaId: "kLain", dibuatOleh: "x", dibuat: jamLalu(1) });
    await assertFails(mohon("tamu", "SAAH2345"));
    await assertFails(mohon("tamu", "BASJ2345"));
    await assertFails(mohon("tamu", "DEFG2345"));
    await assertFails(mohon("tamu", KODE, { email: "ibu@contoh.test" }));
    await assertSucceeds(mohon("tamu", KODE));
  });

  it("pemohon dengan kode benar tetap tidak bisa membaca kas", async () => {
    await mohon("tamu", KODE);
    await assertFails(getDocs(collection(db("tamu"), `${K}/transaksi`)));
    await assertFails(getDoc(doc(db("tamu"), K)));
    await assertSucceeds(getDoc(doc(db("tamu"), `${K}/anggota/tamu`)));
    await assertSucceeds(getDoc(doc(db("tamu"), `${K}/permohonan/tamu`)));
  });

  it("pemohon tidak bisa mengangkat dirinya jadi anggota", async () => {
    await mohon("tamu", KODE);
    for (const peran of ["ISTRI", "KEPALA", "ANAK"])
      await assertFails(setDoc(doc(db("tamu"), `${K}/anggota/tamu`), { nama: "Tamu", peran, bergabung: serverTimestamp() }));
  });

  it("hanya kepala yang menyetujui dan mengeluarkan anggota", async () => {
    await mohon("tamu", KODE);
    const setujui = (uid) => {
      const d = db(uid), b = writeBatch(d);
      b.set(doc(d, `${K}/anggota/tamu`), { nama: "Tamu", peran: "ISTRI", bergabung: serverTimestamp() });
      b.delete(doc(d, `${K}/permohonan/tamu`));
      b.delete(doc(d, `undangan/${KODE}`));
      return b.commit();
    };
    await assertFails(setujui("ibu"));
    await assertSucceeds(setujui("ayah"));
    await assertFails(deleteDoc(doc(db("ibu"), `${K}/anggota/tamu`)));
    await assertSucceeds(deleteDoc(doc(db("ayah"), `${K}/anggota/tamu`)));
    await assertFails(setDoc(doc(db("ayah"), `${K}/anggota/siapa`), { nama: "Tanpa permohonan", peran: "ISTRI", bergabung: serverTimestamp() }));
  });

  it("pemohon kedua dengan kode yang sama tetap bisa disetujui", async () => {
    await mohon("tamu", KODE);
    await mohon("tamu2", KODE);
    for (const uid of ["tamu", "tamu2"]) {
      const d = db("ayah"), b = writeBatch(d);
      b.set(doc(d, `${K}/anggota/${uid}`), { nama: "Tamu", peran: "ISTRI", bergabung: serverTimestamp() });
      b.delete(doc(d, `${K}/permohonan/${uid}`));
      b.delete(doc(d, `undangan/${KODE}`));
      await assertSucceeds(b.commit());
    }
  });

  it("kepala tidak bisa mengeluarkan dirinya atau membuat kepala kedua", async () => {
    await assertFails(deleteDoc(doc(db("ayah"), `${K}/anggota/ayah`)));
    await assertFails(updateDoc(doc(db("ayah"), `${K}/anggota/ibu`), { peran: "KEPALA" }));
    await assertFails(updateDoc(doc(db("ibu"), `${K}/anggota/ibu`), { peran: "KEPALA" }));
    await assertFails(updateDoc(doc(db("anak"), `${K}/anggota/anak`), { peran: "ISTRI" }));
    await assertSucceeds(updateDoc(doc(db("ibu"), `${K}/anggota/ibu`), { nama: "Ani S" }));
  });

  it("anggota yang dikeluarkan langsung kehilangan akses", async () => {
    await assertSucceeds(getDocs(collection(db("ibu"), `${K}/transaksi`)));
    await deleteDoc(doc(db("ayah"), `${K}/anggota/ibu`));
    await assertFails(getDocs(collection(db("ibu"), `${K}/transaksi`)));
    await assertFails(buat("ibu", "t1", "r1"));
  });
});

describe("kas", () => {
  it("kepala dan istri membaca serta mencatat; anak ditolak", async () => {
    await assertSucceeds(buat("ayah", "t1", "r1"));
    await assertSucceeds(buat("ibu", "t2", "r2"));
    for (const k of ["dompet", "transaksi", "riwayat"]) {
      await assertSucceeds(getDocs(collection(db("ibu"), `${K}/${k}`)));
      await assertFails(getDocs(collection(db("anak"), `${K}/${k}`)));
    }
    await assertFails(buat("anak", "t3", "r3"));
  });

  it("suami istri boleh mengubah catatan satu sama lain", async () => {
    await assertSucceeds(ubah("ibu", "t0", "r1", isi(), isi({ nominal: 30000 })));
    await buat("ibu", "t1", "r2");
    await assertSucceeds(ubah("ayah", "t1", "r3", isi(), isi({ catatan: "pasar" })));
    await assertSucceeds(ubah("ayah", "t1", "r4", isi(), isi({ dihapus: true }), { aksi: "HAPUS" }));
    await assertSucceeds(ubah("ibu", "t1", "r5", isi({ dihapus: true }), isi(), { aksi: "PULIHKAN" }));
  });

  it("transaksi tanpa riwayat ditolak", async () => {
    await assertFails(setDoc(doc(db("ayah"), `${K}/transaksi/t1`), trx("ayah", isi(), "r1")));
    await assertFails(updateDoc(doc(db("ayah"), `${K}/transaksi/t0`), { isi: isi({ nominal: 1 }), diubahOleh: "ayah", diubah: serverTimestamp(), riwayatId: "r9" }));
  });

  it("riwayat tanpa perubahan transaksi ditolak", async () => {
    await assertFails(setDoc(doc(db("ayah"), `${K}/riwayat/r1`), riw("ayah", "t0", "UBAH", isi(), isi())));
    await assertFails(setDoc(doc(db("ayah"), `${K}/riwayat/r1`), riw("ayah", "tTidakAda", "BUAT", null, isi())));
  });

  it("isi riwayat berbeda dari transaksi ditolak", async () => {
    await assertFails(buat("ayah", "t1", "r1", isi(), {}, { sesudah: isi({ nominal: 1 }) }));
    await assertFails(ubah("ayah", "t0", "r1", isi(), isi({ dihapus: true }), { aksi: "UBAH" }));
    await assertFails(ubah("ayah", "t0", "r1", isi(), isi({ nominal: 5 }), { aksi: "BUAT" }));
  });

  it("riwayat lama tidak bisa dipakai untuk perubahan baru", async () => {
    const d = db("ayah");
    await assertFails(updateDoc(doc(d, `${K}/transaksi/t0`), { isi: isi({ nominal: 1 }), diubahOleh: "ayah", diubah: serverTimestamp(), riwayatId: "r0" }));
    await assertFails(ubah("ayah", "t0", "r0", isi(), isi({ nominal: 1 })));
  });

  it("dua perubahan dari versi awal yang sama keduanya diterima", async () => {
    await assertSucceeds(ubah("ayah", "t0", "rA", isi(), isi({ nominal: 30000 })));
    await assertSucceeds(ubah("ibu", "t0", "rB", isi(), isi({ nominal: 40000 })));
  });

  it("mengaku sebagai orang lain ditolak", async () => {
    await assertFails(buat("ayah", "t1", "r1", isi(), { dibuatOleh: "ibu" }));
    await assertFails(buat("ayah", "t1", "r1", isi(), { diubahOleh: "ibu" }));
    await assertFails(buat("ayah", "t1", "r1", isi(), {}, { oleh: "ibu" }));
  });

  it("pencatat pertama dan waktu dibuat tidak bisa diganti", async () => {
    await assertFails(ubah("ibu", "t0", "r1", isi(), isi({ nominal: 1 }), { tambahanT: { dibuatOleh: "ibu" } }));
    await assertFails(ubah("ibu", "t0", "r1", isi(), isi({ nominal: 1 }), { tambahanT: { dibuat: serverTimestamp() } }));
  });

  it("waktu harus waktu server", async () => {
    await assertFails(buat("ayah", "t1", "r1", isi(), { diubah: jamLalu(1) }));
    await assertFails(buat("ayah", "t1", "r1", isi(), { dibuat: jamLalu(1) }));
    await assertFails(buat("ayah", "t1", "r1", isi(), {}, { waktu: jamLalu(1) }));
  });

  it("nominal yang tidak masuk akal ditolak", async () => {
    for (const nominal of [0, -5, 2.5, "25000", 1_000_000_000_000, null]) await assertFails(buat("ayah", "t1", "r1", isi({ nominal })));
    await assertSucceeds(buat("ayah", "t1", "r1", isi({ nominal: 999_999_999_999 })));
  });

  it("dompet, jenis, dan kategori yang salah ditolak", async () => {
    const pindah = { jenis: "PINDAH", kategori: null };
    await assertFails(buat("ayah", "t1", "r1", isi({ ...pindah, dompetTujuanId: "tunai" })));
    await assertFails(buat("ayah", "t1", "r1", isi({ ...pindah, dompetTujuanId: "tidakada" })));
    await assertFails(buat("ayah", "t1", "r1", isi({ ...pindah })));
    await assertFails(buat("ayah", "t1", "r1", isi({ dompetId: "tidakada" })));
    await assertFails(buat("ayah", "t1", "r1", isi({ kategori: null })));
    await assertFails(buat("ayah", "t1", "r1", isi({ jenis: "BONUS" })));
    for (const tanggal of ["25/12/2026", "2026-13-01", "2026-00-10", "2026-12-32", "2026-12-00"]) await assertFails(buat("ayah", "t1", "r1", isi({ tanggal })));
    await assertSucceeds(buat("ayah", "t1", "r1", isi({ ...pindah, dompetTujuanId: "bank" })));
    await assertSucceeds(buat("ayah", "t2", "r2", isi({ jenis: "SALDO_AWAL", kategori: null })));
  });

  it("kolom tambahan dan catatan terlalu panjang ditolak", async () => {
    await assertFails(buat("ayah", "t1", "r1", isi({ rahasia: 1 })));
    await assertFails(buat("ayah", "t1", "r1", isi(), { saldo: 5 }));
    await assertFails(buat("ayah", "t1", "r1", isi(), {}, { lain: 5 }));
    await assertFails(buat("ayah", "t1", "r1", isi({ catatan: "x".repeat(201) })));
    await assertSucceeds(buat("ayah", "t1", "r1", isi({ catatan: "x".repeat(200) })));
  });

  it("tidak ada yang bisa dihapus permanen dan riwayat tidak bisa diubah", async () => {
    await assertFails(deleteDoc(doc(db("ayah"), `${K}/transaksi/t0`)));
    await assertFails(deleteDoc(doc(db("ayah"), `${K}/riwayat/r0`)));
    await assertFails(updateDoc(doc(db("ayah"), `${K}/riwayat/r0`), { oleh: "ibu" }));
    await assertFails(deleteDoc(doc(db("ayah"), `${K}/dompet/tunai`)));
    await assertFails(deleteDoc(doc(db("ayah"), K)));
  });
});
