import org.example.smartpay.sdk.VeinProcessor;

public class TestCamera {
    public static void main(String[] args) throws Exception {
        VeinProcessor vp = VeinProcessor.getInstance();
        System.out.println("Testing palm vein SDK activation...");
        boolean ok = vp.init();
        System.out.println("Activation result: " + ok);
        System.exit(ok ? 0 : 1);
    }
}
