package com.example.spacecatsmarket.feature;

import com.example.spacecatsmarket.exception.FeatureNotAvailableException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class FeatureToggleAspect {

    private final FeatureToggleService featureToggleService;

    public FeatureToggleAspect(FeatureToggleService featureToggleService) {
        this.featureToggleService = featureToggleService;
    }

    @Around("@annotation(toggle)")
    public Object checkFeature(ProceedingJoinPoint joinPoint, FeatureToggle toggle) throws Throwable {
        if (!featureToggleService.isEnabled(toggle.value())) {
            throw new FeatureNotAvailableException(toggle.value());
        }
        return joinPoint.proceed();
    }
}
