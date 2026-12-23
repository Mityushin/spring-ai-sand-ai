package io.github.mityushin.springai.sandai;

import ai.sand.SandClient;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.*;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@EnableConfigurationProperties(SandAiProperties.class)
@ConditionalOnProperty(prefix = "spring.ai.sand-ai", name = "enabled", matchIfMissing = true)
public class SandAiAutoConfiguration {

	@Bean
	@ConditionalOnMissingBean
	SandClient sandClient(SandAiProperties p) {
		var b = SandClient.builder();
		if (p.apiKey() != null)
			b.apiKey(p.apiKey());
		if (p.baseUrl() != null)
			b.baseUrl(p.baseUrl());
		if (p.timeout() != null)
			b.timeout(p.timeout());
		return b.build();
	}

	@Bean
	@ConditionalOnMissingBean
	@ConditionalOnProperty(prefix = "spring.ai.sand-ai.video", name = "enabled", matchIfMissing = true)
	SandAiVideoModel sandAiVideoModel(SandClient client, SandAiProperties p) {
		return new SandAiVideoModel(client, p.video() == null ? null : p.video().options());
	}

}
