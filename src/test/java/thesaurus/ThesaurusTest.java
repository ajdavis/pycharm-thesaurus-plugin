package thesaurus;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ThesaurusTest {
    @Test
    public void findsSynonyms() {
        List<String> synonyms = Thesaurus.synonyms("happy");
        assertTrue(synonyms.contains("felicitous"));
        assertFalse(synonyms.contains("happy"));
    }

    @Test
    public void findsSynonymsOfInflectedForms() {
        assertTrue(Thesaurus.synonyms("cars").contains("automobile"));
    }

    @Test
    public void matchesOriginalCapitalization() {
        assertEquals("glad", Thesaurus.matchCase("happy", "glad"));
        assertEquals("Glad", Thesaurus.matchCase("Happy", "glad"));
        assertEquals("GLAD", Thesaurus.matchCase("HAPPY", "glad"));
        assertEquals("One", Thesaurus.matchCase("A", "one"));
    }

    @Test
    public void unknownWordHasNoSynonyms() {
        assertEquals(List.of(), Thesaurus.synonyms("qwzxv"));
    }
}
