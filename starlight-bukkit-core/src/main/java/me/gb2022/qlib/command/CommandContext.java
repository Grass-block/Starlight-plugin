package me.gb2022.qlib.command;

import org.starfishlab.starlight.mpl.api.ActorHandle;

public final class CommandContext {
    private final ActorHandle actor;
    private final String path;
    private final String currentNode;
    private final String[] args;

    public CommandContext(ActorHandle actor, String path, String currentNode, String[] args) {
        this.actor = actor;
        this.path = path;
        this.currentNode = currentNode;
        this.args = args;
    }

    public String getPath() {
        return path;
    }

    public ActorHandle getActor() {
        return actor;
    }

    public String getCurrentNode() {
        return currentNode;
    }

    public String[] getArgs() {
        return args;
    }
}
