package org.starfishlab.starlight.util;

import me.gb2022.commons.compatibility.APIIncompatibleException;

import java.lang.reflect.Method;

public interface Compatibility {
    static void reversed(String msg, Runnable action) {
        try {
            action.run();
        } catch (APIIncompatibleException ignored) {
            return;
        }

        throw new APIIncompatibleException(msg);
    }

    static void requireClass(ClassAssertion supplier) {
        try {
            supplier.get();
        } catch (Throwable e) {
            throw new APIIncompatibleException("Missing class: " + e.getMessage());
        }
    }

    static void requireMethod(MethodAssertion supplier) {
        try {
            supplier.get();
        } catch (Throwable e) {
            throw new APIIncompatibleException("Missing method: " + e.getMessage());
        }
    }

    static void assertion(boolean complete) {
        if (!complete) {
            throw new APIIncompatibleException("Assertion failed");
        }
    }

    interface MethodAssertion {
        Method get() throws NoSuchMethodException;
    }

    interface ClassAssertion {
        Class<?> get() throws ClassNotFoundException;
    }
}
