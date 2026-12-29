package com.sekolah.jadwalpelajaran;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.sekolah.jadwalpelajaran.database.FirebaseManager;
import com.sekolah.jadwalpelajaran.model.Presensi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RekapPresensiActivity extends AppCompatActivity {

    private RecyclerView rvPresensi;
    private PresensiAdapter adapter;
    private List<Presensi> presensiList;
    private Map<String, String> userNames;
    private Map<String, String> userKelas;
    private FirebaseManager firebaseManager;
    private ValueEventListener userListener, presensiListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rekap_presensi);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Rekap Presensi Siswa");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        rvPresensi = findViewById(R.id.rvPresensi);
        rvPresensi.setLayoutManager(new LinearLayoutManager(this));

        presensiList = new ArrayList<>();
        userNames = new HashMap<>();
        userKelas = new HashMap<>();
        adapter = new PresensiAdapter(presensiList, userNames, userKelas);
        rvPresensi.setAdapter(adapter);

        firebaseManager = new FirebaseManager();
        loadData();
    }

    private void loadData() {
        SharedPreferences pref = getSharedPreferences(LoginActivity.PREF_NAME, MODE_PRIVATE);
        String myRole = pref.getString(LoginActivity.KEY_USER_ROLE, "");
        String myKelas = pref.getString(LoginActivity.KEY_USER_KELAS, "");

        userListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                userNames.clear();
                userKelas.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String id = ds.getKey();
                    String nama = ds.child("nama").getValue(String.class);
                    String kelas = ds.child("kelas").getValue(String.class);
                    if (id != null && nama != null) {
                        userNames.put(id, nama);
                        userKelas.put(id, kelas);
                    }
                }
                // Load presensi hanya jika belum mulai diload
                if (presensiListener == null) {
                    loadPresensi(myRole, myKelas);
                } else {
                    adapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(RekapPresensiActivity.this, "Gagal memuat data user", Toast.LENGTH_SHORT).show();
            }
        };
        firebaseManager.getUserRef().addValueEventListener(userListener);
    }

    private void loadPresensi(String myRole, String myKelas) {
        presensiListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                presensiList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Presensi p = ds.getValue(Presensi.class);
                    if (p != null) {
                        // FILTER: Jika saya Wali Kelas, hanya ambil siswa di kelas saya
                        if (myRole.equalsIgnoreCase("wali")) {
                            String siswaKelas = userKelas.get(p.getUserId());
                            if (siswaKelas != null && siswaKelas.equalsIgnoreCase(myKelas)) {
                                presensiList.add(p);
                            }
                        } else {
                            // Pengajar biasa/admin melihat semua
                            presensiList.add(p);
                        }
                    }
                }
                
                // Urutkan berdasarkan tanggal (terbaru di atas)
                Collections.sort(presensiList, (p1, p2) -> {
                    if (p1.getTanggal() == null || p2.getTanggal() == null) return 0;
                    return p2.getTanggal().compareTo(p1.getTanggal());
                });

                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(RekapPresensiActivity.this, "Gagal memuat presensi", Toast.LENGTH_SHORT).show();
            }
        };
        firebaseManager.getSemuaPresensi().addValueEventListener(presensiListener);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Bersihkan listener Firebase agar tidak memory leak
        if (userListener != null) {
            firebaseManager.getUserRef().removeEventListener(userListener);
        }
        if (presensiListener != null) {
            firebaseManager.getSemuaPresensi().removeEventListener(presensiListener);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private static class PresensiAdapter extends RecyclerView.Adapter<PresensiAdapter.ViewHolder> {
        private final List<Presensi> list;
        private final Map<String, String> names;
        private final Map<String, String> kelasMap;

        public PresensiAdapter(List<Presensi> list, Map<String, String> names, Map<String, String> kelasMap) {
            this.list = list;
            this.names = names;
            this.kelasMap = kelasMap;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_presensi, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Presensi p = list.get(position);
            String name = names.get(p.getUserId());
            String kelas = kelasMap.get(p.getUserId());
            
            holder.tvName.setText(name != null ? name : "Siswa (ID: " + p.getUserId() + ")");
            if (kelas != null) holder.tvName.setText(holder.tvName.getText() + " (" + kelas + ")");

            holder.tvDate.setText(p.getTanggal());
            holder.tvStatus.setText(p.getStatus());

            // Warna status dinamis
            if (p.getStatus() != null) {
                if (p.getStatus().equalsIgnoreCase("Hadir")) {
                    holder.tvStatus.setTextColor(Color.parseColor("#22C55E")); // Hijau
                } else if (p.getStatus().equalsIgnoreCase("Izin") || p.getStatus().equalsIgnoreCase("Sakit")) {
                    holder.tvStatus.setTextColor(Color.parseColor("#F59E0B")); // Orange
                } else {
                    holder.tvStatus.setTextColor(Color.parseColor("#EF4444")); // Merah
                }
            }

            if (p.getFotoPath() != null && !p.getFotoPath().isEmpty()) {
                if (p.getFotoPath().startsWith("data:image")) {
                    // Jika data adalah Base64
                    String base64Image = p.getFotoPath().split(",")[1];
                    byte[] imageBytes = android.util.Base64.decode(base64Image, android.util.Base64.DEFAULT);
                    Glide.with(holder.itemView.getContext())
                            .asBitmap()
                            .load(imageBytes)
                            .placeholder(R.drawable.ic_launcher_background)
                            .into(holder.ivPhoto);
                } else {
                    // Jika data adalah URL (untuk data lama)
                    Glide.with(holder.itemView.getContext())
                            .load(p.getFotoPath())
                            .placeholder(R.drawable.ic_launcher_background)
                            .error(R.drawable.ic_launcher_background)
                            .into(holder.ivPhoto);
                }
            } else {
                holder.ivPhoto.setImageResource(R.drawable.ic_launcher_background);
            }
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvDate, tvStatus;
            ImageView ivPhoto;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tvStudentName);
                tvDate = itemView.findViewById(R.id.tvDate);
                tvStatus = itemView.findViewById(R.id.tvStatus);
                ivPhoto = itemView.findViewById(R.id.ivPresensiPhoto);
            }
        }
    }
}
