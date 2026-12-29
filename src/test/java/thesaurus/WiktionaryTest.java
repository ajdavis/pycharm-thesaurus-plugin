package thesaurus;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

public class WiktionaryTest {
    @Test
    public void parsesEnglishSynonymsOnly() {
        String wikitext = """
                ==English==
                ===Adjective===
                #: {{syn|en|cheerful|glad<q:informal>|q1=rare|Thesaurus:happy}}
                #: {{ant|en|sad}}
                ====Synonyms====
                * {{l|en|merry|gloss}}, {{l|en|jolly}}
                * {{col|en|blithe|chipper}}
                ====Derived terms====
                {{col|en|happiness}}
                ==French==
                #: {{syn|en|heureux}}
                """;
        assertEquals(List.of("cheerful", "glad", "merry", "jolly", "blithe", "chipper"),
                Wiktionary.parseSynonyms(wikitext));
    }

    @Test
    public void stripsWikiMarkupFromSynonyms() {
        String wikitext = """
                ==English==
                #: {{syn|en|to the [[rear]] of|[[back#English|in back]] of|[[aft#Adverb]]|''abaft''}}
                """;
        assertEquals(List.of("to the rear of", "in back of", "aft", "abaft"), Wiktionary.parseSynonyms(wikitext));
    }

    @Test
    public void parsesDefinitionsAsPlainText() {
        String json = """
                {"en": [{"partOfSpeech": "Noun", "definitions": [
                    {"definition": ""},
                    {"definition": "A <a href=\\"/wiki/happy\\">happy</a> event &amp; so on."}]}]}
                """;
        assertEquals(List.of(new Wiktionary.Definition("Noun", "A happy event & so on.")),
                Wiktionary.parseDefinitions(json));
    }
}
