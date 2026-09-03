package org.example.smartpay;

import org.example.smartpay.model.User;
import org.example.smartpay.repository.UserRepository;
import org.example.smartpay.sdk.VeinProcessor;
import org.example.smartpay.sdk.XRCommonVeinAlgAPI;
import org.example.smartpay.security.AESEncryption;

import com.sun.jna.ptr.FloatByReference;
import java.util.Base64;
import java.util.List;

public class TestMatching {
    public static void main(String[] args) throws Exception {
        VeinProcessor veinProcessor = VeinProcessor.getInstance();
        boolean initRes = veinProcessor.init();
        if (!initRes) {
            System.err.println("Failed to init VeinProcessor");
            return;
        }

        UserRepository userRepository = new UserRepository();
        List<User> users = userRepository.findAll();
        System.out.println("Total users: " + users.size());

        for (int i = 0; i < users.size(); i++) {
            User u1 = users.get(i);
            String dec1 = AESEncryption.decrypt(u1.getEncryptedVeinTemplate());
            if (dec1 == null || dec1.isEmpty()) continue;
            byte[] win1 = Base64.getDecoder().decode(dec1);
            byte[] int1 = veinProcessor.convertWindowsFeatureToInt16(win1);

            for (int j = i; j < users.size(); j++) {
                User u2 = users.get(j);
                String dec2 = AESEncryption.decrypt(u2.getEncryptedVeinTemplate());
                if (dec2 == null || dec2.isEmpty()) continue;
                byte[] win2 = Base64.getDecoder().decode(dec2);
                byte[] int2 = veinProcessor.convertWindowsFeatureToInt16(win2);

                // Test XR_Palm_Verify
                FloatByReference scoreRef = new FloatByReference(0.0f);
                int retVerify = XRCommonVeinAlgAPI.INSTANCE.XR_Palm_Verify(int1, int2, 2096, scoreRef);

                // Test XR_Vein_CalcFeatureDist
                FloatByReference distRef = new FloatByReference(0.0f);
                int retDist = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_CalcFeatureDist(win1, win1.length, win2, win2.length, distRef);

                System.out.printf("Compare %s (ID %d) vs %s (ID %d):\n", u1.getFullName(), u1.getId(), u2.getFullName(), u2.getId());
                System.out.printf("  XR_Palm_Verify: ret=%d, score=%f\n", retVerify, scoreRef.getValue());
                System.out.printf("  XR_Vein_CalcFeatureDist: ret=%d, dist=%f\n", retDist, distRef.getValue());
                System.out.println();
            }
        }
    }
}
