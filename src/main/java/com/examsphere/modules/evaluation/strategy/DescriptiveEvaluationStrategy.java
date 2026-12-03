package com.examsphere.modules.evaluation.strategy;

import com.examsphere.common.exception.ValidationException;
import com.examsphere.modules.execution.entity.StudentAnswer;
import com.examsphere.modules.questionbank.entity.DescriptiveQuestion;
import com.examsphere.modules.questionbank.enums.QuestionType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;

@Component
public class DescriptiveEvaluationStrategy implements EvaluationStrategy<DescriptiveQuestion> {

    @Override
    public Set<QuestionType> supportedTypes() {
        return Set.of(QuestionType.DESCRIPTIVE);
    }

    @Override
    public boolean isAutomatic() {
        return false;
    }

    @Override
    public BigDecimal evaluate(DescriptiveQuestion question,
                               StudentAnswer answer,
                               BigDecimal allocatedMarks,
                               boolean negativeMarkingEnabled) {
        if (answer != null && answer.isEvaluated() && answer.getAwardedMarks() != null) {
            validateAwardedMarks(answer.getAwardedMarks(), allocatedMarks);
            return answer.getAwardedMarks().setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public void validateAwardedMarks(BigDecimal awarded, BigDecimal allocatedMarks) {
        if (awarded == null || awarded.compareTo(BigDecimal.ZERO) < 0 || awarded.compareTo(allocatedMarks) > 0) {
            throw new ValidationException("Awarded marks must be between 0 and " + allocatedMarks + ".");
        }
    }
}
