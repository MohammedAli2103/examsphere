package com.examsphere.modules.evaluation.strategy;

import com.examsphere.modules.execution.entity.StudentAnswer;
import com.examsphere.modules.questionbank.entity.McqQuestion;
import com.examsphere.modules.questionbank.entity.QuestionOption;
import com.examsphere.modules.questionbank.enums.QuestionType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class McqEvaluationStrategy implements EvaluationStrategy<McqQuestion> {

    @Override
    public Set<QuestionType> supportedTypes() {
        return Set.of(QuestionType.MCQ_SINGLE, QuestionType.MCQ_MULTIPLE);
    }

    @Override
    public boolean isAutomatic() {
        return true;
    }

    @Override
    public BigDecimal evaluate(McqQuestion question,
                               StudentAnswer answer,
                               BigDecimal allocatedMarks,
                               boolean negativeMarkingEnabled) {
        if (answer == null || answer.getSelectedOptionIds() == null || answer.getSelectedOptionIds().isEmpty()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        Set<Long> correctOptionIds = question.getOptions().stream()
                .filter(QuestionOption::isCorrect)
                .map(QuestionOption::getId)
                .collect(Collectors.toSet());

        Set<Long> selected = answer.getSelectedOptionIds();

        if (selected.equals(correctOptionIds)) {
            return allocatedMarks.setScale(2, RoundingMode.HALF_UP);
        }

        if (question.isAllowMultiple() && question.isPartialMarking() && !correctOptionIds.isEmpty()) {
            boolean hasWrongSelection = selected.stream().anyMatch(id -> !correctOptionIds.contains(id));
            if (!hasWrongSelection) {
                long matched = selected.stream().filter(correctOptionIds::contains).count();
                return allocatedMarks.multiply(BigDecimal.valueOf(matched))
                        .divide(BigDecimal.valueOf(correctOptionIds.size()), 2, RoundingMode.HALF_UP);
            }
        }

        if (negativeMarkingEnabled && question.getNegativeMarks() != null
                && question.getNegativeMarks().compareTo(BigDecimal.ZERO) > 0) {
            return question.getNegativeMarks().negate().setScale(2, RoundingMode.HALF_UP);
        }

        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
}
