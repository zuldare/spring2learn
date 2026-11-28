package com.spring2learn.box.lifecycle;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.aopalliance.intercept.MethodInterceptor;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.factory.config.BeanPostProcessor;

// @step:proxy
/** After initialization, swaps every @Audited bean for a proxy: how AOP and @Transactional get in. */
public class AuditingPostProcessor implements BeanPostProcessor {
    public static final List<String> AUDIT = new CopyOnWriteArrayList<>();

    @Override
    public Object postProcessAfterInitialization(Object bean, String name) {
        if (!bean.getClass().isAnnotationPresent(Audited.class)) {
            return bean;
        }
        ProxyFactory factory = new ProxyFactory(bean);
        factory.setProxyTargetClass(true);                        // subclass proxy (CGLIB)
        factory.addAdvice((MethodInterceptor) call -> {
            AUDIT.add(call.getMethod().getName());
            return call.proceed();
        });
        return factory.getProxy();                                // the context keeps THIS object
    }
}
// @end
