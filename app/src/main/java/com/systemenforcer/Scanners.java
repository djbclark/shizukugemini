package com.systemenforcer;

import java.util.ArrayList;
import java.util.List;

public class Scanners {
    public static void runScanners(CommandDao dao) {
        scanFramework(dao);
        scanBinaries(dao);
    }

    private static void scanFramework(CommandDao dao) {
        ShizukuRunner.Result result = ShizukuRunner.executeCommand("cmd -l");
        if (!result.isSuccess()) return;

        String[] services = result.stdout.split("\n");
        List<String> serviceList = new ArrayList<>();
        for (String s : services) {
            serviceList.add(s.trim());
        }

        List<CommandDictionary> newCommands = new ArrayList<>();

        if (serviceList.contains("display")) {
            newCommands.add(new CommandDictionary("display_refresh", "FRAMEWORK_CMD", 
                "Lock Global Refresh Rate", "cmd display set-user-preferred-display-mode <width> <height> <refresh-rate>", "", 0));
            newCommands.add(new CommandDictionary("display_brightness", "FRAMEWORK_CMD", 
                "Bypass Auto-Brightness Decay", "cmd display set-brightness <0-255>", "", 0));
            newCommands.add(new CommandDictionary("display_autorotate", "FRAMEWORK_CMD", 
                "Lock Rotation State", "cmd display set-auto-rotate-mode <0|1|2|3>", "", 0));
            newCommands.add(new CommandDictionary("display_doze", "FRAMEWORK_CMD", 
                "Prevent Ambient Doze", "cmd display set-dozing <true|false>", "", 0));
            newCommands.add(new CommandDictionary("display_powermode", "FRAMEWORK_CMD", 
                "Force Display Performance", "cmd display set-display-power-mode <mode>", "", 0));
        }

        if (serviceList.contains("game")) {
            newCommands.add(new CommandDictionary("game_fps", "FRAMEWORK_CMD", 
                "Lock Game Framerate", "cmd game mode custom <package> --fps <cap>", "", 0));
            newCommands.add(new CommandDictionary("game_perf", "FRAMEWORK_CMD", 
                "Elevate OEM Performance Profile", "cmd game mode performance <package>", "", 0));
            newCommands.add(new CommandDictionary("game_touchboost", "FRAMEWORK_CMD", 
                "Force High Touch Sampling", "cmd game touch boost <on|off>", "", 0));
        }

        if (serviceList.contains("power")) {
            newCommands.add(new CommandDictionary("power_mode", "FRAMEWORK_CMD", 
                "Force Power Profile", "cmd power set-mode <mode>", "", 0));
            newCommands.add(new CommandDictionary("power_fixed_perf", "FRAMEWORK_CMD", 
                "Lock CPU/GPU Max Frequency", "cmd power set-fixed-performance-mode-enabled <true|false>", "", 0));
        }

        newCommands.add(new CommandDictionary("package_suspend", "FRAMEWORK_CMD", 
            "Suspend Background Bloatware", "cmd package suspend <package>", "", 0));
        newCommands.add(new CommandDictionary("package_disable", "FRAMEWORK_CMD", 
            "Hide System Apps", "cmd package disable-user <package>", "", 0));
        newCommands.add(new CommandDictionary("appops_run_in_bg", "FRAMEWORK_CMD", 
            "Deny Background Execution", "cmd appops set <package> RUN_IN_BACKGROUND deny", "", 0));
        newCommands.add(new CommandDictionary("appops_alarm", "FRAMEWORK_CMD", 
            "Stop Background Alarms", "cmd appops set <package> SCHEDULE_EXACT_ALARM deny", "", 0));
        newCommands.add(new CommandDictionary("appops_battery", "FRAMEWORK_CMD", 
            "Ignore Doze Mode", "cmd appops set <package> BATTERY_OPTIMIZATIONS allow", "", 0));

        if (serviceList.contains("device_config")) {
            newCommands.add(new CommandDictionary("deviceconfig_peak_hz", "FRAMEWORK_CMD", 
                "Force Peak Refresh Rate", "cmd device_config put display peak_refresh_rate <hz>", "", 0));
            newCommands.add(new CommandDictionary("deviceconfig_smooth", "FRAMEWORK_CMD", 
                "Override Auto-Switching", "cmd device_config put display smooth_display_enabled <true|false>", "", 0));
        }

        dao.insertCommands(newCommands);
    }

    private static void scanBinaries(CommandDao dao) {
        ShizukuRunner.Result result = ShizukuRunner.executeCommand("ls -1 /system/bin");
        if (!result.isSuccess()) return;

        String[] binaries = result.stdout.split("\n");
        List<String> binaryList = new ArrayList<>();
        for (String b : binaries) {
            binaryList.add(b.trim());
        }

        List<CommandDictionary> newCommands = new ArrayList<>();

        if (binaryList.contains("toybox")) {
            newCommands.add(new CommandDictionary("toybox_renice", "SYSTEM_BIN", 
                "Elevate Process Priority", "renice -n <priority> -p <pid>", "", 0));
            newCommands.add(new CommandDictionary("toybox_setprop", "SYSTEM_BIN", 
                "Set System Property", "setprop <key> <value>", "", 0));
            newCommands.add(new CommandDictionary("toybox_taskset", "SYSTEM_BIN", 
                "Pin Process to Cores", "taskset -p <mask> <pid>", "", 0));
            newCommands.add(new CommandDictionary("sysfs_cpu_gov", "SYSTEM_BIN", 
                "Set CPU Governor", "echo <governor> > /sys/devices/system/cpu/cpu0/cpufreq/scaling_governor", "", 0));
        }
        
        if (binaryList.contains("iptables")) {
             newCommands.add(new CommandDictionary("iptables_prio", "SYSTEM_BIN", 
                "Prioritize Game Traffic", "iptables -I OUTPUT -p udp --dport <port> -j ACCEPT", "", 0));
        }
        
        if (binaryList.contains("tc")) {
             newCommands.add(new CommandDictionary("tc_wlan_prio", "SYSTEM_BIN", 
                "Priority Queuing on WiFi", "tc qdisc add dev wlan0 root handle 1: prio", "", 0));
        }

        // OEM specific checks
        ShizukuRunner.Result vendorResult = ShizukuRunner.executeCommand("ls -1 /vendor/bin");
        if (vendorResult.isSuccess()) {
            String[] vendorBinaries = vendorResult.stdout.split("\n");
            List<String> vendorList = new ArrayList<>();
            for (String b : vendorBinaries) {
                vendorList.add(b.trim());
            }

            if (vendorList.contains("thermal-engine")) {
                newCommands.add(new CommandDictionary("thermal_engine_stop", "SYSTEM_BIN", 
                    "Stop OEM Thermal Daemon", "stop thermal-engine", "", 0));
            }
            if (vendorList.contains("vendor.display.color.calibrate")) {
                newCommands.add(new CommandDictionary("vendor_color_calib", "SYSTEM_BIN", 
                    "Adjust Color Temperature", "vendor.display.color.calibrate <args>", "", 0));
            }
            if (vendorList.contains("vendor.qti.hardware.perf")) {
                newCommands.add(new CommandDictionary("qti_perf", "SYSTEM_BIN", 
                    "Qualcomm Performance Daemon", "vendor.qti.hardware.perf <args>", "", 0));
            }
            if (vendorList.contains("cnss-daemon")) {
                newCommands.add(new CommandDictionary("cnss_daemon", "SYSTEM_BIN", 
                    "WiFi Power Mode", "cnss-daemon <args>", "", 0));
            }
        }

        dao.insertCommands(newCommands);
    }
}
