package com.systemenforcer;

import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class QuickSettingsService extends TileService {
    @Override
    public void onClick() {
        super.onClick();
        Tile tile = getQsTile();
        if (tile == null) return;

        boolean isActive = (tile.getState() == Tile.STATE_ACTIVE);
        
        Intent serviceIntent = new Intent(this, EnforcementService.class);
        if (isActive) {
            stopService(serviceIntent);
            tile.setState(Tile.STATE_INACTIVE);
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent);
            } else {
                startService(serviceIntent);
            }
            tile.setState(Tile.STATE_ACTIVE);
        }
        tile.updateTile();
    }
}
