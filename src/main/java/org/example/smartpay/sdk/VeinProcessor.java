package org.example.smartpay.sdk;

import com.sun.jna.Memory;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.FloatByReference;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

public class VeinProcessor {
    private boolean isCameraFlag = false;
    private String cameraName = "";

    private Pointer algHandle;
    private Pointer algHandleNew;
    private static final int XR_VEIN_FEATURE_INFO_SIZE = 1036;
    private static final int FEATURE_SIZE = 512;

    private boolean isOk;
    private byte[] chipSendBuf;
    private byte[] chipRecvBuf;
    private boolean openFlag;

    private Pointer currentDeviceHandle = null;

    private SonixCamera.scDevice[] camerasList;
    private int chipDeviceIndex = 0;
    private boolean chipInterfaceOpened = false;
    private com.sun.jna.platform.win32.WinDef.HWND chipHwnd;
    private SonixCamera.SampleGrabberCB chipNoOpCallback;

    private static VeinProcessor instance;
    private boolean isInitialized = false;
    private volatile StatusListener statusListener;

    public interface StatusListener {
        void onStatus(String message);
    }

    public void setStatusListener(StatusListener listener) {
        this.statusListener = listener;
    }

    private void notifyStatus(String message) {
        System.out.println(message);
        StatusListener listener = statusListener;
        if (listener != null) {
            listener.onStatus(message);
        }
    }

    public VeinProcessor() {
        isOk = SonixCamera.INSTANCE.SonixCam_Init();
        openFlag = true; // demo sets this in constructor
        chipSendBuf = new byte[512];
        chipRecvBuf = new byte[512];
    }

    public static synchronized VeinProcessor getInstance() {
        if (instance == null) {
            instance = new VeinProcessor();
        }
        return instance;
    }

    public SonixCamera.scDevice[] getCamerasList() {
        return camerasList;
    }

    public boolean getIsCameraFlag() {
        return this.isCameraFlag;
    }

    public void setIsCameraFlag(boolean isCameraFlag) {
        this.isCameraFlag = isCameraFlag;
    }

    public void setCameraName(String cameraName) {
        this.cameraName = cameraName;
    }

    public boolean isInitialized() {
        return isInitialized;
    }

    public boolean init() throws VeinException, UnsupportedEncodingException {
        if (isInitialized) {
            System.out.println("SDK already initialized, skipping");
            return true;
        }

        PointerByReference pAlgHandle = new PointerByReference();
        int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_Init(pAlgHandle);
        checkError(ret, "SDK initialization failed");
        algHandle = pAlgHandle.getValue();
        System.out.println("SDK initialized successfully");

        byte[] licData = new byte[112];
        IntByReference licLen = new IntByReference(112);
        ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_GetLicCode(algHandle, licData, licLen);
        checkError(ret, "Failed to get license code");
        System.out.println("License code retrieved successfully, length: " + licLen.getValue());

        int openRet = OpenDevice();
        if (openRet != XRCommonVeinAlgAPI.VeinReturnCode.PV_OK) {
            System.err.println("OpenDevice failed with code: " + openRet);
            return false;
        }

        // Optional: get USB camera serial numbers from registry (matches demo)
        try {
            getUSBCameraParentFromRegistry();
        } catch (Exception e) {
            System.out.println("USB registry query skipped: " + e.getMessage());
        }

        byte[] dstData1 = new byte[17];
        int[] outLen = new int[16];
        outLen[0] = 16;

        int decryptRet = tryChipDecrypt(licData, licLen.getValue(), dstData1, outLen);

        byte[] activationCode;
        if (decryptRet == XRCommonVeinAlgAPI.VeinReturnCode.PV_OK) {
            activationCode = Arrays.copyOf(dstData1, 16);
            logActivationBytes("Chip decrypt output", activationCode);
        } else {
            System.err.println("Chip decrypt failed with code: " + decryptRet);
            closeChipInterface();
            return false;
        }

        closeChipInterface();

        ret = activateSdkWithCandidates(activationCode);
        if (ret != XRCommonVeinAlgAPI.VeinReturnCode.PV_OK) {
            System.err.println("SDK activation failed with code: " + ret + " (PV_ERR_LIC=" + XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_LIC + ")");
            return false;
        }
        System.out.println("SDK activated successfully");

        isInitialized = true;
        System.out.println("SDK fully initialized and ready (no native in-memory DB)");
        return true;
    }

    private int activateSdkWithCandidates(byte[] primaryCode) throws VeinException {
        int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_ActivateVeinSDK(algHandle, primaryCode, 16);
        if (ret == XRCommonVeinAlgAPI.VeinReturnCode.PV_OK) {
            return ret;
        }
        System.err.println("Primary activation code rejected, code: " + ret);

        // Some firmware builds return binary activation bytes — also try printable extraction
        String printable = extractPrintableActivation(primaryCode);
        if (printable.length() == 16) {
            byte[] printableBytes = printable.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_ActivateVeinSDK(algHandle, printableBytes, 16);
            if (ret == XRCommonVeinAlgAPI.VeinReturnCode.PV_OK) {
                System.out.println("SDK activated with printable activation code");
                return ret;
            }
            System.err.println("Printable activation code rejected, code: " + ret);
        }

        String configured = loadConfiguredActivationCode();
        if (configured != null) {
            byte[] configuredBytes = configured.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_ActivateVeinSDK(algHandle, configuredBytes, configuredBytes.length);
            if (ret == XRCommonVeinAlgAPI.VeinReturnCode.PV_OK) {
                System.out.println("SDK activated using configured activation code");
                return ret;
            }
            System.err.println("Configured activation code rejected, code: " + ret);
        }

        return ret;
    }

    private static String extractPrintableActivation(byte[] raw) {
        StringBuilder sb = new StringBuilder();
        for (byte b : raw) {
            int c = b & 0xFF;
            if (c >= 32 && c <= 126) {
                sb.append((char) c);
            }
        }
        return sb.length() >= 16 ? sb.substring(0, 16) : sb.toString();
    }

    private static String loadConfiguredActivationCode() {
        try (java.io.InputStream in = VeinProcessor.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (in == null) {
                return null;
            }
            java.util.Properties props = new java.util.Properties();
            props.load(in);
            String code = props.getProperty("palm.activation.code", "").trim();
            return code.length() == 16 ? code : null;
        } catch (IOException e) {
            return null;
        }
    }

    private static void logActivationBytes(String label, byte[] bytes) {
        System.out.print(label + " (hex): ");
        for (byte b : bytes) {
            System.out.printf("%02X ", b);
        }
        System.out.println();
        System.out.println(label + " (ascii): " + extractPrintableActivation(bytes));
    }

    private void closeChipInterface() {
        if (!chipInterfaceOpened || camerasList == null) {
            return;
        }
        try {
            SonixCamera.INSTANCE.SonixCam_CloseCamera(getChipDevicePointer());
        } catch (Exception e) {
            System.err.println("Failed to close chip interface: " + e.getMessage());
        }
        chipInterfaceOpened = false;
    }

    private boolean openChipInterface() {
        if (chipInterfaceOpened) {
            return true;
        }
        if (camerasList == null || camerasList.length == 0) {
            return false;
        }
        if (chipHwnd == null) {
            chipHwnd = new com.sun.jna.platform.win32.WinDef.HWND();
        }
        if (chipNoOpCallback == null) {
            chipNoOpCallback = (sampleTime, buffer, bufferSize, ptrClass) -> { };
        }
        Pointer chipDevice = getChipDevicePointer();
        if (SonixCamera.INSTANCE.SonixCam_OpenCamera(chipDevice, chipHwnd, chipNoOpCallback, Pointer.NULL)) {
            chipInterfaceOpened = true;
            System.out.println("Chip interface opened on device index " + chipDeviceIndex);
            Sleep(300);
            return true;
        }
        System.err.println("Failed to open chip interface on device index " + chipDeviceIndex);
        return false;
    }

    private Pointer getChipDevicePointer() {
        return camerasList[chipDeviceIndex].getPointer();
    }

    private String deviceName(int index) {
        try {
            return new String(camerasList[index].devName).split("\0")[0].trim();
        } catch (Exception e) {
            return "device-" + index;
        }
    }

    /**
     * Enumerate palm scanner hardware without activating the vein algorithm SDK.
     * Allows camera preview even when license activation fails.
     */
    public boolean initHardwareOnly() {
        if (camerasList != null && camerasList.length > 0) {
            return true;
        }
        if (!isOk) {
            System.err.println("SonixCam_Init failed, isOk=false");
            return false;
        }
        return OpenDevice() == XRCommonVeinAlgAPI.VeinReturnCode.PV_OK;
    }

    private int tryChipDecrypt(byte[] licData, int licLen, byte[] outBuf, int[] outLen) throws VeinException {
        int[] candidateIndices = resolveChipDeviceCandidates();
        int lastDecryptRet = XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_LIC;

        for (int deviceIndex : candidateIndices) {
            chipDeviceIndex = deviceIndex;
            closeChipInterface();
            if (!openChipInterface()) {
                System.out.println("Could not open chip interface for device " + deviceIndex);
                continue;
            }

            System.out.println("Trying chip decrypt on device " + deviceIndex + " (" + deviceName(deviceIndex) + ")");
            Arrays.fill(outBuf, (byte) 0);
            outLen[0] = 16;

            int ret = XR_BSP_Chip_SM2Decrypt(licData, licLen, outBuf, outLen);
            if (ret == XRCommonVeinAlgAPI.VeinReturnCode.PV_OK) {
                logActivationBytes("Candidate decrypt output", outBuf);
                lastDecryptRet = ret;
                // Prefer first successful decrypt on palm control interface
                return ret;
            }
            System.out.println("Chip decrypt failed on device " + deviceIndex + ", code: " + ret);
            lastDecryptRet = ret;
        }

        return lastDecryptRet;
    }

    private int[] resolveChipDeviceCandidates() {
        java.util.LinkedHashSet<Integer> candidates = new java.util.LinkedHashSet<>();
        if (camerasList == null) {
            candidates.add(0);
            return candidates.stream().mapToInt(Integer::intValue).toArray();
        }

        int rgbIndex = -1;
        byte palmChipId = 0;
        for (int i = 0; i < camerasList.length; i++) {
            String name = deviceName(i);
            if ("RGB_CAMERA".equals(name)) {
                rgbIndex = i;
                palmChipId = camerasList[i].chipID;
            }
        }

        for (int i = 0; i < camerasList.length; i++) {
            String name = deviceName(i);
            if ("USB Camera".equals(name) && palmChipId != 0 && camerasList[i].chipID == palmChipId) {
                candidates.add(i);
            }
        }
        for (int i = 0; i < camerasList.length; i++) {
            if (palmChipId != 0 && camerasList[i].chipID == palmChipId && i != rgbIndex) {
                candidates.add(i);
            }
        }
        if (rgbIndex >= 0) {
            candidates.add(rgbIndex);
        }
        candidates.add(0);
        return candidates.stream().mapToInt(Integer::intValue).toArray();
    }

    public int OpenDevice() {
        System.out.println("=== Starting OpenDevice ===");
        if (!isOk) {
            System.err.println("SonixCam_Init failed, isOk=false");
            return XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_USB_INIT;
        }
        System.out.println("SonixCam_Init succeeded, isOk=true");

        IntByReference devCount = new IntByReference();
        SonixCamera.scDevice prototype = new SonixCamera.scDevice();
        camerasList = (SonixCamera.scDevice[]) prototype.toArray(10);

        System.out.println("Attempting SonixCam_EnumCameras with array size: " + camerasList.length);
        boolean res = SonixCamera.INSTANCE.SonixCam_EnumCameras(devCount, camerasList, camerasList.length);
        System.out.println("SonixCam_EnumCameras result: " + res + ", device count: " + devCount.getValue());

        if (!res || devCount.getValue() == 0) {
            System.out.println("No camera devices found");
            return XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_NO_DEVICE;
        }

        int count = devCount.getValue();
        System.out.println("Found " + count + " device(s)");

        int targetDeviceIndex = -1;
        for (int i = 0; i < count; i++) {
            try {
                String devName = new String(camerasList[i].devName).split("\0")[0].trim();
                String devPath = new String(camerasList[i].devPath).split("\0")[0].trim();
                String devLocation = new String(camerasList[i].devLocation).split("\0")[0].trim();

                System.out.println("Device " + i + " name: " + devName);
                System.out.println("Device " + i + " path: " + devPath);
                System.out.println("Device " + i + " location: " + devLocation);
                System.out.println("Device " + i + " chipID: " + camerasList[i].chipID);

                // Palm vein scanner is "RGB_CAMERA" (VID_0x2c7f&PID_0x4a60)
                if ("RGB_CAMERA".equals(devName) && targetDeviceIndex < 0) {
                    System.out.println("Found Palm Vein RGB_CAMERA device at index: " + i);
                    targetDeviceIndex = i;
                }
            } catch (Exception e) {
                System.out.println("Error reading device " + i + ": " + e.getMessage());
            }
        }

        if (targetDeviceIndex < 0) {
            System.out.println("No RGB_CAMERA found, using first device (index 0)");
            targetDeviceIndex = 0;
        }

        if (targetDeviceIndex > 0) {
            SonixCamera.scDevice temp = camerasList[0];
            camerasList[0] = camerasList[targetDeviceIndex];
            camerasList[targetDeviceIndex] = temp;
        }

        chipDeviceIndex = targetDeviceIndex;
        currentDeviceHandle = camerasList[0].getPointer();
        System.out.println("Saved device handle: " + currentDeviceHandle);
        openFlag = true;
        System.out.println("Camera device found");
        System.out.println("=== OpenDevice completed successfully ===");
        return XRCommonVeinAlgAPI.VeinReturnCode.PV_OK;
    }

    // Optional: query USB camera serial numbers from Windows registry (matches demo)
    private static java.util.List<String> getUSBCameraParentFromRegistry() throws Exception {
        java.util.List<String> result = new java.util.ArrayList<>();
        System.out.println("Querying USB camera serial numbers from registry...");

        String psCmd = "Get-ChildItem 'HKLM:\\SYSTEM\\CurrentControlSet\\Enum\\USB' | " +
            "Where-Object { $_.PSChildName -match '^VID_[0-9A-F]{4}&PID_[0-9A-F]{4}$' } | " +
            "ForEach-Object { $vidPid = $_.PSChildName; $subKeys = Get-ChildItem $_.PSPath; " +
            "foreach ($subKey in $subKeys) { if ($subKey.PSChildName -match '^SN[0-9A-Z]+$') { " +
            "Write-Output $subKey.PSChildName; } } }";

        ProcessBuilder pb = new ProcessBuilder("powershell", "-NoProfile", "-Command", psCmd);
        pb.redirectErrorStream(true);
        Process proc = pb.start();

        try (java.io.BufferedReader br = new java.io.BufferedReader(
                new java.io.InputStreamReader(proc.getInputStream(), "GBK"))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) {
                    result.add(line);
                    System.out.println("Found SN: " + line);
                }
            }
        }
        int exitCode = proc.waitFor();
        System.out.println("Registry query " + (exitCode == 0 ? "succeeded" : "failed with code " + exitCode));
        return result;
    }

    public byte[] enrollProcessBat(String[] imagePaths) throws IOException {
        XRCommonVeinAlgAPI.INSTANCE.XR_Vein_InitEnrollEnv(algHandle);

        IntByReference enrollStep = new IntByReference(0);

        for (String imgPath : imagePaths) {
            BufferedImage img = ImageIO.read(new java.io.File(imgPath));
            byte[] grayImg = convertToGray(img);

            sPalmInfo palmInfo = new sPalmInfo();
            byte[] highBright = new byte[112];
            IntByReference capTip = new IntByReference();

            int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_TryEnroll(
                    algHandle, grayImg, img.getHeight(), img.getWidth(),
                    1, enrollStep, capTip, palmInfo, highBright);

            handleCapResult(ret, capTip.getValue());

            if (ret == 0 && enrollStep.getValue() == 3) {
                break;
            }
        }

        int roiImgWidth = 160;
        int roiImgHeight = 160;
        int roiImgBufSize = roiImgWidth * roiImgHeight;
        Memory roiImgMemory = new Memory(roiImgBufSize);
        IntByReference roiLen = new IntByReference(roiImgBufSize);

        int featLen = XRCommonVeinAlgAPI.FeatureConstants.XR_VEIN_FEATURE_INFO_SIZE;
        Memory featMemory = new Memory(featLen);
        IntByReference featLenRef = new IntByReference(featLen);

        int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_FinishEnroll(algHandle, roiImgMemory, roiLen, featMemory, featLenRef);

        if (ret != 0) {
            return null;
        }

        byte[] featBuf = new byte[featLenRef.getValue()];
        featMemory.read(0, featBuf, 0, featLenRef.getValue());
        return featBuf;
    }

    public byte[] enrollProcess() throws IOException, InterruptedException {
        return enrollProcess(null);
    }

    public byte[] enrollProcess(SonixCameraManager cameraManager) throws IOException, InterruptedException {
        if (algHandle == null || !isInitialized) {
            System.err.println("Cannot enroll — SDK not activated. Call init() first.");
            notifyStatus("SDK not activated. Restart the app and try again.");
            return null;
        }

        if (cameraManager != null) {
            cameraManager.setQuietLogging(true);
        }

        // Pre-warm ImageIO on this thread BEFORE the enrollment loop.
        // ImageIO.<clinit> is not thread-safe and will crash if first called
        // concurrently on multiple threads.  Touching it here forces class init safely.
        try {
            ImageIO.getImageReadersByFormatName("JPEG").hasNext();
        } catch (Exception ignored) {}

        try {
            System.out.println("=== Starting enrollProcess ===");
            notifyStatus("Place your palm flat over the scanner...");
            XRCommonVeinAlgAPI.INSTANCE.XR_Vein_InitEnrollEnv(algHandle);

            // Feature buffer — demo uses 512, our SDK header says 1036.
            // Allocate both sizes; SDK will write up to featLenRef bytes.
            final int FEAT_BUF_SIZE = 1036;
            byte[] featBuf   = new byte[FEAT_BUF_SIZE];
            IntByReference enrollStep = new IntByReference(0);
            int lastFrameToken = 0;
            int attempts       = 0;
            final int maxAttempts = 120;         // Allow more loop iterations so time limit is the primary factor
            final long startMs    = System.currentTimeMillis();
            final long timeoutMs  = 5500;        // 5.5 seconds time limit to scan

            while (attempts < maxAttempts
                    && enrollStep.getValue() < 3
                    && (System.currentTimeMillis() - startMs) < timeoutMs) {
                attempts++;

                byte[] imageBytes = null;
                if (cameraManager != null) {
                    imageBytes = cameraManager.waitForFreshFrame(lastFrameToken, 150);
                    if (imageBytes == null) {
                        imageBytes = cameraManager.getLatestFrame();
                    }
                } else {
                    imageBytes = CameraState.getCameraImageBytes();
                    CameraState.setCameraFlag(true);
                }

                if (imageBytes == null || imageBytes.length == 0) {
                    Thread.sleep(40);
                    continue;
                }

                int token = SonixCameraManager.frameToken(imageBytes);
                if (token == lastFrameToken) {
                    Thread.sleep(40);
                    continue;
                }
                lastFrameToken = token;

                BufferedImage img;
                try {
                    img = ImageIO.read(new ByteArrayInputStream(imageBytes));
                } catch (Exception e) {
                    System.err.println("Frame decode error: " + e.getMessage());
                    Thread.sleep(40);
                    continue;
                }
                if (img == null) {
                    Thread.sleep(40);
                    continue;
                }

                // SDK requires exactly 480×640 (portrait). Scale every frame to that.
                img = scaleExact(img, 480, 640);

                byte[] grayImg = convertToGray(img);

                sPalmInfo palmInfo   = new sPalmInfo();
                byte[]    highBright = new byte[112];
                IntByReference capTip = new IntByReference();

                int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_TryEnroll(
                        algHandle, grayImg, img.getHeight(), img.getWidth(),
                        1, enrollStep, capTip, palmInfo, highBright);

                System.out.println("TryEnroll #" + attempts
                        + " ret=" + ret
                        + " step=" + enrollStep.getValue()
                        + " tip=" + capTip.getValue()
                        + " palmStatus=" + palmInfo.status
                        + " res=" + img.getWidth() + "x" + img.getHeight());

                handleCapResult(ret, capTip.getValue());

                if (ret == 0 && enrollStep.getValue() >= 3) {
                    System.out.println("Enrollment steps completed.");
                    break;
                }

                Thread.sleep(50);
            }

            if (enrollStep.getValue() < 3) {
                System.err.println("Enrollment failed after " + attempts
                        + " attempts, enrollStep=" + enrollStep.getValue());
                notifyStatus("Could not capture palm. Hold palm steady and retry.");
                return null;
            }

            notifyStatus("Extracting palm template...");
            System.out.println("Calling XR_Vein_FinishEnroll...");

            // Use byte[] overloads exactly as the demo does
            int roiBufSize = 160 * 160;
            byte[] roiImgBuf = new byte[roiBufSize];
            IntByReference roiLen    = new IntByReference(roiBufSize);
            IntByReference featLenRef = new IntByReference(FEAT_BUF_SIZE);

            int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_FinishEnroll(
                    algHandle, roiImgBuf, roiLen, featBuf, featLenRef);

            System.out.println("XR_Vein_FinishEnroll ret=" + ret
                    + " featLen=" + featLenRef.getValue()
                    + " roiLen=" + roiLen.getValue());

            if (ret != 0 || featLenRef.getValue() <= 0) {
                System.err.println("XR_Vein_FinishEnroll failed, ret=" + ret);
                notifyStatus("Template extraction failed (code " + ret + "). Please retry.");
                return null;
            }

            // Return only the valid bytes
            byte[] template = java.util.Arrays.copyOf(featBuf, featLenRef.getValue());
            System.out.println("=== enrollProcess success — template bytes: " + template.length + " ===");
            notifyStatus("Enrollment complete!");
            return template;

        } finally {
            if (cameraManager != null) {
                cameraManager.setQuietLogging(false);
            }
        }
    }

    private byte[] convertToGray(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        byte[] gray = new byte[w * h];

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = img.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                gray[y * w + x] = (byte) (0.299 * r + 0.587 * g + 0.114 * b);
            }
        }
        return gray;
    }

    private BufferedImage scaleImage(BufferedImage src, int maxW, int maxH) {
        double scaleX = (double) maxW / src.getWidth();
        double scaleY = (double) maxH / src.getHeight();
        double scale  = Math.min(scaleX, scaleY);
        int w = (int) (src.getWidth()  * scale);
        int h = (int) (src.getHeight() * scale);
        java.awt.image.BufferedImage out =
                new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g2 = out.createGraphics();
        g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(src, 0, 0, w, h, null);
        g2.dispose();
        System.out.println("Scaled image from " + src.getWidth() + "x" + src.getHeight()
                + " to " + w + "x" + h);
        return out;
    }

    /** Scale to exact target dimensions (SDK requires 480×640 exactly). */
    private BufferedImage scaleExact(BufferedImage src, int targetW, int targetH) {
        if (src.getWidth() == targetW && src.getHeight() == targetH) return src;
        java.awt.image.BufferedImage out =
                new java.awt.image.BufferedImage(targetW, targetH,
                        java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g2 = out.createGraphics();
        g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(src, 0, 0, targetW, targetH, null);
        g2.dispose();
        return out;
    }

    private void handleCapResult(int ret, int tipCode) {
        String message;
        // When enrollment is still at step 0, guide the user to place their palm
        if (tipCode == 0 && ret != 0) {
            message = "Please place your palm over the scanner";
        } else {
            switch (tipCode) {
                case XRCommonVeinAlgAPI.EnrollTip.PV_TIP_INPUT_PALM:
                    message = "Please insert your palm";
                    break;
                case XRCommonVeinAlgAPI.EnrollTip.PV_TIP_MOVE_FARAWAY:
                    message = "Please move your palm further away";
                    break;
                case XRCommonVeinAlgAPI.EnrollTip.PV_TIP_MOVE_CLOSER:
                    message = "Please move your palm closer";
                    break;
                case XRCommonVeinAlgAPI.EnrollTip.PV_TIP_INVALID_BRIGHT:
                    message = "Abnormal brightness - adjust lighting";
                    break;
                case XRCommonVeinAlgAPI.EnrollTip.PV_TIP_KEEP_PALM_STABLE:
                    message = "Please keep your palm stable";
                    break;
                case XRCommonVeinAlgAPI.EnrollTip.PV_TIP_KEEP_PALM_DIRECTION:
                    message = "Please keep correct palm direction";
                    break;
                case XRCommonVeinAlgAPI.EnrollTip.PV_TIP_MOVE_PALM_DOWN:
                    message = "Please move palm down a bit";
                    break;
                case XRCommonVeinAlgAPI.EnrollTip.PV_TIP_MOVE_PALM_UP:
                    message = "Please move palm up a bit";
                    break;
                case XRCommonVeinAlgAPI.EnrollTip.PV_TIP_MOVE_PALM_LEFT:
                    message = "Please move palm left a bit";
                    break;
                case XRCommonVeinAlgAPI.EnrollTip.PV_TIP_MOVE_PALM_RIGHT:
                    message = "Please move palm right a bit";
                    break;
                case XRCommonVeinAlgAPI.EnrollTip.PV_TIP_CAP_SUCCESS:
                    message = "Capture successful";
                    break;
                case XRCommonVeinAlgAPI.EnrollTip.PV_TIP_ENROLL_FINISH:
                    message = "Enrollment complete!";
                    break;
                default:
                    message = "Processing...";
            }
        }
        if (!message.isEmpty()) {
            notifyStatus(message);
        }
    }

    private int XR_BSP_Chip_SM2Decrypt(byte[] inBuf, int inLen, byte[] outBuf, int[] outLen) throws VeinException {
        System.out.println("=== Starting XR_BSP_Chip_SM2Decrypt ===");
        System.out.println("Input length: " + inLen + ", Output length: " + (outLen != null ? outLen[0] : "null"));

        if (inLen < 97 || inLen > 246) {
            System.err.println("Invalid input length: " + inLen);
            return XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_PARAM;
        }

        if (outLen == null || outLen[0] < 1) {
            System.err.println("Invalid output length");
            return XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_PARAM;
        }

        int crcVal = 0;
        int cmdLen = inLen + 5;

        chipSendBuf[0] = 0x00;
        chipSendBuf[1] = (byte) ((cmdLen >> 8) & 0xff);
        chipSendBuf[2] = (byte) (cmdLen & 0xff);

        chipSendBuf[3] = 0x00;
        chipSendBuf[4] = (byte) 0xE1;
        chipSendBuf[5] = 0x01;
        chipSendBuf[6] = (byte) ((inLen >> 8) & 0xff);
        chipSendBuf[7] = (byte) (inLen & 0xff);

        for (int i = 0; i < inLen; i++) {
            chipSendBuf[i + 8] = inBuf[i];
        }

        crcVal = XR_CalcCRC16_CCITT(Arrays.copyOfRange(chipSendBuf, 3, 3 + cmdLen), cmdLen);

        chipSendBuf[inLen + 8] = (byte) ((crcVal >> 8) & 0x00ff);
        chipSendBuf[inLen + 9] = (byte) (crcVal & 0x00ff);

        System.out.println("Sending data to chip, length: " + (inLen + 10));
        int ret = send_data(chipSendBuf, inLen + 10);
        if (ret != XRCommonVeinAlgAPI.VeinReturnCode.PV_OK) {
            System.err.println("send_data failed with code: " + ret);
            return ret;
        }
        System.out.println("send_data succeeded");

        Sleep(200);

        int pkt_len = outLen[0] + 7;
        System.out.println("Receiving data from chip, length: " + pkt_len);
        ret = recv_data(chipRecvBuf, pkt_len);

        if (ret == XRCommonVeinAlgAPI.VeinReturnCode.PV_OK) {
            System.out.print("Raw chipRecvBuf: ");
            for(int i=0; i<pkt_len; i++) {
                System.out.printf("%02X ", chipRecvBuf[i]);
            }
            System.out.println();
            
            System.arraycopy(chipRecvBuf, 3, outBuf, 0, outLen[0]);
            System.out.println("Chip communication successful");
            System.out.println("=== XR_BSP_Chip_SM2Decrypt completed successfully ===");
        } else {
            System.err.println("recv_data failed with code: " + ret);
            System.err.println("=== XR_BSP_Chip_SM2Decrypt failed ===");
        }

        return ret;
    }

    private int XR_CalcCRC16_CCITT(byte[] pdata, int len) {
        final int[] CRC16_CCIT_Tab = {
                0x0000, 0x1189, 0x2312, 0x329b, 0x4624, 0x57ad, 0x6536, 0x74bf,
                0x8c48, 0x9dc1, 0xaf5a, 0xbed3, 0xca6c, 0xdbe5, 0xe97e, 0xf8f7,
                0x1081, 0x0108, 0x3393, 0x221a, 0x56a5, 0x472c, 0x75b7, 0x643e,
                0x9cc9, 0x8d40, 0xbfdb, 0xae52, 0xdaed, 0xcb64, 0xf9ff, 0xe876,
                0x2102, 0x308b, 0x0210, 0x1399, 0x6726, 0x76af, 0x4434, 0x55bd,
                0xad4a, 0xbcc3, 0x8e58, 0x9fd1, 0xeb6e, 0xfae7, 0xc87c, 0xd9f5,
                0x3183, 0x200a, 0x1291, 0x0318, 0x77a7, 0x662e, 0x54b5, 0x453c,
                0xbdcb, 0xac42, 0x9ed9, 0x8f50, 0xfbef, 0xea66, 0xd8fd, 0xc974,
                0x4204, 0x538d, 0x6116, 0x709f, 0x0420, 0x15a9, 0x2732, 0x36bb,
                0xce4c, 0xdfc5, 0xed5e, 0xfcd7, 0x8868, 0x99e1, 0xab7a, 0xbaf3,
                0x5285, 0x430c, 0x7197, 0x601e, 0x14a1, 0x0528, 0x37b3, 0x263a,
                0xdecd, 0xcf44, 0xfddf, 0xec56, 0x98e9, 0x8960, 0xbbfb, 0xaa72,
                0x6306, 0x728f, 0x4014, 0x519d, 0x2522, 0x34ab, 0x0630, 0x17b9,
                0xef4e, 0xfec7, 0xcc5c, 0xddd5, 0xa96a, 0xb8e3, 0x8a78, 0x9bf1,
                0x7387, 0x620e, 0x5095, 0x411c, 0x35a3, 0x242a, 0x16b1, 0x0738,
                0xffcf, 0xee46, 0xdcdd, 0xcd54, 0xb9eb, 0xa862, 0x9af9, 0x8b70,
                0x8408, 0x9581, 0xa71a, 0xb693, 0xc22c, 0xd3a5, 0xe13e, 0xf0b7,
                0x0840, 0x19c9, 0x2b52, 0x3adb, 0x4e64, 0x5fed, 0x6d76, 0x7cff,
                0x9489, 0x8500, 0xb79b, 0xa612, 0xd2ad, 0xc324, 0xf1bf, 0xe036,
                0x18c1, 0x0948, 0x3bd3, 0x2a5a, 0x5ee5, 0x4f6c, 0x7df7, 0x6c7e,
                0xa50a, 0xb483, 0x8618, 0x9791, 0xe32e, 0xf2a7, 0xc03c, 0xd1b5,
                0x2942, 0x38cb, 0x0a50, 0x1bd9, 0x6f66, 0x7eef, 0x4c74, 0x5dfd,
                0xb58b, 0xa402, 0x9699, 0x8710, 0xf3af, 0xe226, 0xd0bd, 0xc134,
                0x39c3, 0x284a, 0x1ad1, 0x0b58, 0x7fe7, 0x6e6e, 0x5cf5, 0x4d7c,
                0xc60c, 0xd785, 0xe51e, 0xf497, 0x8028, 0x91a1, 0xa33a, 0xb2b3,
                0x4a44, 0x5bcd, 0x6956, 0x78df, 0x0c60, 0x1de9, 0x2f72, 0x3efb,
                0xd68d, 0xc704, 0xf59f, 0xe416, 0x90a9, 0x8120, 0xb3bb, 0xa232,
                0x5ac5, 0x4b4c, 0x79d7, 0x685e, 0x1ce1, 0x0d68, 0x3ff3, 0x2e7a,
                0xe70e, 0xf687, 0xc41c, 0xd595, 0xa12a, 0xb0a3, 0x8238, 0x93b1,
                0x6b46, 0x7acf, 0x4854, 0x59dd, 0x2d62, 0x3ceb, 0x0e70, 0x1ff9,
                0xf78f, 0xe606, 0xd49d, 0xc514, 0xb1ab, 0xa022, 0x92b9, 0x8330,
                0x7bc7, 0x6a4e, 0x58d5, 0x495c, 0x3de3, 0x2c6a, 0x1ef1, 0x0f78
        };

        int crc = 0x0000;
        for (int i = 0; i < len; i++) {
            crc = (crc >>> 8) ^ CRC16_CCIT_Tab[(crc ^ (pdata[i] & 0xFF)) & 0xFF];
        }
        return crc;
    }

    private int send_data(byte[] data_buf, int param_len) {
        if (!isOk) {
            return XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_USB_INIT;
        }

        if (!openFlag) {
            return XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_OPEN_DEV;
        }

        boolean res;
        byte[] trig_flag = new byte[1];
        byte len = (byte) (param_len & 0xff);

        Sleep(100);

        res = SonixCamera.INSTANCE.SonixCam_AsicRegisterRead(getChipDevicePointer(), 0x0B07, trig_flag, 1);
        if (!res) {
            System.out.println("read trig flag failed");
            return XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_USB_TRANSFER;
        }

        res = SonixCamera.INSTANCE.SonixCam_AsicRegisterWrite(getChipDevicePointer(), 0xB06, new byte[]{len}, 1);
        if (!res) {
            System.out.printf("write len failed: %b\n", res);
            return XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_USB_TRANSFER;
        }

        res = SonixCamera.INSTANCE.SonixCam_AsicRegisterWrite(getChipDevicePointer(), 0xB08, data_buf, len & 0xFF);
        if (!res) {
            System.out.printf("write data failed: %b\n", res);
            return XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_USB_TRANSFER;
        }

        trig_flag[0] = 0x00;
        res = SonixCamera.INSTANCE.SonixCam_AsicRegisterWrite(getChipDevicePointer(), 0xB07, trig_flag, 1);
        if (!res) {
            System.out.printf("write trigger failed: %b\n", res);
            return XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_USB_TRANSFER;
        }

        Sleep(100);

        return XRCommonVeinAlgAPI.VeinReturnCode.PV_OK;
    }

    private int recv_data(byte[] data_buf, int param_len) {
        if (!isOk) {
            return XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_USB_INIT;
        }

        if (!openFlag) {
            return XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_OPEN_DEV;
        }

        boolean res;
        byte[] trig_flag = new byte[1];
        byte len = (byte) (param_len & 0xff);

        Sleep(100);
        res = SonixCamera.INSTANCE.SonixCam_AsicRegisterRead(getChipDevicePointer(), 0x0B07, trig_flag, 1);
        if (!res) {
            System.out.println("read trig flag failed");
            return XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_USB_TRANSFER;
        }

        res = SonixCamera.INSTANCE.SonixCam_AsicRegisterWrite(getChipDevicePointer(), 0xB06, new byte[]{len}, 1);
        if (!res) {
            System.out.printf("read len failed: %b\n", res);
            return XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_USB_TRANSFER;
        }

        trig_flag[0] = 0x01;
        res = SonixCamera.INSTANCE.SonixCam_AsicRegisterWrite(getChipDevicePointer(), 0xB07, trig_flag, 1);
        if (!res) {
            System.out.printf("start read failed: %b\n", res);
            return XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_USB_TRANSFER;
        }

        Sleep(300);

        res = SonixCamera.INSTANCE.SonixCam_AsicRegisterRead(getChipDevicePointer(), 0xB08, data_buf, len & 0xFF);
        if (!res) {
            System.out.printf("read data failed: %b\n", res);
            return XRCommonVeinAlgAPI.VeinReturnCode.PV_ERR_USB_TRANSFER;
        }

        return XRCommonVeinAlgAPI.VeinReturnCode.PV_OK;
    }

    private void Sleep(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Sleep interrupted: " + e.getMessage());
        }
    }

    private void checkError(int retCode, String message) throws VeinException {
        if (retCode != XRCommonVeinAlgAPI.VeinReturnCode.PV_OK) {
            throw new VeinException(message + " (Error code: " + retCode + ")");
        }
    }

    public byte[] extractFeatureFromImage(BufferedImage img) throws IOException {
        // SDK requires exactly 480×640 (portrait)
        img = scaleExact(img, 480, 640);
        byte[] grayImg = convertToGray(img);

        int featSize = 4608;
        Memory featMemory = new Memory(featSize);
        IntByReference featLen = new IntByReference(featSize);

        sPalmInfo palmInfo = new sPalmInfo();
        Memory highBrightMemory = new Memory(112);
        IntByReference capTip = new IntByReference();

        Memory imgMemory = new Memory(grayImg.length);
        imgMemory.write(0, grayImg, 0, grayImg.length);

        int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_GrabFeatureFromFullImg(
                algHandle, imgMemory, img.getHeight(), img.getWidth(), 0,
                featMemory, featLen, capTip, palmInfo, highBrightMemory);

        if (ret != 0) {
            System.err.println("GrabFeatureFromFullImg failed: " + ret);
            return null;
        }

        byte[] featBuf = new byte[featLen.getValue()];
        featMemory.read(0, featBuf, 0, featLen.getValue());
        return featBuf;
    }

    public boolean deleteAllUser() {
        if (algHandleNew == null) {
            System.err.println("Database not initialized");
            return false;
        }
        int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Palm_Data_ClearUser(algHandleNew);
        if (ret == 0) {
            System.out.println("All users deleted successfully");
            return true;
        }
        System.err.println("deleteAllUser failed with code: " + ret);
        return false;
    }

    public boolean addUser(int userId, int palmType, String baseFeature) {
        if (algHandleNew == null) {
            System.err.println("Database not initialized");
            return false;
        }
        if (userId == 0) {
            System.err.println("User ID cannot be 0");
            return false;
        }
        if (baseFeature == null || baseFeature.isEmpty()) {
            System.err.println("Feature data must be initialized");
            return false;
        }

        byte[] int16Feat;
        if (palmType == 1) {
            try {
                byte[] winFeat = Base64.getDecoder().decode(baseFeature);
                int16Feat = convertWindowsFeatureToInt16(winFeat);
                if (int16Feat == null) {
                    return false;
                }
            } catch (IllegalArgumentException e) {
                System.err.println("Invalid base64 feature data: " + e.getMessage());
                return false;
            }
        } else if (palmType == 2) {
            System.err.println("palmType 2 (float feature) not yet supported in this version");
            return false;
        } else {
            System.err.println("Invalid palmType: " + palmType);
            return false;
        }

        int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Palm_Data_AddUser(
                algHandleNew, userId, int16Feat, 2096);
        if (ret == 0) {
            System.out.println("User " + userId + " added to in-memory database successfully");
            return true;
        }
        System.err.println("addUser failed for user " + userId + ", code: " + ret);
        return false;
    }

    public Map<String, Object> comparisonPalmWeb(byte[] feature) {
        Map<String, Object> result = new HashMap<>();
        try {
            if (algHandleNew == null) {
                System.err.println("Database not initialized");
                result.put("pRes", -1);
                result.put("pResUserId", 0);
                result.put("pScore", 0.0f);
                return result;
            }
            if (feature == null) {
                System.err.println("Feature data must be initialized");
                result.put("pRes", -1);
                result.put("pResUserId", 0);
                result.put("pScore", 0.0f);
                return result;
            }

            byte[] int16Feat = convertWindowsFeatureToInt16(feature);
            if (int16Feat == null) {
                result.put("pRes", -1);
                result.put("pResUserId", 0);
                result.put("pScore", 0.0f);
                return result;
            }

            IntByReference resVal = new IntByReference(0);
            IntByReference userIdRef = new IntByReference(0);
            FloatByReference scoreRef = new FloatByReference(0.0f);

            int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Palm_Identity(
                    algHandleNew, int16Feat, resVal, userIdRef, scoreRef);

            if (ret != 0) {
                System.err.println("XR_Palm_Identity failed with code: " + ret);
                result.put("pRes", ret);
                result.put("pResUserId", 0);
                result.put("pScore", 0.0f);
                return result;
            }

            float score = scoreRef.getValue();
            int userId = userIdRef.getValue();
            int resCode = resVal.getValue();

            result.put("pScore", score);
            result.put("pResUserId", userId);
            result.put("pRes", resCode);

            System.out.println("Matching score: " + score + ", User ID: " + userId + ", Res: " + resCode);
        } catch (Exception e) {
            e.printStackTrace();
            result.put("pRes", -1);
            result.put("pResUserId", 0);
            result.put("pScore", 0.0f);
        }
        return result;
    }

    public byte[] convertWindowsFeatureToInt16(byte[] winFeat) {
        if (winFeat == null) {
            System.err.println("Windows feature must be initialized");
            return null;
        }
        byte[] int16Feat = new byte[2096];
        int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Palm_Data_CvtWinFeatToInt16Feat(
                winFeat, 1036, int16Feat, 2096);
        if (ret == 0) {
            System.out.println("Feature conversion successful");
            return int16Feat;
        }
        System.err.println("Feature conversion failed: " + ret);
        return null;
    }

    public boolean cleanup() {
        if (algHandleNew == null) {
            return true;
        }
        int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Palm_Data_DeInit(algHandleNew);
        if (ret == 0) {
            System.out.println("Database released successfully");
            algHandleNew = null;
            return true;
        }
        System.err.println("Database release failed: " + ret);
        return false;
    }

    public void release() {
        cleanup();
        if (algHandle != null) {
            XRCommonVeinAlgAPI.INSTANCE.XR_Vein_DeInit(algHandle);
            algHandle = null;
        }
        chipSendBuf = null;
        chipRecvBuf = null;
    }
}

class VeinException extends Exception {
    public VeinException(String message) {
        super(message);
    }
}
