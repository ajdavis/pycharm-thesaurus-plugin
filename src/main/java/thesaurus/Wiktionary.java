package thesaurus;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.util.io.HttpRequests;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Wiktionary {
    record Definition(String partOfSpeech, String text) {}

    record Entry(List<Definition> definitions, List<String> synonyms) {
        static final Entry EMPTY = new Entry(List.of(), List.of());
    }

    private static final Pattern ENGLISH = Pattern.compile("^==English==$(.*?)(?=^==[^=]|\\z)",
            Pattern.MULTILINE | Pattern.DOTALL);
    private static final Pattern HEADING = Pattern.compile("^===+\\s*(.*?)\\s*===+$");
    private static final Pattern TEMPLATE = Pattern.compile("\\{\\{([^|{}]+)\\|en\\|([^{}]*)}}");

    // [[page]], [[page#section]] or [[page|label]], and the quotes around italics and bold.
    private static final Pattern MARKUP = Pattern.compile("\\[\\[(?:[^\\]|]*\\|)?([^\\]|#]*)(?:#[^\\]|]*)?]]|'{2,}");

    /** Sends the word to en.wiktionary.org. */
    static Entry lookup(String word) throws IOException {
        // Page titles are case-sensitive, and most words are filed under lower case.
        Entry entry = lookupPage(word.toLowerCase());
        return entry.equals(Entry.EMPTY) && !word.equals(word.toLowerCase()) ? lookupPage(word) : entry;
    }

    private static Entry lookupPage(String word) throws IOException {
        String title = URLEncoder.encode(word.replace(' ', '_'), StandardCharsets.UTF_8);
        String definitions = read("https://en.wiktionary.org/api/rest_v1/page/definition/" + title);
        String wikitext = read("https://en.wiktionary.org/w/index.php?action=raw&title=" + title);
        return new Entry(
                definitions == null ? List.of() : parseDefinitions(definitions),
                wikitext == null ? List.of() : parseSynonyms(wikitext));
    }

    private static String read(String url) throws IOException {
        try {
            return HttpRequests.request(url)
                    .userAgent("thesaurus-pycharm-plugin")
                    .connectTimeout(5000)
                    .readTimeout(5000)
                    .readString();
        } catch (HttpRequests.HttpStatusException e) {
            if (e.getStatusCode() == 404) {
                return null;
            }
            throw e;
        }
    }

    static List<Definition> parseDefinitions(String json) {
        JsonElement english = JsonParser.parseString(json).getAsJsonObject().get("en");
        List<Definition> definitions = new ArrayList<>();
        if (english == null) {
            return definitions;
        }
        for (JsonElement element : english.getAsJsonArray()) {
            JsonObject section = element.getAsJsonObject();
            String partOfSpeech = section.get("partOfSpeech").getAsString();
            for (JsonElement definition : section.getAsJsonArray("definitions")) {
                String html = definition.getAsJsonObject().get("definition").getAsString()
                        .replaceAll("(?s)<style.*?</style>|<ol.*?</ol>|<[^>]*>", "");
                String text = StringUtil.unescapeXmlEntities(html).replace("&nbsp;", " ").strip();
                if (!text.isEmpty()) {
                    definitions.add(new Definition(partOfSpeech, text));
                }
            }
        }
        return definitions;
    }

    static List<String> parseSynonyms(String wikitext) {
        Matcher english = ENGLISH.matcher(wikitext);
        if (!english.find()) {
            return List.of();
        }
        List<String> synonyms = new ArrayList<>();
        boolean inSynonymSection = false;
        for (String line : english.group(1).split("\n")) {
            Matcher heading = HEADING.matcher(line);
            if (heading.matches()) {
                inSynonymSection = heading.group(1).equals("Synonyms");
                continue;
            }
            Matcher template = TEMPLATE.matcher(MARKUP.matcher(line).replaceAll(match ->
                    match.group(1) == null ? "" : Matcher.quoteReplacement(match.group(1))));
            while (template.find()) {
                String name = template.group(1);
                boolean isLink = inSynonymSection && (name.equals("l") || name.equals("link"));
                boolean isList = name.equals("syn") || name.equals("synonyms")
                        || inSynonymSection && name.startsWith("col");
                if (!isLink && !isList) {
                    continue;
                }
                List<String> terms = List.of(template.group(2).split("\\|"));
                // A link's later arguments are display text and glosses, not more words.
                for (String term : isLink ? terms.subList(0, 1) : terms) {
                    String word = term.replaceAll("<.*", "").strip();
                    if (!word.isEmpty() && !word.contains("=") && !word.contains(":")) {
                        synonyms.add(word);
                    }
                }
            }
        }
        return synonyms.stream().distinct().toList();
    }
}
