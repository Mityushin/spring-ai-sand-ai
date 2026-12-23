package io.github.mityushin.springai.sandai;

import ai.sand.Models;
import io.github.mityushin.springai.sandai.SandAiVideoOptions.Api;

import io.github.mityushin.springai.video.Video;
import io.github.mityushin.springai.video.VideoJobStatus;

public final class SandAiVideo extends Video {

	private final Api api;

	private final String status;

	private final Models.Failure error;

	private final Models.Generation generation;

	private final Models.ArkTask arkTask;

	SandAiVideo(String id, Api api, String status, String url, Models.Failure error, Models.Generation generation,
			Models.ArkTask arkTask) {
		super(url, id, normalize(status), error == null ? null : error.code(),
				generation != null && generation.output() != null ? generation.output().aspectRatio()
						: arkTask == null ? null : arkTask.ratio(),
				null);
		this.api = api;
		this.status = status;
		this.error = error;
		this.generation = generation;
		this.arkTask = arkTask;
	}

	private static VideoJobStatus normalize(String status) {
		return switch (status) {
			case "submitted", "queued", "processing", "running" -> VideoJobStatus.IN_PROGRESS;
			case "succeeded" -> VideoJobStatus.READY;
			case "failed", "expired", "cancelled", "canceled" -> VideoJobStatus.ERROR;
			default -> throw new IllegalStateException("Unknown Sand AI status: " + status);
		};
	}

	public Api api() {
		return api;
	}

	public String status() {
		return status;
	}

	public Models.Failure error() {
		return error;
	}

	public Models.Generation generation() {
		return generation;
	}

	public Models.ArkTask arkTask() {
		return arkTask;
	}

	public String url() {
		return getUrl();
	}

	public String taskId() {
		return getTaskId();
	}

}
