package Qwevum.television.command.commands;

import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import net.dv8tion.jda.api.JDA;

public class PingCommand implements ICommand {
    @Override
    public void handle(CommandContext ctx) {
        JDA jda = ctx.getJDA();

        jda.getRestPing().queue(
                (ping) -> ctx.getChannel().sendMessageFormat("Rest ping %sms\nWS ping: %sms", ping, jda.getGatewayPing()).queue()
        );
    }

    @Override
    public String getName() {
        return "ping";
    }

    @Override
    public String getHelp() {
        return "Shows how long Discord takes to answer me, in milliseconds.";
    }

    @Override
    public String getSummary() {
        return "How fast I'm responding";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.INFO;
    }
}
