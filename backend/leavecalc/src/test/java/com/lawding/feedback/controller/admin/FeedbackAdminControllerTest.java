package com.lawding.feedback.controller.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lawding.feedback.dto.FeedbackDto;
import com.lawding.feedback.entity.FeedbackStatus;
import com.lawding.feedback.entity.FeedbackType;
import com.lawding.feedback.service.FeedbackService;
import com.lawding.global.common.dto.response.ApiResponse;
import com.lawding.global.common.enums.Platform;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

/**
 * 관리자 피드백 목록 조회(GET /admin/feedbacks) — 공개 GET /feedback 에서 분리된 조회 경로.
 */
class FeedbackAdminControllerTest {

    private final FeedbackService feedbackService = mock(FeedbackService.class);
    private final FeedbackAdminController controller = new FeedbackAdminController(feedbackService);

    @Test
    @DisplayName("전체 피드백을 ApiResponse 로 감싸 내려준다")
    void returnsAllFeedback() {
        FeedbackDto dto = FeedbackDto.builder()
            .id(1L)
            .platform(Platform.WEB)
            .type(FeedbackType.IMPROVEMENT)
            .content("로그인이 불편해요")
            .email("user@example.com")
            .rating(4)
            .calculationId(null)
            .status(FeedbackStatus.RECEIVED)
            .createdAt(LocalDateTime.of(2026, 12, 17, 12, 0))
            .build();
        when(feedbackService.getAllFeedback()).thenReturn(List.of(dto));

        ResponseEntity<ApiResponse<List<FeedbackDto>>> response = controller.getAllFeedback();

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getStatus()).isEqualTo("success");
        assertThat(response.getBody().getData()).containsExactly(dto);
        verify(feedbackService).getAllFeedback();
    }
}
