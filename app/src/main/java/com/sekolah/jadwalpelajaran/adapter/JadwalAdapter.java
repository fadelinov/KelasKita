package com.sekolah.jadwalpelajaran.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.sekolah.jadwalpelajaran.R;
import com.sekolah.jadwalpelajaran.model.Jadwal;

import java.util.List;

public class JadwalAdapter extends RecyclerView.Adapter<JadwalAdapter.ViewHolder> {

    private final Context context;
    private List<Jadwal> jadwalList;
    private OnItemClickListener listener;

    private static final int[][] WARNA_TEMA = {
            {0xFF1565C0, 0xFFE3F2FD},  // Biru (Senin)
            {0xFF2E7D32, 0xFFE8F5E9},  // Hijau (Selasa)
            {0xFF6A1B9A, 0xFFF3E5F5},  // Ungu (Rabu)
            {0xFFE65100, 0xFFFFF3E0},  // Oranye (Kamis)
            {0xFFC62828, 0xFFFFEBEE},  // Merah (Jumat)
            {0xFF00695C, 0xFFE0F2F1},  // Teal (Sabtu)
    };

    public static int getWarnaIndexByHari(String hari) {
        if (hari == null) return 0;
        switch (hari) {
            case "Senin": return 0;
            case "Selasa": return 1;
            case "Rabu": return 2;
            case "Kamis": return 3;
            case "Jumat": return 4;
            case "Sabtu": return 5;
            default: return 0;
        }
    }

    public interface OnItemClickListener {
        void onItemClick(Jadwal jadwal);
        void onItemLongClick(Jadwal jadwal, int position);
    }

    public JadwalAdapter(Context context, List<Jadwal> jadwalList) {
        this.context = context;
        this.jadwalList = jadwalList;
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_jadwal, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Jadwal jadwal = jadwalList.get(position);
        
        // Pilih warna berdasarkan hari
        int warnaIdx = getWarnaIndexByHari(jadwal.getHari());
        int warnaStripe = WARNA_TEMA[warnaIdx][0];
        int warnaBg = WARNA_TEMA[warnaIdx][1];

        holder.tvMataPelajaran.setText(jadwal.getMataPelajaran());
        holder.tvGuru.setText(jadwal.getGuru() != null ? jadwal.getGuru() : "-");
        holder.tvJam.setText(jadwal.getJamMulai() + " – " + jadwal.getJamSelesai());
        holder.tvRuangan.setText(jadwal.getRuangan() != null ? jadwal.getRuangan() : "-");
        holder.tvKelas.setText(jadwal.getKelas() != null ? jadwal.getKelas() : "");

        holder.stripeView.setBackgroundColor(warnaStripe);
        holder.cardView.setCardBackgroundColor(warnaBg);
        holder.tvMataPelajaran.setTextColor(warnaStripe);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(jadwal);
        });
        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) listener.onItemLongClick(jadwal, holder.getAdapterPosition());
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return jadwalList.size();
    }

    public void updateData(List<Jadwal> newList) {
        this.jadwalList = newList;
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        View stripeView;
        TextView tvMataPelajaran, tvGuru, tvJam, tvRuangan, tvKelas;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardView);
            stripeView = itemView.findViewById(R.id.stripeView);
            tvMataPelajaran = itemView.findViewById(R.id.tvMataPelajaran);
            tvGuru = itemView.findViewById(R.id.tvGuru);
            tvJam = itemView.findViewById(R.id.tvJam);
            tvRuangan = itemView.findViewById(R.id.tvRuangan);
            tvKelas = itemView.findViewById(R.id.tvKelas);
        }
    }
}
