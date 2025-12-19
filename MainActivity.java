package com.secure.attendance;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import com.google.android.gms.location.*;
import org.tensorflow.lite.Interpreter;
import java.nio.ByteBuffer;

public class MainActivity extends AppCompatActivity {
    private FusedLocationProviderClient fusedLocationClient;
    private FaceRecognitionHelper faceRecognitionHelper;
    private AttendanceDatabase attendanceDB;
    
    // Target location coordinates
    private static final double TARGET_LAT = 17.385044;
    private static final double TARGET_LON = 78.486671;
    private static final float GEOFENCE_RADIUS = 10.0f; // meters
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        faceRecognitionHelper = new FaceRecognitionHelper(this);
        attendanceDB = new AttendanceDatabase(this);
        
        requestPermissions();
        setupUI();
    }
    
    private void requestPermissions() {
        String[] permissions = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.CAMERA,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        };
        
        ActivityCompat.requestPermissions(this, permissions, 100);
    }
    
    private void markAttendance() {
        // Step 1: Verify location
        checkLocation(new LocationCallback() {
            @Override
            public void onLocationValid(Location location) {
                // Step 2: Verify face
                startFaceRecognition();
            }
            
            @Override
            public void onLocationInvalid() {
                Toast.makeText(MainActivity.this, 
                    "You must be within 10m of the location", 
                    Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void checkLocation(LocationCallback callback) {
        if (ActivityCompat.checkSelfPermission(this, 
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        
        fusedLocationClient.getLastLocation()
            .addOnSuccessListener(this, location -> {
                if (location != null) {
                    float distance = calculateDistance(
                        location.getLatitude(), 
                        location.getLongitude(),
                        TARGET_LAT, 
                        TARGET_LON
                    );
                    
                    if (distance <= GEOFENCE_RADIUS) {
                        callback.onLocationValid(location);
                    } else {
                        callback.onLocationInvalid();
                    }
                }
            });
    }
    
    private float calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        float[] results = new float[1];
        Location.distanceBetween(lat1, lon1, lat2, lon2, results);
        return results[0];
    }
    
    private void startFaceRecognition() {
        faceRecognitionHelper.recognizeFace(new FaceRecognitionCallback() {
            @Override
            public void onFaceRecognized(String userId, float confidence) {
                if (confidence > 0.95f) {
                    saveAttendance(userId, confidence);
                    Toast.makeText(MainActivity.this, 
                        "Attendance marked successfully", 
                        Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(MainActivity.this, 
                        "Face recognition confidence too low", 
                        Toast.LENGTH_SHORT).show();
                }
            }
            
            @Override
            public void onFaceNotRecognized() {
                Toast.makeText(MainActivity.this, 
                    "Face not recognized", 
                    Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void saveAttendance(String userId, float confidence) {
        AttendanceRecord record = new AttendanceRecord();
        record.userId = userId;
        record.timestamp = System.currentTimeMillis();
        record.confidence = confidence;
        record.latitude = TARGET_LAT;
        record.longitude = TARGET_LON;
        
        attendanceDB.insertRecord(record);
    }
    
    interface LocationCallback {
        void onLocationValid(Location location);
        void onLocationInvalid();
    }
}