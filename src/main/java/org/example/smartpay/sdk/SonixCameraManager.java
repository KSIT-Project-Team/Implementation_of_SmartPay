package org.example.smartpay.sdk;

import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.WinDef;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.awt.image.WritableRaster;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.SwingUtilities;

/**
 * Manages the Sonix palm-vein camera preview and capture.
 * Uses the camera handle from VeinProcessor (already enumerated).
 * All image data is kept in RAM — no file writes to local disk.
 */
public class SonixCameraManager {

    public interface CameraPreviewListener {
        void onFrame(BufferedImage frame);
    }

    private final SonixCamera api;
    private WinDef.HWND hWnd;
    private SonixCamera.SampleGrabberCB callback;
    private boolean isOpened = false;
    private ScheduledExecutorService scheduler;

    private AtomicInteger photoCount = new AtomicInteger(0);

    private volatile byte[] latestFrame;
    private volatile long latestFrameTimeMs = 0;
    private volatile CameraPreviewListener previewListener;
    private volatile boolean quietLogging = false;

    public SonixCameraManager() {
        this.api = SonixCamera.INSTANCE;
        this.hWnd = new WinDef.HWND();
        this.scheduler = Executors.newScheduledThreadPool(1);
    }

    /**
     * Open the camera using the handle from VeinProcessor.
     * VeinProcessor.init() must have been called first to enumerate the camera.
     */
    public boolean openCamera(int deviceIndex) {
        VeinProcessor vp = VeinProcessor.getInstance();
        SonixCamera.scDevice[] cameras = vp.getCamerasList();
        if (cameras == null || cameras.length == 0) {
            System.err.println("No camera available — VeinProcessor.init() must be called first");
            return false;
        }
        Pointer deviceHandle = cameras[0].getPointer();

        callback = (sampleTime, buffer, bufferSize, ptrClass) -> {
            byte[] data = new byte[bufferSize];
            buffer.read(0, data, 0, bufferSize);
            if (!quietLogging) {
                System.out.println("Camera callback received frame: " + bufferSize + " bytes");
            }

            byte[] jpegBytes = ensureJpegBytes(data);
            if (jpegBytes != null) {
                latestFrame = jpegBytes;
                latestFrameTimeMs = System.currentTimeMillis();

                // Decode off-EDT to prevent freeze
                try {
                    final BufferedImage img = ImageIO.read(new ByteArrayInputStream(jpegBytes));
                    if (img != null) {
                        CameraPreviewListener listener = previewListener;
                        if (listener != null) {
                            SwingUtilities.invokeLater(() -> listener.onFrame(img));
                        }
                    }
                } catch (IOException e) {
                    System.err.println("Failed to decode frame: " + e.getMessage());
                }

                if (CameraState.isCameraFlag()) {
                    CameraState.setCameraImageBytes(jpegBytes);
                    CameraState.setCameraFlag(false);
                    CameraState.setCameraName("snapshot_" + System.currentTimeMillis() + ".jpg");
                }
            }
        };

        if (api.SonixCam_OpenCamera(deviceHandle, hWnd, callback, Pointer.NULL)) {
            isOpened = true;
            System.out.println("Camera opened successfully");
            return true;
        }
        System.err.println("SonixCam_OpenCamera failed");
        return false;
    }

    private byte[] ensureJpegBytes(byte[] data) {
        if (isJpegData(data)) {
            return data;
        }
        // Convert raw BGR data to JPEG bytes in memory
        try {
            BufferedImage image = new BufferedImage(1920, 1080, BufferedImage.TYPE_3BYTE_BGR);
            WritableRaster raster = image.getRaster();
            DataBufferByte buffer = (DataBufferByte) raster.getDataBuffer();
            byte[] imageData = buffer.getData();
            System.arraycopy(data, 0, imageData, 0, Math.min(data.length, imageData.length));
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "JPEG", baos);
            return baos.toByteArray();
        } catch (IOException e) {
            System.err.println("In-memory JPEG conversion failed: " + e.getMessage());
            return data;
        }
    }

    private boolean isJpegData(byte[] data) {
        if (data == null || data.length < 2) {
            return false;
        }
        return (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8;
    }

    public void startCapture() throws InterruptedException {
        if (!isOpened) {
            System.err.println("Camera not opened");
            return;
        }
        if (!scheduler.isShutdown()) {
            scheduler.shutdownNow();
            scheduler = Executors.newScheduledThreadPool(1);
        }
        VeinProcessor vp = VeinProcessor.getInstance();
        SonixCamera.scDevice[] cameras = vp.getCamerasList();
        if (cameras == null || cameras.length == 0) {
            System.err.println("No camera handle available");
            return;
        }
        Pointer deviceHandle = cameras[0].getPointer();
        // Format index 0 = 640×480 (the resolution XR_Vein_TryEnroll accepts).
        // Index 1 = 1920×1080 which causes PV_ERR_PARAM (-4) in the SDK.
        api.SonixCam_SetPreviewFormat(deviceHandle, 0, new WinDef.HWND(Pointer.NULL));
        boolean startPreview = api.SonixCam_StartPreview(deviceHandle);
        System.out.println("SonixCam_StartPreview result: " + startPreview);
        if (!startPreview) {
            System.err.println("SonixCam_StartPreview failed — no preview frames will arrive");
            return;
        }
        CameraState.clearCameraImageBytes();
        CameraState.setCameraFlag(true);
    }

    public void setPreviewListener(CameraPreviewListener listener) {
        this.previewListener = listener;
    }

    public byte[] getLatestFrame() {
        return latestFrame;
    }

    public void setQuietLogging(boolean quiet) {
        this.quietLogging = quiet;
    }

    /**
     * Wait for a new frame distinct from {@code previousToken} (or newer than previous capture time).
     */
    public byte[] waitForFreshFrame(int previousToken, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            byte[] frame = latestFrame;
            if (frame != null && frame.length > 0) {
                int token = frameToken(frame);
                if (token != previousToken) {
                    return frame;
                }
            }
            Thread.sleep(40);
        }
        return null;
    }

    public static int frameToken(byte[] frame) {
        if (frame == null || frame.length == 0) {
            return 0;
        }
        int hash = frame.length;
        int sample = Math.min(frame.length, 64);
        for (int i = 0; i < sample; i++) {
            hash = 31 * hash + frame[i];
        }
        return hash;
    }

    public byte[] waitForFreshFrameAfter(long afterMs, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (latestFrameTimeMs > afterMs && latestFrame != null) {
                return latestFrame;
            }
            Thread.sleep(40);
        }
        return null;
    }

    public void pausePreview() {
        if (!isOpened) {
            return;
        }
        VeinProcessor vp = VeinProcessor.getInstance();
        SonixCamera.scDevice[] cameras = vp.getCamerasList();
        if (cameras != null && cameras.length > 0) {
            api.SonixCam_StopPreview(cameras[0].getPointer());
        }
    }

    public void resumePreview() throws InterruptedException {
        startCapture();
    }

    public void closeCamera() {
        if (isOpened) {
            VeinProcessor vp = VeinProcessor.getInstance();
            SonixCamera.scDevice[] cameras = vp.getCamerasList();
            if (cameras != null && cameras.length > 0) {
                scheduler.shutdown();
                api.SonixCam_CloseCamera(cameras[0].getPointer());
            }
            isOpened = false;
        }
        if (SonixCamera.INSTANCE.SonixCam_IsOpened(Pointer.NULL)) {
            // SonixCam_UnInit should be called only once per process
        }
        CameraState.clearAll();
        latestFrame = null;
        previewListener = null;
    }

    @SuppressWarnings("deprecation")
    protected void finalize() throws Throwable {
        closeCamera();
        super.finalize();
    }
}
