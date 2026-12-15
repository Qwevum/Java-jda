package Qwevum.television.music;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.GuildVoiceState;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.middleman.AudioChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;

public class JoinCommand implements ICommand {
    @Override
    public void handle(CommandContext ctx) {
        final MessageChannel channel = ctx.getChannel();

        if (!DaveSupport.isAvailable()) {
            channel.sendMessageEmbeds(MusicEmbeds.error(DaveSupport.unavailableMessage())).queue();
            return;
        }

        final Member self = ctx.getSelfMember();
        final GuildVoiceState selfVoiceState = self.getVoiceState();

        if (selfVoiceState != null && selfVoiceState.inAudioChannel()) {
            channel.sendMessageEmbeds(MusicEmbeds.error("I'm already in a voice channel.")).queue();
            return;
        }

        final GuildVoiceState memberVoiceState = ctx.getMember().getVoiceState();

        final AudioChannel memberChannel = memberVoiceState == null ? null : memberVoiceState.getChannel();

        if (memberChannel == null) {
            channel.sendMessageEmbeds(MusicEmbeds.error("You need to be in a voice channel for this command to work.")).queue();
            return;
        }

        if (!self.hasPermission(memberChannel, Permission.VOICE_CONNECT, Permission.VOICE_SPEAK)) {
            channel.sendMessageEmbeds(MusicEmbeds.error("I don't have permission to join and speak in that voice channel.")).queue();
            return;
        }

        ctx.getGuild().getAudioManager().openAudioConnection(memberChannel);
        channel.sendMessageEmbeds(MusicEmbeds.info("Connecting to 🔊 " + MusicEmbeds.code(memberChannel.getName()))).queue();
    }

    @Override
    public String getName() {
        return "join";
    }

    @Override
    public String getHelp() {
        return "Joins your voice channel. You usually don't need this: `" + Config.prefix() + "play` joins by itself.";
    }

    @Override
    public String getSummary() {
        return "Joins your voice channel";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.PLAYING;
    }
}
