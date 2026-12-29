package com.sekolah.jadwalpelajaran;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.sekolah.jadwalpelajaran.adapter.JadwalAdapter;
import com.sekolah.jadwalpelajaran.database.FirebaseManager;
import com.sekolah.jadwalpelajaran.model.Jadwal;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private TabLayout tabLayout;
    private RecyclerView recyclerView;
    private LinearLayout tvKosong;
    private FloatingActionButton fabTambah;

    private FirebaseManager firebaseManager;
    private JadwalAdapter adapter;

    private final String[] HARI = {"Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        firebaseManager = new FirebaseManager();

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        tabLayout = findViewById(R.id.tabLayout);
        recyclerView = findViewById(R.id.recyclerView);
        tvKosong = findViewById(R.id.tvKosong);
        fabTambah = findViewById(R.id.fabTambah);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Setup tabs hari
        for (String hari : HARI) {
            tabLayout.addTab(tabLayout.newTab().setText(hari));
        }

        // Cek Role untuk FAB
        SharedPreferences pref = getSharedPreferences(LoginActivity.PREF_NAME, MODE_PRIVATE);
        String role = pref.getString(LoginActivity.KEY_USER_ROLE, "siswa");
        if (role.equals("siswa")) {
            fabTambah.setVisibility(View.GONE);
        }

        // Pilih tab hari ini otomatis
        int hariIni = getHariIniIndex();
        tabLayout.selectTab(tabLayout.getTabAt(hariIni));
        loadJadwal(HARI[hariIni]);

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                loadJadwal(HARI[tab.getPosition()]);
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        fabTambah.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, TambahJadwalActivity.class);
            int tabPos = tabLayout.getSelectedTabPosition();
            intent.putExtra("hari_default", HARI[tabPos]);
            startActivity(intent);
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_ringkasan) {
            startActivity(new Intent(this, RingkasanActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        int pos = tabLayout.getSelectedTabPosition();
        if (pos >= 0) loadJadwal(HARI[pos]);
    }

    private void loadJadwal(String hari) {
        SharedPreferences pref = getSharedPreferences(LoginActivity.PREF_NAME, MODE_PRIVATE);
        String userRole = pref.getString(LoginActivity.KEY_USER_ROLE, "siswa");
        String userKelas = pref.getString(LoginActivity.KEY_USER_KELAS, "");

        firebaseManager.getJadwalByHari(hari).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Jadwal> list = new ArrayList<>();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Jadwal j = ds.getValue(Jadwal.class);
                    if (j != null) {
                        // Jika siswa, hanya tampilkan jadwal kelasnya
                        if (userRole.equals("siswa")) {
                            if (j.getKelas() != null && j.getKelas().equalsIgnoreCase(userKelas)) {
                                list.add(j);
                            }
                        } else {
                            // Guru melihat semua (atau nanti bisa difilter juga jika perlu)
                            list.add(j);
                        }
                    }
                }

                if (list.isEmpty()) {
                    recyclerView.setVisibility(View.GONE);
                    tvKosong.setVisibility(View.VISIBLE);
                } else {
                    recyclerView.setVisibility(View.VISIBLE);
                    tvKosong.setVisibility(View.GONE);
                }

                if (adapter == null) {
                    adapter = new JadwalAdapter(MainActivity.this, list);
                    adapter.setOnItemClickListener(new JadwalAdapter.OnItemClickListener() {
                        @Override
                        public void onItemClick(Jadwal jadwal) {
                            Intent intent = new Intent(MainActivity.this, DetailJadwalActivity.class);
                            intent.putExtra("id_jadwal", jadwal.getId());
                            startActivity(intent);
                        }

                        @Override
                        public void onItemLongClick(Jadwal jadwal, int position) {
                            SharedPreferences p = getSharedPreferences(LoginActivity.PREF_NAME, MODE_PRIVATE);
                            if (p.getString(LoginActivity.KEY_USER_ROLE, "siswa").equals("siswa")) {
                                return; // Siswa tidak boleh hapus
                            }
                            new AlertDialog.Builder(MainActivity.this)
                                    .setTitle("Hapus Jadwal")
                                    .setMessage("Hapus " + jadwal.getMataPelajaran() + "?")
                                    .setPositiveButton("Hapus", (dialog, which) -> {
                                        firebaseManager.hapusJadwal(jadwal.getId());
                                    })
                                    .setNegativeButton("Batal", null)
                                    .show();
                        }
                    });
                    recyclerView.setAdapter(adapter);
                } else {
                    adapter.updateData(list);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Handle error
            }
        });
    }

    private int getHariIniIndex() {
        int dayOfWeek = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        switch (dayOfWeek) {
            case Calendar.MONDAY: return 0;
            case Calendar.TUESDAY: return 1;
            case Calendar.WEDNESDAY: return 2;
            case Calendar.THURSDAY: return 3;
            case Calendar.FRIDAY: return 4;
            case Calendar.SATURDAY: return 5;
            default: return 0;
        }
    }
}
