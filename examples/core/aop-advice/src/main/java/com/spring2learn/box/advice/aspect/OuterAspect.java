package com.spring2learn.box.advice.aspect;

import com.spring2learn.box.advice.Trace;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

// @step:order
@Aspect
@Component
@Order(1) // lower value = higher precedence: first on the way in, last on the way out
public class OuterAspect {
    private final Trace trace;

    public OuterAspect(Trace trace) {
        this.trace = trace;
    }

    @Around("execution(* com.spring2learn.box.advice.PaymentService.charge(..))")
    public Object security(ProceedingJoinPoint pjp) throws Throwable {
        trace.add("outer in");
        try {
            return pjp.proceed();
        } finally {
            trace.add("outer out");
        }
    }
}
// @end
