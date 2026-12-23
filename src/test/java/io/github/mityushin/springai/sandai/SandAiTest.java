package io.github.mityushin.springai.sandai;

import ai.sand.*;
import io.github.mityushin.springai.video.*;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.util.concurrent.atomic.AtomicInteger;
import static java.nio.charset.StandardCharsets.UTF_8;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.ai.model.Model;
import io.github.mityushin.springai.sandai.SandAiVideoOptions.Api;

class SandAiTest {

	@Test
	void discovery() {
		var imports = org.springframework.boot.context.annotation.ImportCandidates
			.load(org.springframework.boot.autoconfigure.AutoConfiguration.class, getClass().getClassLoader());
		assertTrue(imports.getCandidates().contains(SandAiAutoConfiguration.class.getName()));
	}

	private final ApplicationContextRunner context = new ApplicationContextRunner()
		.withConfiguration(AutoConfigurations.of(SandAiAutoConfiguration.class));

	private HttpServer server;

	private volatile String body, path, auth;

	private volatile String response = "{\"id\":\"123\"}";

	private volatile int status = 200;

	private final AtomicInteger count = new AtomicInteger();

	private ApplicationContextRunner configured;

	@BeforeEach
	void start() throws Exception {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/", e -> {
			try (e) {
				count.incrementAndGet();
				body = new String(e.getRequestBody().readAllBytes(), UTF_8);
				path = e.getRequestMethod() + " " + e.getRequestURI();
				auth = e.getRequestHeaders().getFirst("Authorization");
				var bytes = response.getBytes(UTF_8);
				e.sendResponseHeaders(status, bytes.length);
				e.getResponseBody().write(bytes);
			}
		});
		server.start();
		configured = context.withPropertyValues("spring.ai.sand-ai.api-key=test",
				"spring.ai.sand-ai.base-url=http://127.0.0.1:" + server.getAddress().getPort(),
				"spring.ai.sand-ai.timeout=10s");
	}

	@AfterEach
	void stop() {
		server.stop(0);
	}

	@Test
	void nativeVideo() {
		configured
			.withPropertyValues("spring.ai.sand-ai.video.options.duration=7",
					"spring.ai.sand-ai.video.options.generate-audio=true",
					"spring.ai.sand-ai.video.options.model=test-model")
			.run(c -> {
				var model = c.getBean(SandAiVideoModel.class);
				assertSame(model, c.getBean(Model.class));
				var options = SandAiVideoOptions.builder()
					.image(123)
					.audio("https://example.com/a.mp3")
					.video(456)
					.generateAudio(false)
					.seed(0L)
					.build();
				status = 202;
				var result = model.call(new VideoPrompt("ocean", options));
				assertEquals("POST /v2/generations", path);
				assertEquals("Bearer test", auth);
				assertTrue(body.contains("\"duration\":7"));
				assertTrue(body.contains("\"generateAudio\":false"));
				assertTrue(body.contains("\"url\":\"asset://123\""));
				assertTrue(body.contains("\"seed\":0"));
				assertTrue(model.getDefaultOptions().generateAudio());
				assertEquals("test-model", result.getMetadata().get("model"));
				var job = result.getResult().getOutput();
				assertFalse(job.isTerminal());
				status = 200;
				response = "{\"id\":\"123\",\"status\":\"processing\"}";
				assertFalse(model.pollJobResult(job).isTerminal());
				assertEquals("GET /v2/generations/123", path);
				response = "{\"id\":\"123\",\"status\":\"succeeded\",\"output\":{\"videoUrl\":\"https://example.com/video\",\"width\":1920}}";
				var video = model.pollJobResultAsync(job).join();
				assertEquals(VideoJobStatus.READY, video.getStatus());
				assertTrue(video.isSucceeded());
				assertEquals("https://example.com/video", video.url());
				assertEquals(1920, video.generation().output().width());
			});
	}

	@Test
	void ark() {
		configured.run(c -> {
			var model = c.getBean(SandAiVideoModel.class);
			var options = SandAiVideoOptions.builder().api(Api.ARK).firstFrame(1).lastFrame(2).build();
			var job = model.callAsync(new VideoPrompt("", options)).join().getResult().getOutput();
			assertTrue(body.contains("\"role\":\"first_frame\""));
			assertTrue(body.contains("\"role\":\"last_frame\""));
			assertEquals("POST /compatible/ark/api/v3/contents/generations/tasks", path);
			response = "{\"id\":\"123\",\"status\":\"failed\",\"error\":{\"code\":\"failed_task\"}}";
			var video = model.pollJobResult(job);
			assertEquals("GET /compatible/ark/api/v3/contents/generations/tasks/123", path);
			assertTrue(video.isTerminal());
			assertEquals(VideoJobStatus.ERROR, video.getStatus());
			assertEquals("failed_task", video.getErrorCode());
			assertEquals("failed_task", video.error().code());
		});
	}

	@Test
	void noRetry() {
		configured.run(c -> {
			var model = c.getBean(SandAiVideoModel.class);
			assertThrows(IllegalArgumentException.class,
					() -> model.call(new VideoPrompt("a", SandAiVideoOptions.builder().firstFrame(1).build())));
			status = 429;
			response = "{\"code\":\"limited\"}";
			assertEquals(429,
					assertThrows(SandApiException.class, () -> model.call(new VideoPrompt("ocean"))).statusCode());
			assertEquals(1, count.get());
		});
	}

	@Test
	void disabled() {
		context.withPropertyValues("spring.ai.sand-ai.enabled=false")
			.run(c -> assertTrue(c.getBeansOfType(SandClient.class).isEmpty()));
		configured.withPropertyValues("spring.ai.sand-ai.video.enabled=false").run(c -> {
			assertNotNull(c.getBean(SandClient.class));
			assertTrue(c.getBeansOfType(SandAiVideoModel.class).isEmpty());
		});
	}

	@Test
	void overrides() {
		var client = SandClient.builder().apiKey("custom").build();
		var model = new SandAiVideoModel(client);
		context.withBean(SandClient.class, () -> client).withBean(SandAiVideoModel.class, () -> model).run(c -> {
			assertSame(client, c.getBean(SandClient.class));
			assertSame(model, c.getBean(SandAiVideoModel.class));
		});
	}

}
