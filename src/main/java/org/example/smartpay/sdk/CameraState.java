package org.example.smartpay.sdk;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Thread-safe in-memory state for camera captures.
 * All data is kept in RAM — no file writes to device storage.
 */
public final class CameraState {
    private static volatile boolean isCameraFlag = false;
    private static final AtomicReference<String> cameraName = new AtomicReference<>("");
    private static final AtomicReference<byte[]> cameraImageBytes = new AtomicReference<>(null);

    private CameraState() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    public static boolean isCameraFlag() {
        return isCameraFlag;
    }

    public static synchronized void setCameraFlag(boolean flag) {
        isCameraFlag = flag;
    }

    public static String getCameraName() {
        return cameraName.get();
    }

    public static void setCameraName(String name) {
        cameraName.set(name != null ? name : "");
    }

    public static void clearCameraName() {
        cameraName.set("");
    }

    public static byte[] getCameraImageBytes() {
        return cameraImageBytes.get();
    }

    public static void setCameraImageBytes(byte[] bytes) {
        cameraImageBytes.set(bytes);
    }

    public static void clearCameraImageBytes() {
        cameraImageBytes.set(null);
    }

    public static void clearAll() {
        cameraName.set("");
        cameraImageBytes.set(null);
        isCameraFlag = false;
    }
}
