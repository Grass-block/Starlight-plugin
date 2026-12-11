package me.gb2022.qlib.command.ast;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
public @interface NodeCommand {
    String[] name();

    String permission() default "";

    boolean playerOnly() default false;
}
