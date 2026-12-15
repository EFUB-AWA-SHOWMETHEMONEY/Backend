package efub.awa.moamoa.quiz.dto.request;

import jakarta.validation.constraints.NotNull;

public record QuizAnswerRequest(
        @NotNull(message = "제출하려는 정답이 필요합니다.") Boolean answer
) {
}
