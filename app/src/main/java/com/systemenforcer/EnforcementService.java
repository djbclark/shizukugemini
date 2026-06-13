package com.systemenforcer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import java.util.List;

public class EnforcementService extends Service {
    private static final String TAG = "EnforcementService";
    private static final String CHANNEL_ID = "EnforcementChannel";
    private static final int NOTIFICATION_ID = 1;

    // Safety Thresholds
    private static final int THERMAL_EMERGENCY_THRESHOLD_C = 50; // 50°C
    private static final int BATTERY_EMERGENCY_THRESHOLD = 15;   // 15%
    
    private static final String TARGET_GAME_PACKAGE = "com.pubg.imobile"; 

    private boolean isRunning = false;
    private Thread loopThread;
    private CommandDao commandDao;
    
    private int currentBatteryLevel = 100;
    private boolean isCharging = false;

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            currentBatteryLevel = (int) ((level / (float) scale) * 100);
            
            int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                         status == BatteryManager.BATTERY_STATUS_FULL;
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        commandDao = AppDatabase.getDatabase(this).commandDao();
        
        IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        registerReceiver(batteryReceiver, filter);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("System Enforcer")
                .setContentText("Enforcement loop is active")
                .setSmallIcon(android.R.drawable.ic_menu_manage)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }

        if (!isRunning) {
            isRunning = true;
            startEnforcementLoop();
        }

        return START_STICKY;
    }

    private void startEnforcementLoop() {
        loopThread = new Thread(() -> {
            while (isRunning) {
                try {
                    enforceCommands();
                    Thread.sleep(5000); 
                } catch (InterruptedException e) {
                    Log.e(TAG, "Enforcement loop interrupted", e);
                    break;
                } catch (Exception e) {
                    Log.e(TAG, "Error in enforcement loop", e);
                }
            }
        });
        loopThread.start();
    }

    private void enforceCommands() {
        if (!ShizukuRunner.isShizukuAvailable()) {
            Log.w(TAG, "Shizuku not ready. Waiting...");
            return;
        }

        // 1. Emergency Battery Check
        if (currentBatteryLevel < BATTERY_EMERGENCY_THRESHOLD && !isCharging) {
            Log.w(TAG, "Battery critically low (<" + BATTERY_EMERGENCY_THRESHOLD + "%) and not charging. Idling...");
            return;
        }

        // 2. Emergency Thermal Brake
        if (isThermalEmergency()) {
            Log.e(TAG, "THERMAL EMERGENCY! Pausing enforcement and falling back.");
            ShizukuRunner.executeCommand("cmd power set-mode powersave");
            ShizukuRunner.executeCommand("cmd display set-brightness 128");
            return; 
        }

        // 3. Context Awareness
        if (!isTargetGameRunning(this)) {
            Log.d(TAG, "Target game not in foreground. Idling...");
            return;
        }

        List<CommandDictionary> lockedCommands = commandDao.getLockedCommands();
        for (CommandDictionary cmd : lockedCommands) {
            if (cmd.saved_user_value != null && !cmd.saved_user_value.isEmpty()) {
                String fullCommand = cmd.parameter_syntax;
                if (fullCommand.matches(".*<.+>.*")) {
                    fullCommand = fullCommand.replaceFirst("<[^>]+>", cmd.saved_user_value);
                } else {
                    fullCommand = fullCommand + " " + cmd.saved_user_value;
                }
                
                Log.d(TAG, "Enforcing: " + fullCommand);
                ShizukuRunner.executeCommand(fullCommand);
            }
        }
    }

    private boolean isThermalEmergency() {
        ShizukuRunner.Result result = ShizukuRunner.executeCommand("cat /sys/class/thermal/thermal_zone*/temp");
        if (result.isSuccess() && result.stdout != null) {
            String[] temps = result.stdout.split("\n");
            for (String t : temps) {
                try {
                    int tempMillic = Integer.parseInt(t.trim());
                    int tempC = tempMillic > 1000 ? tempMillic / 1000 : tempMillic;
                    if (tempC >= THERMAL_EMERGENCY_THRESHOLD_C) { 
                        return true;
                    }
                } catch (NumberFormatException e) { }
            }
        }
        return false;
    }

    private boolean isTargetGameRunning(Context context) {
        UsageStatsManager usm = (UsageStatsManager) context.getSystemService(Context.USAGE_STATS_SERVICE);
        if (usm == null) return false;

        long time = System.currentTimeMillis();
        UsageEvents events = usm.queryEvents(time - 1000 * 10, time);
        
        String currentForegroundPackage = null;
        UsageEvents.Event event = new UsageEvents.Event();
        while (events.hasNextEvent()) {
            events.getNextEvent(event);
            if (event.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED) {
                currentForegroundPackage = event.getPackageName();
            } else if (event.getEventType() == UsageEvents.Event.ACTIVITY_PAUSED) {
                if (event.getPackageName().equals(currentForegroundPackage)) {
                    currentForegroundPackage = null;
                }
            }
        }

        if (currentForegroundPackage == null) return true; 
        return TARGET_GAME_PACKAGE.equals(currentForegroundPackage) || currentForegroundPackage.contains("game");
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isRunning = false;
        unregisterReceiver(batteryReceiver);
        if (loopThread != null) {
            loopThread.interrupt();
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Enforcement Service Channel",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}
