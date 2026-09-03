package org.example;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;

import java.util.Arrays;
import java.util.List;


//定义 SDK 返回码常量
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

    // 设备错误
    int PV_ERR_DEV_NOT_OPEN = -20;
    int PV_ERR_DEV_BAD_IMG = -21;
    int PV_ERR_DEV_TIMEOUT = -22;
    int PV_ERR_DEV_PARAM = -23;
    int PV_ERR_DEV_UNKNOWN = -24;
    int PV_ERR_NOT_SAME_FINGER = -25;
    int PV_ERR_FEAT_DUP = -26;

    // 算法错误
    int PV_ERR_LOAD_ALGO_LIB = -30;
    int PV_ERR_EXTRACT_FEAT = -31;
    int PV_ERR_QUALITY_LOW_LIGHT = -32;
    int PV_ERR_QUALITY_HIGH_LIGHT = -33;
    int PV_ERR_QUALITY_BAD_TEXTURE = -34;
    int PV_ERR_QUALITY_BAD_IMG = -35;
    int PV_ERR_QUALITY_LIVENESS = -36;
    int PV_ERR_QUALITY_PALM_MOVE = -37;
    int PV_ERR_LOW_QUALITY = -38;

    // USB 错误
    int PV_ERR_USB_INIT = -40;
    int PV_ERR_USB_PERMISION = -41;
    int PV_ERR_USB_TIMEOUT = -42;
    int PV_ERR_USB_BROKEN_PKT = -43;
    int PV_ERR_USB_TRANSFER = -44;
    int PV_ERR_OPEN_DEV = -45;
    int PV_ERR_USB_UNKNOWN = -48;

    // 数据库错误
    int PV_ERR_NO_USER_ID = -60;
    int PV_ERR_USER_ID_DUP = -61;
    int PV_ERR_USER_DB_FULL = -62;
    int PV_ERR_USER_FEAT_DUP = -63;
    int PV_ERR_FILE_NOT_FOUND = -65;

    // 网络错误
    int PV_ERR_RUN_NET = -70;

    // 文件错误
    int PV_ERR_OPEN_FILE = -81;

    // 授权错误
    int PV_ERR_LIC = -1000;

}

// 注册提示常量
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

// 特征比对常量
interface FeatureConstants {
    int XR_VEIN_FEATURE_INFO_SIZE = 1036;
    float XR_VEIN_THRESH = 0.95f;
}


//定义 JNA 接口
public interface XRCommonVeinAlgAPI extends Library {

    //加载 dll文件
    XRCommonVeinAlgAPI INSTANCE = Native.load("XRCommonVeinAlgAPI", XRCommonVeinAlgAPI.class);


    /**
     * 获取SDK的版本号
     * @param pVersionBuf 版本号缓冲区，最少64字节
     * @param pBufLen 缓冲区长度，最少64字节，成功返回字符串长度
     * @return 成功返回PV_OK，失败返回错误码
     * 示例：“xr_common_vein_v2.0.0"
     */
    int XR_Vein_GetVersion(byte[] pVersionBuf, IntByReference pBufLen);

    /**
     * 初始化SDK
     * @param ppAlgHandle SDK的句柄指针
     * @return 成功返回PV_OK，失败返回错误码
     */
    int XR_Vein_Init(PointerByReference ppAlgHandle);


    /**
     * 释放 SDK 句柄
     * @param pDevHandle SDK的句柄
     * @return 成功返回PV_OK，失败返回错误码
     */
    int XR_Vein_DeInit(Pointer pDevHandle);

    /**
     * 获取当前鉴权码
     * @param pDevHandle SDK的句柄
     * @param pCodeBuf 鉴权码缓冲区，不少于16个字节
     * @param pLen 输入为鉴权码缓冲区长度，输出为鉴权码实际长度
     * @return 成功返回PV_OK，失败返回错误码
     */
    int XR_Vein_GetLicCode(Pointer pDevHandle, byte[] pCodeBuf, IntByReference pLen);


    /**
     * 使用 Licence 激活当前 SDK
     * @param pDevHandle SDK的句柄
     * @param pLicBuf 激活码缓冲区
     * @param len 激活码长度
     * @return 成功返回PV_OK，失败返回错误码
     */
    int XR_Vein_ActivateVeinSDK(Pointer pDevHandle, byte[] pLicBuf, int len);


    /**
     * 初始化注册器
     * @param pDevHandle SDK的句柄
     * @return 成功返回PV_OK，失败返回错误码
     */
    int XR_Vein_InitEnrollEnv(Pointer pDevHandle);


    /**
     * 录入掌静脉图像
     * @param pDevHandle SDK的句柄
     * @param pImgBuf 掌静脉灰度图片
     * @param imgRows 输入图像的高度
     * @param imgCols 输入图像的宽度
     * @param livenessFlag 活体判断标志位，0：不进行活体判断，1：检测带活体判断
     * @param pEnrollStep 注册进度指针，数值为0-5
     * @param pEnrollTip 注册提示
     * @param pPalmInfo 掌检测信息，status非0表示检测成功
     * @param pHighBright 图像高亮区域（80x80）平均亮度信息
     * @return 成功返回PV_OK，失败返回错误码
     */
    int XR_Vein_TryEnroll(Pointer pDevHandle, byte[] pImgBuf, int imgRows, int imgCols,
                          int livenessFlag, IntByReference pEnrollStep, IntByReference pEnrollTip,
                          sPalmInfo pPalmInfo, byte[] pHighBright);


    /**
     * 获取最终掌静脉特征
     * @param pDevHandle SDK的句柄
     * @param pRoiImgBuf ROI图像缓冲区,可以通过此图像进行特征值提取，进而获取到注册特征值,为NULL则不返回图像
     * @param pRoiImgBufLen ROI图像缓冲区长度，默认大小为160x160
     * @param pRegFeatBuf 注册特征缓冲区
     * @param pBufLen 特征缓冲区的长度，不小于1KB,成功返回特征值实际长度
     * @return 成功返回PV_OK，失败返回错误码
     */
    int XR_Vein_FinishEnroll(Pointer pDevHandle, byte[] pRoiImgBuf, IntByReference pRoiImgBufLen,
                             byte[] pRegFeatBuf, IntByReference pBufLen);


    /**
     * 从原始图像检测并提取的掌静脉特征，仅用于识别，不建议用于注册
     * @param pDevHandle SDK的句柄
     * @param pImgBuf 掌静脉灰度图片
     * @param imgRows 输入图像的高度
     * @param imgCols 输入图像的宽度
     * @param livenessFlag 活体判断标志位，0：不进行活体判断，1：检测带活体判断
     * @param pFeatBuf 特征缓冲区
     * @param pBufLen 特征缓冲区的长度，不小于4KB,成功返回特征值实际长度
     * @param pCapTip 识别提示
     * @param pPalmInfo 手掌检测信息，status非0表示检测成功
     * @param pHighBright 像高亮区域（80x80）平均亮度信息
     * @return 成功返回PV_OK，失败返回错误码
     */
    int XR_Vein_GrabFeatureFromFullImg(Pointer pDevHandle, byte[] pImgBuf, int imgRows, int imgCols,
                                       int livenessFlag, byte[] pFeatBuf, IntByReference pBufLen,
                                       IntByReference pCapTip, sPalmInfo pPalmInfo, byte[] pHighBright);

    /**
     * 从注册图像提取注册特征值； 一般用于远程同步；
     * @param pDevHandle SDK的句柄
     * @param pImgBuf 输入掌静脉ROI图像，灰度图，数据必须来源于XR_Vein_FinishEnroll的pRoiImgBuf
     * @param imgRows 输入图像的高度
     * @param imgCols 输入图像的宽度
     * @param pFeatBuf 注册特征缓冲区
     * @param pBufLen 特征缓冲区的长度，不小于4KB,成功返回特征值实际长度(1036字节)
     * @return 成功返回PV_OK，失败返回错误码
     */
    int XR_Vein_GrabFeatureFromEnrollRoiImg(Pointer pDevHandle, byte[] pImgBuf, int imgRows,
                                            int imgCols, byte[] pFeatBuf, IntByReference pBufLen);


    /**
     * 校验掌静脉特征的合法性
     * @param pFeatBuf
     * @param bufLen
     * @return 成功返回PV_OK，失败返回错误码
     */
    int XR_Vein_CheckFeat(byte[] pFeatBuf, int bufLen);


    /**
     * 比对掌静脉特征之间距离
     * @param pFeatBuf1 掌静脉特征缓冲区1
     * @param bufLen1 掌静脉特征缓冲区1长度
     * @param pFeatBuf2 掌静脉特征缓冲区2
     * @param bufLen2 掌静脉特征缓冲区2长度
     * @param pDist 掌静脉特征比较距离，阈值在0.9-1.0之间,建议阈值0.95f;
     * @return 成功返回PV_OK，失败返回错误码
     */
    int XR_Vein_CalcFeatureDist(byte[] pFeatBuf1, int bufLen1, byte[] pFeatBuf2, int bufLen2,
                                float[] pDist);
}
