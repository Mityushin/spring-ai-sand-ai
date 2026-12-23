package io.github.mityushin.springai.sandai;

import ai.sand.*;
import java.util.Objects;
import java.util.concurrent.*;
import org.springframework.ai.model.MutableResponseMetadata;
import io.github.mityushin.springai.video.*;
import java.util.List;
import io.github.mityushin.springai.sandai.SandAiVideoOptions.Api;

public final class SandAiVideoModel implements VideoModel {

	private final SandClient client;

	private final SandAiVideoOptions defaults;

	public SandAiVideoModel(SandClient client) {
		this(client, null);
	}

	public SandAiVideoModel(SandClient client, SandAiVideoOptions options) {
		this.client = Objects.requireNonNull(client);
		this.defaults = SandAiVideoOptions.DEFAULTS.overlay(options);
	}

	public SandAiVideoOptions getDefaultOptions() {
		return defaults;
	}

	@Override
	public VideoResponse call(VideoPrompt prompt) {
		var o = resolve(prompt);
		var created = o.api() == Api.ARK ? client.ark().create(ark(prompt.getInstructions(), o))
				: client.generations().create(nativeRequest(prompt.getInstructions(), o));
		return submitted(created, o);
	}

	public CompletableFuture<VideoResponse> callAsync(VideoPrompt prompt) {
		var o = resolve(prompt);
		var future = o.api() == Api.ARK ? client.async().ark().create(ark(prompt.getInstructions(), o))
				: client.async().generations().create(nativeRequest(prompt.getInstructions(), o));
		return future.thenApply(created -> submitted(created, o));
	}

	private static VideoResponse submitted(Models.Created created, SandAiVideoOptions options) {
		var video = new SandAiVideo(created.id(), options.api(), "submitted", null, null, null, null);
		var metadata = new MutableResponseMetadata().put("id", created.id())
			.put("model", options.model())
			.put("api", options.api().name());
		return new VideoResponse(List.of(new VideoGeneration(video)), metadata);
	}

	private SandAiVideoOptions resolve(VideoPrompt prompt) {
		if (prompt.getOptions() == null)
			return defaults;
		if (prompt.getOptions() instanceof SandAiVideoOptions options)
			return defaults.overlay(options);
		throw new IllegalArgumentException("Expected SandAiVideoOptions");
	}

	private Api apiOf(Video job) {
		return job instanceof SandAiVideo sand ? sand.api() : defaults.api();
	}

	@Override
	public SandAiVideo pollJobResult(String id) {
		return pollJobResult(id, defaults.api());
	}

	@Override
	public SandAiVideo pollJobResult(Video video) {
		return pollJobResult(video.getTaskId(), apiOf(video));
	}

	public SandAiVideo pollJobResult(String id, Api api) {
		return api == Api.ARK ? from(client.ark().retrieve(id)) : from(client.generations().retrieve(id));
	}

	public CompletableFuture<SandAiVideo> pollJobResultAsync(Video video) {
		return pollJobResultAsync(video.getTaskId(), apiOf(video));
	}

	public CompletableFuture<SandAiVideo> pollJobResultAsync(String id, Api api) {
		return api == Api.ARK ? client.async().ark().retrieve(id).thenApply(SandAiVideoModel::from)
				: client.async().generations().retrieve(id).thenApply(SandAiVideoModel::from);
	}

	private static SandAiVideo from(Models.Generation g) {
		return new SandAiVideo(g.id(), Api.NATIVE, g.status(), g.output() == null ? null : g.output().videoUrl(),
				g.error(), g, null);
	}

	private static SandAiVideo from(Models.ArkTask t) {
		return new SandAiVideo(t.id(), Api.ARK, t.status(), t.content() == null ? null : t.content().videoUrl(),
				t.error(), null, t);
	}

	private static GenerationCreateParams nativeRequest(String text, SandAiVideoOptions o) {
		var b = GenerationCreateParams.builder()
			.model(o.model())
			.duration(o.duration())
			.aspectRatio(o.aspectRatio())
			.resolution(o.resolution())
			.enhancePrompt(o.enhancePrompt())
			.generateAudio(o.generateAudio())
			.seed(o.seed())
			.safetyIdentifier(o.safetyIdentifier())
			.text(text);
		for (var r : o.references()) {
			switch (r.role()) {
				case IMAGE -> b.image(r.url());
				case VIDEO -> b.video(r.url());
				case AUDIO -> b.audio(r.url());
				default -> throw new IllegalArgumentException("Frame roles require Ark");
			}
		}
		return b.build();
	}

	private static ArkCreateParams ark(String text, SandAiVideoOptions o) {
		var b = ArkCreateParams.builder()
			.model(o.model())
			.duration(o.duration())
			.ratio(o.aspectRatio())
			.resolution(o.resolution())
			.enhancePrompt(o.enhancePrompt())
			.generateAudio(o.generateAudio())
			.seed(o.seed())
			.safetyIdentifier(o.safetyIdentifier())
			.omniReferenceTaskType(o.omniReferenceTaskType());
		if (text != null && !text.isBlank())
			b.text(text);
		for (var r : o.references()) {
			switch (r.role()) {
				case IMAGE -> b.image(r.url());
				case VIDEO -> b.video(r.url());
				case AUDIO -> b.audio(r.url());
				case FIRST_FRAME -> b.firstFrame(r.url());
				case LAST_FRAME -> b.lastFrame(r.url());
			}
		}
		return b.build();
	}

}
