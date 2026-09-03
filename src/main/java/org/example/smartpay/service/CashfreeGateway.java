package org.example.smartpay.service;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import okhttp3.*;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class CashfreeGateway {

    private final String appId;
    private final String secretKey;
    private final String baseUrl;
    private static final String API_VERSION = "2023-08-01";

    private final OkHttpClient client;
    private final Gson gson;

    public CashfreeGateway(org.example.smartpay.repository.SettingRepository settingRepository) {
        this.client = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build();
        this.gson = new Gson();

        // Load settings from DB
        this.appId = settingRepository.getByKey("cashfree_app_id", "");
        this.secretKey = settingRepository.getByKey("cashfree_secret_key", "");
        this.baseUrl = settingRepository.getByKey("cashfree_base_url", "https://api.cashfree.com/pg");
    }

    /**
     * Validates that the gateway is fully configured before making any API call.
     * Throws a clear, user-friendly error if credentials are missing.
     */
    private void validateCredentials() {
        if (appId == null || appId.isEmpty() || secretKey == null || secretKey.isEmpty()) {
            throw new IllegalStateException(
                "UPI Payment Gateway is not configured.\n\n" +
                "Please contact your administrator to update the Cashfree\n" +
                "Production API credentials in the Settings table:\n" +
                "  cashfree_app_id\n" +
                "  cashfree_secret_key"
            );
        }
    }

    public static class OrderResponse {
        public String orderId;
        public String paymentSessionId;
    }

    /**
     * Creates an order in Cashfree and returns the order details.
     */
    public OrderResponse createOrder(double amount, String customerName, String customerPhone) throws Exception {
        validateCredentials();
        String orderId = "order_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);

        JsonObject customerDetails = new JsonObject();
        customerDetails.addProperty("customer_id", "cust_" + customerPhone);
        customerDetails.addProperty("customer_phone", customerPhone);
        customerDetails.addProperty("customer_name", customerName);

        JsonObject payload = new JsonObject();
        payload.addProperty("order_amount", amount);
        payload.addProperty("order_currency", "INR");
        payload.addProperty("order_id", orderId);
        payload.add("customer_details", customerDetails);

        RequestBody body = RequestBody.create(payload.toString(), MediaType.parse("application/json; charset=utf-8"));

        Request request = new Request.Builder()
                .url(baseUrl + "/orders")
                .post(body)
                .addHeader("accept", "application/json")
                .addHeader("x-api-version", API_VERSION)
                .addHeader("x-client-id", appId)
                .addHeader("x-client-secret", secretKey)
                .addHeader("content-type", "application/json")
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "Unknown error";
                throw new Exception("Cashfree Order Creation Failed: " + response.code() + " - " + errorBody);
            }
            String responseStr = response.body().string();
            JsonObject resObj = gson.fromJson(responseStr, JsonObject.class);
            
            OrderResponse resp = new OrderResponse();
            resp.orderId = resObj.get("order_id").getAsString();
            resp.paymentSessionId = resObj.get("payment_session_id").getAsString();
            return resp;
        }
    }

    /**
     * Triggers a UPI collect request to the customer's UPI app.
     */
    public void triggerUPICollect(String paymentSessionId, String upiId) throws Exception {
        // In Sandbox mode, Cashfree only accepts the simulated test UPI ID.
        // Real customer UPI IDs are rejected by sandbox to prevent spamming actual users.
        if (baseUrl.contains("sandbox")) {
            System.out.println("[SANDBOX MODE] Overriding UPI ID to testsuccess@gocash");
            upiId = "testsuccess@gocash";
        }

        JsonObject upiObj = new JsonObject();
        upiObj.addProperty("channel", "collect");
        upiObj.addProperty("upi_id", upiId);

        JsonObject paymentMethodObj = new JsonObject();
        paymentMethodObj.add("upi", upiObj);

        JsonObject payload = new JsonObject();
        payload.addProperty("payment_session_id", paymentSessionId);
        payload.add("payment_method", paymentMethodObj);

        RequestBody body = RequestBody.create(payload.toString(), MediaType.parse("application/json; charset=utf-8"));

        Request request = new Request.Builder()
                .url(baseUrl + "/orders/sessions")
                .post(body)
                .addHeader("accept", "application/json")
                .addHeader("x-api-version", API_VERSION)
                .addHeader("x-client-id", appId)
                .addHeader("x-client-secret", secretKey)
                .addHeader("content-type", "application/json")
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errorBody = response.body() != null ? response.body().string() : "Unknown error";
                throw new Exception("UPI Collect Trigger Failed: " + response.code() + " - " + errorBody);
            }
        }
    }

    /**
     * Checks the status of an order.
     * Returns "PAID", "ACTIVE" (pending), or "FAILED".
     */
    public String checkPaymentStatus(String orderId) throws Exception {
        Request request = new Request.Builder()
                .url(baseUrl + "/orders/" + orderId)
                .get()
                .addHeader("accept", "application/json")
                .addHeader("x-api-version", API_VERSION)
                .addHeader("x-client-id", appId)
                .addHeader("x-client-secret", secretKey)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new Exception("Failed to fetch order status: " + response.code());
            }
            String responseStr = response.body().string();
            JsonObject resObj = gson.fromJson(responseStr, JsonObject.class);
            return resObj.get("order_status").getAsString();
        }
    }
}
