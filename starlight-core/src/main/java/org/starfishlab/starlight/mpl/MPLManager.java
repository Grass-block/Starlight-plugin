package org.starfishlab.starlight.mpl;

import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

//todo: add injection
public final class MPLManager {
    private final Map<Class<?>, Object> apis = new HashMap<>();
    private final Map<Class<?>, Set<Class<?>>> compositeClasses = new HashMap<>();
    private static APIEnvironment environment;

    public static APIEnvironment environment() {
        return environment;
    }

    public <I> void registerAPI(Class<I> type, I impl) {
        this.apis.put(type, impl);
    }

    public void bindAPI(Object o) {
        var target = o.getClass();
        for (var f : target.getDeclaredFields()) {
            f.setAccessible(true);

            if (!f.isAnnotationPresent(WireAPI.class)) {
                continue;
            }

            var api = f.getType();

            if (!this.apis.containsKey(api)) {
                throw new IllegalArgumentException("API " + api + " is not registered!");
            }

            try {
                f.set(o, this.apis.get(api));
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public static void setEnvironment(APIEnvironment environment) {
        MPLManager.environment = environment;
    }

    public void registerCompositeAPI(Class<?>... target) {
        for (var c: target) {
            if (!c.isAnnotationPresent(Composition.class)) {
                throw new IllegalArgumentException("Composite class " + c.getName() + " is not annotated with @Composition");
            }

            var targetType = c.getAnnotation(Composition.class).target();

            this.compositeClasses.computeIfAbsent(targetType, k -> new HashSet<>()).add(c);
        }
    }

    public Set<Object> createComposite(Object target) {
        var type = target.getClass();

        if (!this.compositeClasses.containsKey(type)) {
            return Set.of();
        }

        var result = new HashSet<>();

        for (var c : this.compositeClasses.get(type)) {
            Object o;

            try {
                o = c.getDeclaredConstructor().newInstance();
            } catch (InvocationTargetException | InstantiationException | IllegalAccessException |
                     NoSuchMethodException e) {
                continue;
            }


            try {
                for (var f : type.getDeclaredFields()) {
                    if (f.isAnnotationPresent(CompositionInject.class)) {
                        f.setAccessible(true);
                        f.set(o, target);
                    }
                }
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }

            result.add(o);
        }

        return result;
    }
}
