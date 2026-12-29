package com.sekolah.jadwalpelajaran;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.sekolah.jadwalpelajaran.database.FirebaseManager;
import com.sekolah.jadwalpelajaran.model.User;

public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText etNama, etUsername, etPassword;
    private AutoCompleteTextView etKelas;
    private TextInputLayout tilKelas;
    private Button btnRegister;
    private TextView tvLogin, tvRegSiswa, tvRegPengajar, tvRegWali;
    private FirebaseManager firebaseManager;
    
    private String selectedRole = "siswa";

    private final String[] KELAS_LIST = {
            "10-A", "10-B", "10-C", "10-D",
            "11-A", "11-B", "11-C", "11-D",
            "12-A", "12-B", "12-C", "12-D"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        firebaseManager = new FirebaseManager();

        etNama = findViewById(R.id.etNama);
        etKelas = findViewById(R.id.etKelas);
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        tilKelas = findViewById(R.id.tilKelas);
        btnRegister = findViewById(R.id.btnRegister);
        tvLogin = findViewById(R.id.tvLogin);
        tvRegSiswa = findViewById(R.id.tvRegSiswa);
        tvRegPengajar = findViewById(R.id.tvRegPengajar);
        tvRegWali = findViewById(R.id.tvRegWali);

        ArrayAdapter<String> kelasAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, KELAS_LIST);
        etKelas.setAdapter(kelasAdapter);

        updateRoleUI();

        tvRegSiswa.setOnClickListener(v -> {
            selectedRole = "siswa";
            updateRoleUI();
        });

        tvRegPengajar.setOnClickListener(v -> {
            selectedRole = "pengajar";
            updateRoleUI();
        });

        tvRegWali.setOnClickListener(v -> {
            selectedRole = "wali";
            updateRoleUI();
        });

        btnRegister.setOnClickListener(v -> doRegister());
        tvLogin.setOnClickListener(v -> finish());
    }

    private void updateRoleUI() {
        // Reset all
        tvRegSiswa.setBackgroundResource(R.drawable.bg_role_inactive);
        tvRegSiswa.setTextColor(0xFF1565C0);
        tvRegPengajar.setBackgroundResource(R.drawable.bg_role_inactive);
        tvRegPengajar.setTextColor(0xFF1565C0);
        tvRegWali.setBackgroundResource(R.drawable.bg_role_inactive);
        tvRegWali.setTextColor(0xFF1565C0);

        if (selectedRole.equals("siswa")) {
            tvRegSiswa.setBackgroundResource(R.drawable.bg_role_active);
            tvRegSiswa.setTextColor(0xFFFFFFFF);
            tilKelas.setVisibility(View.VISIBLE);
            tilKelas.setHint("Pilih Kelas *");
        } else if (selectedRole.equals("wali")) {
            tvRegWali.setBackgroundResource(R.drawable.bg_role_active);
            tvRegWali.setTextColor(0xFFFFFFFF);
            tilKelas.setVisibility(View.VISIBLE);
            tilKelas.setHint("Wali Kelas dari *");
        } else {
            tvRegPengajar.setBackgroundResource(R.drawable.bg_role_active);
            tvRegPengajar.setTextColor(0xFFFFFFFF);
            tilKelas.setVisibility(View.GONE);
        }
    }

    private void doRegister() {
        String nama = etNama.getText().toString().trim();
        String kelas = selectedRole.equals("pengajar") ? "Guru" : etKelas.getText().toString().trim();
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (nama.isEmpty() || username.isEmpty() || password.isEmpty() || (!selectedRole.equals("pengajar") && kelas.isEmpty())) {
            Toast.makeText(this, "Semua field harus diisi!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedRole.equals("pengajar") || selectedRole.equals("wali")) {
            String roleText = selectedRole.equals("wali") ? "Wali Kelas" : "Pengajar";
            new AlertDialog.Builder(this)
                    .setTitle("Konfirmasi " + roleText)
                    .setMessage("Anda mendaftar sebagai " + roleText + ". Akun ini memerlukan verifikasi Admin sebelum dapat digunakan sepenuhnya. Lanjutkan?")
                    .setPositiveButton("Ya, Daftar", (dialog, which) -> proceedRegister(nama, kelas, username, password))
                    .setNegativeButton("Batal", null)
                    .show();
        } else {
            proceedRegister(nama, kelas, username, password);
        }
    }

    private void proceedRegister(String nama, String kelas, String username, String password) {
        btnRegister.setEnabled(false);
        btnRegister.setText("Loading...");

        User newUser = new User("", nama, username, password, selectedRole, kelas);

        firebaseManager.registerUser(newUser, new FirebaseManager.OnCompleteListener() {
            @Override
            public void onSuccess(String result) {
                if (!selectedRole.equals("siswa")) {
                    Toast.makeText(RegisterActivity.this, "Pendaftaran Berhasil! Menunggu verifikasi admin.", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(RegisterActivity.this, "Registrasi Berhasil! Silakan Login", Toast.LENGTH_LONG).show();
                }
                finish();
            }

            @Override
            public void onFailure(String errorMessage) {
                btnRegister.setEnabled(true);
                btnRegister.setText("Daftar Sekarang");
                Toast.makeText(RegisterActivity.this, "Gagal: " + errorMessage, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
