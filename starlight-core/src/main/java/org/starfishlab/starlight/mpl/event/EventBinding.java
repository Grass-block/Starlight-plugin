package org.starfishlab.starlight.mpl.event;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
public @interface EventBinding {
    int priority() default 0;
    boolean required() default false;
}
