package example.legaltech;

import java.nio.file.Path;

public final class AvatarPipelineExample {
    public static void main(String[] args) throws Exception {
        MatterIntake intake = new MatterIntake("matter-2026-041", "signed-link", "review in 7 days");
        System.out.println(intake);
        if (args.length == 0) {
            System.out.println("Preview: crop 1:1, resize 512x512, then update the user record");
            return;
        }
        String key = System.getenv("INFRAI_API_KEY");
        String result = new AvatarPipeline(new AvatarPipeline.InfraiClient(key))
                .process(intake, Path.of(args[0]), args[1]);
        System.out.println("Processed avatar: " + result);
    }
}
