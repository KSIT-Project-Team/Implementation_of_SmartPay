package org.example.smartpay.sdk;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import com.sun.jna.ptr.FloatByReference;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;

import java.util.Arrays;
import java.util.List;

public interface XRCommonVeinAlgAPI extends Library {
    XRCommonVeinAlgAPI INSTANCE = Native.load("XRCommonVeinAlgAPI", XRCommonVeinAlgAPI.class);

    // SDK Return Codes
    interface VeinReturnCode {
        int PV_OK = 0;
        int PV_ERR = -1;
        int PV_ERR_NO_DEVICE = -2;
        int PV_ERR_NULL_PTR = -3;
        int PV_ERR_PARAM = -4;
        int PV_ERR_UNSUPPORT = -5;
        int PV_ERR_HANDLE = -6;
        int PV_ERR_NO_HAND = -7;
        int PV_ERR_MEM = -8;
        int PV_ERR_BROKEN_FEAT = -9;

        // Device errors
        int PV_ERR_DEV_NOT_OPEN = -20;
        int PV_ERR_DEV_BAD_IMG = -21;
        int PV_ERR_DEV_TIMEOUT = -22;
        int PV_ERR_DEV_PARAM = -23;
        int PV_ERR_DEV_UNKNOWN = -24;
        int PV_ERR_NOT_SAME_FINGER = -25;
        int PV_ERR_FEAT_DUP = -26;

        // Algorithm errors
        int PV_ERR_LOAD_ALGO_LIB = -30;
        int PV_ERR_EXTRACT_FEAT = -31;
        int PV_ERR_QUALITY_LOW_LIGHT = -32;
        int PV_ERR_QUALITY_HIGH_LIGHT = -33;
        int PV_ERR_QUALITY_BAD_TEXTURE = -34;
        int PV_ERR_QUALITY_BAD_IMG = -35;
        int PV_ERR_QUALITY_LIVENESS = -36;
        int PV_ERR_QUALITY_PALM_MOVE = -37;
        int PV_ERR_LOW_QUALITY = -38;

        // USB errors
        int PV_ERR_USB_INIT = -40;
        int PV_ERR_USB_PERMISION = -41;
        int PV_ERR_USB_TIMEOUT = -42;
        int PV_ERR_USB_BROKEN_PKT = -43;
        int PV_ERR_USB_TRANSFER = -44;
        int PV_ERR_OPEN_DEV = -45;
        int PV_ERR_USB_UNKNOWN = -48;

        // Database errors
        int PV_ERR_NO_USER_ID = -60;
        int PV_ERR_USER_ID_DUP = -61;
        int PV_ERR_USER_DB_FULL = -62;
        int PV_ERR_USER_FEAT_DUP = -63;
        int PV_ERR_FILE_NOT_FOUND = -65;

        // Network error
        int PV_ERR_RUN_NET = -70;

        // File error
        int PV_ERR_OPEN_FILE = -81;

        // Licensing error
        int PV_ERR_LIC = -1000;
    }

    // Enrollment tips
    interface EnrollTip {
        int PV_TIP_INPUT_PALM = 1;
        int PV_TIP_MOVE_FARAWAY = 2;
        int PV_TIP_MOVE_CLOSER = 3;
        int PV_TIP_INVALID_BRIGHT = 4;
        int PV_TIP_KEEP_PALM_STABLE = 5;
        int PV_TIP_KEEP_PALM_DIRECTION = 6;
        int PV_TIP_MOVE_PALM_DOWN = 7;
        int PV_TIP_MOVE_PALM_UP = 8;
        int PV_TIP_MOVE_PALM_LEFT = 9;
        int PV_TIP_MOVE_PALM_RIGHT = 10;
        int PV_TIP_CAP_SUCCESS = 20;
        int PV_TIP_ENROLL_FINISH = 100;
    }

    interface FeatureConstants {
        int XR_VEIN_FEATURE_INFO_SIZE = 1036;
        float XR_VEIN_THRESH = 0.95f;
    }

    // Version and Initialization
    int XR_Vein_GetVersion(byte[] pVersionBuf, IntByReference pBufLen);
    int XR_Vein_Init(PointerByReference ppAlgHandle);
    int XR_Vein_DeInit(Pointer pDevHandle);

    // Licensing and activation
    int XR_Vein_GetLicCode(Pointer pDevHandle, byte[] pCodeBuf, IntByReference pLen);
    int XR_Vein_ActivateVeinSDK(Pointer pDevHandle, byte[] pLicBuf, int len);

    // Enrollment
    int XR_Vein_InitEnrollEnv(Pointer pDevHandle);
    int XR_Vein_TryEnroll(Pointer pDevHandle, byte[] pImgBuf, int imgRows, int imgCols,
                          int livenessFlag, IntByReference pEnrollStep, IntByReference pEnrollTip,
                          sPalmInfo pPalmInfo, byte[] pHighBright);
    // FinishEnroll with byte[] buffers (matches demo usage)
    int XR_Vein_FinishEnroll(Pointer pDevHandle, byte[] pRoiImgBuf, IntByReference pRoiImgBufLen,
                             byte[] pRegFeatBuf, IntByReference pBufLen);
    // FinishEnroll with Pointer buffers (alternative overload via JNA)
    int XR_Vein_FinishEnroll(Pointer pDevHandle, Pointer pRoiImgBuf, IntByReference pRoiImgBufLen,
                             Pointer pRegFeatBuf, IntByReference pBufLen);

    // Feature capture and matching
    int XR_Vein_GrabFeatureFromFullImg(Pointer pDevHandle, Pointer pImgBuf, int imgRows, int imgCols,
                                       int livenessFlag, Pointer pFeatBuf, IntByReference pBufLen,
                                       IntByReference pCapTip, sPalmInfo pPalmInfo, Pointer pHighBright);
    int XR_Vein_GrabFeatureFromEnrollRoiImg(Pointer pDevHandle, byte[] pImgBuf, int imgRows,
                                            int imgCols, byte[] pFeatBuf, IntByReference pBufLen);
    int XR_Vein_CheckFeat(byte[] pFeatBuf, int bufLen);
    int XR_Vein_CalcFeatureDist(byte[] pFeatBuf1, int bufLen1, byte[] pFeatBuf2, int bufLen2,
                                FloatByReference pDist);
    int XR_Vein_CalcFeatureDistByFloat(float[] pFeatBuf1, int bufLen1, float[] pFeatBuf2, int bufLen2,
                                       FloatByReference pDist);

    // Memory database/matching functions (extracted from server)
    int XR_Palm_Data_Init(PointerByReference dbHandle, int maxUsers);
    int XR_Palm_Data_DeInit(Pointer dbHandle);
    int XR_Palm_Data_CvtFloatFeatToInt16Feat(float[] floatFeat, int floatFeatLen, byte[] int16Feat, int int16FeatLen);
    int XR_Palm_Data_CvtWinFeatToInt16Feat(byte[] winFeat, int winFeatLen, byte[] int16Feat, int int16FeatLen);
    int XR_Palm_Data_AddUser(Pointer dbHandle, int userId, byte[] int16Feat, int int16FeatLen);
    int XR_Palm_Data_DelUser(Pointer dbHandle, int userId);
    int XR_Palm_Data_ClearUser(Pointer dbHandle);
    int XR_Palm_Data_GetUserNum(Pointer dbHandle, int maxUsers);
    int XR_Palm_Data_QueryUser(Pointer dbHandle, int userId, byte[] outFeat, int outFeatLen);
    int XR_Palm_Data_GetUserList(Pointer dbHandle, int[] userIds, int arraySize, int[] actualSize);
    int XR_Palm_CheckFeat(byte[] feat, int len);
    int XR_Palm_Identity(Pointer dbHandle, byte[] int16Feat, IntByReference resVal, IntByReference userIdRef, FloatByReference scoreRef);
    int XR_Palm_Verify(byte[] int16Feat1, byte[] int16Feat2, int len, FloatByReference scoreRef);
}
