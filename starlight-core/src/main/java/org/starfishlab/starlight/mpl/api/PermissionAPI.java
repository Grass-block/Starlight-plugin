package org.starfishlab.starlight.mpl.api;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public interface PermissionAPI {

    boolean testPermission(ActorHandle player, Permission permission);

    Permission create(String perm, PermissionDefault def);

    final class Permission {
        private final String name;
        private PermissionDefault defaultValue;
        private String description;

        public Permission(String name, PermissionDefault defaultValue, String description) {
            this.name = name;
            this.defaultValue = defaultValue;
            this.description = description;
        }

        public Permission(String name, PermissionDefault defaultValue) {
            this(name, defaultValue, "No Description");
        }

        public String getName() {
            return name;
        }

        public PermissionDefault getDefaultValue() {
            return defaultValue;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public void setDefaultValue(PermissionDefault defaultValue) {
            this.defaultValue = defaultValue;
        }
    }

    enum PermissionDefault {
        TRUE("true"),
        FALSE("false"),
        OP("op", "isop", "operator", "isoperator", "admin", "isadmin"),
        NOT_OP("!op", "notop", "!operator", "notoperator", "!admin", "notadmin");

        private final String[] names;
        private static final Map<String, PermissionDefault> lookup = new HashMap<>();

        PermissionDefault(String... names) {
            this.names = names;
        }

        public boolean getValue(boolean op) {
            switch (this) {
                case TRUE -> {
                    return true;
                }
                case FALSE -> {
                    return false;
                }
                case OP -> {
                    return op;
                }
                case NOT_OP -> {
                    return !op;
                }
                default -> {
                    return false;
                }
            }
        }

        public static @Nullable PermissionDefault getByName(@NotNull String name) {
            return lookup.get(name.toLowerCase(Locale.ENGLISH).replaceAll("[^a-z!]", ""));
        }

        public String toString() {
            return this.names[0];
        }

        static {
            PermissionDefault[] var0 = values();
            int var1 = var0.length;

            for (int var2 = 0; var2 < var1; ++var2) {
                PermissionDefault value = var0[var2];
                String[] var4 = value.names;
                int var5 = var4.length;

                for (int var6 = 0; var6 < var5; ++var6) {
                    String name = var4[var6];
                    lookup.put(name, value);
                }
            }

        }
    }
}
