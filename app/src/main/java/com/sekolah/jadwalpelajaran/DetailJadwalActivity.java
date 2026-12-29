package com.sekolah.jadwalpelajaran;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.sekolah.jadwalpelajaran.database.FirebaseManager;
import com.sekolah.jadwalpelajaran.model.Jadwal;

public class DetailJadwalActivity extends AppCompatActivity {

    private FirebaseManager firebaseManager;
    private Jadwal jadwal;

    private static final int[][] WARNA_TEMA = {
            {0xFF1565C0, 0xFFE3F2FD},
            {0xFF2E7D32, 0xFFE8F5E9},
            {0xFF6A1B9A, 0xFFF3E5F5},
            {0xFFE65100, 0xFFFFF3E0},
            {0xFFC62828, 0xFFFFEBEE},
            {0xFF00695C, 0xFFE0F2F1},
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail_jadwal);

        firebaseManager = new FirebaseManager();

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        String idJadwal = getIntent().getStringExtra("id_jadwal");
        if (idJadwal == null) {
            finish();
            return;
        }

        firebaseManager.getJadwalRef().child(idJadwal).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                jadwal = snapshot.getValue(Jadwal.class);
                if (jadwal == null) {
                    finish();
                    return;
                }
                tampilkanDetail();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                finish();
            }
        });
    }

    private void tampilkanDetail() {
        int warnaIdx = jadwal.getWarna() % WARNA_TEMA.length;
        int warnaStripe = WARNA_TEMA[warnaIdx][0];
        int warnaBg = WARNA_TEMA[warnaIdx][1];

        getSupportActionBar().setTitle(jadwal.getMataPelajaran());

        MaterialCardView headerCard = findViewById(R.id.headerCard);
        headerCard.setCardBackgroundColor(warnaStripe);

        TextView tvNamaMapel = findViewById(R.id.tvNamaMapel);
        TextView tvHariDetail = findViewById(R.id.tvHariDetail);
        TextView tvJamDetail = findViewById(R.id.tvJamDetail);
        TextView tvGuruDetail = findViewById(R.id.tvGuruDetail);
        TextView tvRuanganDetail = findViewById(R.id.tvRuanganDetail);
        TextView tvKelasDetail = findViewById(R.id.tvKelasDetail);

        tvNamaMapel.setText(jadwal.getMataPelajaran());
        tvHariDetail.setText(jadwal.getHari());
        tvJamDetail.setText(jadwal.getJamMulai() + " – " + jadwal.getJamSelesai());
        tvGuruDetail.setText(jadwal.getGuru() != null && !jadwal.getGuru().isEmpty()
                ? jadwal.getGuru() : "Tidak ada data");
        tvRuanganDetail.setText(jadwal.getRuangan() != null && !jadwal.getRuangan().isEmpty()
                ? jadwal.getRuangan() : "Tidak ada data");
        tvKelasDetail.setText(jadwal.getKelas() != null && !jadwal.getKelas().isEmpty()
                ? jadwal.getKelas() : "Tidak ada data");
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_detail, menu);
        
        // Sembunyikan edit/hapus jika role adalah siswa
        android.content.SharedPreferences pref = getSharedPreferences(LoginActivity.PREF_NAME, MODE_PRIVATE);
        if (pref.getString(LoginActivity.KEY_USER_ROLE, "siswa").equals("siswa")) {
            menu.findItem(R.id.action_edit).setVisible(false);
            menu.findItem(R.id.action_hapus).setVisible(false);
        }

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_edit) {
            Intent intent = new Intent(this, TambahJadwalActivity.class);
            intent.putExtra("id_jadwal_edit", jadwal.getId());
            startActivity(intent);
            return true;
        } else if (id == R.id.action_hapus) {
            new AlertDialog.Builder(this)
                    .setTitle("Hapus Jadwal")
                    .setMessage("Yakin ingin menghapus " + jadwal.getMataPelajaran() + "?")
                    .setPositiveButton("Hapus", (d, w) -> {
                        firebaseManager.hapusJadwal(jadwal.getId());
                        finish();
                    })
                    .setNegativeButton("Batal", null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (jadwal != null) {
            firebaseManager.getJadwalRef().child(jadwal.getId()).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    jadwal = snapshot.getValue(Jadwal.class);
                    if (jadwal != null) tampilkanDetail();
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
