package com.example.fuelrationingsystem;

import android.content.Intent;
import android.media.Image;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.OptIn;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.util.concurrent.ExecutionException;

public class ScannerActivity extends AppCompatActivity {

    private PreviewView previewView;
    private TextRecognizer textRecognizer;
    private String lastDetectedText = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scanner);

        previewView = findViewById(R.id.previewView);
        Button btnCapture = findViewById(R.id.btnCapture);

        // ML Kit Text Recognizer Initialize
        textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

        startCamera();

        // বাটনে ক্লিক করলে স্ক্যান করা টেক্সট মেইন স্ক্রিনে পাঠাবে
        btnCapture.setOnClickListener(v -> {
            if (!lastDetectedText.isEmpty()) {
                Intent intent = new Intent();
                intent.putExtra("scanned_text", lastDetectedText);
                setResult(RESULT_OK, intent);
                finish();
            } else {
                Toast.makeText(this, "কিছুই স্ক্যান হয়নি! আবার চেষ্টা করুন।", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                // ক্যামেরা প্রিভিউ সেটআপ
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                // ইমেজ অ্যানালাইসিস (টেক্সট রিড করার জন্য)
                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                // @OptIn ব্যবহার করা হয়েছে ExperimentalGetImage ওয়ার্নিং দূর করতে
                imageAnalysis.setAnalyzer(ContextCompat.getMainExecutor(this), new ImageAnalysis.Analyzer() {
                    @Override
                    @ExperimentalGetImage
                    public void analyze(@NonNull androidx.camera.core.ImageProxy imageProxy) {
                        Image mediaImage = imageProxy.getImage();
                        if (mediaImage != null) {
                            InputImage image = InputImage.fromMediaImage(
                                    mediaImage,
                                    imageProxy.getImageInfo().getRotationDegrees()
                            );

                            textRecognizer.process(image)
                                    .addOnSuccessListener(visionText -> {
                                        // ক্যামেরার সামনে যা দেখবে তা এখানে স্টোর হবে
                                        lastDetectedText = visionText.getText();
                                    })
                                    .addOnFailureListener(e -> Log.e("Scanner", "Error: " + e.getMessage()))
                                    .addOnCompleteListener(task -> imageProxy.close());
                        } else {
                            imageProxy.close();
                        }
                    }
                });

                // ক্যামেরাকে লাইফসাইকেলের সাথে যুক্ত করা
                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA,
                        preview, imageAnalysis);

            } catch (ExecutionException | InterruptedException e) {
                Log.e("Scanner", "Camera error: " + e.getMessage());
            }
        }, ContextCompat.getMainExecutor(this));
    }
}