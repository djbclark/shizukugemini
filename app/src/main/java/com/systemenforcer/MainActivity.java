package com.systemenforcer;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.DynamicColors;

import rikka.shizuku.Shizuku;

public class MainActivity extends AppCompatActivity {

    private MainViewModel viewModel;
    private CommandAdapter adapter;
    private TextView txtStatus;
    
    private final Shizuku.OnRequestPermissionResultListener REQUEST_PERMISSION_RESULT_LISTENER = this::onRequestPermissionResult;

    private void onRequestPermissionResult(int requestCode, int grantResult) {
        boolean granted = grantResult == PackageManager.PERMISSION_GRANTED;
        if (granted) {
            updateShizukuStatus();
        } else {
            Toast.makeText(this, "Shizuku permission denied!", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Apply Material 3 Dynamic Colors if supported
        DynamicColors.applyToActivityIfAvailable(this);
        
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        txtStatus = findViewById(R.id.txtStatus);
        Button btnScan = findViewById(R.id.btnScan);
        Button btnStartService = findViewById(R.id.btnStartService);
        RecyclerView recyclerView = findViewById(R.id.recyclerView);

        adapter = new CommandAdapter(command -> viewModel.updateCommand(command));
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);
        viewModel.getCommands().observe(this, commands -> {
            adapter.setCommands(commands);
        });

        btnScan.setOnClickListener(v -> {
            if (ShizukuRunner.isShizukuAvailable()) {
                viewModel.runScanners();
                Toast.makeText(this, "Scanners triggered", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Shizuku not available", Toast.LENGTH_SHORT).show();
            }
        });

        btnStartService.setOnClickListener(v -> {
            Intent serviceIntent = new Intent(this, EnforcementService.class);
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent);
            } else {
                startService(serviceIntent);
            }
            Toast.makeText(this, "Enforcement Service Started", Toast.LENGTH_SHORT).show();
        });

        try {
            Shizuku.addRequestPermissionResultListener(REQUEST_PERMISSION_RESULT_LISTENER);
        } catch (Throwable ignore) {}
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateShizukuStatus();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            Shizuku.removeRequestPermissionResultListener(REQUEST_PERMISSION_RESULT_LISTENER);
        } catch (Throwable ignore) {}
    }

    private void updateShizukuStatus() {
        try {
            if (Shizuku.pingBinder()) {
                if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                    txtStatus.setText("Shizuku Status: Authorized & Running");
                } else if (Shizuku.shouldShowRequestPermissionRationale()) {
                    txtStatus.setText("Shizuku Status: Permission Denied");
                } else {
                    txtStatus.setText("Shizuku Status: Requesting Permission...");
                    Shizuku.requestPermission(101);
                }
            } else {
                txtStatus.setText("Shizuku Status: Not Running");
            }
        } catch (Throwable t) {
            txtStatus.setText("Shizuku Status: Binder Error or Not Installed");
        }
    }
}
