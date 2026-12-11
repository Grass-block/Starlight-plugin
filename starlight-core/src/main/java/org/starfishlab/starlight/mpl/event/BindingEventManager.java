package org.starfishlab.starlight.mpl.event;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * Keeps event resolver registrations and discovers methods marked with {@link EventBinding}.
 */
public final class BindingEventManager {
    private static final Logger LOGGER = Logger.getLogger(BindingEventManager.class.getName());

    private final Map<Class<?>, Object> eventResolvers = new HashMap<>();
    private final Map<Object, List<BoundHandler>> eventListeners = new IdentityHashMap<>();

    /**
     * Registers the object responsible for producing or adapting an event type. A later
     * registration for the same type replaces the previous resolver.
     */
    public void registerEventResolver(Class<?> eventType, Object resolver) {
        Objects.requireNonNull(eventType, "eventType");
        Objects.requireNonNull(resolver, "resolver");
        Object previous = this.eventResolvers.put(eventType, resolver);
        if (previous != null) {
            LOGGER.warning("Replacing EventResolver for " + eventType.getName() + " ("
                    + previous.getClass().getName() + " -> " + resolver.getClass().getName() + ")");
        }
    }

    public Object unregisterEventResolver(Class<?> eventType) {
        return this.eventResolvers.remove(Objects.requireNonNull(eventType, "eventType"));
    }

    public Object getEventResolver(Class<?> eventType) {
        return this.eventResolvers.get(Objects.requireNonNull(eventType, "eventType"));
    }

    /** Returns whether a resolver is registered for this exact event type. */
    public boolean isEventOverridden(Class<?> eventType) {
        return this.eventResolvers.containsKey(Objects.requireNonNull(eventType, "eventType"));
    }

    /**
     * Scans public and declared methods on the listener class hierarchy. Static handlers
     * need no listener instance; instance handlers are invoked against the supplied object.
     * Registration fails without changing the current registration if any required handler
     * has no resolver for its event parameter type.
     */
    public boolean registerListener(Object listener) {
        Objects.requireNonNull(listener, "listener");
        if (this.eventListeners.containsKey(listener)) {
            return true;
        }

        List<BoundHandler> handlers = scanHandlers(listener.getClass());
        for (BoundHandler handler : handlers) {
            if (handler.f_binding.required() && !this.isEventOverridden(handler.f_eventType)) {
                return false;
            }
        }
        this.eventListeners.put(listener, handlers);
        return true;
    }

    public boolean unregisterListener(Object listener) {
        return this.eventListeners.remove(Objects.requireNonNull(listener, "listener")) != null;
    }

    /** Returns the discovered event handler methods for a registered listener. */
    public List<Method> getListenerHandlers(Object listener) {
        List<BoundHandler> handlers = this.eventListeners.get(Objects.requireNonNull(listener, "listener"));
        if (handlers == null) {
            return Collections.emptyList();
        }
        List<Method> methods = new ArrayList<>();
        for (BoundHandler handler : handlers) {
            methods.add(handler.f_method);
        }
        return Collections.unmodifiableList(methods);
    }

    private static List<BoundHandler> scanHandlers(Class<?> listenerType) {
        Map<String, Method> methods = new HashMap<>();
        for (Class<?> type = listenerType; type != null && type != Object.class; type = type.getSuperclass()) {
            for (Method method : type.getDeclaredMethods()) {
                if (method.isAnnotationPresent(EventBinding.class)) {
                    methods.putIfAbsent(method.toGenericString(), method);
                }
            }
        }

        List<BoundHandler> handlers = new ArrayList<>();
        for (Method method : methods.values()) {
            if (method.getParameterCount() != 1) {
                throw new IllegalArgumentException("@EventBinding method must accept exactly one event: " + method);
            }
            EventBinding binding = method.getAnnotation(EventBinding.class);
            handlers.add(new BoundHandler(method, method.getParameterTypes()[0], binding));
        }
        handlers.sort(Comparator.comparingInt(handler -> handler.f_binding.priority()));
        return Collections.unmodifiableList(handlers);
    }

    private static final class BoundHandler {
        private final Method f_method;
        private final Class<?> f_eventType;
        private final EventBinding f_binding;

        private BoundHandler(Method method, Class<?> eventType, EventBinding binding) {
            this.f_method = method;
            this.f_eventType = eventType;
            this.f_binding = binding;
        }
    }
}
