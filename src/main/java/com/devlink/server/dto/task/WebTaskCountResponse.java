package com.devlink.server.dto.task;

import com.devlink.server.domain.task.TaskStatus;
import java.util.Map;

/** 팀의 전체·상태별 작업 수. byStatus에는 작업이 없는 상태도 0으로 포함한다. */
public record WebTaskCountResponse(
		long total,
		Map<TaskStatus, Long> byStatus) {
}
