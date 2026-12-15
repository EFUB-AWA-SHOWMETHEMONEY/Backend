package efub.awa.moamoa.quiz.repository;

import efub.awa.moamoa.quiz.entity.DailyQuiz;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DailyQuizRepository extends JpaRepository<DailyQuiz, Long> {

    //quiz_date로 필터링하지 않고 항상 id 오름차순으로 전체 조회
    List<DailyQuiz> findAllByOrderByIdAsc();
}
