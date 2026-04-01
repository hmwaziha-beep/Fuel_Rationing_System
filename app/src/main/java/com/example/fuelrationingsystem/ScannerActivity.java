package com.example.fuelrationingsystem;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.media.Image;
import android.os.Bundle;
import android.util.Log;
import android.util.Size;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ScannerActivity extends AppCompatActivity {
    private PreviewView previewView;
    private View scanFrame;
    private TextRecognizer textRecognizer;
    private boolean isScanned = false;
    private ExecutorService cameraExecutor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scanner);

        previewView = findViewById(R.id.previewView);
        scanFrame = findViewById(R.id.scanFrame);
        Button btnCapture = findViewById(R.id.btnCapture);

        // বাংলা সংখ্যা চেনার ইঞ্জিন
        textRecognizer = TextRecognition.getClient(new DevanagariTextRecognizerOptions.Builder().build());
        cameraExecutor = Executors.newSingleThreadExecutor();

        if (checkPermission()) {
            startCamera();
        } else {
            requestPermission();
        }

        btnCapture.setOnClickListener(v -> Toast.makeText(this, "নম্বরটি বক্সের মাঝখানে রাখুন", Toast.LENGTH_SHORT).show());
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                // মেমোরি সেভ করার জন্য ইমেজ রেজোলিউশন এবং স্ট্র্যাটেজি সেটআপ
                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setTargetResolution(new Size(1280, 720))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                imageAnalysis.setAnalyzer(cameraExecutor, this::processImageProxy);

                cameraProvider.unbindAll();
                Camera camera = cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalysis);

                // গ্লসি সারফেস বা চকচকে প্লেটের রিফ্লেকশন কমানোর জন্য এক্সপোজার টিউনিং
                camera.getCameraControl().setExposureCompensationIndex(-1);

            } catch (Exception e) {
                Log.e("Scanner", "Camera startup failed", e);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    @OptIn(markerClass = ExperimentalGetImage.class)
    private void processImageProxy(ImageProxy imageProxy) {
        if (isScanned) {
            imageProxy.close();
            return;
        }

        @SuppressLint("UnsafeOptInUsageError")
        Image mediaImage = imageProxy.getImage();
        if (mediaImage != null) {
            // মেমোরি খরচ না করে সরাসরি মিডিয়া ইমেজ থেকে ইনপুট ইমেজ তৈরি
            InputImage image = InputImage.fromMediaImage(mediaImage, imageProxy.getImageInfo().getRotationDegrees());

            textRecognizer.process(image)
                    .addOnSuccessListener(visionText -> {
                        String result = extractValidNumber(visionText, imageProxy);
                        if (result != null && !isScanned) {
                            isScanned = true;
                            runOnUiThread(() -> {
                                Intent intent = new Intent();
                                intent.putExtra("scanned_text", result);
                                setResult(RESULT_OK, intent);
                                finish();
                            });
                        }
                    })
                    .addOnFailureListener(e -> Log.e("Scanner", "OCR error", e))
                    .addOnCompleteListener(task -> imageProxy.close());
        } else {
            imageProxy.close();
        }
    }

    private String extractValidNumber(Text visionText, ImageProxy imageProxy) {
        // ইমেজ রোটেশন অনুযায়ী আসল সাইজ বের করা
        int rotation = imageProxy.getImageInfo().getRotationDegrees();
        int imgW = (rotation == 90 || rotation == 270) ? imageProxy.getHeight() : imageProxy.getWidth();
        int imgH = (rotation == 90 || rotation == 270) ? imageProxy.getWidth() : imageProxy.getHeight();

        float scaleX = (float) imgW / previewView.getWidth();
        float scaleY = (float) imgH / previewView.getHeight();

        // নিখুঁত বাউন্ডারি বক্স
        Rect strictBox = new Rect(
                (int) (scanFrame.getLeft() * scaleX),
                (int) (scanFrame.getTop() * scaleY),
                (int) (scanFrame.getRight() * scaleX),
                (int) (scanFrame.getBottom() * scaleY)
        );

        for (Text.TextBlock block : visionText.getTextBlocks()) {
            for (Text.Line line : block.getLines()) {
                Rect lineRect = line.getBoundingBox();

                // কন্ডিশন ১: পুরো নম্বরটি অবশ্যই বক্সের ভেতরে থাকতে হবে
                if (lineRect != null && strictBox.contains(lineRect)) {
                    // কন্ডিশন ২: শুধু বাংলা সংখ্যা ফিল্টার
                    String cleanText = line.getText().replaceAll("[^০-৯]", "");

                    // কন্ডিশন ৩: ঠিক ৬টি সংখ্যা এবং সাইজ একটু বড় হতে হবে (প্লেটের ফন্ট সাধারণত বড় হয়)
                    if (cleanText.length() == 6 && lineRect.height() > (15 * scaleY)) {
                        return cleanText;
                    }
                }
            }
        }
        return null;
    }

    private boolean checkPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestPermission() {
        ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 101);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cameraExecutor.shutdown();
        textRecognizer.close();
    }
}