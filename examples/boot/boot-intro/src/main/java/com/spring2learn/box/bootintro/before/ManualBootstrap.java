package com.spring2learn.box.bootintro.before;

import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

// @step:manual
/** Before: wiring the context, the servlet container and the DispatcherServlet by hand. */
public class ManualBootstrap {

    @EnableWebMvc                    // + Jackson, DataSource, transactions… all declared by hand
    static class WebConfig {         // (registered explicitly below, so it isn't a scanned @Configuration)
    }

    public static void main(String[] args) throws Exception {
        var spring = new AnnotationConfigWebApplicationContext();
        spring.register(WebConfig.class);

        Tomcat tomcat = new Tomcat();                       // the server, by hand
        tomcat.setPort(8080);
        tomcat.getConnector();
        Context web = tomcat.addContext("", null);
        Tomcat.addServlet(web, "dispatcher", new DispatcherServlet(spring)); // the front controller, by hand
        web.addServletMappingDecoded("/", "dispatcher");
        tomcat.start();
        tomcat.getServer().await();
    }
}
// @end
