package com.sekolah.jadwalpelajaran;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.sekolah.jadwalpelajaran.database.FirebaseManager;
import com.sekolah.jadwalpelajaran.model.Jadwal;

import java.util.Calendar;
import java.util.Locale;
import java.util.Random;

public class TambahJadwalActivity extends AppCompatActivity {

    private TextInputEditText etGuru, etRuangan;
    private AutoCompleteTextView etMataPelajaran, etKelas;
    private TextInputEditText etJamMulai, etJamSelesai;
    private AutoCompleteTextView spinnerHari;
    private Button btnSimpan;

    private FirebaseManager firebaseManager;
    private Jadwal jadwalEdit;
    private boolean isEdit = false;

    private final String[] HARI_LIST = {"Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"};

    private final String[] MAPEL_LIST = {
            "Matematika", "Bahasa Indonesia", "Bahasa Inggris", "Fisika", "Kimia", "Biologi",
            "Sejarah", "Geografi", "Sosiologi", "Ekonomi", "Pendidikan Agama", "PKn",
            "Seni Budaya", "PJOK", "TIK", "Kewirausahaan"
    };

    private final String[] KELAS_LIST = {
            "10-A", "10-B", "10-C", "10-D",
            "11-A", "11-B", "11-C", "11-D",
            "12-A", "12-B", "12-C", "12-D"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tambah_jadwal);

        firebaseManager = new FirebaseManager();

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        etMataPelajaran = findViewById(R.id.etMataPelajaran);
        etGuru = findViewById(R.id.etGuru);
        etRuangan = findViewById(R.id.etRuangan);
        etKelas = findViewById(R.id.etKelas);
        etJamMulai = findViewById(R.id.etJamMulai);
        etJamSelesai = findViewById(R.id.etJamSelesai);
        spinnerHari = findViewById(R.id.spinnerHari);
        btnSimpan = findViewById(R.id.btnSimpan);

        // Setup dropdown hari
        ArrayAdapter<String> hariAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, HARI_LIST);
        spinnerHari.setAdapter(hariAdapter);

        // Setup dropdown mapel
        ArrayAdapter<String> mapelAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, MAPEL_LIST);
        etMataPelajaran.setAdapter(mapelAdapter);

        // Setup dropdown kelas
        ArrayAdapter<String> kelasAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, KELAS_LIST);
        etKelas.setAdapter(kelasAdapter);

        // Cek apakah mode edit
        String editId = getIntent().getStringExtra("id_jadwal_edit");
        String hariDefault = getIntent().getStringExtra("hari_default");

        if (editId != null) {
            isEdit = true;
            getSupportActionBar().setTitle("Edit Jadwal");
            firebaseManager.getJadwalRef().child(editId).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    jadwalEdit = snapshot.getValue(Jadwal.class);
                    if (jadwalEdit != null) {
                        isiFormEdit();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        } else {
            getSupportActionBar().setTitle("Tambah Jadwal");
            if (hariDefault != null) spinnerHari.setText(hariDefault, false);
        }

        // Time Picker untuk jam
        etJamMulai.setOnClickListener(v -> showTimePicker(etJamMulai));
        etJamSelesai.setOnClickListener(v -> showTimePicker(etJamSelesai));

        btnSimpan.setOnClickListener(v -> simpanJadwal());
    }

    private void isiFormEdit() {
        etMataPelajaran.setText(jadwalEdit.getMataPelajaran());
        etGuru.setText(jadwalEdit.getGuru());
        etRuangan.setText(jadwalEdit.getRuangan());
        etKelas.setText(jadwalEdit.getKelas());
        etJamMulai.setText(jadwalEdit.getJamMulai());
        etJamSelesai.setText(jadwalEdit.getJamSelesai());
        spinnerHari.setText(jadwalEdit.getHari(), false);
    }

    private void showTimePicker(TextInputEditText target) {
        Calendar c = Calendar.getInstance();
        
        // Coba ambil jam dari teks yang sudah ada jika valid
        String currentText = target.getText().toString();
        int jam = c.get(Calendar.HOUR_OF_DAY);
        int menit = c.get(Calendar.MINUTE);
        
        if (!currentText.isEmpty() && currentText.contains(":")) {
            try {
                String[] parts = currentText.split(":");
                jam = Integer.parseInt(parts[0]);
                menit = Integer.parseInt(parts[1]);
            } catch (Exception ignored) {}
        }

        TimePickerDialog dialog = new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            target.setText(String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute));
            target.setError(null);
        }, jam, menit, true);
        dialog.show();
    }

    private void simpanJadwal() {
        String mataPelajaran = etMataPelajaran.getText().toString().trim();
        String guru = etGuru.getText().toString().trim();
        String hari = spinnerHari.getText().toString().trim();
        String jamMulai = etJamMulai.getText().toString().trim();
        String jamSelesai = etJamSelesai.getText().toString().trim();
        String ruangan = etRuangan.getText().toString().trim();
        String kelas = etKelas.getText().toString().trim();

        if (mataPelajaran.isEmpty()) {
            etMataPelajaran.setError("Mata pelajaran wajib diisi");
            return;
        }
        if (hari.isEmpty()) {
            spinnerHari.setError("Hari wajib dipilih");
            return;
        }
        if (jamMulai.isEmpty()) {
            etJamMulai.setError("Jam mulai wajib diisi");
            return;
        }
        if (jamSelesai.isEmpty()) {
            etJamSelesai.setError("Jam selesai wajib diisi");
            return;
        }

        int warna = isEdit ? jadwalEdit.getWarna() : new Random().nextInt(6);

        Jadwal jadwal = new Jadwal(
                isEdit ? jadwalEdit.getId() : null,
                mataPelajaran, guru, hari, jamMulai, jamSelesai, ruangan, kelas, warna
        );

        if (isEdit) {
            firebaseManager.updateJadwal(jadwal);
            Toast.makeText(this, "Jadwal berhasil diperbarui!", Toast.LENGTH_SHORT).show();
        } else {
            firebaseManager.tambahJadwal(jadwal);
            Toast.makeText(this, "Jadwal berhasil ditambahkan!", Toast.LENGTH_SHORT).show();
        }
        finish();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
