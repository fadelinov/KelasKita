package com.sekolah.jadwalpelajaran;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.sekolah.jadwalpelajaran.adapter.NilaiAdapter;
import com.sekolah.jadwalpelajaran.database.FirebaseManager;
import com.sekolah.jadwalpelajaran.model.Nilai;

import java.util.ArrayList;
import java.util.List;

public class NilaiSiswaActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private LinearLayout tvKosong;
    private TextView tvRataRata, tvGradeRata;
    private FirebaseManager firebaseManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nilai_siswa);

        firebaseManager = new FirebaseManager();
        SharedPreferences pref = getSharedPreferences(LoginActivity.PREF_NAME, MODE_PRIVATE);
        String siswaId = "";
        try {
            siswaId = pref.getString(LoginActivity.KEY_USER_ID, "");
        } catch (ClassCastException e) {
            siswaId = String.valueOf(pref.getAll().get(LoginActivity.KEY_USER_ID));
        }

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setTitle("Nilai Saya");
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        recyclerView = findViewById(R.id.recyclerView);
        tvKosong = findViewById(R.id.tvKosong);
        tvRataRata = findViewById(R.id.tvRataRata);
        tvGradeRata = findViewById(R.id.tvGradeRata);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        firebaseManager.getNilaiBySiswa(siswaId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Nilai> list = new ArrayList<>();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    try {
                        Nilai n = new Nilai();
                        n.setId(ds.getKey());
                        n.setSiswaId(String.valueOf(ds.child("siswaId").getValue()));
                        n.setNamaSiswa(String.valueOf(ds.child("namaSiswa").getValue()));
                        n.setMataPelajaran(String.valueOf(ds.child("mataPelajaran").getValue()));
                        n.setKelas(String.valueOf(ds.child("kelas").getValue()));
                        n.setGrade(String.valueOf(ds.child("grade").getValue()));
                        n.setKeterangan(String.valueOf(ds.child("keterangan").getValue()));
                        n.setTanggal(String.valueOf(ds.child("tanggal").getValue()));
                        n.setPengajarId(String.valueOf(ds.child("pengajarId").getValue()));
                        
                        Object val = ds.child("nilaiAngka").getValue();
                        if (val instanceof Long) n.setNilaiAngka(((Long) val).intValue());
                        else if (val instanceof String) n.setNilaiAngka(Integer.parseInt((String) val));
                        
                        list.add(n);
                    } catch (Exception e) {
                        android.util.Log.e("NilaiSiswa", "Error parsing nilai", e);
                    }
                }

                if (list.isEmpty()) {
                    recyclerView.setVisibility(View.GONE);
                    tvKosong.setVisibility(View.VISIBLE);
                    tvRataRata.setText("Rata-rata: —");
                    tvGradeRata.setText("—");
                } else {
                    recyclerView.setVisibility(View.VISIBLE);
                    tvKosong.setVisibility(View.GONE);
                    recyclerView.setAdapter(new NilaiAdapter(NilaiSiswaActivity.this, list, false));

                    // Hitung rata-rata
                    int total = 0;
                    for (Nilai n : list) total += n.getNilaiAngka();
                    int rata = total / list.size();
                    String gradeRata = Nilai.hitungGrade(rata);
                    tvRataRata.setText("Rata-rata: " + rata);
                    tvGradeRata.setText(gradeRata);
                    tvGradeRata.setTextColor(Nilai.warnaGrade(gradeRata));
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }
}
