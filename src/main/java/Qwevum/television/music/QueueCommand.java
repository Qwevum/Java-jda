package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import Qwevum.television.music.lavaplayer.PlayerManager;

public class QueueCommand implements ICommand {

    @Override
    public void handle(CommandContext ctx) {
        ctx.getChannel().sendMessageEmbeds(MusicEmbeds.queue(PlayerManager.getInstance().getMusicManager(ctx.getGuild()))).queue();
    }

    @Override
    public String getName() {
        return "queue";
    }

    @Override
    public String getHelp() {
        return "Shows the songs waiting to play, numbered. Use the numbers with `" + Config.prefix() + "remove` and `" + Config.prefix() + "move`.";
    }

    @Override
    public String getSummary() {
        return "Shows what's coming up";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.QUEUE;
    }
}
