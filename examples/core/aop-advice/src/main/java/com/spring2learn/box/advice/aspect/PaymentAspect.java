package com.spring2learn.box.advice.aspect;

import com.spring2learn.box.advice.CardDeclinedException;
import com.spring2learn.box.advice.Trace;
import java.math.BigDecimal;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.After;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(2) // runs inside OuterAspect (@Order(1))
public class PaymentAspect {
    private final Trace trace;

    public PaymentAspect(Trace trace) {
        this.trace = trace;
    }

    @Pointcut("execution(* com.spring2learn.box.advice.PaymentService.charge(..))")
    void charge() { }

    // @step:before
    @Before("charge() && args(athlete, amount)")          // binds the arguments by name
    public void validate(String athlete, BigDecimal amount) {
        trace.add("before");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be positive"); // the only way to stop the call
        }
    }
    // @end

    // @step:after-returning
    @AfterReturning(pointcut = "charge()", returning = "receipt")
    public void sent(JoinPoint jp, String receipt) {      // only when the method RETURNS normally
        trace.add("afterReturning " + receipt);
    }

    @AfterThrowing(pointcut = "charge()", throwing = "ex")
    public void alert(CardDeclinedException ex) {         // only for THIS exception type; it still propagates
        trace.add("afterThrowing " + ex.getMessage());
    }

    @After("charge()")
    public void done() {                                   // always, like finally
        trace.add("after");
    }
    // @end

    // @step:around
    @Around("charge()")
    public Object time(ProceedingJoinPoint pjp) throws Throwable {
        trace.add("around in");
        long start = System.nanoTime();
        try {
            return pjp.proceed();                          // call the next advice / the target; RETURN its result
        } finally {
            trace.add("around out " + (System.nanoTime() - start >= 0));
        }
    }
    // @end
}
