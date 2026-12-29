package com.sekolah.jadwalpelajaran.model;

import android.graphics.Color;

public class Nilai {
    private String id;
    private String siswaId;
    private String namaSiswa;
    private String mataPelajaran;
    private String kelas;
    private int nilaiAngka;
    private String grade;
    private String keterangan;
    private String tanggal;
    private String pengajarId;

    public Nilai() {}

    public Nilai(String id, String siswaId, String namaSiswa, String mataPelajaran, String kelas, int nilaiAngka, String grade, String keterangan, String tanggal, String pengajarId) {
        this.id = id;
        this.siswaId = siswaId;
        this.namaSiswa = namaSiswa;
        this.mataPelajaran = mataPelajaran;
        this.kelas = kelas;
        this.nilaiAngka = nilaiAngka;
        this.grade = grade;
        this.keterangan = keterangan;
        this.tanggal = tanggal;
        this.pengajarId = pengajarId;
    }

    public static String hitungGrade(int nilaiAngka) {
        if (nilaiAngka >= 85) return "A";
        if (nilaiAngka >= 70) return "B";
        if (nilaiAngka >= 55) return "C";
        if (nilaiAngka >= 40) return "D";
        return "E";
    }

    public static int warnaGrade(String grade) {
        if (grade == null) return Color.GRAY;
        switch (grade) {
            case "A": return Color.parseColor("#006C49"); // Hijau
            case "B": return Color.parseColor("#F59E0B"); // Kuning/Orange
            case "C": return Color.parseColor("#0058BE"); // Biru
            case "D": return Color.parseColor("#EF4444"); // Merah
            default: return Color.RED;
        }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSiswaId() { return siswaId; }
    public void setSiswaId(String siswaId) { this.siswaId = siswaId; }
    public String getNamaSiswa() { return namaSiswa; }
    public void setNamaSiswa(String namaSiswa) { this.namaSiswa = namaSiswa; }
    public String getMataPelajaran() { return mataPelajaran; }
    public void setMataPelajaran(String mataPelajaran) { this.mataPelajaran = mataPelajaran; }
    public String getKelas() { return kelas; }
    public void setKelas(String kelas) { this.kelas = kelas; }
    public int getNilaiAngka() { return nilaiAngka; }
    public void setNilaiAngka(int nilaiAngka) { this.nilaiAngka = nilaiAngka; }
    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }
    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }
    public String getTanggal() { return tanggal; }
    public void setTanggal(String tanggal) { this.tanggal = tanggal; }
    public String getPengajarId() { return pengajarId; }
    public void setPengajarId(String pengajarId) { this.pengajarId = pengajarId; }
}
