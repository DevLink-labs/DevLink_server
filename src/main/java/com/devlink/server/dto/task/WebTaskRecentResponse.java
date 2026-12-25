package com.devlink.server.dto.task;

import java.util.List;

/** 웹 최근 활동순 작업 목록. hasNext가 참이면 nextCursor를 다음 요청의 cursor로 보낸다. */
public record WebTaskRecentResponse(
		List<TaskListItemResponse> items,
		String nextCursor,
		boolean hasNext) {
}
