package com.sekolah.jadwalpelajaran.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.sekolah.jadwalpelajaran.R;
import com.sekolah.jadwalpelajaran.model.Nilai;

import java.util.List;

public class NilaiAdapter extends RecyclerView.Adapter<NilaiAdapter.ViewHolder> {

    private final Context context;
    private final List<Nilai> nilaiList;
    private final boolean showNamaSiswa; // true = mode pengajar, false = mode siswa

    public NilaiAdapter(Context context, List<Nilai> nilaiList, boolean showNamaSiswa) {
        this.context = context;
        this.nilaiList = nilaiList;
        this.showNamaSiswa = showNamaSiswa;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_nilai, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Nilai n = nilaiList.get(position);

        h.tvMapel.setText(n.getMataPelajaran());
        h.tvNilaiAngka.setText(String.valueOf(n.getNilaiAngka()));
        h.tvGrade.setText(n.getGrade());
        h.tvGrade.setTextColor(Nilai.warnaGrade(n.getGrade()));
        h.tvKelas.setText(n.getKelas());
        h.tvTanggal.setText(n.getTanggal());

        if (showNamaSiswa) {
            h.tvNamaSiswa.setVisibility(View.VISIBLE);
            h.tvNamaSiswa.setText(n.getNamaSiswa());
        } else {
            h.tvNamaSiswa.setVisibility(View.GONE);
        }

        if (n.getKeterangan() != null && !n.getKeterangan().isEmpty()) {
            h.tvKeterangan.setVisibility(View.VISIBLE);
            h.tvKeterangan.setText(n.getKeterangan());
        } else {
            h.tvKeterangan.setVisibility(View.GONE);
        }

        // Warna border kiri berdasarkan grade
        h.stripeView.setBackgroundColor(Nilai.warnaGrade(n.getGrade()));
    }

    @Override
    public int getItemCount() { return nilaiList.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        View stripeView;
        TextView tvNamaSiswa, tvMapel, tvNilaiAngka, tvGrade, tvKelas, tvTanggal, tvKeterangan;

        public ViewHolder(@NonNull View v) {
            super(v);
            cardView = v.findViewById(R.id.cardView);
            stripeView = v.findViewById(R.id.stripeView);
            tvNamaSiswa = v.findViewById(R.id.tvNamaSiswa);
            tvMapel = v.findViewById(R.id.tvMapel);
            tvNilaiAngka = v.findViewById(R.id.tvNilaiAngka);
            tvGrade = v.findViewById(R.id.tvGrade);
            tvKelas = v.findViewById(R.id.tvKelas);
            tvTanggal = v.findViewById(R.id.tvTanggal);
            tvKeterangan = v.findViewById(R.id.tvKeterangan);
        }
    }
}
