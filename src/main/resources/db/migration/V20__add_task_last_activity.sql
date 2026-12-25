-- 웹 작업 목록의 정렬 기준인 최근 활동 시각을 작업 행에 보관한다.
-- 목록을 조회할 때마다 task_events를 집계하지 않고, 인덱스 순서대로 필요한 만큼만 읽기 위한 컬럼이다.
-- created_at과 같은 기준(서버 JVM 시간대의 로컬 시각)으로 저장한다.
ALTER TABLE tasks ADD COLUMN last_activity_at TIMESTAMP;

-- 기존 행은 조회 시 계산하던 값과 같게 채운다: 생성 시각과 활동 이벤트(CREATED·STATUS_CHANGED·QUESTION·ANSWER)의 최신 시각 중 큰 값.
-- QUESTION·ANSWER는 UTC로 저장되어 있으므로 서버 시간대로 바꿔 비교한다.
-- PostgreSQL JDBC 드라이버가 세션 TimeZone을 JVM 시간대로 맞추므로 current_setting('TimeZone')은 서버 시간대와 같다.
UPDATE tasks t
SET last_activity_at = GREATEST(t.created_at, COALESCE((
    SELECT MAX(CASE
        WHEN e.event_type IN ('QUESTION', 'ANSWER')
            THEN (e.created_at AT TIME ZONE 'UTC') AT TIME ZONE current_setting('TimeZone')
        ELSE e.created_at
    END)
    FROM task_events e
    WHERE e.task_id = t.id
      AND e.event_type IN ('CREATED', 'STATUS_CHANGED', 'QUESTION', 'ANSWER')
), t.created_at));

ALTER TABLE tasks ALTER COLUMN last_activity_at SET DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE tasks ALTER COLUMN last_activity_at SET NOT NULL;

-- 팀의 최근 활동순 목록을 커서 위치부터 읽기 위한 인덱스
CREATE INDEX ix_tasks_team_activity ON tasks (team_id, last_activity_at DESC, id DESC);
-- 상태 필터 목록과 상태별 개수 집계용 인덱스
CREATE INDEX ix_tasks_team_status_activity ON tasks (team_id, status, last_activity_at DESC, id DESC);
