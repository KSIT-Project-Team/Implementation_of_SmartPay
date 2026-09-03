package org.example;

import com.sun.jna.Native;
import com.sun.jna.NativeLibrary;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;

import javax.imageio.ImageIO;
import java.awt.image.*;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static com.sun.jna.Native.*;

// 摄像头管理器，用于封装操作逻辑
public class SonixCameraManager {
    private final SonixCamera api;
    private SonixCamera.scDevice device;
    private WinDef.HWND hWnd;
    private SonixCamera.SampleGrabberCB callback;
    private SonixCamera.SampleGrabberCB2 callback2;
    private boolean isInitialized = false;
    private boolean isOpened = false;
    private ScheduledExecutorService scheduler;
    private int captureInterval = 1000; // 默认1秒
    private String capturePath = "captured_images/";

    private SonixCamera.scDevice[] myCamerasList;

    private AtomicInteger photoCount = new AtomicInteger(0);
    private Pointer callbackPointer; // 存储回调指针

    public SonixCameraManager() {
        this.api = SonixCamera.INSTANCE;
        //this.hWnd = new WinDef.HWND(new NativeLong(0));
        this.hWnd = new WinDef.HWND();
        this.scheduler = Executors.newScheduledThreadPool(1);



        //初始化myCamerasList
        //final VeinProcessor veinProcessor = new VeinProcessor();
        //myCamerasList = veinProcessor.getCamerasList();
    }

    // 初始化摄像头
    public boolean initialize() {
        if (isInitialized) {
            return true;
        }

        if (api.SonixCam_Init()) {
            isInitialized = true;
            return true;
        }



        return false;
    }

    // 打开指定摄像头
    public boolean openCamera(int deviceIndex) {
        if (!isInitialized) {
            if (!initialize()) {
                return false;
            }
        }

        IntByReference deviceCount = new IntByReference();
        PointerByReference deviceList = new PointerByReference();
        //
        //if (!api.SonixCam_GetDeviceList(deviceList, deviceCount)) {
        //    System.err.println("获取设备列表失败");
        //    return false;
        //}

        // 创建用于接收设备数量的引用
        IntByReference devCount = new IntByReference();
        // 创建单个结构体实例
        SonixCamera.scDevice prototype = new SonixCamera.scDevice();

        // 使用toArray方法创建连续内存的数组
        //SonixCamera.scDevice[]
        myCamerasList = (SonixCamera.scDevice[]) prototype.toArray(10);
        // 枚举设备
        boolean res = SonixCamera.INSTANCE.SonixCam_EnumCameras(devCount, myCamerasList, 1);
        SonixCamera.scDeviceInfo deviceInfo = new SonixCamera.scDeviceInfo();
        //打开视频回调方法
        //判断锁是否打开，如果打开，则不执行保存的方法
        callback = (sampleTime, buffer, bufferSize,  ptrClass) -> {
            //System.out.println("33");

            //VeinProcessor veinProcessor = new VeinProcessor();
            boolean isCameraFlag = CameraState.isCameraFlag();

            if (isCameraFlag) {
                try {
                    // 生成唯一文件名
                    String fileName = "snapshot_" + System.currentTimeMillis() + ".jpg";

                    // 创建保存目录（如果不存在）
                    File saveDir = new File("captured_images");
                    if (!saveDir.exists()) {
                        saveDir.mkdirs();
                    }

                    File outputFile = new File(saveDir, fileName);

                    // 保存图像数据到文件
                    try (FileOutputStream fos = new FileOutputStream(outputFile)) {
                        byte[] data = new byte[bufferSize];
                        buffer.read(0, data, 0, bufferSize);

                        // 检查数据格式并处理
                        if (isJpegData(data)) {
                            // 如果直接是JPEG格式，直接保存
                            fos.write(data);
                            System.out.println("图像保存成功: " + outputFile.getAbsolutePath());
                            CameraState.setCameraFlag(false);
                            //设置图片路径
                            CameraState.setCameraName(fileName);
                        } else {
                            // 如果是原始格式，尝试转换为JPEG
                            if (convertToJpeg(data, 1920, 1080, outputFile)) {
                                System.out.println("图像转换并保存成功: " + outputFile.getAbsolutePath());
                                //设置不抓拍图片
                                //veinProcessor.setIsCameraFlag(false);
                                CameraState.setCameraFlag(false);
                                //设置图片路径
                                CameraState.setCameraName(fileName);
                                //veinProcessor.setCameraName(fileName);
                            } else {
                                System.err.println("不支持的图像格式，保存原始数据");
                                fos.write(data);
                            }
                        }

                        //captureSuccess.set(true);
                    }

                    //return 0; // 返回0表示处理成功
                } catch (IOException e) {
                    System.err.println("保存图像失败: " + e.getMessage());
                    e.printStackTrace();
                    //return -1; // 返回非零值表示处理失败
                } finally {
                    //callbackLatch.countDown(); // 释放等待锁
                }
            } else {
                //System.out.println("不抓拍");
            }
            // 这里可以添加帧处理逻辑

        };

        if (api.SonixCam_OpenCamera(myCamerasList[0].getPointer(), hWnd, callback, Pointer.NULL)) {
            isOpened = true;
            return true;
        }

        return false;
    }

    // 检查数据是否是JPEG格式
    private boolean isJpegData(byte[] data) {
        if (data == null || data.length < 2) {
            return false;
        }
        // JPEG文件开头两个字节是0xFF 0xD8
        return (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8;
    }

    // 将原始图像数据转换为JPEG格式
    private boolean convertToJpeg(byte[] data, int width, int height, File outputFile) {
        try {
            // 创建BufferedImage
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_3BYTE_BGR);

            // 将原始数据复制到图像
            WritableRaster raster = image.getRaster();
            DataBufferByte buffer = (DataBufferByte) raster.getDataBuffer();
            byte[] imageData = buffer.getData();
            System.arraycopy(data, 0, imageData, 0, Math.min(data.length, imageData.length));

            // 保存为JPEG文件
            ImageIO.write(image, "JPEG", outputFile);
            return true;
        } catch (Exception e) {
            System.err.println("转换为JPEG失败: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // 开始定时抓拍
    public void startCapture() throws InterruptedException {
        if (!isOpened) {
            System.err.println("摄像头未打开");
            return;
        }

        // 如果已经有任务在运行，先停止
        if (!scheduler.isShutdown()) {
            scheduler.shutdownNow();
            scheduler = Executors.newScheduledThreadPool(1);
        }

        //scheduler.scheduleAtFixedRate(() -> {
        //    try {
        //        System.out.println("执行了哦");
        //        //SonixCamera.SonixCam_SampleGrabberBuffer buffer = new SonixCamera.SonixCam_SampleGrabberBuffer();
        //        //if (api.SonixCam_StillSnapshot(myCamerasList[0].getPointer(), buffer, Pointer.NULL)) {
        //        //    System.out.println(buffer);
        //        //    saveImage(buffer, System.currentTimeMillis() + ".bin");
        //        //}
        //
        //
        //    } catch (Exception e) {
        //        // 捕获所有异常，确保任务不会终止
        //        System.err.println("抓拍过程中出现异常: " + e.getMessage());
        //        e.printStackTrace();
        //    }
        //
        //}, 0, captureInterval, TimeUnit.MILLISECONDS);

        //开始预览，会触发callback 方法回调，就在callback实现图片抓拍
        boolean startPreview = SonixCamera.INSTANCE.SonixCam_StartPreview(myCamerasList[0].getPointer());

        //设置预览的格式为1920 * 1080
        SonixCamera.INSTANCE.SonixCam_SetPreviewFormat(myCamerasList[0].getPointer(), 1, new WinDef.HWND(Pointer.NULL) );

        //开始抓拍
        //VeinProcessor veinProcessor = new VeinProcessor();
        //veinProcessor.setIsCameraFlag(true);
        CameraState.setCameraFlag(true);

        //单次抓拍好像没有成功
        //System.out.println(startPreview);
        //callback2 = ( sampleTime,  buffer,  bufferSize,  ptrClass)-> {
        //        System.out.println("999999");
        //};
        //
        //// 打开摄像头并设置回调
        //boolean success = api.SonixCam_StillSnapshot(myCamerasList[0].getPointer(), callback2, Pointer.NULL);
        //
        //Thread.sleep(5000);
        // 等待回调执行完成（最多5秒）
        //try {
        //    if (!callbackLatch.await(5, TimeUnit.SECONDS)) {
        //        System.err.println("等待回调超时");
        //    }
        //} catch (InterruptedException e) {
        //    Thread.currentThread().interrupt();
        //    System.err.println("等待过程被中断");
        //}
    }





    // 保存图像
    private void saveImage(SonixCamera.SonixCam_SampleGrabberBuffer buffer, String fileName) {
        System.out.println("保存照片");
        try (FileOutputStream fos = new FileOutputStream(capturePath + fileName)) {
            //byte[] data = new byte[buffer.cbBuffer];
            //buffer.pBuffer.read(0, data, 0, buffer.cbBuffer);
            //fos.write(data);
            //System.out.println("图像保存成功: " + fileName + ", 大小: " + data.length + " 字节");
            System.out.println("保存方法");
        } catch (IOException e) {
            System.err.println("保存图像失败: " + e.getMessage());
        }
    }

    // 设置抓拍间隔(毫秒)
    public void setCaptureInterval(int interval) {
        this.captureInterval = interval;
    }

    // 设置保存路径
    public void setCapturePath(String path) {
        this.capturePath = path;
    }

    // 关闭摄像头
    public void closeCamera() {
        if (isOpened) {
            scheduler.shutdown();
            api.SonixCam_CloseCamera(myCamerasList[0].getPointer());
            isOpened = false;
        }

        if (isInitialized) {
            //api.SonixCam_Release();
            api.SonixCam_CloseCamera(myCamerasList[0].getPointer());
            isInitialized = false;
        }
    }

    // 程序结束时调用
    protected void finalize() throws Throwable {
        closeCamera();
        super.finalize();
    }
}
