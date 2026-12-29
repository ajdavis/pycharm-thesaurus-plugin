# Thesaurus

A PyCharm plugin that shows synonyms and definitions for the highlighted word. Select a word (or just put the caret in it), right-click, and choose **Show Synonyms**. Picking a synonym replaces the word, keeping its capitalization. Synonyms come from a bundled WordNet 3.1 dictionary and from [Wiktionary](https://en.wiktionary.org), which also supplies the definitions. **Each lookup sends the word to en.wiktionary.org.** If Wiktionary is unreachable, you still get the WordNet synonyms.

## Development setup on macOS

1. Install [Homebrew](https://brew.sh).
2. `brew install openjdk gradle`
3. Install PyCharm 2026.3 or later in `~/Applications`, for example with JetBrains Toolbox. For another location, add `-PpycharmPath=/path/to/PyCharm.app` to the Gradle commands.

## Commands

- `./gradlew test`---run the tests
- `./gradlew runIde`---try the plugin in a sandboxed PyCharm
- `./gradlew verifyPlugin`---check compatibility with PyCharm
- `./gradlew buildPlugin`---build `build/distributions/thesaurus-1.0.0.zip`

## Install

In PyCharm, open **Settings > Plugins**, click the gear icon, choose **Install Plugin from Disk**, and select the zip. To add a keyboard shortcut, search for "Show Synonyms" in **Settings > Keymap**.

## License

The code is under the [MIT license](LICENSE). The bundled libraries and dictionary have their own licenses, in [THIRD_PARTY_NOTICES.txt](THIRD_PARTY_NOTICES.txt). Definitions and some synonyms are fetched from [Wiktionary](https://en.wiktionary.org) and are available under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).
