package com.larp.debug.auth;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;

public class AuthManager {
    private static final String AUTH_URL = "http://localhost:8080/check?hwid=";
    private static final String KEY_FILE = "larpdebug_key.txt";
    private static final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).build();

    public static void verify() {
        try {
            String hwid = getHWID();
            String key = readKey();
            if (key == null || key.isEmpty() || key.equals("YOUR_KEY_HERE")) {
                Files.writeString(Path.of("larpdebug_key.txt"), "YOUR_KEY_HERE");
                System.err.println("[LarpDebug] No key found. Please enter your key in larpdebug_key.txt");
                System.exit(0);
            }

            HttpRequest request = HttpRequest.newBuilder().uri(URI.create("http://localhost:8080/check?hwid=" + hwid + "&key=" + key)).GET().build();
            HttpResponse<String> response = client.send(request, BodyHandlers.ofString());
            String body = response.body().trim();
            if (!body.equals(hwid)) {
                System.err.println("[LarpDebug] Auth Failed: " + body);
                if (body.equals("WRONG_HWID")) {
                    System.err.println("[LarpDebug] This key is already locked to another HWID!");
                } else if (body.equals("INVALID_KEY")) {
                    System.err.println("[LarpDebug] The key you entered is invalid!");
                }

                System.exit(0);
            }

            System.out.println("[LarpDebug] Authentication successful (Locked to HWID).");
        } catch (Exception var5) {
            System.err.println("[LarpDebug] Failed to connect to auth server: " + var5.getMessage());
            System.exit(0);
        }
    }

    private static String readKey() {
        try {
            Path path = Path.of("larpdebug_key.txt");
            return !Files.exists(path) ? null : Files.readString(path).trim();
        } catch (Exception var1) {
            return null;
        }
    }

    public static String getHWID() {
        try {
            String data = System.getProperty("os.name") + System.getProperty("os.arch") + System.getProperty("user.name");
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();

            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }

            return hex.toString().substring(0, 12);
        } catch (Exception var8) {
            return "UNKNOWN";
        }
    }
}
