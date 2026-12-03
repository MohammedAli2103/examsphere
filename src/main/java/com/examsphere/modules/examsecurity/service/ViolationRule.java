package com.examsphere.modules.examsecurity.service;

import com.examsphere.modules.examsecurity.entity.SecurityPolicy;
import com.examsphere.modules.examsecurity.enums.SecurityEventType;

/**
 * Functional interface for evaluating policy-configurable violation scoring rules.
 */
@FunctionalInterface
public interface ViolationRule {

    int evaluatePoints(SecurityEventType eventType, SecurityPolicy policy);
}
