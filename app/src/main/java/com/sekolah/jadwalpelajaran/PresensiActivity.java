package com.sekolah.jadwalpelajaran;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import androidx.exifinterface.media.ExifInterface;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.common.util.concurrent.ListenableFuture;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.sekolah.jadwalpelajaran.database.FirebaseManager;
import com.sekolah.jadwalpelajaran.model.Presensi;

import java.io.File;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PresensiActivity extends AppCompatActivity {

    private static final int PERMISSION_CODE_CAMERA = 1001;
    private static final String TAG = "PresensiActivity";

    private PreviewView previewView;
    private ImageView ivPhotoResult;
    private View cardCameraPreview, cardPhotoResult;
    private TextView tvScanStatus;
    private CardView btnAmbilFoto, btnFotoUlang, btnKirimPresensi;
    private View layoutConfirm;
    private ProgressBar progressKehadiran;
    private TextView tvPersenKehadiran;
    private TextView tvJmlHadir, tvJmlIzin, tvJmlAbsen;
    private RecyclerView rvHistory;
    private TextView tvEmptyHistory;
    private HistoryAdapter historyAdapter;
    private java.util.List<Presensi> historyList = new java.util.ArrayList<>();

    private FirebaseManager firebaseManager;
    private ImageCapture imageCapture;
    private ExecutorService cameraExecutor;
    private boolean isProcessing = false;
    private File photoFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_presensi);

        firebaseManager = new FirebaseManager();

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Presensi Foto Wajah");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        previewView = findViewById(R.id.previewView);
        ivPhotoResult = findViewById(R.id.ivPhotoResult);
        cardCameraPreview = findViewById(R.id.cardCameraPreview);
        cardPhotoResult = findViewById(R.id.cardPhotoResult);
        tvScanStatus = findViewById(R.id.tvScanStatus);
        btnAmbilFoto = findViewById(R.id.btnAmbilFoto);
        btnFotoUlang = findViewById(R.id.btnFotoUlang);
        btnKirimPresensi = findViewById(R.id.btnKirimPresensi);
        layoutConfirm = findViewById(R.id.layoutConfirm);
        progressKehadiran = findViewById(R.id.progressKehadiran);
        tvPersenKehadiran = findViewById(R.id.tvPersenKehadiran);
        tvJmlHadir = findViewById(R.id.tvJmlHadir);
        tvJmlIzin = findViewById(R.id.tvJmlIzin);
        tvJmlAbsen = findViewById(R.id.tvJmlAbsen);
        rvHistory = findViewById(R.id.rvHistoryPresensi);
        tvEmptyHistory = findViewById(R.id.tvEmptyHistory);

        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        historyAdapter = new HistoryAdapter(historyList);
        rvHistory.setAdapter(historyAdapter);

        cameraExecutor = Executors.newSingleThreadExecutor();

        SharedPreferences pref = getSharedPreferences(LoginActivity.PREF_NAME, MODE_PRIVATE);
        String nama = "";
        try {
            nama = pref.getString(LoginActivity.KEY_USER_NAMA, "Siswa");
        } catch (ClassCastException e) {
            nama = String.valueOf(pref.getAll().get(LoginActivity.KEY_USER_NAMA));
        }
        
        TextView tvInfoMapel = findViewById(R.id.tvInfoMapel);
        tvInfoMapel.setText("Halo, " + nama + ". Silakan ambil foto.");

        if (allPermissionsGranted()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, PERMISSION_CODE_CAMERA);
        }

        btnAmbilFoto.setOnClickListener(v -> takePhoto());
        btnFotoUlang.setOnClickListener(v -> resetCamera());
        btnKirimPresensi.setOnClickListener(v -> submitPresensi());

        checkSudahPresensiToday();
        updateRekapUI();
    }

    private boolean sudahPresensiToday = false;

    private void checkSudahPresensiToday() {
        SharedPreferences pref = getSharedPreferences(LoginActivity.PREF_NAME, MODE_PRIVATE);
        String userIdValue = "";
        try {
            userIdValue = pref.getString(LoginActivity.KEY_USER_ID, "");
        } catch (ClassCastException e) {
            userIdValue = String.valueOf(pref.getAll().get(LoginActivity.KEY_USER_ID));
        }
        final String userId = userIdValue;
        final String tglHariIni = new java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(new java.util.Date());

        firebaseManager.getPresensiByUser(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                sudahPresensiToday = false;
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String tgl = String.valueOf(ds.child("tanggal").getValue());
                    String status = String.valueOf(ds.child("status").getValue());
                    // Jika tanggal mengandung hari ini dan statusnya Hadir
                    if (tgl.contains(tglHariIni) && "Hadir".equalsIgnoreCase(status)) {
                        sudahPresensiToday = true;
                        break;
                    }
                }

                if (sudahPresensiToday) {
                    btnAmbilFoto.setEnabled(false);
                    btnAmbilFoto.setAlpha(0.5f);
                    btnKirimPresensi.setEnabled(false);
                    btnKirimPresensi.setAlpha(0.5f);
                    tvScanStatus.setText("Anda sudah melakukan presensi hari ini.");
                    tvScanStatus.setTextColor(0xFF22C55E); // Hijau
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                imageCapture = new ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build();

                CameraSelector cameraSelector = new CameraSelector.Builder()
                        .requireLensFacing(CameraSelector.LENS_FACING_FRONT)
                        .build();

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture);

            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Gagal memulai kamera", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void takePhoto() {
        if (imageCapture == null) return;

        photoFile = new File(getExternalFilesDir(null), "presensi_" + System.currentTimeMillis() + ".jpg");
        ImageCapture.OutputFileOptions outputOptions = new ImageCapture.OutputFileOptions.Builder(photoFile).build();

        tvScanStatus.setText("Mengambil foto...");
        btnAmbilFoto.setEnabled(false);

        imageCapture.takePicture(outputOptions, ContextCompat.getMainExecutor(this), new ImageCapture.OnImageSavedCallback() {
            @Override
            public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
                Bitmap bitmap = loadCorrectedBitmap(photoFile.getAbsolutePath());
                ivPhotoResult.setImageBitmap(bitmap);

                cardCameraPreview.setVisibility(View.GONE);
                cardPhotoResult.setVisibility(View.VISIBLE);
                btnAmbilFoto.setVisibility(View.GONE);
                layoutConfirm.setVisibility(View.VISIBLE);
                
                tvScanStatus.setText("Foto berhasil diambil. Kirim sekarang?");
                tvScanStatus.setTextColor(0xFF2170E4);
            }

            @Override
            public void onError(@NonNull ImageCaptureException exception) {
                Log.e(TAG, "Gagal ambil foto: " + exception.getMessage(), exception);
                btnAmbilFoto.setEnabled(true);
                tvScanStatus.setText("Gagal mengambil foto. Coba lagi.");
            }
        });
    }

    private Bitmap loadCorrectedBitmap(String filePath) {
        Bitmap bitmap = BitmapFactory.decodeFile(filePath);
        if (bitmap == null) return null;
        
        try {
            ExifInterface exif = new ExifInterface(filePath);
            int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);

            Matrix matrix = new Matrix();
            boolean needRotation = true;
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    matrix.postRotate(90);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    matrix.postRotate(180);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    matrix.postRotate(270);
                    break;
                case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                    matrix.postScale(-1, 1);
                    break;
                case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                    matrix.postScale(1, -1);
                    break;
                default:
                    needRotation = false;
                    break;
            }
            
            if (needRotation) {
                Bitmap rotatedBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
                if (rotatedBitmap != bitmap) {
                    bitmap.recycle();
                }
                return rotatedBitmap;
            }
            return bitmap;
        } catch (Exception e) {
            Log.e(TAG, "Gagal koreksi rotasi: " + e.getMessage());
            return bitmap;
        }
    }

    private void resetCamera() {
        cardCameraPreview.setVisibility(View.VISIBLE);
        cardPhotoResult.setVisibility(View.GONE);
        btnAmbilFoto.setVisibility(View.VISIBLE);
        btnAmbilFoto.setEnabled(true);
        layoutConfirm.setVisibility(View.GONE);
        tvScanStatus.setText("Posisikan wajah di tengah dan tekan tombol foto");
    }

    private void submitPresensi() {
        if (isProcessing || sudahPresensiToday) {
            if (sudahPresensiToday) Toast.makeText(this, "Anda sudah absen hari ini", Toast.LENGTH_SHORT).show();
            return;
        }
        isProcessing = true;

        tvScanStatus.setText("Mengirim data presensi...");
        btnKirimPresensi.setEnabled(false);
        btnFotoUlang.setEnabled(false);

        SharedPreferences pref = getSharedPreferences(LoginActivity.PREF_NAME, MODE_PRIVATE);
        String userIdValue = "";
        try {
            userIdValue = pref.getString(LoginActivity.KEY_USER_ID, "");
        } catch (ClassCastException e) {
            userIdValue = String.valueOf(pref.getAll().get(LoginActivity.KEY_USER_ID));
        }
        final String userId = userIdValue;

        // SOLUSI GRATIS: Ubah foto jadi Base64 (Teks) agar tidak perlu bayar Firebase Storage
        if (photoFile != null && photoFile.exists()) {
            new Thread(() -> {
                try {
                    // 1. Ambil Bitmap dan Rotasi yang benar
                    Bitmap bitmap = loadCorrectedBitmap(photoFile.getAbsolutePath());
                    if (bitmap == null) throw new Exception("Gagal memuat foto");

                    // 2. Resize jadi kecil (misal lebar 300px) agar database tidak bengkak
                    int width = 300;
                    int height = (int) (bitmap.getHeight() * ((float) width / bitmap.getWidth()));
                    Bitmap scaledBitmap = Bitmap.createScaledBitmap(bitmap, width, height, true);

                    // 3. Kompres ke JPEG (Kualitas 60%)
                    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                    scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 60, baos);
                    byte[] b = baos.toByteArray();
                    
                    // 4. Encode ke String Base64
                    String encodedImage = android.util.Base64.encodeToString(b, android.util.Base64.DEFAULT);
                    String finalImageString = "data:image/jpeg;base64," + encodedImage;

                    // 5. Kirim ke Realtime Database
                    runOnUiThread(() -> {
                        firebaseManager.tambahPresensi(userId, "Hadir", finalImageString);
                        handleSuccess();
                    });

                } catch (Exception e) {
                    runOnUiThread(() -> {
                        isProcessing = false;
                        btnKirimPresensi.setEnabled(true);
                        btnFotoUlang.setEnabled(true);
                        Toast.makeText(this, "Gagal memproses foto: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
                }
            }).start();
        } else {
            firebaseManager.tambahPresensi(userId, "Hadir", "");
            handleSuccess();
        }
    }

    private void handleSuccess() {
        Toast.makeText(this, "Presensi berhasil dikirim!", Toast.LENGTH_SHORT).show();
        tvScanStatus.setText("✓ Presensi Berhasil Terkirim");
        tvScanStatus.setTextColor(0xFF22C55E);
        
        updateRekapUI();
        
        // Disable buttons after success
        btnKirimPresensi.setEnabled(false);
        btnKirimPresensi.setAlpha(0.5f);
        
        new Handler().postDelayed(this::finish, 1500);
    }

    private void updateRekapUI() {
        SharedPreferences pref = getSharedPreferences(LoginActivity.PREF_NAME, MODE_PRIVATE);
        String userIdValue = "";
        try {
            userIdValue = pref.getString(LoginActivity.KEY_USER_ID, "");
        } catch (ClassCastException e) {
            userIdValue = String.valueOf(pref.getAll().get(LoginActivity.KEY_USER_ID));
        }
        final String userId = userIdValue;
        
        firebaseManager.getPresensiByUser(userId).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int hadir = 0;
                historyList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Presensi p = ds.getValue(Presensi.class);
                    if (p != null) {
                        historyList.add(p);
                        if ("Hadir".equalsIgnoreCase(p.getStatus())) {
                            hadir++;
                        }
                    }
                }
                
                // Sort history: newest first
                java.util.Collections.sort(historyList, (p1, p2) -> {
                    if (p1.getTanggal() == null || p2.getTanggal() == null) return 0;
                    return p2.getTanggal().compareTo(p1.getTanggal());
                });
                
                historyAdapter.notifyDataSetChanged();
                tvEmptyHistory.setVisibility(historyList.isEmpty() ? View.VISIBLE : View.GONE);
                
                int izin = 0; // Bisa dikembangkan nanti
                int alpa = 0; // Bisa dikembangkan nanti
                int totalHari = 25; // Target hari sekolah sebulan

                tvJmlHadir.setText(String.valueOf(hadir));
                tvJmlIzin.setText(String.valueOf(izin));
                tvJmlAbsen.setText(String.valueOf(alpa));

                int persen = (hadir * 100) / totalHari;
                if (persen > 100) persen = 100;
                
                progressKehadiran.setProgress(persen);
                tvPersenKehadiran.setText(persen + "% kehadiran");
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private static class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {
        private final java.util.List<Presensi> list;

        public HistoryAdapter(java.util.List<Presensi> list) {
            this.list = list;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_presensi_history, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Presensi p = list.get(position);
            holder.tvTitle.setText("Absen Masuk Sekolah");
            holder.tvDate.setText(p.getTanggal());
            holder.tvStatus.setText(p.getStatus());
            
            if ("Hadir".equalsIgnoreCase(p.getStatus())) {
                holder.tvStatus.setTextColor(0xFF22C55E);
                holder.dot.setBackgroundResource(R.drawable.ls_circle_green);
            } else {
                holder.tvStatus.setTextColor(0xFFEF4444);
                holder.dot.setBackgroundColor(0xFFEF4444);
            }
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvTitle, tvDate, tvStatus;
            View dot;
            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvTitle = itemView.findViewById(R.id.tvHistoryTitle);
                tvDate = itemView.findViewById(R.id.tvHistoryDate);
                tvStatus = itemView.findViewById(R.id.tvHistoryStatus);
                dot = itemView.findViewById(R.id.viewStatusDot);
            }
        }
    }

    private boolean allPermissionsGranted() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_CODE_CAMERA) {
            if (allPermissionsGranted()) {
                startCamera();
            } else {
                Toast.makeText(this, "Izin kamera diperlukan untuk presensi", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cameraExecutor.shutdown();
    }
}
