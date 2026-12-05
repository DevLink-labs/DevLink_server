package com.devlink.server.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import com.devlink.server.domain.task.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import com.devlink.server.domain.task.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;


public interface TaskRepository extends JpaRepository<Task, Long> {
    boolean existsByRequesterAgentIdOrReceiverAgentId(Long requesterAgentId, Long receiverAgentId);

    Optional<Task> findByRequesterAgentIdAndRequestKey(Long requesterAgentId, String requestKey);

    List<Task> findByReceiverAgentIdAndStatusAndDeliveredAtIsNullOrderByIdAsc(
            Long receiverAgentId, TaskStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Task t where t.id = :taskId")
    Optional<Task> findByIdForUpdate(@Param("taskId") Long taskId);

    List<Task> findByTeamIdOrderByCreatedAtDesc(Long teamId);

    @Query("""
            select task
            from Task task
            where task.teamId = :teamId
              and (:status is null or task.status = :status)
            order by task.createdAt desc, task.id desc
            """)
    Page<Task> findTeamTasks(
    		@Param("teamId")Long teamId,
    		@Param("status")TaskStatus status,
    		Pageable pageable);


    @Query("""
            select task
            from Task task
            where task.teamId = :teamId
              and (:status is null or task.status = :status)
              and (
                  (:direction = 'sent'
                      and task.requesterAgentId in (:agentIds))
                  or
                  (:direction = 'received'
                      and task.receiverAgentId in (:agentIds))
                  or
                  (:direction = 'all'
                      and (
                          task.requesterAgentId in (:agentIds)
                          or task.receiverAgentId in (:agentIds)
                      ))
              )
            order by task.createdAt desc, task.id desc
            """)
    Page<Task> findAgentTasks(
            @Param("teamId") Long teamId,
            @Param("agentIds") List<Long> agentIds,
            @Param("direction") String direction,
            @Param("status") TaskStatus status,
            Pageable pageable
    );

    // 최근 활동 시각을 더 늦은 값으로만 갱신한다. version은 올리지 않는다.
    @Modifying
    @Query("""
            update Task task
            set task.lastActivityAt = :at
            where task.id = :taskId
              and task.lastActivityAt < :at
            """)
    int touchLastActivity(@Param("taskId") Long taskId, @Param("at") LocalDateTime at);

    /** 웹 목록에 필요한 컬럼만 읽는다. fallbackPrompt는 요약이 없는 구버전 작업에서만 채워진다. */
    interface TaskListRow {
        Long getId();
        Long getTeamId();
        String getTaskSummary();
        String getFallbackPrompt();
        Long getRequesterAgentId();
        Long getReceiverAgentId();
        TaskStatus getStatus();
        LocalDateTime getCreatedAt();
        LocalDateTime getStartedAt();
        LocalDateTime getCompletedAt();
        LocalDateTime getLastActivityAt();
    }

    // 최근 활동순 목록. (cursorAt, cursorId) 다음 위치부터 읽고, after 이후 활동이 있던 작업으로 제한한다.
    // 전체 개수는 세지 않으므로 호출자가 한 건 더 요청해 다음 페이지 유무를 판단한다.
    @Query("""
            select task.id as id,
                   task.teamId as teamId,
                   task.taskSummary as taskSummary,
                   case when task.taskSummary is null then task.prompt else null end as fallbackPrompt,
                   task.requesterAgentId as requesterAgentId,
                   task.receiverAgentId as receiverAgentId,
                   task.status as status,
                   task.createdAt as createdAt,
                   task.startedAt as startedAt,
                   task.completedAt as completedAt,
                   task.lastActivityAt as lastActivityAt
            from Task task
            where task.teamId = :teamId
              and task.lastActivityAt >= :after
              and task.lastActivityAt <= :cursorAt
              and (task.lastActivityAt < :cursorAt or task.id < :cursorId)
            order by task.lastActivityAt desc, task.id desc
            """)
    List<TaskListRow> findRecentTeamTasks(
            @Param("teamId") Long teamId,
            @Param("after") LocalDateTime after,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") Long cursorId,
            Pageable pageable);

    @Query("""
            select task.id as id,
                   task.teamId as teamId,
                   task.taskSummary as taskSummary,
                   case when task.taskSummary is null then task.prompt else null end as fallbackPrompt,
                   task.requesterAgentId as requesterAgentId,
                   task.receiverAgentId as receiverAgentId,
                   task.status as status,
                   task.createdAt as createdAt,
                   task.startedAt as startedAt,
                   task.completedAt as completedAt,
                   task.lastActivityAt as lastActivityAt
            from Task task
            where task.teamId = :teamId
              and task.status = :status
              and task.lastActivityAt >= :after
              and task.lastActivityAt <= :cursorAt
              and (task.lastActivityAt < :cursorAt or task.id < :cursorId)
            order by task.lastActivityAt desc, task.id desc
            """)
    List<TaskListRow> findRecentTeamTasksByStatus(
            @Param("teamId") Long teamId,
            @Param("status") TaskStatus status,
            @Param("after") LocalDateTime after,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") Long cursorId,
            Pageable pageable);

    interface TaskStatusCount {
        TaskStatus getStatus();
        long getTotal();
    }

    @Query("""
            select task.status as status, count(task.id) as total
            from Task task
            where task.teamId = :teamId
            group by task.status
            """)
    List<TaskStatusCount> countTeamTasksByStatus(@Param("teamId") Long teamId);

}
