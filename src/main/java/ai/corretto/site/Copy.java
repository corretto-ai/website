package ai.corretto.site;

import java.util.List;

/** Every text of the site. A record, so the compiler refuses a language with something missing. */
public record Copy(
    String title, String description, String skip,
    String navHow, String navFeatures, String navControl, String navQuestions, String navTheme, String navContact, String otherLanguage,
    String headline, String lead, String write, String seeHow, String stage, String boardAlt, String preview,
    String problemTitle, String problemText, List<Text> problems,
    String howTitle, String howText, List<Step> steps,
    String featuresTitle, String featuresText, List<Part> parts, String moreTitle, List<Text> more,
    String controlTitle, String controlText, List<Text> controls,
    String themesTitle, String themesText, String allThemes, String themeOwn, String themeKept,
    String openTitle, String openText, String openLink,
    String questionsTitle, List<Text> questions,
    String contactTitle, String contactText, String copyAddress, String copied, String copyFailed, String subject,
    String footer, String notAmazon, String privacyLink, String notices,
    String dialogTitle, String search, String tone, String toneAll, String toneLight, String toneDark, String random, String none, String count, String cancel, String apply, String close,
    String privacyTitle, String privacyDescription, List<Text> privacy) {
    public record Text(String title, String text) {}
    /** One stage of a card. The state is one of the classes of the sample card. */
    public record Step(String title, String text, String state, String label, String note) {}
    /** One part of the product. The name picks its screen. */
    public record Part(String name, String title, String text, List<String> points, String alt) {}
}
