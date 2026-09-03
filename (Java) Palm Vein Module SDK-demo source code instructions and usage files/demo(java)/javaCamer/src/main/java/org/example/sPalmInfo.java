package org.example;

import com.sun.jna.Structure;

import java.util.Arrays;
import java.util.List;

//定义手掌信息结构体
public class sPalmInfo extends Structure {
    public byte status;       // uint8_t
    public byte palm_bright;  // uint8_t
    public short x;           // uint16_t
    public int y;             // uint32_t
    public short width;       // uint16_t
    public short height;      // uint16_t

    @Override
    protected List<String> getFieldOrder() {
        return Arrays.asList("status", "palm_bright", "x", "y", "width", "height");
    }
}
