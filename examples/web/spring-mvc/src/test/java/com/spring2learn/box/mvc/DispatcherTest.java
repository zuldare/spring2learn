package com.spring2learn.box.mvc;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.servlet.DispatcherServlet;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT) // a real embedded Tomcat
class DispatcherTest {
    @Autowired DispatcherServlet dispatcher;
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings;
    @Autowired ThymeleafViewResolver viewResolver; // one of the ViewResolvers Boot registers

    // @step:front-controller
    @Test
    void springBootRegistersTheFrontControllerAndItsHelpers() throws Exception {
        assertThat(dispatcher).isNotNull();                                  // one servlet for every URL
        assertThat(mappings.getHandlerMethods().keySet())                    // URL → controller method
            .anySatisfy(info -> assertThat(info.toString()).contains("/schedule/classes/{id}"));
        assertThat(viewResolver.resolveViewName("schedule", java.util.Locale.ENGLISH)) // name → view
            .isNotNull();
    }
    // @end
}
