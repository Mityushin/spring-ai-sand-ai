# Spring AI Sand AI

[Русская документация](README.ru.md)

An unofficial Spring AI adapter for Sand AI video generation. Requires Java 17+, Spring AI 2.0.3 and Spring Boot 4.1.3. This project is independent of Sand AI and Spring.

## Installation

Clone [Sand AI Java SDK](https://github.com/Mityushin/sand-ai-java-sdk) and [Spring AI Video Model](https://github.com/Mityushin/spring-ai-model-video) alongside this repository. Install the development snapshots from this directory:

```sh
mvn -f ../sand-ai-java-sdk/pom.xml clean install
mvn -f ../spring-ai-model-video/pom.xml clean install
mvn clean install
```

```xml
<dependency>
  <groupId>io.github.mityushin</groupId>
  <artifactId>spring-ai-sand-ai</artifactId>
  <version>0.1.0-SNAPSHOT</version>
</dependency>
```

## Spring Boot

Set `SAND_API_KEY` in the server environment. The following application.yml shows the defaults:

```yaml
spring:
  ai:
    sand-ai:
      api-key: ${SAND_API_KEY}
      base-url: https://api.sand.ai
      timeout: 5m
      video:
        options:
          api: native
          model: magi-2
          duration: 5
          aspect-ratio: "16:9"
```

Auto-configuration supplies a `SandClient` and a `SandAiVideoModel` unless you provide your own beans. Set `spring.ai.sand-ai.enabled=false` to disable both or `spring.ai.sand-ai.video.enabled=false` to keep only the SDK client. Outside Boot, use `new SandAiVideoModel(ai.sand.SandClient.fromEnv())`.

## Video generation

```java
import io.github.mityushin.springai.sandai.*;
import io.github.mityushin.springai.video.*;
import org.springframework.stereotype.Service;

@Service
class VideoService {
    private final SandAiVideoModel model;

    VideoService(SandAiVideoModel model) {
        this.model = model;
    }

    Video submit(String prompt) {
        var options = SandAiVideoOptions.builder()
            .duration(8).aspectRatio("9:16").generateAudio(false).build();
        return model.call(new VideoPrompt(prompt, options)).getResult().getOutput();
    }

    SandAiVideo check(Video job) {
        return model.pollJobResult(job);
    }
}
```

Each call submits one potentially billable job. Save the task ID and selected API. Poll with a delay and a deadline until `isTerminal()` returns true. On success use `getUrl()`. On failure inspect `getErrorCode()` and `SandAiVideo.error()`. The provider response is available through `generation()` or `arkTask()`.

Request options override application defaults. Media references accept URLs or uploaded asset IDs. A supplied list replaces the default references.

## Ark and asynchronous requests

```java
var options = SandAiVideoOptions.builder()
    .api(SandAiVideoOptions.Api.ARK)
    .firstFrame(firstAssetId).lastFrame(lastAssetId).build();
var job = model.callAsync(new VideoPrompt("Move slowly forward", options))
    .thenApply(response -> response.getResult().getOutput());
```

The future completes after submission. Use `pollJobResultAsync(video)` for a single status check. Inject `ai.sand.SandClient` for uploads, balance and offline batches. Tests use a local HTTP server.

Licensed under the [MIT License](LICENSE).

## Development

Run `mvn verify` to check Java formatting, run tests and build the binary, source and Javadoc JARs. Use `mvn spring-javaformat:apply` to format Java and `python3 tools/format_pom.py --check` to check the POM.

The optional `release` profile requires release versions, GPG signing and Maven Central credentials. Normal builds do not publish artifacts.
