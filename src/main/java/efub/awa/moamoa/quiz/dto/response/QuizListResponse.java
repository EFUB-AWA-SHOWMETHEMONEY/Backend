package efub.awa.moamoa.quiz.dto.response;

import java.util.List;

public record QuizListResponse(
        List<QuizResponse> quizzes,
        int totalCount
) {
    public static QuizListResponse of(List<QuizResponse> quizzes) {
        return new QuizListResponse(quizzes, quizzes.size());
    }
}
