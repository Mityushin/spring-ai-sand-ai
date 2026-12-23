# Spring AI Sand AI

Модуль для Java 17+ и Spring AI 2.0.3 на базе sand-ai-java-sdk. SandAiVideoModel реализует VideoModel из spring-ai-model-video. Общие типы находятся в пакете io.github.mityushin.springai.video.

## Установка

Maven загрузит sand-ai-java-sdk и spring-ai-model-video версии `0.1.0` из Maven Central. Добавьте зависимость в приложение.

Для этой версии выполните `mvn install` в корне проекта. Опубликованная версия 0.1.0 по-прежнему регистрирует бины автоматически.

```xml
<dependency>
  <groupId>io.github.mityushin</groupId>
  <artifactId>spring-ai-sand-ai</artifactId>
  <version>0.2.0-SNAPSHOT</version>
</dependency>
```

## Ручная настройка

Укажите SAND_API_KEY в окружении. Создайте модель через `new SandAiVideoModel(SandClient.fromEnv())` или зарегистрируйте бины в приложении. Библиотека не читает свойства `spring.ai.sand-ai.*`.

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

## Генерация и проверка результата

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

call выполняет один запрос создания. Статус submitted локальный. Сохраните job.getTaskId() и выбранный API. Для результата типа SandAiVideo доступны api() и исходный статус status(). Проверяйте состояние с паузой и общим ограничением времени через pollJobResult(job) или pollJobResult(id, api). Вариант с одним ID использует API по умолчанию. При isSucceeded() ссылка доступна через getUrl(), скачивайте её без ключа. При другом терминальном статусе проверьте error(), который может быть null при отмене. Полные ответы SDK доступны через SandAiVideo.generation() или SandAiVideo.arkTask().

Параметры запроса имеют приоритет над настройками модели. Список references заменяется целиком. Для очистки передайте references(List.of()). Медиа задаются через image(), video(), audio() с URL или числовым ID загруженного файла. Для ID адаптер использует asset://. Дополнительные параметры включают resolution, seed, safetyIdentifier и enhancePrompt.

## Ark и асинхронный вызов

```java
var options = SandAiVideoOptions.builder()
    .api(SandAiVideoOptions.Api.ARK)
    .firstFrame(firstAssetId).lastFrame(lastAssetId)
    .omniReferenceTaskType("auto").build();
var submitted = model.callAsync(new VideoPrompt("Камера движется вдоль берега", options))
    .thenApply(response -> response.getResult().getOutput());
```

callAsync возвращает CompletableFuture после создания задачи. Для одной последующей проверки используйте model.pollJobResultAsync(job). Сетевой таймаут относится к отдельному запросу. Ошибки HTTP передаются через SandApiException. Автоматического повтора платных запросов нет.

Для файлов, баланса и пакетной обработки внедрите SandClient и используйте client.assets(), client.balance() и client.batches(). Примеры приведены в [README SDK](https://github.com/Mityushin/sand-ai-java-sdk/blob/main/README.ru.md).

Тесты используют локальный HTTP-сервер. Ключ и доступ к Sand AI для них не нужны.
