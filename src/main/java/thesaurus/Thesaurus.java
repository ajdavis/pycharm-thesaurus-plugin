package thesaurus;

import net.sf.extjwnl.JWNLException;
import net.sf.extjwnl.data.IndexWord;
import net.sf.extjwnl.data.Synset;
import net.sf.extjwnl.data.Word;
import net.sf.extjwnl.dictionary.Dictionary;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class Thesaurus {
    private static Dictionary dictionary;

    private static synchronized Dictionary dictionary() throws JWNLException {
        if (dictionary == null) {
            dictionary = Dictionary.getDefaultResourceInstance();
        }
        return dictionary;
    }

    static String matchCase(String original, String synonym) {
        if (original.length() > 1 && original.equals(original.toUpperCase(Locale.ROOT))
                && !original.equals(original.toLowerCase(Locale.ROOT))) {
            return synonym.toUpperCase(Locale.ROOT);
        }
        if (Character.isUpperCase(original.charAt(0))) {
            return Character.toUpperCase(synonym.charAt(0)) + synonym.substring(1);
        }
        return synonym;
    }

    static List<String> synonyms(String word) {
        try {
            return Arrays.stream(dictionary().lookupAllIndexWords(word).getIndexWordArray())
                    .flatMap((IndexWord index) -> index.getSenses().stream())
                    .flatMap((Synset sense) -> sense.getWords().stream())
                    .map(Word::getLemma)
                    .filter(lemma -> !lemma.equalsIgnoreCase(word))
                    .distinct()
                    .toList();
        } catch (JWNLException e) {
            throw new IllegalStateException("WordNet lookup failed for " + word, e);
        }
    }
}
