package Qwevum.television.command.commands;

import Qwevum.television.Config;
import Qwevum.television.command.CommandContext;
import Qwevum.television.command.HelpCategory;
import Qwevum.television.command.ICommand;
import net.dv8tion.jda.api.entities.IncomingWebhookClient;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.WebhookClient;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.exceptions.ErrorResponseException;
import net.dv8tion.jda.api.requests.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumSet;
import java.util.List;

public class WebhookCommand implements ICommand {

    private static final Logger LOGGER = LoggerFactory.getLogger(WebhookCommand.class);

    private IncomingWebhookClient client;

    @Override
    public void handle(CommandContext ctx) {
        final List<String> args = ctx.getArgs();
        final MessageChannel channel = ctx.getChannel();

        if (args.isEmpty()) {
            channel.sendMessage("Missing arguments").queue();
            return;
        }

        final IncomingWebhookClient webhook = getClient(ctx);

        if (webhook == null) {
            channel.sendMessage("The webhook isn't set up. Add WEBHOOK_URL to the bot's .env file.").queue();
            return;
        }

        final Member member = ctx.getMember();

        webhook.sendMessage(String.join(" ", args))
                .setUsername(member.getEffectiveName())
                .setAvatarUrl(member.getEffectiveAvatar().getUrl(512).replace(".gif", ".png"))
                // Stops people using the webhook to ping @everyone or roles
                .setAllowedMentions(EnumSet.noneOf(Message.MentionType.class))
                .queue(null, error -> {
                    if (error instanceof ErrorResponseException e
                            && e.getErrorResponse() == ErrorResponse.UNKNOWN_WEBHOOK) {
                        // The webhook was deleted in Discord. Forget it so a fixed .env is
                        // picked up after a restart, and tell the user instead of a stack trace.
                        forgetClient();
                        LOGGER.warn("WEBHOOK_URL points to a webhook that no longer exists. Update it in .env.");
                        channel.sendMessage("The webhook in WEBHOOK_URL no longer exists in Discord. "
                                + "Create a new one and put its URL in the bot's .env file, then restart the bot.").queue();
                    } else {
                        LOGGER.warn("Could not send the webhook message: {}", error.getMessage());
                        channel.sendMessage("Couldn't send the webhook message. Try again in a moment.").queue();
                    }
                });
    }

    private synchronized IncomingWebhookClient getClient(CommandContext ctx) {
        if (client == null) {
            String url = Config.get("webhook_url");

            if (url == null || url.isBlank()) {
                return null;
            }

            client = WebhookClient.createClient(ctx.getJDA(), url);
        }

        return client;
    }

    private synchronized void forgetClient() {
        client = null;
    }

    @Override
    public String getName() {
        return "webhook";
    }

    @Override
    public String getHelp() {
        return "Reposts your message through a webhook, showing your name and avatar.";
    }

    @Override
    public String getSummary() {
        return "Reposts your message with your name and avatar";
    }

    @Override
    public HelpCategory getCategory() {
        return HelpCategory.FUN;
    }

    @Override
    public List<String> getUsage() {
        return List.of("webhook <message>");
    }

    @Override
    public List<String> getExamples() {
        return List.of("webhook hello everyone");
    }
}
