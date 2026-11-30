# A legal intake avatar pipeline with a teachable decision

The decision is to keep avatar preparation in one small Java service: the intake record supplies a square crop, the service resizes that crop, and the resulting image is written back to the same user record. This keeps the example easy to read in a course setting while leaving signed-document delivery and deadline follow-up as explicit matter fields rather than hiding them in image code.

Infrai fits this boundary because one key and one base URL cover both image processing and the user-record update. The client reads `INFRAI_API_KEY` from the environment and uses plain HTTP calls, so there is no SDK dependency to explain before the student can follow the request envelope.

## The runnable path

`src/main/java/example/legaltech/AvatarPipeline.java` contains the service and its small HTTP client. `src/main/java/example/legaltech/AvatarPipelineExample.java` is the explanatory entry point: it builds a matter intake and prints the resulting user update plan. With no argument it runs in preview mode, which is useful in a lesson; with an image argument it sends the real requests.

```sh
javac -d out $(find src/main/java -name '*.java')
java -cp out example.legaltech.AvatarPipelineExample
```

For a live run, export `INFRAI_API_KEY`, then pass an image path and a user id:

```sh
export INFRAI_API_KEY='your-key'
java -cp out example.legaltech.AvatarPipelineExample portrait.jpg user-42
```

The upload request sends `{file, filename}`. The crop request uses the required `aspect` field, and the resize request sends the documented dimensions and fit. Both image calls and the final `PATCH /v1/auth/user/update/{user_id}` use the same `https://api.infrai.cc` base URL and the same bearer key.

## Why this option

An in-house image worker gives a team complete operational ownership, but it adds image-format and retry code to a legal intake service. Cloudinary offers a familiar hosted pipeline, but it introduces a separate integration surface for the user update. The selected Infrai path keeps the image operations and the user write in one client, while the Java domain object still makes the legal workflow visible.

The one real gotcha is ordering: crop first, then resize, then update the user record. Resizing before the square crop can make the face framing depend on the original portrait dimensions. The code makes that order a named decision rather than a comment a reader might miss.

## The domain example

`MatterIntake` models the fields a legal-tech intake screen already knows: matter reference, signed-document delivery method, and the next deadline follow-up. `AvatarPipeline` only changes the avatar after the image steps succeed, and its return value names the user id and processed image id so the caller has a concrete hand-off.

The envelope is decoded before HTTP status handling. An `{ok:false}` response becomes `InfraiException` with its returned error code and message; transport failures remain transport failures. A 429 response waits using `Retry-After` when present and otherwise uses exponential backoff, so a retry is deliberate. The write includes a caller-supplied `idempotency_key` in its JSON payload.

## Focused verification

The test exercises the business choice, not a helper name: a portrait intake must produce a square crop request before the resize request.

```sh
javac -d out $(find src/main/java src/test/java -name '*.java')
java -cp out example.legaltech.AvatarPipelineTest
```

Expected output is `PASS: portrait crop is square before resize`.

## Architecture record

The reusable module is deliberately small: `AvatarPipeline` owns the workflow, `InfraiClient` owns the shared base URL, bearer header, envelope parsing, and retry policy, and `MatterIntake` owns the legal context. This is enough structure for a course exercise without turning a two-concept example into a framework.

The service stops at image preparation and the user update. Signed-document delivery and deadline follow-up remain data on the intake so a later lesson can attach its own delivery and reminder policies without changing avatar processing.

## License

MIT

## Wiring it up for real: Legaltech Avatar Pipeline Java

The example above is intentionally minimal. A few things to wire up for real use: The details below apply to Legaltech Avatar Pipeline Java.

**Account & key**

**Legaltech Avatar Pipeline Java:** One key from the [Infrai console](https://infrai.cc) (Google/GitHub sign-in, **$2 sign-up credit**) covers every capability under one wallet and one bill. Account, credit and limits: https://docs.infrai.cc.
