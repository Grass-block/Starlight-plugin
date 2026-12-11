package org.starfishlab.starlight.mpl.api;

import java.util.concurrent.CompletableFuture;

public interface PlayerLocationAPI {

    CompletableFuture<?> teleport(ActorHandle handle, Location location);

    Location getLocation(ActorHandle handle);


    final class Location {
        private final String world;
        private double x;
        private double y;
        private double z;
        private float yaw;
        private float pitch;

        public Location(String world, double x, double y, double z, float yaw, float pitch) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
        }

        public Location(String world, double x, double y, double z) {
            this(world, x, y, z, 0, 0);
        }

        public String getWorld() {
            return world;
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        public double getZ() {
            return z;
        }

        public float getYaw() {
            return yaw;
        }

        public float getPitch() {
            return pitch;
        }

        public void setX(double x) {
            this.x = x;
        }

        public void setY(double y) {
            this.y = y;
        }

        public void setZ(double z) {
            this.z = z;
        }

        public void setYaw(float yaw) {
            this.yaw = yaw;
        }

        public void setPitch(float pitch) {
            this.pitch = pitch;
        }

        public void setAngle(float yaw, float pitch) {
            this.yaw = yaw;
            this.pitch = pitch;
        }

        public void setPosition(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public int getBlockX() {
            return (int) Math.floor(this.x);
        }

        public int getBlockY() {
            return (int) Math.floor(this.y);
        }

        public int getBlockZ() {
            return (int) Math.floor(this.z);
        }
    }
}
