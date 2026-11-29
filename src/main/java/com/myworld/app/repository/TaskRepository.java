
package com.myworld.app.repository;

import com.myworld.app.entity.Task;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    // 로그인한 회원의 할 일 전체 조회
    List<Task> findByMemberIdOrderByCreatedAtDesc(
            Long memberId
    );

    // 특정 할 일이 본인 소유인지 확인하면서 조회
    Optional<Task> findByIdAndMemberId(
            Long id,
            Long memberId
    );

    // 전체 할 일 개수
    long countByMemberId(Long memberId);

    // 완료한 할 일 개수
    long countByMemberIdAndCompleted(
            Long memberId,
            boolean completed
    );

    // 회원별 할 일 전체 삭제
    void deleteByMemberId(Long memberId);
}
