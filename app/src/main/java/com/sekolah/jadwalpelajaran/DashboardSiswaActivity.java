package com.sekolah.jadwalpelajaran;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.sekolah.jadwalpelajaran.database.FirebaseManager;
import com.sekolah.jadwalpelajaran.model.Jadwal;
import com.sekolah.jadwalpelajaran.model.Nilai;

import java.util.Calendar;
import java.util.Locale;

public class DashboardSiswaActivity extends AppCompatActivity {

    private SharedPreferences pref;
    private FirebaseManager firebaseManager;
    private BottomNavigationView bottomNav;

    private LinearLayout layoutJadwalHariIni;
    private TextView tvHariIni, tvGradeBesar, tvIPK;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard_siswa);

        pref = getSharedPreferences(LoginActivity.PREF_NAME, MODE_PRIVATE);
        firebaseManager = new FirebaseManager();

        String nama = pref.getString(LoginActivity.KEY_USER_NAMA, "Siswa");
        String kelas = pref.getString(LoginActivity.KEY_USER_KELAS, "");

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setTitle("Dashboard Siswa");

        findViewById(R.id.tvNamaSiswa).setOnClickListener(null); // Clear click if any
        ((TextView)findViewById(R.id.tvNamaSiswa)).setText("Halo, " + nama + "!");
        ((TextView)findViewById(R.id.tvKelasSiswa)).setText("Kelas: " + kelas);

        layoutJadwalHariIni = findViewById(R.id.layoutJadwalHariIni);
        tvHariIni = findViewById(R.id.tvHariIni);
        tvGradeBesar = findViewById(R.id.tvGradeBesar);
        tvIPK = findViewById(R.id.tvIPK);

        findViewById(R.id.cardJadwal).setOnClickListener(v -> startActivity(new Intent(this, MainActivity.class)));
        findViewById(R.id.cardPresensi).setOnClickListener(v -> startActivity(new Intent(this, PresensiActivity.class)));
        findViewById(R.id.cardProfil).setOnClickListener(v -> startActivity(new Intent(this, ProfilActivity.class)));
        findViewById(R.id.cardLihatNilai).setOnClickListener(v -> startActivity(new Intent(this, NilaiSiswaActivity.class)));

        bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setSelectedItemId(R.id.nav_beranda);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_beranda) return true;
            if (id == R.id.nav_jadwal) { startActivity(new Intent(this, MainActivity.class)); return true; }
            if (id == R.id.nav_presensi) { startActivity(new Intent(this, PresensiActivity.class)); return true; }
            if (id == R.id.nav_nilai) { startActivity(new Intent(this, NilaiSiswaActivity.class)); return true; }
            if (id == R.id.nav_logout) {
                new AlertDialog.Builder(this).setTitle("Keluar").setMessage("Logout?").setPositiveButton("Ya", (d, w) -> logout()).setNegativeButton("Batal", null).show();
                return true;
            }
            return false;
        });

        loadDashboardData();
        listenForRealtimePengumuman();
    }

    private void listenForRealtimePengumuman() {
        firebaseManager.getPengumumanRef().limitToLast(1).addChildEventListener(new com.google.firebase.database.ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot snapshot, String previousChildName) {
                com.sekolah.jadwalpelajaran.model.Pengumuman p = snapshot.getValue(com.sekolah.jadwalpelajaran.model.Pengumuman.class);
                if (p != null) {
                    // Cek agar tidak muncul notif untuk data lama saat pertama kali buka
                    String lastId = pref.getString("last_pengumuman_id", "");
                    if (!p.getId().equals(lastId)) {
                        pref.edit().putString("last_pengumuman_id", p.getId()).apply();
                        showSystemNotification(p.getJudul(), p.getPesan());
                    }
                }
            }
            @Override public void onChildChanged(@NonNull DataSnapshot snapshot, String previousChildName) {}
            @Override public void onChildRemoved(@NonNull DataSnapshot snapshot) {}
            @Override public void onChildMoved(@NonNull DataSnapshot snapshot, String previousChildName) {}
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void showSystemNotification(String title, String message) {
        Intent intent = new Intent(this, NotifikasiReceiver.class);
        intent.putExtra("type", "info");
        intent.putExtra("mata_pelajaran", title);
        intent.putExtra("jam", "Baru Saja");
        intent.putExtra("ruangan", message);
        sendBroadcast(intent);
    }

    private void scheduleJadwalNotification(Jadwal j) {
        try {
            // Format jam "08:00"
            String[] parts = j.getJamMulai().split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);

            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, hour);
            cal.set(Calendar.MINUTE, minute);
            cal.set(Calendar.SECOND, 0);

            // Set notifikasi 10 menit sebelum mulai
            cal.add(Calendar.MINUTE, -10);

            if (cal.getTimeInMillis() > System.currentTimeMillis()) {
                Intent intent = new Intent(this, NotifikasiReceiver.class);
                intent.putExtra("type", "jadwal");
                intent.putExtra("mata_pelajaran", j.getMataPelajaran());
                intent.putExtra("jam", j.getJamMulai());
                intent.putExtra("ruangan", j.getRuangan());

                int reqCode = j.getId().hashCode();
                PendingIntent pendingIntent = PendingIntent.getBroadcast(this, reqCode, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

                AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
                if (alarmManager != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pendingIntent);
                    } else {
                        alarmManager.setExact(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pendingIntent);
                    }
                }
            }
        } catch (Exception e) {
            Log.e("DashboardSiswa", "Gagal set alarm: " + e.getMessage());
        }
    }

    private void loadDashboardData() {
        String kelas = pref.getString(LoginActivity.KEY_USER_KELAS, "");
        String userId = pref.getString(LoginActivity.KEY_USER_ID, "");
        Calendar cal = Calendar.getInstance();
        String today = getIndonesianDay(cal.get(Calendar.DAY_OF_WEEK));
        tvHariIni.setText(today);

        // 1. Load Jadwal Hari Ini
        firebaseManager.getJadwalByHari(today).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                layoutJadwalHariIni.removeAllViews();
                boolean adaJadwal = false;
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Jadwal j = ds.getValue(Jadwal.class);
                    if (j != null && j.getKelas().equalsIgnoreCase(kelas)) {
                        addJadwalToView(j);
                        scheduleJadwalNotification(j);
                        adaJadwal = true;
                    }
                }
                if (!adaJadwal) {
                    TextView tv = new TextView(DashboardSiswaActivity.this);
                    tv.setText("Tidak ada jadwal hari ini.");
                    tv.setPadding(0, 20, 0, 20);
                    layoutJadwalHariIni.addView(tv);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });

        // 2. Load Academic Standing (Nilai)
        firebaseManager.getNilaiBySiswa(userId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                double totalPoin = 0;
                int count = 0;
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Nilai n = ds.getValue(Nilai.class);
                    if (n != null) {
                        totalPoin += getPoinByGrade(n.getGrade());
                        count++;
                    }
                }

                if (count > 0) {
                    double ipk = totalPoin / count;
                    tvIPK.setText(String.format(Locale.US, "%.2f", ipk));
                    String finalGrade = getGradeFromPoin(ipk);
                    tvGradeBesar.setText(finalGrade);
                    setAcademicStandingColor(finalGrade);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void addJadwalToView(Jadwal j) {
        View v = LayoutInflater.from(this).inflate(R.layout.item_dashboard_jadwal, layoutJadwalHariIni, false);
        TextView tvJam = v.findViewById(R.id.tvJamD);
        TextView tvMapel = v.findViewById(R.id.tvMapelD);
        TextView tvInfo = v.findViewById(R.id.tvInfoD);
        
        tvJam.setText(j.getJamMulai());
        tvMapel.setText(j.getMataPelajaran());
        tvInfo.setText(j.getKelas() + " • " + j.getRuangan());
        
        layoutJadwalHariIni.addView(v);
    }

    private double getPoinByGrade(String grade) {
        if (grade == null) return 0;
        switch (grade) {
            case "A": return 4.0;
            case "B": return 3.0;
            case "C": return 2.0;
            case "D": return 1.0;
            default: return 0.0;
        }
    }

    private String getGradeFromPoin(double poin) {
        if (poin >= 3.5) return "A";
        if (poin >= 2.5) return "B";
        if (poin >= 1.5) return "C";
        if (poin >= 0.5) return "D";
        return "E";
    }

    private void setAcademicStandingColor(String grade) {
        View card = findViewById(R.id.cardLihatNilai);
        switch (grade) {
            case "A": card.setBackgroundColor(Color.parseColor("#006C49")); break; // Hijau
            case "B": card.setBackgroundColor(Color.parseColor("#F59E0B")); break; // Kuning/Orange
            case "C": card.setBackgroundColor(Color.parseColor("#0058BE")); break; // Biru
            case "D": card.setBackgroundColor(Color.parseColor("#EF4444")); break; // Merah
            default: card.setBackgroundColor(Color.parseColor("#3F3F3F")); break;
        }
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

    private void logout() {
        pref.edit().clear().apply();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
