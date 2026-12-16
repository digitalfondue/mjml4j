package ch.digitalfondue.mjml4j;

record LocalContext(
    String accordionFontFamily,
    String elementFontFamily,
    String thumbnails,
    String gap,
    String gutter,
    String direction,
    boolean isInGroup) {
  LocalContext() {
    this(null, null, null, null, null, null, false);
  }

  LocalContext withAccordionFontFamily(String accordionFontFamily) {
    return new LocalContext(
        accordionFontFamily, elementFontFamily, thumbnails, gap, gutter, direction, isInGroup);
  }

  LocalContext withElementFontFamily(String elementFontFamily) {
    return new LocalContext(
        accordionFontFamily, elementFontFamily, thumbnails, gap, gutter, direction, isInGroup);
  }

  LocalContext withThumbnails(String thumbnails) {
    return new LocalContext(
        accordionFontFamily, elementFontFamily, thumbnails, gap, gutter, direction, isInGroup);
  }

  LocalContext withGap(String gap) {
    return new LocalContext(
        accordionFontFamily, elementFontFamily, thumbnails, gap, gutter, direction, isInGroup);
  }

  LocalContext withGutter(String gutter) {
    return new LocalContext(
        accordionFontFamily, elementFontFamily, thumbnails, gap, gutter, direction, isInGroup);
  }

  LocalContext withDirection(String direction) {
    return new LocalContext(
        accordionFontFamily, elementFontFamily, thumbnails, gap, gutter, direction, isInGroup);
  }

  LocalContext withIsInGroup(boolean isInGroup) {
    return new LocalContext(
        accordionFontFamily, elementFontFamily, thumbnails, gap, gutter, direction, isInGroup);
  }
}
