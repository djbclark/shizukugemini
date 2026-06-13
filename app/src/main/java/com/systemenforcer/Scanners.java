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
        }

        if (serviceList.contains("game")) {
            newCommands.add(new CommandDictionary("game_fps", "FRAMEWORK_CMD", 
                "Lock Game Framerate", "cmd game mode custom <package> --fps <cap>", "", 0));
            newCommands.add(new CommandDictionary("game_perf", "FRAMEWORK_CMD", 
                "Elevate OEM Performance Profile", "cmd game mode performance <package>", "", 0));
        }

        if (serviceList.contains("power")) {
            newCommands.add(new CommandDictionary("power_mode", "FRAMEWORK_CMD", 
                "Force Power Profile", "cmd power set-mode <mode>", "", 0));
            newCommands.add(new CommandDictionary("power_fixed_perf", "FRAMEWORK_CMD", 
                "Lock CPU/GPU Max Frequency", "cmd power set-fixed-performance-mode-enabled true", "", 0));
        }

        newCommands.add(new CommandDictionary("package_suspend", "FRAMEWORK_CMD", 
            "Suspend Background Bloatware", "cmd package suspend <package>", "", 0));
        newCommands.add(new CommandDictionary("appops_run_in_bg", "FRAMEWORK_CMD", 
            "Deny Background Execution", "cmd appops set <package> RUN_IN_BACKGROUND deny", "", 0));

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
        }
        
        if (binaryList.contains("iptables")) {
             newCommands.add(new CommandDictionary("iptables_prio", "SYSTEM_BIN", 
                "Prioritize Game Traffic", "iptables -I OUTPUT -p udp --dport <port> -j ACCEPT", "", 0));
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
        }

        dao.insertCommands(newCommands);
    }
}
