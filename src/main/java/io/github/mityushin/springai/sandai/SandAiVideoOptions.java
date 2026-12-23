package io.github.mityushin.springai.sandai;

import java.util.*;
import io.github.mityushin.springai.video.VideoOptions;

public record SandAiVideoOptions(String model, Integer duration, String aspectRatio, String resolution,
		Boolean enhancePrompt, Boolean generateAudio, Long seed, String safetyIdentifier, Api api,
		String omniReferenceTaskType, List<Reference> references) implements VideoOptions {

	@Override
	public String getModel() {
		return model;
	}

	@Override
	public String getSourceImageUrl() {
		if (references == null)
			return null;
		return references.stream()
			.filter(r -> r.role() == Role.IMAGE || r.role() == Role.FIRST_FRAME)
			.map(Reference::url)
			.findFirst()
			.orElse(null);
	}
	public enum Api {

		NATIVE, ARK

	}

	public enum Role {

		IMAGE, VIDEO, AUDIO, FIRST_FRAME, LAST_FRAME

	}

	public record Reference(Role role, String url) {
		public Reference {
			Objects.requireNonNull(role);
			if (url == null || url.isBlank())
				throw new IllegalArgumentException("Missing reference URL");
		}
	}

	public SandAiVideoOptions {
		if (references != null)
			references = List.copyOf(references);
	}

	public static Builder builder() {
		return new Builder();
	}

	static final SandAiVideoOptions DEFAULTS = builder().model("magi-2")
		.duration(5)
		.aspectRatio("16:9")
		.api(Api.NATIVE)
		.references(List.of())
		.build();

	SandAiVideoOptions overlay(SandAiVideoOptions other) {
		if (other == null)
			return this;
		return new SandAiVideoOptions(other.model != null ? other.model : model,
				other.duration != null ? other.duration : duration,
				other.aspectRatio != null ? other.aspectRatio : aspectRatio,
				other.resolution != null ? other.resolution : resolution,
				other.enhancePrompt != null ? other.enhancePrompt : enhancePrompt,
				other.generateAudio != null ? other.generateAudio : generateAudio,
				other.seed != null ? other.seed : seed,
				other.safetyIdentifier != null ? other.safetyIdentifier : safetyIdentifier,
				other.api != null ? other.api : api,
				other.omniReferenceTaskType != null ? other.omniReferenceTaskType : omniReferenceTaskType,
				other.references != null ? other.references : references);
	}

	public static final class Builder {

		private String model;

		public Builder model(String model) {
			this.model = model;
			return this;
		}

		private Integer duration;

		public Builder duration(Integer duration) {
			this.duration = duration;
			return this;
		}

		private String aspectRatio;

		public Builder aspectRatio(String aspectRatio) {
			this.aspectRatio = aspectRatio;
			return this;
		}

		private String resolution;

		public Builder resolution(String resolution) {
			this.resolution = resolution;
			return this;
		}

		private Boolean enhancePrompt;

		public Builder enhancePrompt(Boolean enhancePrompt) {
			this.enhancePrompt = enhancePrompt;
			return this;
		}

		private Boolean generateAudio;

		public Builder generateAudio(Boolean generateAudio) {
			this.generateAudio = generateAudio;
			return this;
		}

		private Long seed;

		public Builder seed(Long seed) {
			this.seed = seed;
			return this;
		}

		private String safetyIdentifier;

		public Builder safetyIdentifier(String safetyIdentifier) {
			this.safetyIdentifier = safetyIdentifier;
			return this;
		}

		private Api api;

		public Builder api(Api api) {
			this.api = api;
			return this;
		}

		private String omniReferenceTaskType;

		public Builder omniReferenceTaskType(String omniReferenceTaskType) {
			this.omniReferenceTaskType = omniReferenceTaskType;
			return this;
		}

		private List<Reference> references;

		public Builder references(List<Reference> references) {
			this.references = new ArrayList<>(references);
			return this;
		}

		public Builder reference(Role role, String url) {
			if (references == null)
				references = new ArrayList<>();
			references.add(new Reference(role, url));
			return this;
		}

		public Builder image(String url) {
			return reference(Role.IMAGE, url);
		}

		public Builder image(long assetId) {
			if (assetId <= 0)
				throw new IllegalArgumentException("Invalid asset ID");
			return image("asset://" + assetId);
		}

		public Builder video(String url) {
			return reference(Role.VIDEO, url);
		}

		public Builder video(long assetId) {
			if (assetId <= 0)
				throw new IllegalArgumentException("Invalid asset ID");
			return video("asset://" + assetId);
		}

		public Builder audio(String url) {
			return reference(Role.AUDIO, url);
		}

		public Builder audio(long assetId) {
			if (assetId <= 0)
				throw new IllegalArgumentException("Invalid asset ID");
			return audio("asset://" + assetId);
		}

		public Builder firstFrame(String url) {
			return reference(Role.FIRST_FRAME, url);
		}

		public Builder firstFrame(long assetId) {
			if (assetId <= 0)
				throw new IllegalArgumentException("Invalid asset ID");
			return firstFrame("asset://" + assetId);
		}

		public Builder lastFrame(String url) {
			return reference(Role.LAST_FRAME, url);
		}

		public Builder lastFrame(long assetId) {
			if (assetId <= 0)
				throw new IllegalArgumentException("Invalid asset ID");
			return lastFrame("asset://" + assetId);
		}

		public SandAiVideoOptions build() {
			return new SandAiVideoOptions(model, duration, aspectRatio, resolution, enhancePrompt, generateAudio, seed,
					safetyIdentifier, api, omniReferenceTaskType, references);
		}

	}
}
