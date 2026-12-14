package Qwevum.television.command.commands;

import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.utils.data.DataObject;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The parts of !joke, !meme and !trivia that read the APIs' answers, using real sample answers. */
class FunApisTest {

    @Test
    void singleJokeIsShownAsIs() {
        final MessageEmbed embed = JokeCommand.toEmbed(DataObject.fromJson("""
                {"error":false,"category":"Pun","type":"single","joke":"I'm reading a book on anti-gravity."}"""));

        assertEquals("I'm reading a book on anti-gravity.", embed.getDescription());
        assertEquals("😂 Pun joke", embed.getTitle());
    }

    @Test
    void twoPartJokeHidesThePunchline() {
        final MessageEmbed embed = JokeCommand.toEmbed(DataObject.fromJson("""
                {"error":false,"category":"Pun","type":"twopart","setup":"Why should you never talk to pi?",
                 "delivery":"Because it will go on forever."}"""));

        assertEquals("Why should you never talk to pi?\n\n||Because it will go on forever.||", embed.getDescription());
    }

    @Test
    void jokeApiErrorsFail() {
        assertThrows(IllegalStateException.class, () -> JokeCommand.toEmbed(DataObject.fromJson("""
                {"error":true,"message":"No matching joke found"}""")));
    }

    @Test
    void memeSkipsNsfwAndSpoilerPosts() {
        final MessageEmbed embed = MemeCommand.pickSafe(DataObject.fromJson("""
                {"count":3,"memes":[
                  {"title":"nope","url":"https://i.redd.it/a.png","nsfw":true,"spoiler":false,"subreddit":"memes","ups":1,"postLink":"https://redd.it/a"},
                  {"title":"also nope","url":"https://i.redd.it/b.png","nsfw":false,"spoiler":true,"subreddit":"memes","ups":2,"postLink":"https://redd.it/b"},
                  {"title":"Hugs can help","url":"https://i.redd.it/c.png","nsfw":false,"spoiler":false,"subreddit":"wholesomememes","ups":3483,"postLink":"https://redd.it/c"}
                ]}"""));

        assertNotNull(embed);
        assertEquals("Hugs can help", embed.getTitle());
        assertEquals("https://i.redd.it/c.png", embed.getImage().getUrl());
    }

    @Test
    void memeWithOnlyUnsafePostsGivesNothing() {
        assertNull(MemeCommand.pickSafe(DataObject.fromJson("""
                {"count":1,"memes":[{"title":"x","url":"https://i.redd.it/a.png","nsfw":true,"spoiler":false}]}""")));
        assertNull(MemeCommand.pickSafe(DataObject.fromJson("{\"code\":404,\"message\":\"This subreddit does not exist.\"}")));
    }

    @Test
    void triviaDecodesAndKeepsTrackOfTheRightAnswer() {
        final TriviaCommand.Question question = TriviaCommand.parse(DataObject.fromJson("""
                {"response_code":0,"results":[{"type":"multiple","difficulty":"hard",
                 "category":"Entertainment%3A%20Television",
                 "question":"Which%20actress%20was%20a%20hostess%20on%20%22Double%20Your%20Money%22%3F",
                 "correct_answer":"Amanda%20Barrie",
                 "incorrect_answers":["Sue%20Nicholls","Violet%20Carson","Jean%20Alexander"]}]}"""), new Random(1));

        assertEquals("Entertainment: Television", question.category());
        assertEquals("Which actress was a hostess on \"Double Your Money\"?", question.text());
        assertEquals(4, question.answers().size());
        assertEquals("Amanda Barrie", question.answers().get(question.correct()));
        assertTrue(question.answers().containsAll(java.util.List.of("Sue Nicholls", "Violet Carson", "Jean Alexander")));
    }

    @Test
    void triviaFailsWhenThereIsNoQuestion() {
        assertThrows(IllegalStateException.class, () -> TriviaCommand.parse(
                DataObject.fromJson("{\"response_code\":1,\"results\":[]}"), new Random(1)));
    }
}
