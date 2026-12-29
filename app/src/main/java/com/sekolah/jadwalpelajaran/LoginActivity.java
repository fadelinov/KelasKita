package com.sekolah.jadwalpelajaran;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.sekolah.jadwalpelajaran.database.FirebaseManager;
import com.sekolah.jadwalpelajaran.model.User;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etUsername, etPassword;
    private Button btnLogin;
    private TextView tvPengajar, tvSiswa;
    private String roleSelected = "siswa";

    private FirebaseManager firebaseManager;

    public static final String PREF_NAME = "UserSession";
    public static final String KEY_USER_ID = "user_id";
    public static final String KEY_USER_NAMA = "user_nama";
    public static final String KEY_USER_ROLE = "user_role";
    public static final String KEY_USER_KELAS = "user_kelas";
    public static final String KEY_IS_LOGIN = "is_login";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Cek kalau sudah login
        SharedPreferences pref = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        if (pref.getBoolean(KEY_IS_LOGIN, false)) {
            goToHome(pref.getString(KEY_USER_ROLE, "siswa"));
            return;
        }

        setContentView(R.layout.activity_login);
        firebaseManager = new FirebaseManager();

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvPengajar = findViewById(R.id.tvPengajar);
        tvSiswa = findViewById(R.id.tvSiswa);

        setRoleSelected("siswa");

        tvPengajar.setOnClickListener(v -> setRoleSelected("pengajar"));
        tvSiswa.setOnClickListener(v -> setRoleSelected("siswa"));

        findViewById(R.id.tvDaftar).setOnClickListener(v -> 
                startActivity(new Intent(this, RegisterActivity.class)));

        btnLogin.setOnClickListener(v -> doLogin());
    }

    private void setRoleSelected(String role) {
        roleSelected = role;
        if (role.equals("pengajar")) {
            tvPengajar.setBackgroundResource(R.drawable.bg_role_active);
            tvSiswa.setBackgroundResource(R.drawable.bg_role_inactive);
            tvPengajar.setTextColor(0xFFFFFFFF);
            tvSiswa.setTextColor(0xFF1565C0);
        } else {
            tvSiswa.setBackgroundResource(R.drawable.bg_role_active);
            tvPengajar.setBackgroundResource(R.drawable.bg_role_inactive);
            tvSiswa.setTextColor(0xFFFFFFFF);
            tvPengajar.setTextColor(0xFF1565C0);
        }
    }

    private void doLogin() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (username.isEmpty()) { etUsername.setError("Username wajib diisi"); return; }
        if (password.isEmpty()) { etPassword.setError("Password wajib diisi"); return; }

        btnLogin.setEnabled(false);
        btnLogin.setText("Loading...");

        firebaseManager.getUserByUsername(username).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                btnLogin.setEnabled(true);
                btnLogin.setText("Login");

                User userFound = null;
                for (DataSnapshot ds : snapshot.getChildren()) {
                    // Mengambil data secara manual untuk menghindari ClassCastException dari Firebase
                    String id = String.valueOf(ds.child("id").getValue());
                    String nama = String.valueOf(ds.child("nama").getValue());
                    String usernameDb = String.valueOf(ds.child("username").getValue());
                    String passwordDb = String.valueOf(ds.child("password").getValue());
                    String role = String.valueOf(ds.child("role").getValue());
                    String kelas = ds.child("kelas").exists() ? String.valueOf(ds.child("kelas").getValue()) : "";
                    
                    // Verifikasi: Benar-benar cek apakah nilai true. Jika tidak ada field 'verified', maka false.
                    boolean isVerified = Boolean.TRUE.equals(ds.child("verified").getValue());

                    if (passwordDb.equals(password)) {
                        if (role.equals("pengajar") && !isVerified) {
                            Toast.makeText(LoginActivity.this, "Akun pengajar Anda belum diverifikasi oleh Admin!", Toast.LENGTH_LONG).show();
                            btnLogin.setEnabled(true);
                            btnLogin.setText("Login");
                            return;
                        }
                        userFound = new User(id, nama, usernameDb, passwordDb, role, kelas);
                        userFound.setVerified(isVerified);
                        break;
                    }
                }

                if (userFound == null) {
                    Toast.makeText(LoginActivity.this, "Username atau password salah!", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!userFound.getRole().equals(roleSelected)) {
                    Toast.makeText(LoginActivity.this, "Akun ini bukan " + roleSelected + "!", Toast.LENGTH_SHORT).show();
                    return;
                }

                // Simpan sesi
                SharedPreferences.Editor editor = getSharedPreferences(PREF_NAME, MODE_PRIVATE).edit();
                editor.putBoolean(KEY_IS_LOGIN, true);
                editor.putString(KEY_USER_ID, userFound.getId());
                editor.putString(KEY_USER_NAMA, userFound.getNama());
                editor.putString(KEY_USER_ROLE, userFound.getRole());
                editor.putString(KEY_USER_KELAS, userFound.getKelas() != null ? userFound.getKelas() : "");
                editor.apply();

                Toast.makeText(LoginActivity.this, "Selamat datang, " + userFound.getNama() + "!", Toast.LENGTH_SHORT).show();
                goToHome(userFound.getRole());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                btnLogin.setEnabled(true);
                btnLogin.setText("Login");
                Toast.makeText(LoginActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void goToHome(String role) {
        Intent intent;
        if (role.equals("pengajar")) {
            intent = new Intent(this, DashboardPengajarActivity.class);
        } else {
            intent = new Intent(this, DashboardSiswaActivity.class);
        }
        startActivity(intent);
        finish();
    }
}
