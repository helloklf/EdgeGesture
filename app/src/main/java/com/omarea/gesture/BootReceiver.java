package com.omarea.gesture;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Gesture.config != null && Gesture.config.getBoolean(SpfConfig.AUTO_START, SpfConfig.AUTO_START_DEFAULT)) {
            Gesture.enableAccessibilityService(context);
        }
    }
}
