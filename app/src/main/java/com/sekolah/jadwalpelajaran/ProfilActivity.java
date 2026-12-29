package com.sekolah.jadwalpelajaran;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.sekolah.jadwalpelajaran.database.FirebaseManager;
import com.sekolah.jadwalpelajaran.model.Presensi;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class ProfilActivity extends AppCompatActivity {

    private static final int PICK_IMAGE_REQUEST = 1;
    private SharedPreferences pref;
    private FirebaseManager firebaseManager;
    private ImageView ivProfilFoto;
    private TextView tvAvatarInisial;
    private TextView tvProfilPersenHadir, tvJadwalAktif, tvWajahUpdate;
    private String currentFotoPath;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profil);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Profil Saya");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        pref = getSharedPreferences(LoginActivity.PREF_NAME, MODE_PRIVATE);
        firebaseManager = new FirebaseManager();
        userId = pref.getString(LoginActivity.KEY_USER_ID, "");

        String nama  = pref.getString(LoginActivity.KEY_USER_NAMA,  "Siswa");
        String kelas = pref.getString(LoginActivity.KEY_USER_KELAS, "");

        // Isi data profil
        TextView tvNama  = findViewById(R.id.tvProfilNama);
        TextView tvNis   = findViewById(R.id.tvProfilNis);
        TextView tvKelas = findViewById(R.id.tvProfilKelas);

        tvNama.setText(nama);
        tvKelas.setText(kelas.isEmpty() ? "Siswa" : kelas);

        ivProfilFoto = findViewById(R.id.ivProfilFoto);
        tvAvatarInisial = findViewById(R.id.tvAvatarInisial);
        
        loadProfileImage();

        // Inisial: ambil 2 huruf pertama dari nama
        String inisial = nama.length() >= 2
                ? nama.substring(0, 1).toUpperCase() + nama.substring(1, 2).toUpperCase()
                : nama.toUpperCase();
        tvAvatarInisial.setText(inisial);

        tvNis.setText("ID: " + userId);

        tvProfilPersenHadir = findViewById(R.id.tvProfilPersenHadir);
        tvJadwalAktif = findViewById(R.id.tvJadwalAktif);
        tvWajahUpdate = findViewById(R.id.tvWajahUpdate);
        
        updatePresensiStats();
        loadJadwalCount(kelas);

        // Navigasi row
        LinearLayout rowNilai        = findViewById(R.id.rowNilai);
        LinearLayout rowPresensi     = findViewById(R.id.rowPresensi);
        LinearLayout rowJadwal       = findViewById(R.id.rowJadwal);
        LinearLayout rowLogout       = findViewById(R.id.rowLogout);
        LinearLayout rowUbahPassword = findViewById(R.id.rowUbahPassword);
        CardView     btnPerbarui     = findViewById(R.id.btnPerbaruiWajah);

        rowNilai.setOnClickListener(v ->
                startActivity(new Intent(this, NilaiSiswaActivity.class)));

        rowPresensi.setOnClickListener(v ->
                startActivity(new Intent(this, PresensiActivity.class)));

        rowJadwal.setOnClickListener(v ->
                startActivity(new Intent(this, MainActivity.class)));

        LinearLayout rowUbahProfil = findViewById(R.id.rowUbahProfil);
        rowUbahProfil.setOnClickListener(v -> showEditProfileDialog());

        View layoutAvatar = findViewById(R.id.layoutAvatar);
        layoutAvatar.setOnClickListener(v -> openImagePicker());

        LinearLayout rowNotifikasi = findViewById(R.id.rowNotifikasi);
        rowNotifikasi.setOnClickListener(v -> showNotificationSettings());

        btnPerbarui.setOnClickListener(v ->
                startActivity(new Intent(this, PresensiActivity.class)));

        rowUbahPassword.setOnClickListener(v -> showChangePasswordDialog());

        rowLogout.setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle("Keluar")
                        .setMessage("Yakin ingin logout?")
                        .setPositiveButton("Logout", (d, w) -> logout())
                        .setNegativeButton("Batal", null)
                        .show());
    }

    private void updatePresensiStats() {
        firebaseManager.getPresensiByUser(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int hadir = 0;
                String lastDate = "Belum pernah";
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Presensi p = ds.getValue(Presensi.class);
                    if (p != null) {
                        if ("Hadir".equalsIgnoreCase(p.getStatus())) {
                            hadir++;
                            lastDate = p.getTanggal();
                        }
                    }
                }
                int totalHari = 25;
                int persen = (hadir * 100) / totalHari;
                if (persen > 100) persen = 100;
                tvProfilPersenHadir.setText(persen + "% kehadiran bulan ini");
                
                if (tvWajahUpdate != null) {
                    tvWajahUpdate.setText("Terakhir presensi: " + lastDate);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void loadJadwalCount(String kelas) {
        if (kelas == null || kelas.isEmpty()) {
            tvJadwalAktif.setText("Belum ada kelas");
            return;
        }
        
        firebaseManager.getJadwalRef().addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                java.util.Set<String> uniqueMapel = new java.util.HashSet<>();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String k = ds.child("kelas").getValue(String.class);
                    String m = ds.child("mataPelajaran").getValue(String.class);
                    if (k != null && k.equalsIgnoreCase(kelas) && m != null) {
                        uniqueMapel.add(m);
                    }
                }
                tvJadwalAktif.setText(uniqueMapel.size() + " mata pelajaran aktif");
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void showEditProfileDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Ubah Profil");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);

        final EditText etNama = new EditText(this);
        etNama.setHint("Nama Lengkap");
        etNama.setText(pref.getString(LoginActivity.KEY_USER_NAMA, ""));
        layout.addView(etNama);

        final EditText etKelas = new EditText(this);
        etKelas.setHint("Kelas");
        etKelas.setText(pref.getString(LoginActivity.KEY_USER_KELAS, ""));
        layout.addView(etKelas);

        builder.setView(layout);

        builder.setPositiveButton("Simpan", (dialog, which) -> {
            String nama = etNama.getText().toString().trim();
            String kelas = etKelas.getText().toString().trim();

            if (nama.isEmpty()) {
                Toast.makeText(this, "Nama tidak boleh kosong", Toast.LENGTH_SHORT).show();
                return;
            }

            firebaseManager.updateProfile(userId, nama, kelas, currentFotoPath);
            SharedPreferences.Editor editor = pref.edit();
            editor.putString(LoginActivity.KEY_USER_NAMA, nama);
            editor.putString(LoginActivity.KEY_USER_KELAS, kelas);
            if (currentFotoPath != null) {
                editor.putString("key_user_foto", currentFotoPath);
            }
            editor.apply();

            recreate(); // Refresh UI
            Toast.makeText(this, "Profil diperbarui", Toast.LENGTH_SHORT).show();
        });

        builder.setNegativeButton("Batal", null);
        builder.show();
    }

    private void showChangePasswordDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(R.string.ubah_password_title);

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setHint(R.string.password_baru_hint);
        
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        // Add some padding to the EditText inside the dialog
        int paddingPx = (int) (16 * getResources().getDisplayMetrics().density);
        container.setPadding(paddingPx, paddingPx, paddingPx, 0);
        
        input.setLayoutParams(params);
        container.addView(input);
        
        builder.setView(container);

        builder.setPositiveButton(R.string.simpan, (dialog, which) -> {
            String newPass = input.getText().toString();
            if (newPass.isEmpty()) {
                Toast.makeText(this, R.string.error_password_kosong, Toast.LENGTH_SHORT).show();
            } else {
                firebaseManager.updatePassword(userId, newPass);
                Toast.makeText(this, R.string.msg_password_berhasil, Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton(R.string.batal, (dialog, which) -> dialog.cancel());

        builder.show();
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri imageUri = data.getData();
            try {
                String path = saveImageToInternalStorage(imageUri);
                if (path != null) {
                    String nama = pref.getString(LoginActivity.KEY_USER_NAMA, "");
                    String kelas = pref.getString(LoginActivity.KEY_USER_KELAS, "");
                    
                    firebaseManager.updateProfile(userId, nama, kelas, path);
                    pref.edit().putString("key_user_foto", path).apply();
                    currentFotoPath = path;
                    loadProfileImage();
                    Toast.makeText(this, "Foto profil berhasil diubah", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "Gagal memuat gambar", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showNotificationSettings() {
        boolean isEnabled = pref.getBoolean("notif_enabled", true);
        
        new AlertDialog.Builder(this)
                .setTitle("Pengaturan Notifikasi")
                .setMultiChoiceItems(new String[]{"Aktifkan Pengingat Jadwal"}, new boolean[]{isEnabled}, 
                        (dialog, which, isChecked) -> {
                            pref.edit().putBoolean("notif_enabled", isChecked).apply();
                            String status = isChecked ? "diaktifkan" : "dimatikan";
                            Toast.makeText(this, "Notifikasi " + status, Toast.LENGTH_SHORT).show();
                        })
                .setPositiveButton("Tutup", null)
                .show();
    }

    private String saveImageToInternalStorage(Uri uri) {
        try {
            InputStream is = getContentResolver().openInputStream(uri);
            File file = new File(getFilesDir(), "profile_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream fos = new FileOutputStream(file);
            byte[] buffer = new byte[1024];
            int read;
            while ((read = is.read(buffer)) != -1) {
                fos.write(buffer, 0, read);
            }
            fos.close();
            is.close();
            return file.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void loadProfileImage() {
        currentFotoPath = pref.getString("key_user_foto", null);
        if (currentFotoPath != null && new File(currentFotoPath).exists()) {
            ivProfilFoto.setImageBitmap(BitmapFactory.decodeFile(currentFotoPath));
            ivProfilFoto.setVisibility(View.VISIBLE);
            tvAvatarInisial.setVisibility(View.GONE);
        } else {
            ivProfilFoto.setVisibility(View.GONE);
            tvAvatarInisial.setVisibility(View.VISIBLE);
        }
    }

    private void logout() {
        pref.edit().clear().apply();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
