package com.spring2learn.box.aop.aspect;

import org.aspectj.lang.annotation.Pointcut;

// @step:pointcuts
/** Named pointcuts: WHERE the advice applies. Reusable from any aspect. */
public class BoxPointcuts {

    @Pointcut("execution(public * com.spring2learn.box.aop.service.*Service.*(..))")
    public void serviceLayer() { }     // any public method of a class ending in "Service"

    @Pointcut("@annotation(com.spring2learn.box.aop.Tracked)")
    public void tracked() { }          // any method annotated with @Tracked

    @Pointcut("serviceLayer() && args(athlete, ..)")
    public void serviceCallFor(String athlete) { } // combined, and binds the first argument
}
// @end
