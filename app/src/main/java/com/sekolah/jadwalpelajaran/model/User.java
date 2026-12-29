package com.sekolah.jadwalpelajaran.model;

public class User {
    private String id;
    private String nama;
    private String username;
    private String password;
    private String role; // "pengajar" atau "siswa"
    private String kelas; // khusus siswa
    private String fotoProfil;
    private boolean verified;

    public User() {}

    public User(String id, String nama, String username, String password, String role, String kelas) {
        this.id = id;
        this.nama = nama;
        this.username = username;
        this.password = password;
        this.role = role;
        this.kelas = kelas;
        this.verified = role.equals("siswa"); // Siswa otomatis verified, pengajar tidak
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getKelas() { return kelas; }
    public void setKelas(String kelas) { this.kelas = kelas; }
    public String getFotoProfil() { return fotoProfil; }
    public void setFotoProfil(String fotoProfil) { this.fotoProfil = fotoProfil; }
    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }
}
