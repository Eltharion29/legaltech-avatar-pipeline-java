package example.legaltech;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AvatarPipeline {
    private final InfraiClient client;

    public AvatarPipeline(InfraiClient client) {
        this.client = client;
    }

    public String process(MatterIntake intake, Path image, String userId) throws IOException, InterruptedException {
        String encoded = Base64.getEncoder().encodeToString(Files.readAllBytes(image));
        String uploaded = client.post("/v1/image/upload", "{\"file\":\"" + encoded + "\",\"filename\":\"" + image.getFileName() + "\"}");
        String imageId = value(uploaded, "id");
        String cropped = client.post("/v1/image/smart_crop", "{\"image\":\"" + imageId + "\",\"aspect\":\"1:1\"}");
        String cropId = value(cropped, "id");
        String resized = client.post("/v1/image/resize", "{\"image\":\"" + cropId + "\",\"width\":512,\"height\":512,\"fit\":\"cover\",\"enlarge\":false,\"format\":\"jpeg\",\"store\":true}");
        String finalImage = value(resized, "id");
        String body = "{\"metadata\":{\"avatar\":\"" + finalImage + "\"},\"idempotency_key\":\"avatar-" + intake.matterReference() + "\"}";
        client.patch("/v1/auth/user/update/" + userId, body);
        return userId + " -> " + finalImage;
    }

    public static String value(String envelope, String field) {
        Matcher matcher = Pattern.compile("\\\"" + field + "\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"").matcher(envelope);
        if (!matcher.find()) throw new IllegalStateException("missing " + field + " in response envelope");
        return matcher.group(1);
    }

    public static final class InfraiClient {
        private static final String BASE_URL = "https://api.infrai.cc";
        private final HttpClient http = HttpClient.newHttpClient();
        private final String key;

        public InfraiClient(String key) {
            if (key == null || key.isBlank()) throw new IllegalArgumentException("INFRAI_API_KEY is required");
            this.key = key;
        }

        public String post(String path, String body) throws IOException, InterruptedException { return send("POST", path, body); }
        public String patch(String path, String body) throws IOException, InterruptedException { return send("PATCH", path, body); }

        private String send(String method, String path, String body) throws IOException, InterruptedException {
            for (int attempt = 0; attempt < 4; attempt++) {
                HttpRequest request = HttpRequest.newBuilder(URI.create(BASE_URL + path))
                        .timeout(Duration.ofSeconds(30)).header("Authorization", "Bearer " + key)
                        .header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(body)).build();
                HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
                String envelope = response.body();
                if (envelope.contains("\"ok\":false")) throw new InfraiException(envelope);
                if (response.statusCode() == 429 && attempt < 3) {
                    Thread.sleep(Math.max(250, retryAfter(response) * 1000L));
                    continue;
                }
                if (response.statusCode() >= 500) throw new IOException("remote service response " + response.statusCode());
                return envelope;
            }
            throw new IOException("request retry limit reached");
        }

        private long retryAfter(HttpResponse<String> response) {
            try { return Long.parseLong(response.headers().firstValue("Retry-After").orElse("1")); }
            catch (NumberFormatException ignored) { return 1; }
        }
    }

    public static final class InfraiException extends IOException {
        public InfraiException(String envelope) { super(envelope); }
    }
}
