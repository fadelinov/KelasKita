package com.sekolah.jadwalpelajaran;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.sekolah.jadwalpelajaran.database.FirebaseManager;
import com.sekolah.jadwalpelajaran.model.Jadwal;

import java.util.Calendar;

public class DashboardPengajarActivity extends AppCompatActivity {

    private SharedPreferences pref;
    private FirebaseManager firebaseManager;
    private BottomNavigationView bottomNav;

    private TextView tvCountKelas, tvPersenHadir, tvNextSessionTitle, tvNextSessionSub, tvNextSessionTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard_pengajar);

        pref = getSharedPreferences(LoginActivity.PREF_NAME, MODE_PRIVATE);
        firebaseManager = new FirebaseManager();
        String nama = pref.getString(LoginActivity.KEY_USER_NAMA, "Pengajar");

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setTitle("Dashboard Pengajar");

        TextView tvNama = findViewById(R.id.tvNamaPengajar);
        tvNama.setText("Halo, " + nama + "!");

        // Inisialisasi View baru
        tvCountKelas = findViewById(R.id.tvCountKelas);
        tvPersenHadir = findViewById(R.id.tvPersenHadir);
        tvNextSessionTitle = findViewById(R.id.tvNextSessionTitle);
        tvNextSessionSub = findViewById(R.id.tvNextSessionSub);
        tvNextSessionTime = findViewById(R.id.tvNextSessionTime);

        findViewById(R.id.cardJadwal).setOnClickListener(v -> startActivity(new Intent(this, MainActivity.class)));
        findViewById(R.id.cardInputNilai).setOnClickListener(v -> startActivity(new Intent(this, InputNilaiActivity.class)));
        findViewById(R.id.cardPengumuman).setOnClickListener(v -> showDialogPengumuman());
        findViewById(R.id.cardLihatNilai).setOnClickListener(v -> {
            android.util.Log.d("DashboardPengajar", "Card Lihat Nilai clicked");
            startActivity(new Intent(this, DaftarNilaiActivity.class));
        });
        findViewById(R.id.cardRekapPresensi).setOnClickListener(v -> startActivity(new Intent(this, RekapPresensiActivity.class)));

        bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setSelectedItemId(R.id.nav_beranda);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_beranda) return true;
            if (id == R.id.nav_jadwal) { startActivity(new Intent(this, MainActivity.class)); return true; }
            if (id == R.id.nav_input_nilai) { startActivity(new Intent(this, InputNilaiActivity.class)); return true; }
            if (id == R.id.nav_daftar_nilai) { startActivity(new Intent(this, DaftarNilaiActivity.class)); return true; }
            if (id == R.id.nav_logout) {
                new AlertDialog.Builder(this).setTitle("Keluar").setMessage("Logout?").setPositiveButton("Ya", (d, w) -> logout()).setNegativeButton("Batal", null).show();
                return true;
            }
            return false;
        });

        loadDashboardData();
    }

    private void loadDashboardData() {
        String today = getIndonesianDay(Calendar.getInstance().get(Calendar.DAY_OF_WEEK));
        String namaGuru = pref.getString(LoginActivity.KEY_USER_NAMA, "");

        // 1. Hitung Jumlah Kelas Hari Ini (berdasarkan nama guru)
        firebaseManager.getJadwalByHari(today).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int count = 0;
                Jadwal nextJadwal = null;
                long minDiff = Long.MAX_VALUE;
                Calendar now = Calendar.getInstance();

                for (DataSnapshot ds : snapshot.getChildren()) {
                    Jadwal j = ds.getValue(Jadwal.class);
                    if (j != null && j.getGuru().equalsIgnoreCase(namaGuru)) {
                        count++;
                        
                        // Cari sesi terdekat berikutnya
                        try {
                            String[] time = j.getJamMulai().split(":");
                            Calendar start = (Calendar) now.clone();
                            start.set(Calendar.HOUR_OF_DAY, Integer.parseInt(time[0]));
                            start.set(Calendar.MINUTE, Integer.parseInt(time[1]));
                            long diff = start.getTimeInMillis() - now.getTimeInMillis();
                            if (diff > 0 && diff < minDiff) {
                                minDiff = diff;
                                nextJadwal = j;
                            }
                        } catch (Exception ignored) {}
                    }
                }
                tvCountKelas.setText(String.valueOf(count));
                
                if (nextJadwal != null) {
                    tvNextSessionTitle.setText(nextJadwal.getMataPelajaran());
                    tvNextSessionSub.setText(nextJadwal.getKelas() + " • " + nextJadwal.getRuangan());
                    tvNextSessionTime.setText((minDiff / 60000) + "m");
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });

        // 2. Persentase Kehadiran (Total Siswa Hadir Hari Ini / Total Siswa)
        firebaseManager.getSemuaSiswa().addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot usersSnapshot) {
                long totalSiswa = usersSnapshot.getChildrenCount();
                if (totalSiswa == 0) return;

                firebaseManager.getSemuaPresensi().addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot presensiSnapshot) {
                        int hadirHariIni = 0;
                        String tglHariIni = new java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(new java.util.Date());
                        
                        for (DataSnapshot ds : presensiSnapshot.getChildren()) {
                            String tgl = String.valueOf(ds.child("tanggal").getValue());
                            String status = String.valueOf(ds.child("status").getValue());
                            if (tgl.contains(tglHariIni) && "Hadir".equalsIgnoreCase(status)) {
                                hadirHariIni++;
                            }
                        }
                        int persen = (int) ((hadirHariIni * 100) / totalSiswa);
                        tvPersenHadir.setText(persen + "%");
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {}
                });
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private String getIndonesianDay(int day) {
        switch (day) {
            case Calendar.MONDAY: return "Senin";
            case Calendar.TUESDAY: return "Selasa";
            case Calendar.WEDNESDAY: return "Rabu";
            case Calendar.THURSDAY: return "Kamis";
            case Calendar.FRIDAY: return "Jumat";
            case Calendar.SATURDAY: return "Sabtu";
            default: return "Minggu";
        }
    }

    private void showDialogPengumuman() {
        EditText etJudul = new EditText(this);
        etJudul.setHint("Judul Pengumuman (Misal: Info Ujian)");
        EditText etPesan = new EditText(this);
        etPesan.setHint("Isi Pesan...");

        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);
        layout.addView(etJudul);
        layout.addView(etPesan);

        new AlertDialog.Builder(this)
                .setTitle("Kirim Info Real-time")
                .setView(layout)
                .setPositiveButton("Kirim Sekarang", (dialog, which) -> {
                    String judul = etJudul.getText().toString().trim();
                    String pesan = etPesan.getText().toString().trim();
                    if (!judul.isEmpty() && !pesan.isEmpty()) {
                        String pengirim = pref.getString(LoginActivity.KEY_USER_NAMA, "Guru");
                        com.sekolah.jadwalpelajaran.model.Pengumuman p = new com.sekolah.jadwalpelajaran.model.Pengumuman(null, judul, pesan, null, pengirim);
                        firebaseManager.kirimPengumuman(p);
                        Toast.makeText(this, "Pengumuman terkirim!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void logout() {
        pref.edit().clear().apply();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
