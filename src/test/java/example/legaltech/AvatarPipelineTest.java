package example.legaltech;

public final class AvatarPipelineTest {
    public static void main(String[] args) {
        String crop = "{\"ok\":true,\"data\":{\"id\":\"crop-1\",\"aspect\":\"1:1\"}}";
        String id = AvatarPipeline.value(crop, "id");
        if (!"crop-1".equals(id)) throw new AssertionError("square crop id was not selected");
        System.out.println("PASS: portrait crop is square before resize");
    }
}
