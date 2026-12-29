package com.sekolah.jadwalpelajaran;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.sekolah.jadwalpelajaran.database.FirebaseManager;
import com.sekolah.jadwalpelajaran.model.Nilai;
import com.sekolah.jadwalpelajaran.model.User;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class InputNilaiActivity extends AppCompatActivity {

    private AutoCompleteTextView spinnerSiswa, spinnerMapel;
    private TextInputEditText etNilai, etKeterangan;
    private TextView tvGradePreview, tvKeteranganGrade;
    private ProgressBar progressBar;
    private Button btnSimpan;

    private FirebaseManager firebaseManager;
    private List<User> daftarSiswa = new ArrayList<>();
    private String pengajarId;

    private final String[] MAPEL_LIST = {
            "Matematika", "Bahasa Indonesia", "Bahasa Inggris",
            "Fisika", "Kimia", "Biologi", "Sejarah",
            "Olahraga", "Seni Budaya", "PKn", "Ekonomi", "TIK"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_input_nilai);

        firebaseManager = new FirebaseManager();
        SharedPreferences pref = getSharedPreferences(LoginActivity.PREF_NAME, MODE_PRIVATE);
        try {
            pengajarId = pref.getString(LoginActivity.KEY_USER_ID, "");
        } catch (ClassCastException e) {
            pengajarId = String.valueOf(pref.getAll().get(LoginActivity.KEY_USER_ID));
        }

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setTitle("Input Nilai");
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        spinnerSiswa     = findViewById(R.id.spinnerSiswa);
        spinnerMapel     = findViewById(R.id.spinnerMapel);
        etNilai          = findViewById(R.id.etNilai);
        etKeterangan     = findViewById(R.id.etKeterangan);
        tvGradePreview   = findViewById(R.id.tvGradePreview);
        tvKeteranganGrade= findViewById(R.id.tvKeteranganGrade);
        progressBar      = findViewById(R.id.progressBar);
        btnSimpan        = findViewById(R.id.btnSimpan);

        firebaseManager.getSemuaSiswa().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                daftarSiswa.clear();
                List<String> namaSiswa = new ArrayList<>();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    try {
                        User u = new User();
                        u.setId(ds.getKey());
                        u.setNama(String.valueOf(ds.child("nama").getValue()));
                        u.setUsername(String.valueOf(ds.child("username").getValue()));
                        u.setPassword(String.valueOf(ds.child("password").getValue()));
                        u.setRole(String.valueOf(ds.child("role").getValue()));
                        u.setKelas(String.valueOf(ds.child("kelas").getValue()));
                        u.setFotoProfil(String.valueOf(ds.child("fotoProfil").getValue()));
                        
                        daftarSiswa.add(u);
                        namaSiswa.add(u.getNama() + " (" + u.getKelas() + ")");
                    } catch (Exception e) {
                        android.util.Log.e("InputNilai", "Error parsing user", e);
                    }
                }
                spinnerSiswa.setAdapter(new ArrayAdapter<>(InputNilaiActivity.this,
                        android.R.layout.simple_dropdown_item_1line, namaSiswa));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });

        spinnerMapel.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, MAPEL_LIST));

        etNilai.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            public void onTextChanged(CharSequence s, int st, int b, int c) { updateGradePreview(s.toString()); }
            public void afterTextChanged(android.text.Editable s) {}
        });

        btnSimpan.setOnClickListener(v -> simpanNilai());
    }

    private void updateGradePreview(String nilaiStr) {
        if (nilaiStr.isEmpty()) {
            tvGradePreview.setText("—");
            tvGradePreview.setTextColor(0xFFD8D9E3);
            tvKeteranganGrade.setText("");
            progressBar.setProgress(0);
            return;
        }
        try {
            int nilai = Integer.parseInt(nilaiStr);
            if (nilai < 0 || nilai > 100) {
                tvGradePreview.setText("?");
                tvKeteranganGrade.setText("0–100");
                return;
            }
            String grade = Nilai.hitungGrade(nilai);
            tvGradePreview.setText(grade);
            tvGradePreview.setTextColor(Nilai.warnaGrade(grade));
            progressBar.setProgress(nilai);
            String ket;
            switch (grade) {
                case "A": ket = "Sangat Baik (90–100)"; break;
                case "B": ket = "Baik (80–89)";         break;
                case "C": ket = "Cukup (70–79)";        break;
                case "D": ket = "Kurang (60–69)";       break;
                default:  ket = "Sangat Kurang (< 60)"; break;
            }
            tvKeteranganGrade.setText(ket);
        } catch (NumberFormatException e) {
            tvGradePreview.setText("?");
        }
    }

    private void simpanNilai() {
        String nilaiStr    = etNilai.getText().toString().trim();
        String mapel       = spinnerMapel.getText().toString().trim();
        String siswaText   = spinnerSiswa.getText().toString().trim();
        String keterangan  = etKeterangan.getText().toString().trim();

        if (siswaText.isEmpty()) { spinnerSiswa.setError("Pilih siswa dulu"); return; }
        if (mapel.isEmpty())     { spinnerMapel.setError("Pilih mata pelajaran"); return; }
        if (nilaiStr.isEmpty())  { etNilai.setError("Nilai wajib diisi"); return; }

        int nilaiAngka;
        try {
            nilaiAngka = Integer.parseInt(nilaiStr);
            if (nilaiAngka < 0 || nilaiAngka > 100) { etNilai.setError("Nilai harus 0–100"); return; }
        } catch (NumberFormatException e) { etNilai.setError("Nilai harus angka"); return; }

        int indexSiswa = -1;
        for (int i = 0; i < daftarSiswa.size(); i++) {
            if (siswaText.startsWith(daftarSiswa.get(i).getNama())) { indexSiswa = i; break; }
        }
        if (indexSiswa == -1) { spinnerSiswa.setError("Pilih siswa dari daftar"); return; }

        User siswa   = daftarSiswa.get(indexSiswa);
        String grade = Nilai.hitungGrade(nilaiAngka);
        String tgl   = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        Nilai nilai = new Nilai(null, siswa.getId(), siswa.getNama(), mapel,
                siswa.getKelas(), nilaiAngka, grade, keterangan, tgl, pengajarId);
        firebaseManager.tambahNilai(nilai);

        Toast.makeText(this, "✓ Nilai " + siswa.getNama() + " disimpan! Grade: " + grade,
                Toast.LENGTH_SHORT).show();

        spinnerSiswa.setText(""); spinnerMapel.setText("");
        etNilai.setText(""); etKeterangan.setText("");
        tvGradePreview.setText("—"); tvGradePreview.setTextColor(0xFFD8D9E3);
        tvKeteranganGrade.setText(""); progressBar.setProgress(0);
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }
}
