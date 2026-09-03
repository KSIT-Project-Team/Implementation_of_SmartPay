package org.example.smartpay.service;

import org.example.smartpay.model.User;
import org.example.smartpay.repository.UserRepository;
import org.example.smartpay.sdk.VeinProcessor;
import org.example.smartpay.sdk.XRCommonVeinAlgAPI;
import org.example.smartpay.security.AESEncryption;

import com.sun.jna.ptr.FloatByReference;
import java.sql.SQLException;
import java.util.Base64;
import java.util.List;

public class PalmVeinService {
    private final UserRepository userRepository;
    private final org.example.smartpay.repository.SettingRepository settingRepository;
    private VeinProcessor veinProcessor;
    private boolean isSdkInitialized = false;
    private final java.util.Map<Integer, byte[]> templateCache = new java.util.concurrent.ConcurrentHashMap<>();

    public PalmVeinService(UserRepository userRepository, org.example.smartpay.repository.SettingRepository settingRepository) {
        this.userRepository = userRepository;
        this.settingRepository = settingRepository;
    }

    public synchronized boolean initializeSDK() {
        if (isSdkInitialized) {
            return true;
        }

        try {
            System.out.println("Initializing Palm Vein SDK and activating licensing...");
            // Lazy-init VeinProcessor on the SAME thread as init() to avoid native DLL thread-local issues
            if (veinProcessor == null) {
                veinProcessor = VeinProcessor.getInstance();
            }
            boolean result = veinProcessor.init();
            if (!result) {
                System.err.println("Palm Vein SDK initialization returned false.");
                return false;
            }

            isSdkInitialized = true;
            System.out.println("Palm Vein SDK initialized successfully. Templates are stored in MySQL only.");
            
            // Preload templates into memory cache asynchronously to prevent UI freeze during first scan
            preloadTemplatesAsync();
            
            return true;
        } catch (Exception e) {
            System.err.println("Fatal error initializing Palm Vein SDK: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    private void preloadTemplatesAsync() {
        new Thread(() -> {
            try {
                System.out.println("Starting asynchronous template cache preload...");
                List<User> users = userRepository.findAll();
                int loaded = 0;
                for (User user : users) {
                    if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) continue;
                    
                    String decryptedTemplate = AESEncryption.decrypt(user.getEncryptedVeinTemplate());
                    if (decryptedTemplate == null || decryptedTemplate.isEmpty()) continue;

                    try {
                        byte[] storedWinFeat = Base64.getDecoder().decode(decryptedTemplate);
                        templateCache.put(user.getId(), storedWinFeat);
                        loaded++;
                    } catch (IllegalArgumentException e) {
                        // Skip corrupted templates
                    }
                }
                System.out.println("Template cache preloaded successfully with " + loaded + " active users.");
            } catch (Exception e) {
                System.err.println("Error preloading template cache: " + e.getMessage());
            }
        }, "Template-Preloader-Thread").start();
    }

    // Enroll a new customer — ALL data stored in MySQL only (no native in-memory DB)
    public User enrollUser(String fullName, String mobileNumber, String upiId, String rawTemplateBase64) throws Exception {
        // 1. Encrypt raw template using AES-256
        String encryptedTemplate = AESEncryption.encrypt(rawTemplateBase64);
        if (encryptedTemplate == null) {
            throw new Exception("Biometric template encryption failed");
        }

        // 2. Save user details to DB only
        User user = new User(fullName, mobileNumber, upiId, encryptedTemplate, 0.00, "ACTIVE");
        user = userRepository.save(user);

        System.out.println("User enrolled and template stored exclusively in MySQL: " + user.getId());

        // Cache the template for fast verification
        try {
            byte[] storedWinFeat = Base64.getDecoder().decode(rawTemplateBase64);
            templateCache.put(user.getId(), storedWinFeat);
        } catch (Exception e) {
            System.err.println("Failed to cache newly enrolled template: " + e.getMessage());
        }

        return user;
    }

    // Verify/Identify user via DB + 1:1 Palm Vein Matching (no native in-memory DB)
    public User verifyUser(String liveTemplateBase64) throws Exception {
        byte[] liveWinFeat = Base64.getDecoder().decode(liveTemplateBase64);

        List<User> users = userRepository.findAll();
        User bestMatch = null;
        float bestDist = 100.0f;

        for (User user : users) {
            if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) continue;

            byte[] storedWinFeat = templateCache.get(user.getId());
            
            if (storedWinFeat == null) {
                String decryptedTemplate = AESEncryption.decrypt(user.getEncryptedVeinTemplate());
                if (decryptedTemplate == null || decryptedTemplate.isEmpty()) continue;

                try {
                    storedWinFeat = Base64.getDecoder().decode(decryptedTemplate);
                } catch (IllegalArgumentException e) {
                    continue;
                }
                
                templateCache.put(user.getId(), storedWinFeat);
            }

            FloatByReference distRef = new FloatByReference(0.0f);
            int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_CalcFeatureDist(liveWinFeat, liveWinFeat.length, storedWinFeat, storedWinFeat.length, distRef);
            if (ret == 0) {
                float dist = distRef.getValue();
                System.out.println("User " + user.getId() + " (" + user.getFullName() + ") distance: " + dist);
                if (dist < bestDist) {
                    bestDist = dist;
                    bestMatch = user;
                }
            }
        }

        // Read threshold from DB settings so it can be tuned without recompiling.
        // Default: 0.45 (lower = stricter, higher = more lenient). Range: 0.30 - 0.60
        float threshold;
        try {
            String val = settingRepository.getByKey("biometric_threshold", "0.45");
            threshold = Float.parseFloat(val);
        } catch (Exception e) {
            threshold = 0.45f;
        }
        System.out.println("Using biometric matching threshold: " + threshold);
        System.out.println("Best distance found: " + bestDist + " (match if <= " + threshold + ")");

        if (bestMatch != null && bestDist <= threshold) {
            System.out.println("Best match: User " + bestMatch.getId() + " with distance " + bestDist);
            return bestMatch;
        }
        return null;
    }

    public void deleteUser(int userId) throws SQLException {
        userRepository.deleteUserAndTransactions(userId);
        templateCache.remove(userId);
    }

    // Perform 1:1 template matching distance (Windows features)
    public float matchTemplates(String template1Base64, String template2Base64) {
        try {
            byte[] bytes1 = Base64.getDecoder().decode(template1Base64);
            byte[] bytes2 = Base64.getDecoder().decode(template2Base64);

            FloatByReference distRef = new FloatByReference(0.0f);
            int ret = XRCommonVeinAlgAPI.INSTANCE.XR_Vein_CalcFeatureDist(bytes1, bytes1.length, bytes2, bytes2.length, distRef);
            if (ret == 0) {
                return distRef.getValue();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0.0f;
    }

    public boolean isSdkInitialized() {
        return isSdkInitialized;
    }
}
