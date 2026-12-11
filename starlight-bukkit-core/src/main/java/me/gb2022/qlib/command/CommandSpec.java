package me.gb2022.qlib.command;

import me.gb2022.commons.container.OrderedHashMap;

public class CommandSpec {
    private final String[] names;
    private final String permission;
    private final OrderedHashMap<String, Class<?>> arguments;

    public CommandSpec(String[] names, String permission, OrderedHashMap<String, Class<?>> arguments) {
        this.names = names;
        this.permission = permission;
        this.arguments = arguments;
    }

    public String[] getNames() {
        return names;
    }

    public OrderedHashMap<String, Class<?>> getArguments() {
        return arguments;
    }

    public String getPermission() {
        return permission;
    }
}
