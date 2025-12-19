package com.secure.attendance;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import org.tensorflow.lite.Interpreter;
import org.tensorflow.lite.support.common.FileUtil;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;

public class FaceRecognitionHelper {
    private Interpreter tfliteInterpreter;
    private Map<String, float[]> registeredFaces;
    private static final int INPUT_SIZE = 112;
    private static final int EMBEDDING_SIZE = 128;
    
    public FaceRecognitionHelper(Context context) {
        try {
            tfliteInterpreter = new Interpreter(
                FileUtil.loadMappedFile(context, "mobilefacenet.tflite")
            );
            registeredFaces = loadRegisteredFaces(context);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    public void recognizeFace(FaceRecognitionCallback callback) {
        // Capture face image from camera
        Bitmap faceBitmap = captureFaceImage();
        
        if (faceBitmap != null) {
            // Preprocess image
            ByteBuffer inputBuffer = preprocessImage(faceBitmap);
            
            // Run inference
            float[][] embedding = new float[1][EMBEDDING_SIZE];
            tfliteInterpreter.run(inputBuffer, embedding);
            
            // Compare with registered faces
            RecognitionResult result = findBestMatch(embedding[0]);
            
            if (result.userId != null && result.confidence > 0.95f) {
                callback.onFaceRecognized(result.userId, result.confidence);
            } else {
                callback.onFaceNotRecognized();
            }
        }
    }
    
    private ByteBuffer preprocessImage(Bitmap bitmap) {
        Bitmap resized = Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true);
        
        ByteBuffer buffer = ByteBuffer.allocateDirect(4 * INPUT_SIZE * INPUT_SIZE * 3);
        buffer.order(ByteOrder.nativeOrder());
        
        int[] pixels = new int[INPUT_SIZE * INPUT_SIZE];
        resized.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE);
        
        for (int pixel : pixels) {
            // Normalize to [-1, 1]
            buffer.putFloat(((pixel >> 16 & 0xFF) - 127.5f) / 127.5f);
            buffer.putFloat(((pixel >> 8 & 0xFF) - 127.5f) / 127.5f);
            buffer.putFloat(((pixel & 0xFF) - 127.5f) / 127.5f);
        }
        
        return buffer;
    }
    
    private RecognitionResult findBestMatch(float[] embedding) {
        String bestUserId = null;
        float bestSimilarity = 0.0f;
        
        for (Map.Entry<String, float[]> entry : registeredFaces.entrySet()) {
            float similarity = cosineSimilarity(embedding, entry.getValue());
            
            if (similarity > bestSimilarity) {
                bestSimilarity = similarity;
                bestUserId = entry.getKey();
            }
        }
        
        return new RecognitionResult(bestUserId, bestSimilarity);
    }
    
    private float cosineSimilarity(float[] a, float[] b) {
        float dotProduct = 0.0f;
        float normA = 0.0f;
        float normB = 0.0f;
        
        for (int i = 0; i < a.length; i++) {
            dotProduct += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        
        return dotProduct / (float)(Math.sqrt(normA) * Math.sqrt(normB));
    }
    
    private Map<String, float[]> loadRegisteredFaces(Context context) {
        // Load registered face embeddings from database
        Map<String, float[]> faces = new HashMap<>();
        // Implementation depends on your database structure
        return faces;
    }
    
    private Bitmap captureFaceImage() {
        // Capture image from camera
        // Implementation depends on your camera setup
        return null;
    }
    
    interface FaceRecognitionCallback {
        void onFaceRecognized(String userId, float confidence);
        void onFaceNotRecognized();
    }
    
    static class RecognitionResult {
        String userId;
        float confidence;
        
        RecognitionResult(String userId, float confidence) {
            this.userId = userId;
            this.confidence = confidence;
        }
    }
}