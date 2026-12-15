package efub.awa.moamoa.quiz.dto.response;

import efub.awa.moamoa.quiz.entity.DailyQuiz;
import efub.awa.moamoa.quiz.entity.DailyQuizAttempt;

public record QuizResponse(
        Long quizId,
        String question,
        Boolean isSolved,
        Boolean isCorrect,
        Boolean answer,
        String explanation
) {
    //풀지 않은 문제는 정답 노출 금지: isCorrect, answer, explanation을 모두 null로 둔다.
    public static QuizResponse of(DailyQuiz quiz, DailyQuizAttempt attempt) {
        if (attempt == null) {
            return new QuizResponse(quiz.getId(), quiz.getQuestion(), false, null, null, null);
        }
        return new QuizResponse(
                quiz.getId(),
                quiz.getQuestion(),
                true,
                attempt.isCorrect(),
                quiz.getAnswer(),
                quiz.getExplanation()
        );
    }
}
