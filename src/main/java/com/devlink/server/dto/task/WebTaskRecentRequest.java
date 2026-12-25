package com.devlink.server.dto.task;

import com.devlink.server.domain.task.TaskStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * 웹 최근 활동순 작업 목록 요청.
 * cursor는 이전 응답의 nextCursor, updatedAfter는 이 시각 이후 활동이 있던 작업만 조회할 때 쓴다. 둘을 함께 보낼 수 없다.
 */
public record WebTaskRecentRequest(
		TaskStatus status,

		@Size(max = 64)
		String cursor,

		@Size(max = 40)
		String updatedAfter,

		@Min(1)
		@Max(100)
		Integer size) {

	public WebTaskRecentRequest {
		size = size == null ? 30 : size;
	}

}
