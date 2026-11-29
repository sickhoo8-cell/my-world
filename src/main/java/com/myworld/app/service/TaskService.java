
package com.myworld.app.service;

import com.myworld.app.entity.Task;
import com.myworld.app.repository.TaskRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
@Transactional(readOnly = true)
public class TaskService {

    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    // =========================================
    // 1. 회원별 할 일 목록 조회
    // =========================================

    public List<Task> getTasks(Long memberId) {

        validateMemberId(memberId);

        return taskRepository
                .findByMemberIdOrderByCreatedAtDesc(memberId);
    }

    // =========================================
    // 2. 할 일 등록
    // =========================================

    @Transactional
    public Task createTask(
            Long memberId,
            String title
    ) {

        validateMemberId(memberId);

        String validTitle = validateTitle(title);

        Task task = new Task(
                memberId,
                validTitle
        );

        return taskRepository.save(task);
    }

    // =========================================
    // 3. 할 일 제목 수정
    // =========================================

    @Transactional
    public Task updateTask(
            Long memberId,
            Long taskId,
            String title
    ) {

        Task task = findOwnedTask(memberId, taskId);

        String validTitle = validateTitle(title);

        task.setTitle(validTitle);

        return task;
    }

    // =========================================
    // 4. 완료 상태 변경
    // =========================================

    @Transactional
    public Task updateCompleted(
            Long memberId,
            Long taskId,
            boolean completed
    ) {

        Task task = findOwnedTask(memberId, taskId);

        task.setCompleted(completed);

        return task;
    }

    // =========================================
    // 5. 완료 / 미완료 토글
    // =========================================

    @Transactional
    public Task toggleCompleted(
            Long memberId,
            Long taskId
    ) {

        Task task = findOwnedTask(memberId, taskId);

        task.setCompleted(!task.isCompleted());

        return task;
    }

    // =========================================
    // 6. 할 일 삭제
    // =========================================

    @Transactional
    public void deleteTask(
            Long memberId,
            Long taskId
    ) {

        Task task = findOwnedTask(memberId, taskId);

        taskRepository.delete(task);
    }

    // =========================================
    // 7. 전체 할 일 개수
    // =========================================

    public long getTotalCount(Long memberId) {

        validateMemberId(memberId);

        return taskRepository.countByMemberId(memberId);
    }

    // =========================================
    // 8. 완료된 할 일 개수
    // =========================================

    public long getCompletedCount(Long memberId) {

        validateMemberId(memberId);

        return taskRepository.countByMemberIdAndCompleted(
                memberId,
                true
        );
    }

    // =========================================
    // 9. 미완료 할 일 개수
    // =========================================

    public long getPendingCount(Long memberId) {

        validateMemberId(memberId);

        return taskRepository.countByMemberIdAndCompleted(
                memberId,
                false
        );
    }

    // =========================================
    // 10. 진행률 계산
    // =========================================

    public int getProgressPercentage(Long memberId) {

        long total = getTotalCount(memberId);

        if (total == 0) {
            return 0;
        }

        long completed = getCompletedCount(memberId);

        return (int) Math.round(
                completed * 100.0 / total
        );
    }

    // =========================================
    // 11. 회원 본인 할 일인지 확인
    // =========================================

    private Task findOwnedTask(
            Long memberId,
            Long taskId
    ) {

        validateMemberId(memberId);

        if (taskId == null) {
            throw new IllegalArgumentException(
                    "할 일 ID가 올바르지 않습니다."
            );
        }

        return taskRepository
                .findByIdAndMemberId(
                        taskId,
                        memberId
                )
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "해당 할 일을 찾을 수 없습니다."
                        )
                );
    }

    // =========================================
    // 12. 회원 ID 검증
    // =========================================

    private void validateMemberId(Long memberId) {

        if (memberId == null) {
            throw new SecurityException(
                    "로그인이 필요합니다."
            );
        }
    }

    // =========================================
    // 13. 제목 검증
    // =========================================

    private String validateTitle(String title) {

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "할 일 제목을 입력해주세요."
            );
        }

        String validTitle = title.trim();

        if (validTitle.length() > 200) {
            throw new IllegalArgumentException(
                    "할 일 제목은 200자 이내로 입력해주세요."
            );
        }

        return validTitle;
    }
}
