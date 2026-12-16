package com.omarea.gesture.daemon;

import android.os.Build;

import com.omarea.gesture.util.GlobalState;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLEncoder;

public class RemoteAPI {
    private final static Object networkWaitLock = new Object();
    private static final String host = "http://localhost:8906/";
    private static final int connectTimeout = 100;
    private static final int readTimeout = 3000;

    public static boolean isOnline() {
        String result = loadContent("version");
        return result != null && !result.isEmpty();
    }

    public static String[] getRecents() {
        return loadContent((Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) ? "recent-9" : "recent-10").split("\n");
    }

    public static int getBarAutoColor(boolean delayScreenCap) {
        // TODO:改为可配置而非自动
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            String isLightColor = loadContent("nav-light-color");
            if (isLightColor != null && isLightColor.equals("true")) {
                return 0xFF000000;
            }
        }
        if (delayScreenCap) {
            // 延缓截图，以免在动画播放期间过早的截图导致颜色取到的还是黑色背景
            try {
                Thread.sleep(300);
            } catch (Exception ignored) {
            }
        }

        String colorStr = loadContent("bar-color?" + GlobalState.displayWidth + "x" + GlobalState.displayHeight);

        if (!(colorStr == null || colorStr.isEmpty())) {
            try {
                return Integer.parseInt(colorStr);
            } catch (Exception ignored) {
            }
        }
        return Integer.MIN_VALUE;
    }

    private static String loadContent(final String api) {
        final String[] result = {""};
        new Thread(new Runnable() {
            @Override
            public void run() {
                synchronized (networkWaitLock) {
                    try {
                        URL url = new URL(host + api);
                        result[0] = readResponse(url.openConnection());
                    } catch (Exception ignored) {
                    } finally {
                        networkWaitLock.notify();
                    }
                }
            }
        }).start();
        try {
            synchronized (networkWaitLock) {
                networkWaitLock.wait(connectTimeout + readTimeout);
            }
        } catch (Exception ignored) {
        }
        return result[0];
    }

    public static String getColorPollingApps() {
        final String[] results = {""};
        new Thread(new Runnable() {
            @Override
            public void run() {
                synchronized (networkWaitLock) {
                    try {
                        URL url = new URL("https://vtools.oss-cn-beijing.aliyuncs.com/EdgeGesture/color-polling-apps.txt");
                        results[0] = readResponse(url.openConnection());
                    } catch (Exception ignored) {
                    } finally {
                        networkWaitLock.notify();
                    }
                }
            }
        }).start();
        try {
            synchronized (networkWaitLock) {
                networkWaitLock.wait(10000);
            }
        } catch (Exception ignored) {
        }

        return results[0];
    }

    private static String readResponse(URLConnection connection) {
        try {
            connection.setConnectTimeout(connectTimeout);
            connection.setReadTimeout(readTimeout);

            StringBuilder stringBuffer = new StringBuilder();
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            String line = null;
            while (true) {
                line = bufferedReader.readLine();
                if (line == null) {
                    break;
                } else {
                    stringBuffer.append(line);
                    stringBuffer.append("\n");
                }
            }
            return stringBuffer.toString().trim();
        } catch (IOException ignored) {
        }
        return null;
    }

    public static void fixDelay() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                loadContent("fix-delay");
            }
        }).start();
    }

    // am start --windowingMode 5 -n com.tencent.mm/.ui.LauncherUI
    // windowingMode("com.tencent.mm/.ui.LauncherUI")
    public static void windowingMode(final String component) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    loadContent("windowed?" + URLEncoder.encode(component, "UTF-8"));
                } catch (UnsupportedEncodingException ignored) {
                }
            }
        }).start();
    }

    public static void shell(final String content) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    loadContent("shell?" + URLEncoder.encode(content, "UTF-8"));
                } catch (UnsupportedEncodingException ignored) {
                }
            }
        }).start();
    }

    public static void xiaomiHandymode(final int mode) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                loadContent("xiaomi-handymode?" + mode);
            }
        }).start();
    }

    public static void startActivity(final String params) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    StringBuilder paramsBuilder = new StringBuilder("am start -n com.omarea.gesture/.AppSwitchActivity");
                    if (params != null) {
                        paramsBuilder.append(" ");
                        paramsBuilder.append(params);
                    }
                    paramsBuilder.append(" --activity-no-animation --activity-no-history --activity-exclude-from-recents --activity-clear-top --activity-clear-task");
                    loadContent("shell?" + URLEncoder.encode(paramsBuilder.toString(), "UTF-8"));
                } catch (Exception ignored) {
                }
            }
        }).start();
    }
}
