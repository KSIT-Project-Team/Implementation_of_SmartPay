package org.example.smartpay.sdk;

import com.sun.jna.Structure;

import java.util.Arrays;
import java.util.List;

public class sPalmInfo extends Structure {
    public byte status;       // uint8_t
    public byte palm_bright;  // uint8_t
    public short x;           // uint16_t
    public int y;             // uint32_t
    public short width;       // uint16_t
    public short height;      // uint16_t

    public sPalmInfo() {
        super();
    }

    @Override
    protected List<String> getFieldOrder() {
        return Arrays.asList("status", "palm_bright", "x", "y", "width", "height");
    }
}
