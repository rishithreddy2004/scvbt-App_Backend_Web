package com.simats.scvbt.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.camera2.CaptureRequest;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Bundle;
import android.util.Size;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.FocusMeteringAction;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.MeteringPoint;
import androidx.camera.core.Preview;
import androidx.camera.camera2.interop.Camera2Interop;
import androidx.camera.camera2.interop.ExperimentalCamera2Interop;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.common.InputImage;
import com.simats.scvbt.databinding.ActivityQrScannerBinding;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@ExperimentalGetImage
@ExperimentalCamera2Interop
public class QrScannerActivity extends AppCompatActivity {
    public static final String EXTRA_QR_PAYLOAD = "qr_payload";

    private ActivityQrScannerBinding binding;
    private final ExecutorService analysisExecutor = Executors.newSingleThreadExecutor();
    private final AtomicBoolean analyzing = new AtomicBoolean(false);
    private BarcodeScanner scanner;
    private Camera camera;
    private ScaleGestureDetector scaleGestureDetector;
    private volatile boolean focusReady;
    private volatile boolean completed;

    private final ActivityResultLauncher<String> cameraPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> { if (granted) startCamera(); else finish(); });

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivityQrScannerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        scanner = BarcodeScanning.getClient(new BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build());
        binding.preview.setScaleType(PreviewView.ScaleType.FILL_CENTER);
        binding.cancelButton.setOnClickListener(view -> finish());
        binding.torchButton.setOnClickListener(view -> toggleTorch());
        scaleGestureDetector = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(@NonNull ScaleGestureDetector detector) {
                if (camera == null) return false;
                androidx.camera.core.ZoomState zoom = camera.getCameraInfo().getZoomState().getValue();
                if (zoom == null) return false;
                camera.getCameraControl().setZoomRatio(clamp(zoom.getZoomRatio() * detector.getScaleFactor(), zoom.getMinZoomRatio(), zoom.getMaxZoomRatio()));
                return true;
            }
        });
        binding.preview.setOnTouchListener((view, event) -> handlePreviewTouch(event));
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) startCamera();
        else cameraPermission.launch(Manifest.permission.CAMERA);
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                ProcessCameraProvider provider = future.get();
                Preview.Builder previewBuilder = new Preview.Builder()
                        .setTargetResolution(new Size(1920, 1080));
                applyCameraQualityDefaults(previewBuilder);
                ImageAnalysis.Builder analysisBuilder = new ImageAnalysis.Builder()
                        .setTargetResolution(new Size(1280, 720))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST);
                applyCameraQualityDefaults(analysisBuilder);
                Preview preview = previewBuilder.build();
                ImageAnalysis analysis = analysisBuilder.build();
                analysis.setAnalyzer(analysisExecutor, this::analyze);
                provider.unbindAll();
                camera = provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis);
                preview.setSurfaceProvider(binding.preview.getSurfaceProvider());
                boolean flash = camera.getCameraInfo().hasFlashUnit();
                binding.torchButton.setVisibility(flash ? View.VISIBLE : View.GONE);
                binding.status.setText("Focusing scanner.");
                binding.preview.postDelayed(() -> focusAt(binding.preview.getWidth() / 2f, binding.preview.getHeight() / 2f, true), 350);
            } catch (Exception exception) {
                binding.status.setText("Camera unavailable.");
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void analyze(@NonNull ImageProxy proxy) {
        if (completed || !focusReady || !analyzing.compareAndSet(false, true)) {
            proxy.close();
            return;
        }
        android.media.Image image = proxy.getImage();
        if (image == null) {
            analyzing.set(false);
            proxy.close();
            return;
        }
        InputImage input = InputImage.fromMediaImage(image, proxy.getImageInfo().getRotationDegrees());
        scanner.process(input)
                .addOnSuccessListener(codes -> {
                    for (Barcode code : codes) {
                        String value = code.getRawValue();
                        if (value != null && isInsideScanRegion(code, proxy)) {
                            complete(value);
                            break;
                        }
                    }
                    if (!completed) runOnUiThread(() -> binding.status.setText("Hold the QR code inside the frame."));
                })
                .addOnFailureListener(ignored -> { })
                .addOnCompleteListener(task -> {
                    analyzing.set(false);
                    proxy.close();
                });
    }

    private boolean isInsideScanRegion(Barcode code, ImageProxy proxy) {
        Rect box = code.getBoundingBox();
        if (box == null) return true;
        int rotation = proxy.getImageInfo().getRotationDegrees();
        float imageWidth = rotation == 90 || rotation == 270 ? proxy.getHeight() : proxy.getWidth();
        float imageHeight = rotation == 90 || rotation == 270 ? proxy.getWidth() : proxy.getHeight();
        float cx = box.exactCenterX() / Math.max(1f, imageWidth);
        float cy = box.exactCenterY() / Math.max(1f, imageHeight);
        RectF frame = binding.overlay.frameRect();
        float left = frame.left / Math.max(1f, binding.overlay.getWidth());
        float right = frame.right / Math.max(1f, binding.overlay.getWidth());
        float top = frame.top / Math.max(1f, binding.overlay.getHeight());
        float bottom = frame.bottom / Math.max(1f, binding.overlay.getHeight());
        return cx >= left && cx <= right && cy >= top && cy <= bottom;
    }

    private boolean handlePreviewTouch(MotionEvent event) {
        scaleGestureDetector.onTouchEvent(event);
        if (event.getAction() == MotionEvent.ACTION_UP && !scaleGestureDetector.isInProgress() && binding.overlay.frameRect().contains(event.getX(), event.getY())) {
            focusAt(event.getX(), event.getY(), false);
        }
        return true;
    }

    private void focusAt(float x, float y, boolean initial) {
        if (camera == null || binding.preview.getWidth() == 0 || binding.preview.getHeight() == 0) return;
        MeteringPoint point = binding.preview.getMeteringPointFactory().createPoint(x, y);
        FocusMeteringAction action = new FocusMeteringAction.Builder(point,
                FocusMeteringAction.FLAG_AF | FocusMeteringAction.FLAG_AE | FocusMeteringAction.FLAG_AWB)
                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                .build();
        camera.getCameraControl().startFocusAndMetering(action).addListener(() -> {
            focusReady = true;
            runOnUiThread(() -> binding.status.setText(initial ? "Scanner ready." : "Focus locked."));
        }, ContextCompat.getMainExecutor(this));
        binding.preview.postDelayed(() -> {
            if (!focusReady) {
                focusReady = true;
                binding.status.setText("Scanner ready.");
            }
        }, 1200);
    }

    private void toggleTorch() {
        if (camera == null) return;
        Boolean enabled = camera.getCameraInfo().getTorchState().getValue() == androidx.camera.core.TorchState.ON;
        camera.getCameraControl().enableTorch(!enabled);
    }

    private void applyCameraQualityDefaults(Preview.Builder builder) {
        Camera2Interop.Extender<Preview> ext = new Camera2Interop.Extender<>(builder);
        ext.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
        ext.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON);
        ext.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, CaptureRequest.CONTROL_AWB_MODE_AUTO);
    }

    private void applyCameraQualityDefaults(ImageAnalysis.Builder builder) {
        Camera2Interop.Extender<ImageAnalysis> ext = new Camera2Interop.Extender<>(builder);
        ext.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
        ext.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON);
        ext.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, CaptureRequest.CONTROL_AWB_MODE_AUTO);
    }

    private void complete(String payload) {
        if (completed) return;
        completed = true;
        Intent result = new Intent().putExtra(EXTRA_QR_PAYLOAD, payload);
        setResult(RESULT_OK, result);
        finish();
    }

    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (scanner != null) scanner.close();
        analysisExecutor.shutdown();
        binding = null;
    }
}
