package efub.awa.moamoa.quiz.controller;

import efub.awa.moamoa.global.common.response.ApiResponse;
import efub.awa.moamoa.quiz.dto.request.QuizAnswerRequest;
import efub.awa.moamoa.quiz.dto.response.QuizListResponse;
import efub.awa.moamoa.quiz.dto.response.QuizResponse;
import efub.awa.moamoa.quiz.service.DailyQuizService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/quiz")
@RequiredArgsConstructor
public class DailyQuizController {

    private final DailyQuizService dailyQuizService;

    @GetMapping("/today")
    public ResponseEntity<ApiResponse<QuizListResponse>> getTodayQuizzes(@AuthenticationPrincipal Long memberId) {
        log.info("오늘의 퀴즈 목록 조회 API - memberId: {}", memberId);

        QuizListResponse response = dailyQuizService.getTodayQuizzes(memberId);
        return ResponseEntity.ok(ApiResponse.success("퀴즈 목록 조회 요청이 성공했습니다.", response));
    }

    @PostMapping("/today/{quizId}")
    public ResponseEntity<ApiResponse<QuizResponse>> submitAnswer(@AuthenticationPrincipal Long memberId,
                                                                  @PathVariable Long quizId,
                                                                  @Valid @RequestBody QuizAnswerRequest request) {
        log.info("퀴즈 정답 제출 API - memberId: {}, quizId: {}, answer: {}", memberId, quizId, request.answer());

        QuizResponse response = dailyQuizService.submit(memberId, quizId, request.answer());
        return ResponseEntity.ok(ApiResponse.success("퀴즈 정답 제출 요청이 성공했습니다.", response));
    }
}
