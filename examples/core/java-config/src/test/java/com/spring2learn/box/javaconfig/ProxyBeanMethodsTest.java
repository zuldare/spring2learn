package com.spring2learn.box.javaconfig;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class ProxyBeanMethodsTest {

    // @step:cglib
    @Test
    void theConfigurationIsAProxyThatReturnsTheSingleton() {
        try (var ctx = new AnnotationConfigApplicationContext(PricingConfig.class)) {
            PriceList shared = ctx.getBean(PriceList.class);

            assertThat(ctx.getBean(MembershipService.class).prices()).isSameAs(shared);
            assertThat(ctx.getBean(DropInService.class).prices()).isSameAs(shared);
            assertThat(ctx.getBean(PricingConfig.class).getClass().getName())
                .contains("$$SpringCGLIB$$");          // a generated subclass of PricingConfig
        }
    }
    // @end

    // @step:lite-test
    @Test
    void inLiteModeAnInterBeanCallIsJustACall() {
        try (var ctx = new AnnotationConfigApplicationContext(LitePricingConfig.class)) {
            PriceList bean = ctx.getBean(PriceList.class);

            assertThat(ctx.getBean(MembershipService.class).prices()).isNotSameAs(bean); // a stray copy
            assertThat(ctx.getBean(DropInService.class).prices()).isSameAs(bean);        // parameter: the bean
            assertThat(ctx.getBean(LitePricingConfig.class).getClass())
                .isEqualTo(LitePricingConfig.class);   // no proxy
        }
    }
    // @end
}
