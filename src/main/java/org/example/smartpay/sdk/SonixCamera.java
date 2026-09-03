package org.example.smartpay.sdk;

import com.sun.jna.*;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.ptr.ByteByReference;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.LongByReference;
import com.sun.jna.ptr.PointerByReference;
import com.sun.jna.win32.StdCallLibrary;

import java.util.Arrays;
import java.util.List;

/**
 * SonixLib Camera Library JNA Interface — matches the demo server exactly.
 */
public interface SonixCamera extends Library {
    SonixCamera INSTANCE = Native.load("SonixCamera", SonixCamera.class);

    interface SonixCam_SampleGrabberBuffer extends StdCallLibrary.StdCallCallback {
        int invoke(double sampleTime, Pointer buffer, int bufferSize, Pointer ptrClass);
    }

    interface SonixCam_SampleGrabberBuffer2 extends StdCallLibrary.StdCallCallback {
        int invoke(double sampleTime, Pointer buffer, int bufferSize, Pointer ptrClass);
    }

    interface SnapshotCallback extends StdCallLibrary.StdCallCallback {
        int invoke(double sampleTime, Pointer buffer, int bufferSize, Pointer ptrClass);
    }

    interface SampleGrabberCB extends StdCallLibrary.StdCallCallback {
        void invoke(double sampleTime, Pointer buffer, int bufferSize, Pointer ptrClass);
    }

    interface SampleGrabberCB2 extends StdCallLibrary.StdCallCallback {
        void invoke(double sampleTime, Pointer buffer, int bufferSize, Pointer ptrClass);
    }

    class scVideoOutFormat extends Structure {
        public int width;
        public int height;
        public int pixelFormat;
        public int fourCC;
        public int bitsPerPixel;
        public int frameInterval;
        public int reserved1;
        public int reserved2;
        public int reserved3;
        public int reserved4;

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("width", "height", "pixelFormat", "fourCC", "bitsPerPixel", "frameInterval",
                    "reserved1", "reserved2", "reserved3", "reserved4");
        }
    }

    class scDeviceInfo extends Structure {
        public byte[] deviceName = new byte[128];
        public byte[] friendlyName = new byte[128];
        public byte[] devicePath = new byte[256];
        public int deviceType;
        public int reserved1;
        public int reserved2;
        public int reserved3;
        public int reserved4;

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("deviceName", "friendlyName", "devicePath", "deviceType",
                    "reserved1", "reserved2", "reserved3", "reserved4");
        }

        @Override
        public String toString() {
            try {
                String name = new String(deviceName, "UTF-8").trim();
                String friendly = new String(friendlyName, "UTF-8").trim();
                String path = new String(devicePath, "UTF-8").trim();
                return "Device Name: " + name + ", Friendly Name: " + friendly + ", Device Path: " + path;
            } catch (Exception e) {
                return super.toString();
            }
        }
    }

    /**
     * Demo's exact scDevice structure. Uses char[] (wide-char on Windows = 2 bytes each).
     * Structure size ≈ 1126 bytes.
     */
    class scDevice extends Structure {
        public byte chipID;
        public char[] devName = new char[256];
        public char[] devPath = new char[256];
        public char[] devLocation = new char[50];

        public scDevice() {
        }

        public scDevice(Pointer p) {
            super(p);
            read();
        }

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("chipID", "devName", "devPath", "devLocation");
        }
    }

    class scPowerLine extends Structure {
        public static final int PL_AUTO = 0;
        public static final int PL_50Hz = 1;
        public static final int PL_60Hz = 2;

        public int value;

        public scPowerLine() {}

        public scPowerLine(int value) {
            this.value = value;
        }

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("value");
        }
    }

    enum scProperty {
        PROP_BRIGHTNESS,
        PROP_CONTRAST,
        PROP_HUE,
        PROP_SATURATION,
        PROP_SHARPNESS,
        PROP_GAMMA,
        PROP_COLORENABLE,
        PROP_WHITEBALANCE,
        PROP_BACKLIGHTCOMPENSATION,
        PROP_GAIN,
        PROP_POWERLINEFREQUENCY,
        PROP_HUE_AUTO,
        PROP_WHITEBALANCE_AUTO,
        PROP_EXPOSURE_AUTO,
        PROP_EXPOSURE_ABSOLUTE,
        PROP_FOCUS_AUTO,
        PROP_FOCUS_ABSOLUTE,
        PROP_IRIS_ABSOLUTE,
        PROP_ZOOM_ABSOLUTE,
        PROP_PAN_RELATIVE,
        PROP_TILT_RELATIVE,
        PROP_ROLL_RELATIVE,
        PROP_PAN_ABSOLUTE,
        PROP_TILT_ABSOLUTE,
        PROP_ROLL_ABSOLUTE,
        PROP_PRIVACY,
        PROP_AUTO_EXPOSURE_PRIORITY,
        PROP_SHUTTER_SPEED,
        PROP_GAIN_DB,
        PROP_WHITEBALANCE_TEMPERATURE,
        PROP_DIGITAL_MULTIPLIER,
        PROP_DIGITAL_MULTIPLIER_LIMIT,
        PROP_HUE_RELATIVE,
        PROP_SATURATION_RELATIVE,
        PROP_SHARPNESS_RELATIVE,
        PROP_GAMMA_RELATIVE,
        PROP_BRIGHTNESS_RELATIVE,
        PROP_CONTRAST_RELATIVE
    }

    enum scPropertyFlag {
        PROP_FLAG_MANUAL,
        PROP_FLAG_AUTO,
        PROP_FLAG_ABSOLUTE,
        PROP_FLAG_RELATIVE
    }

    enum scControl {
        CTRL_PAN,
        CTRL_TILT,
        CTRL_ROLL,
        CTRL_ZOOM,
        CTRL_EXPOSURE,
        CTRL_IRIS,
        CTRL_FOCUS
    }

    boolean SonixCam_Init();
    boolean SonixCam_UnInit();
    boolean SonixCam_GetDeviceInfo(scDevice[] devices, scDeviceInfo pInfo);
    boolean SonixCam_CloseCamera(Pointer pDevice);
    boolean SonixCam_IsOpened(Pointer pDevice);
    boolean SonixCam_IsPreviewing(Pointer pDevice);
    boolean SonixCam_AdjustPreviewWindow(Pointer pDevice, boolean visable, int x, int y, int right, int bottom);
    boolean SonixCam_StartPreview(Pointer pDevice);
    boolean SonixCam_PausePreview(Pointer pDevice);
    boolean SonixCam_StopPreview(Pointer pDevice);
    boolean SonixCam_GetFormatCount(Pointer pDevice, IntByReference formatCount);
    boolean SonixCam_GetFormat(Pointer pDevice, byte formatIndex, scVideoOutFormat pFormat);
    boolean SonixCam_GetPreviewFormat(Pointer pDevice, scVideoOutFormat pFormat);
    boolean SonixCam_SetPreviewFormat(Pointer pDevice, int formatIndex, WinDef.HWND preWndHandle);
    boolean SonixCam_GetStillFormatCount(Pointer pDevice, IntByReference formatCount);
    boolean SonixCam_GetStillFormat(Pointer pDevice, int formatIndex, scVideoOutFormat pFormat);
    boolean SonixCam_GetCurStillFormat(Pointer pDevice, scVideoOutFormat pFormat);
    boolean SonixCam_SetStillFormat(Pointer pDevice, int formatIndex);
    boolean SonixCam_StillSnapshot(Pointer pDevice, SampleGrabberCB2 callback, Pointer ptrClass);
    boolean SonixCam_OpenCamera(Pointer pDevice, WinDef.HWND hWnd, SampleGrabberCB callback, Pointer ptrClass);
    boolean SonixCam_PropertyGetRange(Pointer pDevice, scProperty property, LongByReference min, LongByReference max,
                                      LongByReference step, LongByReference defValue, IntByReference flags);
    boolean SonixCam_PropertyGet(Pointer pDevice, scProperty property, LongByReference value, IntByReference flags);
    boolean SonixCam_PropertySet(Pointer pDevice, scProperty property, long value, int flags);
    boolean SonixCam_ControlGetRange(Pointer pDevice, scControl control, LongByReference min, LongByReference max,
                                     LongByReference step, LongByReference defValue, IntByReference flags);
    boolean SonixCam_ControlGet(Pointer pDevice, scControl control, LongByReference value, IntByReference flags);
    boolean SonixCam_ControlSet(Pointer pDevice, scControl control, long value, int flags);
    boolean SonixCam_GetFrameRate(Pointer pDevice, ByteByReference fps);
    boolean SonixCam_SetFrameRate(Pointer pDevice, int fps);
    boolean SonixCam_GetPowerLine(Pointer pDevice, scPowerLine powerLine);
    boolean SonixCam_SetPowerLine(Pointer pDevice, scPowerLine powerLine);
    boolean SonixCam_GetAutoExposurePriority(Pointer pDevice, LongByReference check);
    boolean SonixCam_SetAutoExposurePriority(Pointer pDevice, long check);
    boolean SonixCam_AsicRegisterRead(Pointer pDevice, int addr, byte[] data, int dataLen);
    boolean SonixCam_AsicRegisterWrite(Pointer pDevice, int addr, byte[] data, int dataLen);
    boolean SonixCam_EnumCameras(IntByReference devCount, scDevice devs[], int devsArraySize);
    int XR_BSP_Chip_SM2Decrypt(Pointer pDevice, byte[] inData, short inLen, byte[] outData, short outLen);
}
