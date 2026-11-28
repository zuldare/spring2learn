package com.spring2learn.box.aop.aspect;

import java.util.Arrays;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

// @step:aspect
@Aspect      // this class holds advice…
@Component   // …and must still be a bean (@Aspect alone is not picked up by the scan)
public class AuditAspect {
    private final AuditLog log;

    public AuditAspect(AuditLog log) {
        this.log = log;
    }

    @Before("com.spring2learn.box.aop.aspect.BoxPointcuts.serviceLayer()") // WHEN + WHERE
    public void audit(JoinPoint jp) {                                       // WHAT
        log.add(jp.getSignature().getDeclaringType().getSimpleName() + "." + jp.getSignature().getName()
            + Arrays.toString(jp.getArgs()));
    }

    @Before("com.spring2learn.box.aop.aspect.BoxPointcuts.tracked()")
    public void tracked(JoinPoint jp) {
        log.add("tracked:" + jp.getSignature().getName());
    }
}
// @end
