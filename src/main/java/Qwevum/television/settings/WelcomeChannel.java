package Qwevum.television.settings;

/** Where a server's welcome and goodbye messages go. */
public sealed interface WelcomeChannel {
    /** Not set yet: use the server's channel named "general", if it has one. */
    WelcomeChannel GENERAL = new General();
    /** Turned off with !welcome off. */
    WelcomeChannel OFF = new Off();

    static WelcomeChannel chosen(long channelId) {
        return new Chosen(channelId);
    }

    record General() implements WelcomeChannel {}

    record Off() implements WelcomeChannel {}

    /** A channel picked with !welcome here or !welcome #channel. */
    record Chosen(long channelId) implements WelcomeChannel {}
}
