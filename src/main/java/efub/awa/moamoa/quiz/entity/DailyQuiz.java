package efub.awa.moamoa.quiz.entity;

import efub.awa.moamoa.global.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Getter
@Table(name = "daily_quiz")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DailyQuiz extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "question", nullable = false)
    private String question;

    @Column(name = "answer", nullable = false)
    private Boolean answer;

    @Column(name = "explanation", nullable = false, length = 500)
    private String explanation;

    @Column(name = "quiz_date", nullable = false)
    private LocalDate quizDate;

    @Builder
    private DailyQuiz(String question, Boolean answer, String explanation, LocalDate quizDate) {
        this.question = question;
        this.answer = answer;
        this.explanation = explanation;
        this.quizDate = quizDate;
    }
}
