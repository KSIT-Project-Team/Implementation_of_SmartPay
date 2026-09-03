package org.example;


import com.sun.jna.Library;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;
import com.sun.jna.ptr.ShortByReference;

import java.sql.SQLOutput;
import java.util.Arrays;

public class Main {

    private Pointer algHandle;
    private static final int FEATURE_SIZE = 512; // 特征值长度

    public static void main(String[] args) {
        System.out.println("Hello, World!");

        //SonixCamera.scDevice[] camerasList = new SonixCamera.scDevice[10];

        VeinProcessor processor = new VeinProcessor();

        try {
            // 1. 初始化SDK
            System.out.println("初始化掌静脉算法...");
            if (!processor.init()) {
                System.err.println("初始化失败!");
                return;
            }


            // 2. 注册
            //String[] enrollImages = {
            //        "captured/enroll/21.jpg",
            //        "captured/enroll/21.jpg",
            //        "captured/enroll/21.jpg",
            //        "captured/enroll/21.jpg",
            //        "captured/enroll/21.jpg",
            //        "captured/enroll/21.jpg",
            //        "captured/enroll/21.jpg",
            //        "captured/enroll/21.jpg",
            //        "captured/enroll/21.jpg",
            //        "captured/enroll/21.jpg",
            //
            //        // ...其他注册图片
            //};
            //
            //byte[] regFeature = processor.enrollProcess(enrollImages);
            //if (regFeature == null) {
            //    System.err.println("注册失败!");
            //    return;
            //}


            //打开摄像头抓拍
            SonixCameraManager manager = new SonixCameraManager();
            // 打开第一个摄像头
            if (manager.openCamera(0)) {
                System.out.println("摄像头已打开");

                // 设置抓拍间隔为2秒
                manager.setCaptureInterval(2000);

                // 开始定时抓拍
                manager.startCapture();
                //System.out.println("454867687867");

                byte[] regFeature = processor.enrollProcess();
                if (regFeature == null) {
                    System.err.println("注册失败!");
                    return;
                }



                // 运行30秒
                try {
                    Thread.sleep(50000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }

                // 关闭摄像头
                manager.closeCamera();
                System.out.println("程序已退出");
            } else {
                System.err.println("无法打开摄像头");
            }



            // 3. 识别测试
            //float score = processor.recognize(regFeature, "img/test.jpg");
            //System.out.println("匹配得分: " + score);


        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            //processor.release();
            System.out.println("资源已释放");
        }




        //获取版本信息
        //byte[] versionBuf = new byte[64];
        //IntByReference versionLen = new IntByReference(64);
        //int result = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_GetVersion(versionBuf, versionLen);
        //if (result == VeinReturnCode.PV_OK) {
        //    String version = new String(versionBuf, 0, versionLen.getValue());
        //    System.out.println("SDK version: " + version);
        //} else {
        //    System.out.println("Failed to getVersion. Error code:" + result);
        //    return;
        //}
        //


    }
}





