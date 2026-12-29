package com.sekolah.jadwalpelajaran;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.sekolah.jadwalpelajaran.database.FirebaseManager;
import com.sekolah.jadwalpelajaran.model.Jadwal;

import java.util.ArrayList;
import java.util.List;

public class RingkasanActivity extends AppCompatActivity {

    private LinearLayout containerRingkasan;
    private FirebaseManager firebaseManager;

    private final String[] HARI = {"Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"};
    private final String[] EMOJI_HARI = {"🌅", "☀️", "🌤️", "⛅", "🎉", "🏖️"};

    private static final int[][] WARNA_TEMA = {
            {0xFF1565C0, 0xFFE3F2FD},
            {0xFF2E7D32, 0xFFE8F5E9},
            {0xFF6A1B9A, 0xFFF3E5F5},
            {0xFFE65100, 0xFFFFF3E0},
            {0xFFC62828, 0xFFFFEBEE},
            {0xFF00695C, 0xFFE0F2F1},
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ringkasan);

        firebaseManager = new FirebaseManager();
        containerRingkasan = findViewById(R.id.containerRingkasan);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setTitle("Ringkasan Mingguan");
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        tampilkanRingkasan();
    }

    private void tampilkanRingkasan() {
        firebaseManager.getJadwalRef().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                containerRingkasan.removeAllViews();
                
                List<Jadwal> allJadwal = new ArrayList<>();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Jadwal j = ds.getValue(Jadwal.class);
                    if (j != null) allJadwal.add(j);
                }

                for (int i = 0; i < HARI.length; i++) {
                    final String hari = HARI[i];
                    List<Jadwal> filtered = new ArrayList<>();
                    for (Jadwal j : allJadwal) {
                        if (hari.equalsIgnoreCase(j.getHari())) filtered.add(j);
                    }
                    
                    if (filtered.isEmpty()) continue;

                    // Header hari
                    TextView tvHariHeader = new TextView(RingkasanActivity.this);
                    tvHariHeader.setText(EMOJI_HARI[i] + "  " + HARI[i]);
                    tvHariHeader.setTextSize(16f);
                    tvHariHeader.setTextColor(WARNA_TEMA[i % WARNA_TEMA.length][0]);
                    tvHariHeader.setTypeface(null, android.graphics.Typeface.BOLD);

                    LinearLayout.LayoutParams headerParams = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT);
                    headerParams.setMargins(8, 24, 8, 8);
                    tvHariHeader.setLayoutParams(headerParams);
                    containerRingkasan.addView(tvHariHeader);

                    // Row jadwal tiap hari
                    for (Jadwal jadwal : filtered) {
                        int warnaIdx = jadwal.getWarna() % WARNA_TEMA.length;

                        CardView card = new CardView(RingkasanActivity.this);
                        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT);
                        cardParams.setMargins(8, 4, 8, 4);
                        card.setLayoutParams(cardParams);
                        card.setRadius(12f);
                        card.setCardElevation(2f);
                        card.setCardBackgroundColor(WARNA_TEMA[warnaIdx][1]);

                        LinearLayout row = new LinearLayout(RingkasanActivity.this);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setPadding(16, 12, 16, 12);

                        // Stripe
                        android.view.View stripe = new android.view.View(RingkasanActivity.this);
                        LinearLayout.LayoutParams stripeParams = new LinearLayout.LayoutParams(6,
                                LinearLayout.LayoutParams.MATCH_PARENT);
                        stripeParams.setMarginEnd(12);
                        stripe.setLayoutParams(stripeParams);
                        stripe.setBackgroundColor(WARNA_TEMA[warnaIdx][0]);
                        stripe.setMinimumHeight(50);
                        row.addView(stripe);

                        // Nama mapel
                        TextView tvMapel = new TextView(RingkasanActivity.this);
                        tvMapel.setLayoutParams(new LinearLayout.LayoutParams(
                                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                        tvMapel.setText(jadwal.getMataPelajaran());
                        tvMapel.setTextSize(14f);
                        tvMapel.setTextColor(WARNA_TEMA[warnaIdx][0]);
                        tvMapel.setTypeface(null, android.graphics.Typeface.BOLD);
                        row.addView(tvMapel);

                        // Jam
                        TextView tvJam = new TextView(RingkasanActivity.this);
                        tvJam.setText(jadwal.getJamMulai() + "\n" + jadwal.getJamSelesai());
                        tvJam.setTextSize(12f);
                        tvJam.setTextColor(0xFF757575);
                        tvJam.setGravity(android.view.Gravity.END);
                        row.addView(tvJam);

                        card.addView(row);
                        containerRingkasan.addView(card);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
