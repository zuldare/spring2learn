package com.spring2learn.box.scopes;

import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

// @step:lazy
@Component
@Lazy // not created at startup, only the first time someone asks for it
public class LazyReport {
    public static final AtomicBoolean CREATED = new AtomicBoolean();

    public LazyReport() {
        CREATED.set(true); // imagine an expensive monthly report being prepared here
    }
}
// @end
