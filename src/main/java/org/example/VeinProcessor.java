package org.example;

public class VeinProcessor {
    static {
        System.loadLibrary("XRCommonVeinAlgAPI");
    }

    public native int XR_BSP_Chip_SM2Decrypt(byte[] inData, int inLen, byte[] outData, int[] outLen);
}
