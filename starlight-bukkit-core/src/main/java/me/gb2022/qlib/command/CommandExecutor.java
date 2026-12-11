package me.gb2022.qlib.command;

import java.util.Set;

public interface CommandExecutor {
    void execute(CommandContext context);

    void suggest(CommandContext context, Set<String> completions);
}
