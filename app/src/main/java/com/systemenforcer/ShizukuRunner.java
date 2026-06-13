package com.systemenforcer;

import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStreamReader;

import rikka.shizuku.Shizuku;

public class ShizukuRunner {
    private static final String TAG = "ShizukuRunner";

    public static class Result {
        public int exitCode;
        public String stdout;
        public String stderr;

        public Result(int exitCode, String stdout, String stderr) {
            this.exitCode = exitCode;
            this.stdout = stdout;
            this.stderr = stderr;
        }
        
        public boolean isSuccess() {
            return exitCode == 0;
        }
    }

    public static boolean isShizukuAvailable() {
        try {
            return Shizuku.pingBinder() && Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static Result executeCommand(String command) {
        if (!isShizukuAvailable()) {
            Log.e(TAG, "Shizuku is not available or permission denied.");
            return new Result(-1, "", "Shizuku not available");
        }

        StringBuilder stdoutStr = new StringBuilder();
        StringBuilder stderrStr = new StringBuilder();
        int exitCode = -1;

        try {
            Process process = Shizuku.newProcess(new String[]{"sh", "-c", command}, null, null);
            
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            BufferedReader errorReader = new BufferedReader(new InputStreamReader(process.getErrorStream()));
            
            String line;
            while ((line = reader.readLine()) != null) {
                stdoutStr.append(line).append("\n");
            }
            while ((line = errorReader.readLine()) != null) {
                stderrStr.append(line).append("\n");
            }
            
            exitCode = process.waitFor();
        } catch (Exception e) {
            Log.e(TAG, "Failed to execute command: " + command, e);
            stderrStr.append(e.getMessage());
        }

        return new Result(exitCode, stdoutStr.toString().trim(), stderrStr.toString().trim());
    }
}
