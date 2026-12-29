package com.sekolah.jadwalpelajaran.model;

public class Jadwal {
    private String id;
    private String mataPelajaran;
    private String guru;
    private String hari;
    private String jamMulai;
    private String jamSelesai;
    private String ruangan;
    private String kelas;
    private int warna;

    public Jadwal() {}

    public Jadwal(String id, String mataPelajaran, String guru, String hari,
                  String jamMulai, String jamSelesai, String ruangan, String kelas, int warna) {
        this.id = id;
        this.mataPelajaran = mataPelajaran;
        this.guru = guru;
        this.hari = hari;
        this.jamMulai = jamMulai;
        this.jamSelesai = jamSelesai;
        this.ruangan = ruangan;
        this.kelas = kelas;
        this.warna = warna;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getMataPelajaran() { return mataPelajaran; }
    public void setMataPelajaran(String mataPelajaran) { this.mataPelajaran = mataPelajaran; }

    public String getGuru() { return guru; }
    public void setGuru(String guru) { this.guru = guru; }

    public String getHari() { return hari; }
    public void setHari(String hari) { this.hari = hari; }

    public String getJamMulai() { return jamMulai; }
    public void setJamMulai(String jamMulai) { this.jamMulai = jamMulai; }

    public String getJamSelesai() { return jamSelesai; }
    public void setJamSelesai(String jamSelesai) { this.jamSelesai = jamSelesai; }

    public String getRuangan() { return ruangan; }
    public void setRuangan(String ruangan) { this.ruangan = ruangan; }

    public String getKelas() { return kelas; }
    public void setKelas(String kelas) { this.kelas = kelas; }

    public int getWarna() { return warna; }
    public void setWarna(int warna) { this.warna = warna; }
}
