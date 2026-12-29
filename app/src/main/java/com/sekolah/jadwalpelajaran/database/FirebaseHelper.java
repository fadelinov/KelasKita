package com.sekolah.jadwalpelajaran.database;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

/**
 * FirebaseHelper — menyediakan referensi ke node-node utama Firebase Realtime Database.
 *
 * PERBAIKAN:
 *  1. Gunakan getInstance() yang sudah diinisialisasi (offline persistence diatur di Application class
 *     atau cukup panggil getInstance() — Firebase SDK sudah handle singleton).
 *  2. keepSynced(true) pada tiap referensi agar data ter-cache lokal & tidak error saat offline.
 */
public class FirebaseHelper {
    public static final String REF_JADWAL   = "jadwal";
    public static final String REF_USER     = "users";
    public static final String REF_NILAI    = "nilai";
    public static final String REF_PRESENSI = "presensi";

    private final DatabaseReference dbRef;

    public FirebaseHelper() {
        // PERBAIKAN: setPersistenceEnabled harus dipanggil sekali saja sebelum getInstance lain.
        // Cara aman: panggil di sini hanya jika belum — Firebase SDK melempar exception kalau
        // dipanggil dua kali, jadi gunakan try-catch.
        try {
            FirebaseDatabase.getInstance().setPersistenceEnabled(true);
        } catch (Exception ignored) {
            // Sudah di-set sebelumnya — abaikan
        }
        dbRef = FirebaseDatabase.getInstance().getReference();
    }

    public DatabaseReference getJadwalRef() {
        DatabaseReference ref = dbRef.child(REF_JADWAL);
        ref.keepSynced(true); // cache lokal aktif
        return ref;
    }

    public DatabaseReference getUserRef() {
        DatabaseReference ref = dbRef.child(REF_USER);
        ref.keepSynced(true);
        return ref;
    }

    public DatabaseReference getNilaiRef() {
        DatabaseReference ref = dbRef.child(REF_NILAI);
        ref.keepSynced(true);
        return ref;
    }

    public DatabaseReference getPresensiRef() {
        DatabaseReference ref = dbRef.child(REF_PRESENSI);
        ref.keepSynced(true);
        return ref;
    }

    public DatabaseReference getRootRef() {
        return dbRef;
    }
}
