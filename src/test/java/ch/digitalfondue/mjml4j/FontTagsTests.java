package ch.digitalfondue.mjml4j;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests for the detection of the fonts to import
 * https://github.com/mjmlio/mjml/blob/master/packages/mjml-core/src/helpers/fonts.js
 */
class FontTagsTests {

  private static final String CUSTOM_FONT_URL = "https://example.com/custom-font.css";
  private static final String OTHER_FONT_URL = "https://example.com/other-font.css";

  private static String body(String content) {
    return "<mjml><mj-head><mj-font name=\"Custom Font\" href=\""
        + CUSTOM_FONT_URL
        + "\" /><mj-font name=\"Other Font\" href=\""
        + OTHER_FONT_URL
        + "\" /></mj-head><mj-body><mj-section><mj-column>"
        + content
        + "</mj-column></mj-section></mj-body></mjml>";
  }

  private static void assertImported(String content, String fontUrl) {
    var rendered = Mjml4j.render(body(content));
    Assertions.assertTrue(
        rendered.contains(fontUrl), () -> "expected " + fontUrl + " to be imported:\n" + rendered);
  }

  private static void assertNotImported(String content, String fontUrl) {
    var rendered = Mjml4j.render(body(content));
    Assertions.assertFalse(
        rendered.contains(fontUrl),
        () -> "expected " + fontUrl + " not to be imported:\n" + rendered);
  }

  @Test
  void fontIsNotImportedWhenNotUsed() {
    assertNotImported("<mj-text>hello</mj-text>", CUSTOM_FONT_URL);
    assertNotImported("<mj-text>hello</mj-text>", OTHER_FONT_URL);
  }

  @Test
  void fontUsedByAnAttributeIsImported() {
    assertImported(
        "<mj-text font-family=\"Custom Font, Helvetica\">hello</mj-text>", CUSTOM_FONT_URL);
    assertNotImported(
        "<mj-text font-family=\"Custom Font, Helvetica\">hello</mj-text>", OTHER_FONT_URL);
  }

  @Test
  void fontIsImportedWhenTheNameIsASubstringOfTheAttributeValue() {
    assertImported("<mj-text font-family=\"Custom Fonts\">hello</mj-text>", CUSTOM_FONT_URL);
  }

  @Test
  void fontIsImportedCaseInsensitively() {
    assertImported(
        "<mj-text font-family=\"cUsToM fOnT, Helvetica\">hello</mj-text>", CUSTOM_FONT_URL);
  }

  @Test
  void fontUsedInTheRawContentOfATextIsImported() {
    assertImported(
        "<mj-text><span style=\"font-size:12px;font-family:Custom Font\">hello</span></mj-text>",
        CUSTOM_FONT_URL);
    assertNotImported(
        "<mj-text><span style=\"font-size:12px;font-family:Custom Font\">hello</span></mj-text>",
        OTHER_FONT_URL);
  }

  @Test
  void fontUsedInASingleQuotedRawStyleIsImported() {
    assertImported(
        "<mj-text><span style='font-family:Custom Font'>hello</span></mj-text>", CUSTOM_FONT_URL);
  }

  @Test
  void fontDeclaredInACssRuleOfTheContentIsNotImported() {
    assertNotImported(
        "<mj-raw><style>p { font-family:Custom Font }</style></mj-raw>", CUSTOM_FONT_URL);
  }

  @Test
  void fontDeclaredInAnInlineMjStyleIsImported() {
    var rendered =
        Mjml4j.render(
            "<mjml><mj-head><mj-font name=\"Custom Font\" href=\""
                + CUSTOM_FONT_URL
                + "\" /><mj-style inline=\"inline\">p { font-family:Custom Font }</mj-style></mj-head>"
                + "<mj-body><mj-section><mj-column><mj-text css-class=\"x\">hello</mj-text>"
                + "</mj-column></mj-section></mj-body></mjml>");
    Assertions.assertTrue(rendered.contains(CUSTOM_FONT_URL));

    // a mj-style which is not marked as inline is not considered
    var notInline =
        Mjml4j.render(
            "<mjml><mj-head><mj-font name=\"Custom Font\" href=\""
                + CUSTOM_FONT_URL
                + "\" /><mj-style>p { font-family:Custom Font }</mj-style></mj-head>"
                + "<mj-body><mj-section><mj-column><mj-text>hello</mj-text>"
                + "</mj-column></mj-section></mj-body></mjml>");
    Assertions.assertFalse(notInline.contains(CUSTOM_FONT_URL));
  }

  @Test
  void fontDeclaredInTheRawContentOfTheHeadIsNotImported() {
    var rendered =
        Mjml4j.render(
            "<mjml><mj-head><mj-font name=\"Custom Font\" href=\""
                + CUSTOM_FONT_URL
                + "\" /><mj-raw><style>p { font-family:Custom Font }</style></mj-raw></mj-head>"
                + "<mj-body><mj-section><mj-column><mj-text>hello</mj-text>"
                + "</mj-column></mj-section></mj-body></mjml>");
    Assertions.assertFalse(rendered.contains(CUSTOM_FONT_URL));
  }

  @Test
  void fontUsedAfterTheEndOfTheFontFamilyDeclarationIsImported() {
    assertImported(
        "<mj-text><span style=\"font-family:Arial;--x:Custom Font\">hello</span></mj-text>",
        CUSTOM_FONT_URL);
  }

  @Test
  void fontDeclaredInAMjRawIsImported() {
    assertImported(
        "<mj-raw><div style=\"font-family:Other Font\">hello</div></mj-raw>", OTHER_FONT_URL);
  }

  @Test
  void fontSetThroughMjAttributesIsImported() {
    var rendered =
        Mjml4j.render(
            "<mjml><mj-head>"
                + "<mj-font name=\"Custom Font\" href=\""
                + CUSTOM_FONT_URL
                + "\" />"
                + "<mj-attributes><mj-text font-family=\"Custom Font, Helvetica\" /></mj-attributes>"
                + "</mj-head><mj-body><mj-section><mj-column><mj-text>hello</mj-text>"
                + "</mj-column></mj-section></mj-body></mjml>");
    Assertions.assertTrue(rendered.contains(CUSTOM_FONT_URL));
  }

  @Test
  void importsAreOrderedLikeTheRegisteredFonts() {
    var rendered =
        Mjml4j.render(body("<mj-text font-family=\"Other Font, Custom Font\">hello</mj-text>"));
    var customFont = rendered.indexOf(CUSTOM_FONT_URL);
    var otherFont = rendered.indexOf(OTHER_FONT_URL);
    Assertions.assertTrue(customFont > 0 && otherFont > 0);
    Assertions.assertTrue(customFont < otherFont, "expected the declaration order to be kept");
    Assertions.assertEquals(2, count(rendered, CUSTOM_FONT_URL));
    Assertions.assertEquals(2, count(rendered, OTHER_FONT_URL));
  }

  private static int count(String value, String needle) {
    var count = 0;
    var index = value.indexOf(needle);
    while (index >= 0) {
      count++;
      index = value.indexOf(needle, index + needle.length());
    }
    return count;
  }
}
