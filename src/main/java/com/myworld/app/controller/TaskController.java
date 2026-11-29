
package com.myworld.app.controller;

import com.myworld.app.entity.Member;
import com.myworld.app.repository.MemberRepository;
import com.myworld.app.service.TaskService;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.NoSuchElementException;

@Controller
@RequestMapping("/tasks")
public class TaskController {

    private static final String CSRF_SESSION_KEY =
            "taskCsrfToken";

    private final TaskService taskService;
    private final MemberRepository memberRepository;

    private final SecureRandom secureRandom =
            new SecureRandom();

    public TaskController(
            TaskService taskService,
            MemberRepository memberRepository
    ) {
        this.taskService = taskService;
        this.memberRepository = memberRepository;
    }

    // =========================================
    // 1. 할 일 관리 페이지
    // =========================================

    @GetMapping
    public String tasksPage(
            HttpSession session,
            Model model
    ) {

        Long memberId = getMemberId(session);

        if (memberId == null) {
            return "redirect:/login";
        }

        Member member = requireApprovedMember(
                session, memberId
        );

        model.addAttribute(
                "tasks",
                taskService.getTasks(memberId)
        );

        model.addAttribute(
                "totalCount",
                taskService.getTotalCount(memberId)
        );

        model.addAttribute(
                "completedCount",
                taskService.getCompletedCount(memberId)
        );

        model.addAttribute(
                "pendingCount",
                taskService.getPendingCount(memberId)
        );

        model.addAttribute(
                "progressPercentage",
                taskService.getProgressPercentage(memberId)
        );

        model.addAttribute(
                "loginNickname",
                member.getNickname()
        );

        model.addAttribute(
                "csrfToken",
                getOrCreateCsrfToken(session)
        );

        return "tasks";
    }

    // =========================================
    // 2. 할 일 등록
    // =========================================

    @PostMapping
    public String createTask(
            @RequestParam String title,
            @RequestParam String csrfToken,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        Long memberId = requireMemberId(session);
        requireApprovedMember(session, memberId);
        validateCsrfToken(session, csrfToken);

        try {
            taskService.createTask(memberId, title);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "할 일이 등록되었습니다."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );
        }

        return "redirect:/tasks";
    }

    // =========================================
    // 3. 할 일 제목 수정
    // =========================================

    @PostMapping("/{taskId}/edit")
    public String updateTask(
            @PathVariable Long taskId,
            @RequestParam String title,
            @RequestParam String csrfToken,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        Long memberId = requireMemberId(session);
        requireApprovedMember(session, memberId);
        validateCsrfToken(session, csrfToken);

        try {
            taskService.updateTask(
                    memberId,
                    taskId,
                    title
            );

            redirectAttributes.addFlashAttribute(
                    "success",
                    "할 일이 수정되었습니다."
            );

        } catch (IllegalArgumentException |
                 NoSuchElementException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );
        }

        return "redirect:/tasks";
    }

    // =========================================
    // 4. 완료 / 미완료 전환
    // =========================================

    @PostMapping("/{taskId}/toggle")
    public String toggleTask(
            @PathVariable Long taskId,
            @RequestParam String csrfToken,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        Long memberId = requireMemberId(session);
        requireApprovedMember(session, memberId);
        validateCsrfToken(session, csrfToken);

        try {
            taskService.toggleCompleted(
                    memberId,
                    taskId
            );

        } catch (NoSuchElementException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );
        }

        return "redirect:/tasks";
    }

    // =========================================
    // 5. 할 일 삭제
    // =========================================

    @PostMapping("/{taskId}/delete")
    public String deleteTask(
            @PathVariable Long taskId,
            @RequestParam String csrfToken,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {

        Long memberId = requireMemberId(session);
        requireApprovedMember(session, memberId);
        validateCsrfToken(session, csrfToken);

        try {
            taskService.deleteTask(
                    memberId,
                    taskId
            );

            redirectAttributes.addFlashAttribute(
                    "success",
                    "할 일이 삭제되었습니다."
            );

        } catch (NoSuchElementException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );
        }

        return "redirect:/tasks";
    }

    // =========================================
    // 6. 로그인 회원 ID 확인
    // =========================================

    private Long getMemberId(HttpSession session) {

        Object memberId =
                session.getAttribute("loginMemberId");

        if (memberId instanceof Long id) {
            return id;
        }

        return null;
    }

    private Long requireMemberId(HttpSession session) {

        Long memberId = getMemberId(session);

        if (memberId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "로그인이 필요합니다."
            );
        }

        return memberId;
    }

    // =========================================
    // 7. 회원 계정 상태 확인
    // =========================================

    private Member requireApprovedMember(
            HttpSession session,
            Long memberId
    ) {

        Member member = memberRepository
                .findById(memberId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "회원 정보를 찾을 수 없습니다."
                        )
                );

        if (!member.isApproved()) {

            session.invalidate();

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "이용할 수 없는 계정입니다."
            );
        }

        return member;
    }

    // =========================================
    // 8. CSRF 토큰 생성
    // =========================================

    private String getOrCreateCsrfToken(
            HttpSession session
    ) {

        Object existing =
                session.getAttribute(CSRF_SESSION_KEY);

        if (existing instanceof String token
                && !token.isBlank()) {
            return token;
        }

        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);

        String token = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);

        session.setAttribute(
                CSRF_SESSION_KEY,
                token
        );

        return token;
    }

    // =========================================
    // 9. CSRF 토큰 검증
    // =========================================

    private void validateCsrfToken(
            HttpSession session,
            String submittedToken
    ) {

        Object stored =
                session.getAttribute(CSRF_SESSION_KEY);

        if (!(stored instanceof String expected)
                || submittedToken == null) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "유효하지 않은 요청입니다."
            );
        }

        boolean matches = MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                submittedToken.getBytes(StandardCharsets.UTF_8)
        );

        if (!matches) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "유효하지 않은 요청입니다."
            );
        }
    }
}
