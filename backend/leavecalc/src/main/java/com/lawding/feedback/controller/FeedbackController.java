package com.lawding.feedback.controller;

import com.lawding.feedback.dto.request.FeedbackRequest;
import com.lawding.feedback.service.FeedbackService;
import com.lawding.global.common.enums.Platform;
import com.lawding.global.common.dto.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 피드백 작성 (일반 사용자용).
 * 목록 조회는 관리자용 {@code GET /admin/feedbacks} (FeedbackAdminController) 로 분리되어 있습니다.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/feedback")
public class FeedbackController {

    private final FeedbackService feedbackService;

    @PostMapping
    public ResponseEntity<ApiResponse<Void>> createFeedback(
        @Valid @RequestBody FeedbackRequest request,
        @RequestHeader(value = "X-Platform") Platform platform,
        @RequestHeader(value = "X-Test", required = false) Boolean isTest) {
        log.debug("피드백 요청 수신 : {}, platform = {} isTest = {}", request, platform, isTest);
        feedbackService.createFeedback(request, platform, isTest);
        return ResponseEntity.ok(ApiResponse.okMessage("피드백이 등록되었습니다."));
    }
}
