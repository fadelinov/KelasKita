package com.sekolah.jadwalpelajaran.model;

public class Presensi {
    private String id;
    private String userId;
    private String tanggal;
    private String status;
    private String fotoPath;

    public Presensi() {}

    public Presensi(String id, String userId, String tanggal, String status, String fotoPath) {
        this.id = id;
        this.userId = userId;
        this.tanggal = tanggal;
        this.status = status;
        this.fotoPath = fotoPath;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getTanggal() { return tanggal; }
    public void setTanggal(String tanggal) { this.tanggal = tanggal; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getFotoPath() { return fotoPath; }
    public void setFotoPath(String fotoPath) { this.fotoPath = fotoPath; }
}
