package com.lawding.feedback.controller.admin;

import com.lawding.feedback.dto.FeedbackDto;
import com.lawding.feedback.service.FeedbackService;
import com.lawding.global.common.dto.response.ApiResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 관리자용 피드백 목록 조회.
 * <p>
 * 2026-12-18 부터 공개 경로 {@code GET /v1/feedback} 은 막고, 관리자 API
 * {@code GET /admin/feedbacks} (Nginx {@code www.lawding.net/v1/admin/feedbacks}, Basic Auth 뒤)로만 조회합니다.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/feedbacks")
public class FeedbackAdminController {

    private final FeedbackService feedbackService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<FeedbackDto>>> getAllFeedback() {
        List<FeedbackDto> feedbackList = feedbackService.getAllFeedback();
        log.info("피드백 전체 조회 완료: 총 {}건", feedbackList.size());
        return ResponseEntity.ok(ApiResponse.ok(feedbackList));
    }
}
