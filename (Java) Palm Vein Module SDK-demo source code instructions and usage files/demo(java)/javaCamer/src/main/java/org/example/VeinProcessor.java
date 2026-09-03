package org.example;

import com.sun.jna.Pointer;
import com.sun.jna.ptr.ByteByReference;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;
import com.sun.jna.ptr.ShortByReference;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.util.Arrays;


public class VeinProcessor {

    //用来判断是否需要拍照
    private boolean isCameraFlag = false;
    //异步拍照的时候，通过这个变量传递图片路径
    private String cameraName = "";

    private Pointer algHandle;
    private static final int XR_VEIN_FEATURE_INFO_SIZE = 512; // 根据实际SDK调整


    private static final int FEATURE_SIZE = 512; // 特征值长度

    private boolean isOk;
    private byte[] chipSendBuf;
    private byte[] chipRecvBuf;
    private boolean openFlag;

    private Pointer[] devList; // 设备列表
    // 全局变量：存储当前设备句柄
    private  Pointer currentDeviceHandle = null;

    private SonixCamera.scDevice[] camerasList;

    //构造函数，初始化数组
    public VeinProcessor() {
        //初始化摄像头
        isOk = SonixCamera.INSTANCE.SonixCam_Init();
        //TODO
        //openFlag = false;
        openFlag = true;

        chipSendBuf = new byte[FEATURE_SIZE];
        chipRecvBuf = new byte[FEATURE_SIZE];
    }

    public SonixCamera.scDevice[] getCamerasList() {
        return camerasList;
    }

    public boolean getIsCameraFlag() {
        return this.isCameraFlag;
        //return true;
    }

    public void setIsCameraFlag(boolean isCameraFlag) {
        this.isCameraFlag = isCameraFlag;
    }

    public void setCameraName(String cameraName) {
        this.cameraName = cameraName;
    }

    // 初始化算法引擎
    public boolean init() throws VeinException, UnsupportedEncodingException {
        PointerByReference pAlgHandle = new PointerByReference();
        int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_Init(pAlgHandle);
        checkError(ret, "初始化失败");
        algHandle = pAlgHandle.getValue();

        //打开摄像头


        // 获取授权码
        byte[] licData = new byte[112];
        IntByReference licLen = new IntByReference(112);
        ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_GetLicCode(algHandle, licData, licLen);
        checkError(ret, "获取授权码失败");


        //通过授权码获取激活码
        //输出数据
        byte[] dstData1= new byte[16 + 1];
        //ShortByReference outLen = new ShortByReference((short) dstData1.length);
        int[] outLen = new int[16];
        outLen[0] = 16;

        //打开设备
        OpenDevice();


        int decryptRet = XR_BSP_Chip_SM2Decrypt(licData, licLen.getValue(), dstData1, outLen);

        String activationCode = "";
        if (decryptRet == VeinReturnCode.PV_OK) {
            activationCode = new String(dstData1, "UTF-8");

            System.out.println("dstData1: " + activationCode);

            String subStr = activationCode.substring(0, 16);
            System.out.println("subStr: " + subStr);
            activationCode = activationCode.substring(0,16);
        }
        // TODO: 这里应调用HSC芯片解密逻辑
        //String activationCode = version2; // 示例激活码

        // SDK激活
        ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_ActivateVeinSDK(
                algHandle, activationCode.getBytes(), activationCode.length());
        checkError(ret, "激活SDK失败");
        System.out.println("激活SDK成功");

        return true;
    }


    // 注册流程
    public byte[] enrollProcessBat(String[] imagePaths) throws IOException {
        XRCommonVeinAlgAPI.INSTANCE.XR_Vein_InitEnrollEnv(algHandle);

        byte[] featBuf = new byte[XR_VEIN_FEATURE_INFO_SIZE];
        IntByReference enrollStep = new IntByReference(0);

        for (String imgPath : imagePaths) {
            BufferedImage img = ImageIO.read(new File(imgPath));
            byte[] grayImg = convertToGray(img);

            sPalmInfo palmInfo = new sPalmInfo();
            byte[] highBright = new byte[112];
            IntByReference capTip = new IntByReference();

            int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_TryEnroll(
                    algHandle, grayImg, img.getHeight(), img.getWidth(),
                    1, enrollStep, capTip, palmInfo, highBright);

            handleCapResult(ret, capTip.getValue());

            if (ret ==0 && enrollStep.getValue() == 3) {
                break;
            }
        }

        // 完成注册
        //byte[] roiImg = new byte[160*160];
        //IntByReference roiLen = new IntByReference(160*160);
        //IntByReference featLen = new IntByReference(XR_VEIN_FEATURE_INFO_SIZE);
        //
        //int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_FinishEnroll(
        //        algHandle, roiImg, roiLen, featBuf, featLen);

        // 准备 roi_img_buf 参数
        int roiImgWidth = 160;
        int roiImgHeight = 160;
        int roiImgBufSize = roiImgWidth * roiImgHeight;
        byte[] roiImgBuf = new byte[roiImgBufSize];

        // 准备 roi_len 参数
        IntByReference roiLen = new IntByReference(roiImgBufSize);

        // 准备 feat_len 参数
        int featLen = FeatureConstants.XR_VEIN_FEATURE_INFO_SIZE;
        IntByReference featLenRef = new IntByReference(featLen);

        // 准备 feat_buf 参数
        //byte[] featBuf2 = new byte[featLen];

        // 调用方法
        int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_FinishEnroll(algHandle, roiImgBuf, roiLen, featBuf, featLenRef);

        if (ret != 0 ) {
            return null;
        }

        //把特征值保存到本地
        try (FileOutputStream fos = new FileOutputStream("reg_img.bin")) {
            int actualRoiLen = roiLen.getValue();
            fos.write(roiImgBuf, 0, actualRoiLen);
            System.out.println("注册成功success");
        } catch (IOException e) {
            e.printStackTrace();
        }
        return featBuf;
    }


    public byte[] enrollProcess() throws IOException {
        XRCommonVeinAlgAPI.INSTANCE.XR_Vein_InitEnrollEnv(algHandle);

        byte[] featBuf = new byte[XR_VEIN_FEATURE_INFO_SIZE];
        IntByReference enrollStep = new IntByReference(0);

        int i = 0;
        while (i <= 50) {
            if (i >= 50) {
                break;
            }

            if (!CameraState.isCameraFlag()) {
                i++;

                System.out.println(CameraState.getCameraName());
                BufferedImage img = ImageIO.read(new File("captured_images/"+CameraState.getCameraName()));
                byte[] grayImg = convertToGray(img);

                sPalmInfo palmInfo = new sPalmInfo();
                byte[] highBright = new byte[112];
                IntByReference capTip = new IntByReference();

                int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_TryEnroll(
                        algHandle, grayImg, img.getHeight(), img.getWidth(),
                        1, enrollStep, capTip, palmInfo, highBright);

                handleCapResult(ret, capTip.getValue());

                if (ret ==0 && enrollStep.getValue() == 3) {
                    break;
                }
                CameraState.setCameraFlag(true);
                //isCameraFlag = true;
            }
        }

        // 完成注册
        // 准备 roi_img_buf 参数
        int roiImgWidth = 160;
        int roiImgHeight = 160;
        int roiImgBufSize = roiImgWidth * roiImgHeight;
        byte[] roiImgBuf = new byte[roiImgBufSize];

        // 准备 roi_len 参数
        IntByReference roiLen = new IntByReference(roiImgBufSize);

        // 准备 feat_len 参数
        int featLen = FeatureConstants.XR_VEIN_FEATURE_INFO_SIZE;
        IntByReference featLenRef = new IntByReference(featLen);

        // 准备 feat_buf 参数
        //byte[] featBuf2 = new byte[featLen];

        // 调用方法
        int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_FinishEnroll(algHandle, roiImgBuf, roiLen, featBuf, featLenRef);

        if (ret != 0 ) {
            return null;
        }

        //把特征值保存到本地
        try (FileOutputStream fos = new FileOutputStream("reg_img.bin")) {
            int actualRoiLen = roiLen.getValue();
            fos.write(roiImgBuf, 0, actualRoiLen);
            System.out.println("注册成功success");
        } catch (IOException e) {
            e.printStackTrace();
        }
        return featBuf;
    }

    // 识别流程
    //public float recognize(byte[] regFeat, String testImagePath) throws IOException {
    //    BufferedImage img = ImageIO.read(new File(testImagePath));
    //    byte[] grayImg = convertToGray(img);
    //
    //    byte[] testFeat = new byte[XR_VEIN_FEATURE_INFO_SIZE];
    //    IntByReference featLen = new IntByReference(XR_VEIN_FEATURE_INFO_SIZE);
    //    IntByReference capTip = new IntByReference();
    //    TDXVeinAlg.PalmInfo palmInfo = new TDXVeinAlg.PalmInfo();
    //    ByteByReference highBright = new ByteByReference();
    //
    //    int ret = TDXVeinAlg.INSTANCE.TDX_Vein_GrabFeatureFromFullImg(
    //            algHandle, grayImg, img.getHeight(), img.getWidth(),
    //            0, testFeat, featLen, capTip, palmInfo, highBright);
    //
    //    if (ret != 0) return -1;
    //
    //    FloatByReference score = new FloatByReference();
    //    TDXVeinAlg.INSTANCE.TDX_Vein_CalcFeatureDist(
    //            regFeat, XR_VEIN_FEATURE_INFO_SIZE,
    //            testFeat, XR_VEIN_FEATURE_INFO_SIZE, score);
    //
    //    return score.getValue();
    //}

    // 图像转灰度
    private byte[] convertToGray(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        byte[] gray = new byte[w*h];

        for (int y=0; y<h; y++) {
            for (int x=0; x<w; x++) {
                int rgb = img.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                gray[y*w + x] = (byte)(0.299*r + 0.587*g + 0.114*b);
            }
        }
        return gray;
    }

    // 处理采集提示
    private void handleCapResult(int ret, int tipCode) {
        switch (tipCode) {
            case EnrollTip.PV_TIP_INPUT_PALM: System.out.println("请放入手掌"); break;
            case EnrollTip.PV_TIP_MOVE_FARAWAY: System.out.println("请将手掌远离一些\n"); break;
            case EnrollTip.PV_TIP_MOVE_CLOSER: System.out.println("请将手掌靠近一些\n"); break;
            case EnrollTip.PV_TIP_INVALID_BRIGHT: System.out.println("亮度异常\n"); break;
            case EnrollTip.PV_TIP_KEEP_PALM_STABLE: System.out.println("请保持手掌姿势稳定\n"); break;
            case EnrollTip.PV_TIP_KEEP_PALM_DIRECTION: System.out.println("请保持正确的手掌朝向\n"); break;
            case EnrollTip.PV_TIP_MOVE_PALM_DOWN: System.out.println("请将手掌靠下一些\n"); break;
            case EnrollTip.PV_TIP_MOVE_PALM_UP: System.out.println("请将手掌靠上一些\n"); break;
            case EnrollTip.PV_TIP_MOVE_PALM_LEFT: System.out.println("请将手掌靠左一些\n"); break;
            case EnrollTip.PV_TIP_MOVE_PALM_RIGHT: System.out.println("请将手掌靠右一些\n"); break;
            case EnrollTip.PV_TIP_CAP_SUCCESS: System.out.println("采集成功\n"); break;
            case EnrollTip.PV_TIP_ENROLL_FINISH: System.out.println("注册成功\n"); break;
            // ...其他提示处理
            default: System.out.println("未知提示码: "+tipCode);
        }
    }

    //打开摄像头
    //public int openDevice() {
    //    if (!isOk) {
    //        return VeinReturnCode.PV_ERR_USB_INIT;
    //    }
    //
    //    int de
    //}


    //打开摄像头
    public int OpenDevice() {
        if (!isOk) {
            return VeinReturnCode.PV_ERR_USB_INIT;
        }

        // 创建用于接收设备数量的引用
        IntByReference devCount = new IntByReference();

        // 初始化设备列表数组
        //devList = new Pointer[1]; // 最大设备数量

        // 声明并初始化数组（例如，最多支持10个设备）
        //int maxDevices = 10;
        //SonixCamera.scDeviceInfo[] devList = new SonixCamera.scDeviceInfo[maxDevices];
        //
        //// 初始化每个数组元素
        //for (int i = 0; i < maxDevices; i++) {
        //    devList[i] = new SonixCamera.scDeviceInfo();
        //}


        // 创建单个结构体实例
        SonixCamera.scDevice prototype = new SonixCamera.scDevice();

        // 使用toArray方法创建连续内存的数组
        //SonixCamera.scDevice[]
        camerasList = (SonixCamera.scDevice[]) prototype.toArray(10);

        // 枚举设备
        boolean res = SonixCamera.INSTANCE.SonixCam_EnumCameras(devCount, camerasList, 1);

        if (!res) {
            System.out.println("枚举设备失败");
            return VeinReturnCode.PV_ERR_NO_DEVICE;
        }

        if (devCount.getValue() == 0) {
            System.out.println("未找到摄像头设备");
            return VeinReturnCode.PV_ERR_NO_DEVICE;
        } else {
            int count = devCount.getValue();
            System.out.println("找到 " + count + " 个设备");

            // 保存第一个设备的句柄到全局变量
            currentDeviceHandle = camerasList[0].handle;
            System.out.println("已保存第一个设备句柄: " + currentDeviceHandle);

            openFlag = true;
            System.out.println("找到摄像头设备");

            return VeinReturnCode.PV_OK;
        }




    }

    //解密
    public int XR_BSP_Chip_SM2Decrypt(byte[] inBuf, int inLen, byte[] outBuf, int[] outLen) throws VeinException {
        if (inLen < 97 || inLen > 246) {
            return VeinReturnCode.PV_ERR_PARAM;
        }

        if (outLen == null || outLen[0] < 1) {
            return VeinReturnCode.PV_ERR_PARAM;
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





        int ret = send_data(chipSendBuf, inLen + 10);
        if (ret != VeinReturnCode.PV_OK) {
            return ret;
        }

        Sleep(100);

        int pkt_len = outLen[0] + 7;
        ret = recv_data(chipRecvBuf, pkt_len);

        if (ret == VeinReturnCode.PV_OK) {
            System.arraycopy(chipRecvBuf, 3, outBuf, 0, outLen[0]);
        }

        return ret;

    }

    // 替换原代码中的模拟方法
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
            return VeinReturnCode.PV_ERR_USB_INIT;
        }

        if (!openFlag) {
            return VeinReturnCode.PV_ERR_OPEN_DEV;
        }

        boolean res;
        byte[] trig_flag = new byte[1];
        byte len = (byte) (param_len & 0xff);

        Sleep(100);

        //res = SonixCamera.INSTANCE.SonixCam_AsicRegisterRead(camerasList, 0x0B07, trig_flag, 1);
        res = SonixCamera.INSTANCE.SonixCam_AsicRegisterRead(camerasList[0].getPointer(), 0x0B07, trig_flag, 1);
        if (!res) {
            System.out.println("read trig flag failed");
            return VeinReturnCode.PV_ERR_USB_TRANSFER;
        }

        //res = SonixCamera.INSTANCE.SonixCam_AsicRegisterWrite(camerasList, 0xB06, new byte[]{len}, 1);
        res = SonixCamera.INSTANCE.SonixCam_AsicRegisterWrite(camerasList[0].getPointer(), 0xB06, new byte[]{len}, 1);
        if (!res) {
            System.out.printf("write len failed: %b\n", res);
            return VeinReturnCode.PV_ERR_USB_TRANSFER;
        }

        //res = SonixCamera.INSTANCE.SonixCam_AsicRegisterWrite(camerasList, 0xB08, data_buf, len & 0xFF);
        res = SonixCamera.INSTANCE.SonixCam_AsicRegisterWrite(camerasList[0].getPointer(), 0xB08, data_buf, len & 0xFF);
        if (!res) {
            System.out.printf("write data failed: %b\n", res);
            return VeinReturnCode.PV_ERR_USB_TRANSFER;
        }

        trig_flag[0] = 0x00;
        //res = SonixCamera.INSTANCE.SonixCam_AsicRegisterWrite(camerasList, 0xB07, trig_flag, 1);
        res = SonixCamera.INSTANCE.SonixCam_AsicRegisterWrite(camerasList[0].getPointer(), 0xB07, trig_flag, 1);
        if (!res) {
            System.out.printf("write trigger failed: %b\n", res);
            return VeinReturnCode.PV_ERR_USB_TRANSFER;
        }

        Sleep(100);

        return VeinReturnCode.PV_OK;
    }

    private int recv_data(byte[] data_buf, int param_len) {
        if (!isOk) {
            return VeinReturnCode.PV_ERR_USB_INIT;
        }

        if (!openFlag) {
            return VeinReturnCode.PV_ERR_OPEN_DEV;
        }

        boolean res;
        byte[] trig_flag = new byte[1];
        byte len = (byte) (param_len & 0xff);

        Sleep(100);
        //res = SonixCamera.INSTANCE.SonixCam_AsicRegisterRead(camerasList, 0x0B07, trig_flag, 1);
        res = SonixCamera.INSTANCE.SonixCam_AsicRegisterRead(camerasList[0].getPointer(), 0x0B07, trig_flag, 1);
        if (!res) {
            System.out.println("read trig flag failed");
            return VeinReturnCode.PV_ERR_USB_TRANSFER;
        }

        //res = SonixCamera.INSTANCE.SonixCam_AsicRegisterWrite(camerasList, 0xB06, new byte[]{len}, 1);
        res = SonixCamera.INSTANCE.SonixCam_AsicRegisterWrite(camerasList[0].getPointer(), 0xB06, new byte[]{len}, 1);
        if (!res) {
            System.out.printf("read len failed: %b\n", res);
            return VeinReturnCode.PV_ERR_USB_TRANSFER;
        }

        trig_flag[0] = 0x01;
        //res = SonixCamera.INSTANCE.SonixCam_AsicRegisterWrite(camerasList, 0xB07, trig_flag, 1);
        res = SonixCamera.INSTANCE.SonixCam_AsicRegisterWrite(camerasList[0].getPointer(), 0xB07, trig_flag, 1);
        if (!res) {
            System.out.printf("start read failed: %b\n", res);
            return VeinReturnCode.PV_ERR_USB_TRANSFER;
        }

        Sleep(200);

        //res = SonixCamera.INSTANCE.SonixCam_AsicRegisterRead(camerasList, 0xB08, data_buf, len & 0xFF);
        res = SonixCamera.INSTANCE.SonixCam_AsicRegisterRead(camerasList[0].getPointer(), 0xB08, data_buf, len & 0xFF);
        if (!res) {
            System.out.printf("read data failed: %b\n", res);
            return VeinReturnCode.PV_ERR_USB_TRANSFER;
        }

        return VeinReturnCode.PV_OK;
    }

    // 修正后的 Sleep 方法
    private void Sleep(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            // 恢复中断状态
            Thread.currentThread().interrupt();
            // 记录日志或进行其他处理
            System.err.println("Sleep interrupted: " + e.getMessage());
        }
    }


    // 错误处理
    private void checkError(int retCode, String message) throws VeinException {
        if (retCode != VeinReturnCode.PV_OK) {
            throw new VeinException(message + " (错误码: " + retCode + ")");
        }
    }
}


// 自定义异常类
class VeinException extends Exception {
    public VeinException(String message) {
        super(message);
    }
}