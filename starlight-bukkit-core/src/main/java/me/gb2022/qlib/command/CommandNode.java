package me.gb2022.qlib.command;

import me.gb2022.qlib.command.ast.NodeCommand;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class CommandNode implements CommandExecutor {
    private final Map<String, CommandNode> child = new HashMap<>();
    private final CommandSpec spec;
    private final CommandExecutor executor;

    public CommandNode(CommandSpec spec, CommandExecutor executor) {
        this.spec = spec;
        this.executor = executor;
    }

    public void addChild(String option, CommandNode node) {
        this.child.put(option, node);
    }

    public void addChild(CommandNode node) {
        for (var name : node.spec.getNames()) {
            this.child.put(name, node);
        }
    }

    public void removeChild(CommandNode node) {
        for (var name : node.spec.getNames()) {
            this.child.remove(name);
        }
    }

    public void removeChile(String option) {
        var c = this.child.remove(option);

        if(c==null){
            return;
        }

        removeChild(c);
    }

    @Override
    public void execute(CommandContext context) {
        var path = context.getPath();
        var args = context.getArgs();
        var currentNode = path.substring(path.lastIndexOf('.') + 1);

        if (this.child.containsKey(currentNode)) {
            var targetArgs = new String[args.length - 1];
            System.arraycopy(args, 1, targetArgs, 0, args.length - 1);
            var ctx = new CommandContext(context.getActor(), path + "." + args[0], args[0], targetArgs);
            this.child.get(currentNode).execute(ctx);
            return;
        }

        this.executor.execute(context);
    }

    @Override
    public void suggest(CommandContext context, Set<String> completions) {
        var path = context.getPath();
        var args = context.getArgs();
        var currentNode = path.substring(path.lastIndexOf('.') + 1);

        if (this.child.containsKey(currentNode)) {
            var targetArgs = new String[args.length - 1];
            System.arraycopy(args, 1, targetArgs, 0, args.length - 1);
            var ctx = new CommandContext(context.getActor(), path + "." + args[0], args[0], targetArgs);
            this.child.get(currentNode).suggest(ctx, completions);
            return;
        }

        this.executor.suggest(context, completions);
    }


    public static CommandNode scan(Method m){
        if(!m.isAnnotationPresent(NodeCommand.class)){
            throw new IllegalArgumentException("Method must be annotated with @NodeCommand");
        }

        var annotation = m.getAnnotation(NodeCommand.class);
        var spec = new CommandSpec(annotation.name(),annotation.permission());
    }
}
