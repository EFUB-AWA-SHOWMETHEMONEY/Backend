package efub.awa.moamoa.quiz.repository;

import efub.awa.moamoa.quiz.entity.DailyQuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DailyQuizAttemptRepository extends JpaRepository<DailyQuizAttempt, Long> {

    //회원의 시도 내역을 한 번의 쿼리로 모두 조회 (목록 조회 시 N+1 방지)
    List<DailyQuizAttempt> findAllByMemberId(Long memberId);

    boolean existsByQuizIdAndMemberId(Long quizId, Long memberId);
}
