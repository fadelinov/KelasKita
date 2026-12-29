package com.sekolah.jadwalpelajaran.database;

import android.net.Uri;
import android.util.Log;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.sekolah.jadwalpelajaran.model.Jadwal;
import com.sekolah.jadwalpelajaran.model.Nilai;
import com.sekolah.jadwalpelajaran.model.Presensi;
import com.sekolah.jadwalpelajaran.model.User;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * FirebaseManager — satu-satunya titik akses ke Firebase Realtime Database.
 *
 * PERBAIKAN:
 *  1. getJadwalById() — return type diperbaiki dari Query → DatabaseReference.
 *  2. Semua operasi tulis (setValue, updateChildren, removeValue) dilengkapi completion listener
 *     agar error bisa dideteksi di Logcat.
 *  3. Tambahan null-guard pada tambahJadwal/tambahNilai saat push() gagal.
 */
public class FirebaseManager {
    private static final String TAG = "FirebaseManager";

    public static final String REF_JADWAL   = "jadwal";
    public static final String REF_USER     = "users";
    public static final String REF_NILAI    = "nilai";
    public static final String REF_PRESENSI = "presensi";
    public static final String REF_PENGUMUMAN = "pengumuman";

    private final DatabaseReference dbRef;

    public FirebaseManager() {
        dbRef = FirebaseDatabase.getInstance().getReference();
    }

    // ── Referensi dasar ──────────────────────────────────────────────────────

    public DatabaseReference getUserRef()     { return dbRef.child(REF_USER); }
    public DatabaseReference getJadwalRef()   { return dbRef.child(REF_JADWAL); }
    public DatabaseReference getNilaiRef()    { return dbRef.child(REF_NILAI); }
    public DatabaseReference getPresensiRef() { return dbRef.child(REF_PRESENSI); }
    public DatabaseReference getPengumumanRef() { return dbRef.child(REF_PENGUMUMAN); }

    // ── Auth & User ──────────────────────────────────────────────────────────

    public Query getUserByUsername(String username) {
        return getUserRef().orderByChild("username").equalTo(username);
    }

    public void updatePassword(String userId, String newPassword) {
        getUserRef().child(userId).child("password").setValue(newPassword)
                .addOnFailureListener(e -> Log.e(TAG, "updatePassword gagal: " + e.getMessage()));
    }

    public void updateProfile(String userId, String nama, String kelas, String fotoPath) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("nama", nama);
        updates.put("kelas", kelas);
        if (fotoPath != null) updates.put("fotoProfil", fotoPath);
        getUserRef().child(userId).updateChildren(updates)
                .addOnFailureListener(e -> Log.e(TAG, "updateProfile gagal: " + e.getMessage()));
    }

    public void registerUser(User user, OnCompleteListener listener) {
        String id = getUserRef().push().getKey();
        if (id == null) {
            listener.onFailure("Gagal generate ID");
            return;
        }
        user.setId(id);
        getUserRef().child(id).setValue(user)
                .addOnSuccessListener(aVoid -> listener.onSuccess(id))
                .addOnFailureListener(e -> listener.onFailure(e.getMessage()));
    }

    public interface OnCompleteListener {
        void onSuccess(String result);
        void onFailure(String errorMessage);
    }

    // ── Jadwal ───────────────────────────────────────────────────────────────

    public Query getJadwalByHari(String hari) {
        return getJadwalRef().orderByChild("hari").equalTo(hari);
    }

    /**
     * PERBAIKAN: return type diubah dari Query → DatabaseReference.
     * Query tidak bisa dipakai langsung untuk addValueEventListener pada satu node.
     */
    public DatabaseReference getJadwalById(String id) {
        return getJadwalRef().child(id);
    }

    public void tambahJadwal(Jadwal jadwal) {
        String id = getJadwalRef().push().getKey();
        if (id == null) {
            Log.e(TAG, "tambahJadwal: push() mengembalikan null — periksa koneksi Firebase");
            return;
        }
        jadwal.setId(id);
        getJadwalRef().child(id).setValue(jadwal)
                .addOnSuccessListener(aVoid -> Log.d(TAG, "Jadwal berhasil disimpan: " + id))
                .addOnFailureListener(e -> Log.e(TAG, "tambahJadwal gagal: " + e.getMessage()));
    }

    public void updateJadwal(Jadwal jadwal) {
        if (jadwal.getId() == null) {
            Log.e(TAG, "updateJadwal: id jadwal null");
            return;
        }
        getJadwalRef().child(jadwal.getId()).setValue(jadwal)
                .addOnFailureListener(e -> Log.e(TAG, "updateJadwal gagal: " + e.getMessage()));
    }

    public void hapusJadwal(String id) {
        getJadwalRef().child(id).removeValue()
                .addOnFailureListener(e -> Log.e(TAG, "hapusJadwal gagal: " + e.getMessage()));
    }

    // ── Nilai ────────────────────────────────────────────────────────────────

    public Query getNilaiBySiswa(String siswaId) {
        return getNilaiRef().orderByChild("siswaId").equalTo(siswaId);
    }

    public Query getNilaiByPengajar(String pengajarId) {
        return getNilaiRef().orderByChild("pengajarId").equalTo(pengajarId);
    }

    public void tambahNilai(Nilai nilai) {
        String id = getNilaiRef().push().getKey();
        if (id == null) {
            Log.e(TAG, "tambahNilai: push() mengembalikan null");
            return;
        }
        nilai.setId(id);
        getNilaiRef().child(id).setValue(nilai)
                .addOnSuccessListener(aVoid -> Log.d(TAG, "Nilai berhasil disimpan: " + id))
                .addOnFailureListener(e -> Log.e(TAG, "tambahNilai gagal: " + e.getMessage()));
    }

    public void hapusNilai(String id) {
        getNilaiRef().child(id).removeValue()
                .addOnFailureListener(e -> Log.e(TAG, "hapusNilai gagal: " + e.getMessage()));
    }

    // ── Presensi ─────────────────────────────────────────────────────────────

    public void tambahPresensi(String userId, String status, String fotoPath) {
        String id = getPresensiRef().push().getKey();
        if (id == null) {
            Log.e(TAG, "tambahPresensi: Gagal push (Cek koneksi/google-services.json)");
            return;
        }
        String tanggal = java.text.DateFormat.getDateTimeInstance().format(new java.util.Date());
        Presensi p = new Presensi(id, userId, tanggal, status, fotoPath);
        getPresensiRef().child(id).setValue(p)
                .addOnSuccessListener(aVoid -> Log.d(TAG, "Presensi berhasil disimpan ke DB"))
                .addOnFailureListener(e -> Log.e(TAG, "tambahPresensi GAGAL: " + e.getMessage()));
    }

    public void uploadFotoPresensi(File photoFile, OnUploadListener listener) {
        if (!photoFile.exists()) {
            listener.onFailure("File foto tidak ditemukan di penyimpanan");
            return;
        }

        // PERBAIKAN: Gunakan bucket eksplisit jika bucket default tidak ditemukan (sering terjadi pada bucket baru .firebasestorage.app)
        FirebaseStorage storage = FirebaseStorage.getInstance();
        StorageReference storageRef;
        
        try {
            storageRef = storage.getReference("presensi_photos/" + photoFile.getName());
        } catch (Exception e) {
            // Fallback ke URL manual jika getReference() gagal
            storageRef = storage.getReferenceFromUrl("gs://kelaskita-d69ca.firebasestorage.app")
                    .child("presensi_photos/" + photoFile.getName());
        }

        storageRef.putFile(Uri.fromFile(photoFile))
                .addOnSuccessListener(taskSnapshot -> {
                    final StorageReference finalRef = taskSnapshot.getStorage();
                    finalRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        Log.d(TAG, "Foto berhasil diupload: " + uri.toString());
                        listener.onSuccess(uri.toString());
                    }).addOnFailureListener(e -> listener.onFailure("Gagal ambil URL: " + e.getMessage()));
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Upload foto GAGAL: " + e.getMessage());
                    if (e.getMessage() != null && e.getMessage().contains("404")) {
                        listener.onFailure("Error 404: Bucket Storage belum diaktifkan di Firebase Console. Buka tab Storage dan klik 'Get Started'.");
                    } else {
                        listener.onFailure("Gagal upload foto: " + e.getMessage());
                    }
                });
    }

    public interface OnUploadListener {
        void onSuccess(String downloadUrl);
        void onFailure(String errorMessage);
    }

    public Query getPresensiByUser(String userId) {
        return getPresensiRef().orderByChild("userId").equalTo(userId);
    }

    public Query getSemuaPresensi() {
        return getPresensiRef().orderByChild("tanggal");
    }

    // ── Data Siswa ───────────────────────────────────────────────────────────

    public Query getSemuaSiswa() {
        return getUserRef().orderByChild("role").equalTo("siswa");
    }

    public Query getSiswaByKelas(String kelas) {
        return getUserRef().orderByChild("kelas").equalTo(kelas);
    }

    // ── Pengumuman ───────────────────────────────────────────────────────────

    public void kirimPengumuman(com.sekolah.jadwalpelajaran.model.Pengumuman p) {
        String id = getPengumumanRef().push().getKey();
        if (id == null) return;
        p.setId(id);
        String tgl = new java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.getDefault()).format(new java.util.Date());
        p.setTanggal(tgl);
        getPengumumanRef().child(id).setValue(p);
    }

    public Query getRecentPengumuman() {
        return getPengumumanRef().limitToLast(5);
    }
}
