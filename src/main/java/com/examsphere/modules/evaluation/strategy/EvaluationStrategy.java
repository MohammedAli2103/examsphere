package com.examsphere.modules.evaluation.strategy;

import com.examsphere.modules.execution.entity.StudentAnswer;
import com.examsphere.modules.questionbank.entity.Question;
import com.examsphere.modules.questionbank.enums.QuestionType;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Polymorphic evaluation contract for grading distinct {@link Question} subtypes.
 */
public interface EvaluationStrategy<Q extends Question> {

    Set<QuestionType> supportedTypes();

    BigDecimal evaluate(Q question, StudentAnswer answer, BigDecimal allocatedMarks, boolean negativeMarkingEnabled);

    boolean isAutomatic();
}
