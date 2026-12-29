package com.sekolah.jadwalpelajaran.model;

public class Pengumuman {
    private String id;
    private String judul;
    private String pesan;
    private String tanggal;
    private String pengirim;

    public Pengumuman() {}

    public Pengumuman(String id, String judul, String pesan, String tanggal, String pengirim) {
        this.id = id;
        this.judul = judul;
        this.pesan = pesan;
        this.tanggal = tanggal;
        this.pengirim = pengirim;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getJudul() { return judul; }
    public void setJudul(String judul) { this.judul = judul; }
    public String getPesan() { return pesan; }
    public void setPesan(String pesan) { this.pesan = pesan; }
    public String getTanggal() { return tanggal; }
    public void setTanggal(String tanggal) { this.tanggal = tanggal; }
    public String getPengirim() { return pengirim; }
    public void setPengirim(String pengirim) { this.pengirim = pengirim; }
}
