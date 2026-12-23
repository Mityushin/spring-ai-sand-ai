# Spring AI Sand AI

[Русская документация](README.ru.md)

An unofficial Spring AI adapter for Sand AI video generation. Requires Java 17+ and Spring AI 2.0.3. This project is independent of Sand AI and Spring.

## Installation

Maven resolves [Sand AI Java SDK](https://github.com/Mityushin/sand-ai-java-sdk) and [Spring AI Video Model](https://github.com/Mityushin/spring-ai-model-video) at version `0.1.0` from Maven Central.

Run `mvn install` in the repository root to use this development version. The published 0.1.0 release still registers beans automatically.

```xml
<dependency>
  <groupId>io.github.mityushin</groupId>
  <artifactId>spring-ai-sand-ai</artifactId>
  <version>0.2.0-SNAPSHOT</version>
</dependency>
```

## Manual configuration

Set SAND_API_KEY in the environment. Use `new SandAiVideoModel(SandClient.fromEnv())` directly or register beans in your application. The library does not bind `spring.ai.sand-ai.*` properties.

```java
import ai.sand.SandClient;
import io.github.mityushin.springai.sandai.SandAiVideoModel;
import io.github.mityushin.springai.sandai.SandAiVideoOptions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class SandConfig {
    @Bean
    SandClient sandClient() {
        return SandClient.fromEnv();
    }

    @Bean
    SandAiVideoModel sandAiVideoModel(SandClient client) {
        var defaults = SandAiVideoOptions.builder()
            .model("magi-2").duration(5).aspectRatio("16:9").build();
        return new SandAiVideoModel(client, defaults);
    }
}
```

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

Request options override model defaults. Media references accept URLs or uploaded asset IDs. A supplied list replaces the default references.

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
