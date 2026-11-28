package com.spring2learn.box.advice.aspect;

import com.spring2learn.box.advice.TransientGatewayException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

// @step:retry
@Aspect
@Component
public class RetryAspect {
    static final int MAX_ATTEMPTS = 3;

    @Around("execution(* com.spring2learn.box.advice.GatewayClient.send(..))")
    public Object retry(ProceedingJoinPoint pjp) throws Throwable {
        for (int attempt = 1; ; attempt++) {
            try {
                return pjp.proceed();                       // @Around may call proceed() several times…
            } catch (TransientGatewayException e) {
                if (attempt == MAX_ATTEMPTS) {
                    throw e;                                // …or swallow, replace or rethrow the exception
                }
            }
        }
    }
}
// @end
