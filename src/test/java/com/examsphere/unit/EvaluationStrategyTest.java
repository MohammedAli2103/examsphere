package com.examsphere.unit;

import com.examsphere.modules.academic.entity.Course;
import com.examsphere.modules.academic.entity.Department;
import com.examsphere.modules.academic.entity.Semester;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.common.TestEntitySupport;
import com.examsphere.modules.evaluation.strategy.DescriptiveEvaluationStrategy;
import com.examsphere.modules.evaluation.strategy.McqEvaluationStrategy;
import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.exam.enums.EligibilityType;
import com.examsphere.modules.examsecurity.entity.SecurityPolicy;
import com.examsphere.modules.execution.entity.ExamAttempt;
import com.examsphere.modules.execution.entity.StudentAnswer;
import com.examsphere.modules.paperbuilder.entity.QuestionPaper;
import com.examsphere.modules.questionbank.entity.DescriptiveQuestion;
import com.examsphere.modules.questionbank.entity.McqQuestion;
import com.examsphere.modules.questionbank.enums.DifficultyLevel;
import com.examsphere.modules.result.entity.ExamResult;
import com.examsphere.modules.user.entity.FacultyProfile;
import com.examsphere.modules.user.entity.StudentProfile;
import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.enums.Role;
import com.examsphere.common.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EvaluationStrategyTest {

    private final McqEvaluationStrategy mcqStrategy = new McqEvaluationStrategy();
    private final DescriptiveEvaluationStrategy descStrategy = new DescriptiveEvaluationStrategy();

    private McqQuestion buildMcq(boolean allowMultiple, boolean partial, String negativeMarks) {
        Department dept = new Department("CSE", "CS", "");
        Course course = new Course("BTECH", "B.Tech", 8, dept);
        Semester sem = new Semester(course, 4, "2026-27");
        Subject sub = new Subject("CS401", "Java", 4, sem, "");
        FacultyProfile fac = new FacultyProfile(new User("prof", "p@e.edu", "Prof", "h", Role.FACULTY), "F1", "Prof", null);

        McqQuestion mcq = new McqQuestion(sub, fac, DifficultyLevel.MEDIUM, "OOP", "Prompt",
                new BigDecimal("4.00"), allowMultiple, new BigDecimal(negativeMarks), partial);
        mcq.replaceOptions(List.of(
                new McqQuestion.OptionDraft("Opt A", true),
                new McqQuestion.OptionDraft("Opt B", allowMultiple),
                new McqQuestion.OptionDraft("Opt C", false)
        ));
        TestEntitySupport.setId(mcq.getOptions().get(0), 101L);
        TestEntitySupport.setId(mcq.getOptions().get(1), 102L);
        TestEntitySupport.setId(mcq.getOptions().get(2), 103L);
        return mcq;
    }

    @Test
    void gradesCorrectSingleMcqFullMarks() {
        McqQuestion mcq = buildMcq(false, false, "1.00");
        StudentAnswer ans = new StudentAnswer(null, mcq);
        ans.updateResponse(Set.of(101L), null, false, Instant.now());

        BigDecimal score = mcqStrategy.evaluate(mcq, ans, new BigDecimal("4.00"), true);
        assertThat(score).isEqualByComparingTo("4.00");
    }

    @Test
    void gradesIncorrectMcqWithNegativeMarking() {
        McqQuestion mcq = buildMcq(false, false, "1.00");
        StudentAnswer ans = new StudentAnswer(null, mcq);
        ans.updateResponse(Set.of(103L), null, false, Instant.now());

        BigDecimal score = mcqStrategy.evaluate(mcq, ans, new BigDecimal("4.00"), true);
        assertThat(score).isEqualByComparingTo("-1.00");
    }

    @Test
    void gradesPartialMultipleChoiceMcq() {
        McqQuestion mcq = buildMcq(true, true, "0.00");
        StudentAnswer ans = new StudentAnswer(null, mcq);
        ans.updateResponse(Set.of(101L), null, false, Instant.now());

        BigDecimal score = mcqStrategy.evaluate(mcq, ans, new BigDecimal("4.00"), true);
        assertThat(score).isEqualByComparingTo("2.00");
    }

    @Test
    void descriptiveValidationRejectsMarksAboveMaximum() {
        assertThatThrownBy(() -> descStrategy.validateAwardedMarks(new BigDecimal("11"), new BigDecimal("10")))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> descStrategy.validateAwardedMarks(new BigDecimal("-1"), new BigDecimal("10")))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void examResultCalculatesPercentageGradeAndPassFail() {
        Department dept = new Department("CSE", "CS", "");
        Course course = new Course("BTECH", "B.Tech", 8, dept);
        Semester sem = new Semester(course, 4, "2026-27");
        Subject sub = new Subject("CS401", "Java", 4, sem, "");
        FacultyProfile fac = new FacultyProfile(new User("prof", "p@e.edu", "Prof", "h", Role.FACULTY), "F1", "Prof", null);
        DescriptiveQuestion q = new DescriptiveQuestion(sub, fac, DifficultyLevel.EASY, "T", "P", new BigDecimal("50"), "R", 100);
        TestEntitySupport.setId(q, 1L);
        QuestionPaper paper = new QuestionPaper("P1", sub, fac, "");
        paper.addQuestion(q, new BigDecimal("50"));
        paper.finalizePaper();
        SecurityPolicy pol = new SecurityPolicy("Def", 3, 8, true, true, true, true, true, true, 1200L, 15, true, true);
        Examination exam = new Examination("Final", sub, paper, fac, pol,
                Instant.now().minus(10, ChronoUnit.MINUTES), Instant.now().plus(50, ChronoUnit.MINUTES),
                60, new BigDecimal("20"), true, false, "", EligibilityType.ALL_ENROLLED, null);
        StudentProfile student = new StudentProfile(new User("s1", "s1@e.edu", "S1", "h", Role.STUDENT), "STU-1", 2026);
        ExamAttempt attempt = new ExamAttempt(exam, student, Instant.now(), Instant.now().plus(60, ChronoUnit.MINUTES), "1.1.1.1", "sess", "1");

        ExamResult result = new ExamResult(attempt);
        result.updateScores(new BigDecimal("43"), new BigDecimal("50"), new BigDecimal("20"), false);

        assertThat(result.getPercentage()).isEqualByComparingTo("86.00");
        assertThat(result.getGrade()).isEqualTo("A");
        assertThat(result.isPassed()).isTrue();
    }
}
