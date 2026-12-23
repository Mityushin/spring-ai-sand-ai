package io.github.mityushin.springai.sandai;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("spring.ai.sand-ai")
public record SandAiProperties(String apiKey, String baseUrl, Duration timeout, Video video) {
	public record Video(SandAiVideoOptions options) {
	}

	@Override
	public String toString() {
		return "SandAiProperties[redacted]";
	}
}
