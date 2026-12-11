package org.starfishlab.starlight.framework;

import org.starfishlab.starlight.mpl.api.ActorHandle;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.internal.CommandRegistrationHandler;

public abstract class CloudCommandManager extends CommandManager<ActorHandle> {
    private static final ExecutionCoordinator<ActorHandle> EXECUTION_COORDINATOR = ExecutionCoordinator.simpleCoordinator();

    protected CloudCommandManager(CommandRegistrationHandler<ActorHandle> registration) {
        super(EXECUTION_COORDINATOR, registration);
    }
}
