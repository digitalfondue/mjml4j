package ch.digitalfondue.mjml4j;

import static ch.digitalfondue.mjml4j.AttributeValueType.of;
import static ch.digitalfondue.mjml4j.Utils.*;
import static java.util.Map.entry;

import java.util.LinkedHashMap;
import org.w3c.dom.Element;

class MjmlComponentCarouselImage extends BaseComponent.BodyComponent {
  MjmlComponentCarouselImage(Element element, BaseComponent parent, GlobalContext context) {
    super(element, parent, context);
  }

  String carouselId;

  private static final LinkedHashMap<String, AttributeValueType> ALLOWED_DEFAULT_ATTRIBUTES =
      mapOf(
          entry("alt", of("")),
          entry("href", of(null)),
          entry("rel", of(null)),
          entry("target", of("_blank")),
          entry("title", of(null)),
          entry("src", of(null)),
          entry("thumbnails-src", of(null)),
          entry("border-radius", of(null)),
          entry("tb-border", of(null)),
          entry("tb-border-radius", of(null)));

  @Override
  void setupStyles(CssStyleLibraries cssStyleLibraries) {
    cssStyleLibraries.add(
        "images_img",
        mapOf(
            "border-radius", getAttribute("border-radius"),
            "display", "block",
            "width", doubleToString(getCarouselContainerWidth()) + "px",
            "max-width", "100%",
            "height", "auto"));
    cssStyleLibraries.add("images_firstImageDiv", mapOf());
    cssStyleLibraries.add(
        "images_otherImageDiv",
        mapOf(
            "display", "none",
            "mso-hide", "all"));

    //
    cssStyleLibraries.add(
        "radio_input",
        mapOf(
            "display", "none",
            "mso-hide", "all"));

    cssStyleLibraries.add(
        "thumbnails_a",
        mapOf(
            "border", getAttribute("tb-border"),
            "border-radius", getAttribute("tb-border-radius"),
            "display", hasThumbnailsSupported() ? "none" : "inline-block",
            "overflow", "hidden",
            "width", CssUnitParser.parse(getAttribute("tb-width")).toString()));

    cssStyleLibraries.add(
        "thumbnails_img",
        mapOf(
            "display", "block",
            "width", "100%",
            "height", "auto"));
  }

  boolean hasThumbnailsSupported() {
    var thumbnails =
        hasAttribute("thumbnails") ? getAttribute("thumbnails") : localContext.thumbnails();
    return "supported".equalsIgnoreCase(thumbnails);
  }

  @Override
  LinkedHashMap<String, AttributeValueType> allowedAttributes() {
    return ALLOWED_DEFAULT_ATTRIBUTES;
  }

  @Override
  boolean isEndingTag() {
    return true;
  }

  StringBuilder renderThumbnail(HtmlRenderer renderer) {
    var res = new StringBuilder();
    var imgIndex = index + 1;
    var cssClass = suffixCssClasses(getAttribute("css-class"), "thumbnail");

    renderer.openTag(
        "a",
        htmlAttributes(
            mapOf(
                "style",
                "thumbnails_a",
                "href",
                "#" + imgIndex,
                "target",
                getAttribute("target"),
                "class",
                "mj-carousel-thumbnail mj-carousel-"
                    + carouselId
                    + "-thumbnail mj-carousel-"
                    + carouselId
                    + "-thumbnail-"
                    + imgIndex
                    + " "
                    + cssClass)),
        res);
    renderer.openTag(
        "label",
        htmlAttributes(mapOf("for", "mj-carousel-" + carouselId + "-radio-" + imgIndex)),
        res);

    var src = getAttribute("thumbnails-src");
    if (Utils.isNullOrWhiteSpace(src)) {
      src = getAttribute("src");
    }
    renderer.openCloseTag(
        "img",
        htmlAttributes(
            mapOf(
                "style",
                "thumbnails_img",
                "src",
                src,
                "alt",
                getAttribute("alt"),
                "width",
                doubleToString(CssUnitParser.parse(getAttribute("tb-width")).value()))),
        res);

    renderer.closeTag("label", res);
    renderer.closeTag("a", res);

    return res;
  }

  StringBuilder renderRadio(HtmlRenderer renderer) {
    var res = new StringBuilder();
    renderer.openCloseTag(
        "input",
        htmlAttributes(
            mapOf(
                "class",
                "mj-carousel-radio mj-carousel-"
                    + carouselId
                    + "-radio mj-carousel-"
                    + carouselId
                    + "-radio-"
                    + (index + 1),
                "checked",
                index == 0 ? "checked" : null,
                "type",
                "radio",
                "name",
                "mj-carousel-radio-" + carouselId,
                "id",
                "mj-carousel-" + carouselId + "-radio-" + (index + 1),
                "style",
                "radio_input")),
        res);
    return res;
  }

  // mjml uses the container width that the carousel received: the paddings of the carousel
  // are not subtracted (see MjCarousel#getChildContext in mjml).
  private double getCarouselContainerWidth() {
    if (hasParentComponent()
        && getParentComponent() instanceof BaseComponent.BodyComponent parent) {
      return parent.getContainerOuterWidth();
    }
    return CssUnitParser.parse(context.containerWidth).value();
  }

  @Override
  StringBuilder renderMjml(HtmlRenderer renderer) {
    var res = new StringBuilder();

    var cssClass = getAttribute("css-class");
    var href = getAttribute("href");

    Runnable renderImage =
        () ->
            renderer.openCloseTag(
                "img",
                htmlAttributes(
                    mapOf(
                        "title", getAttribute("title"),
                        "src", getAttribute("src"),
                        "alt", getAttribute("alt"),
                        "style", "images_img",
                        "width", doubleToString(getCarouselContainerWidth()),
                        "border", "0")),
                res);

    renderer.openTag(
        "div",
        htmlAttributes(
            mapOf(
                "class",
                "mj-carousel-image mj-carousel-image-"
                    + (index + 1)
                    + " "
                    + (cssClass != null ? cssClass : ""),
                "style",
                index == 0 ? "images_firstImageDiv" : "images_otherImageDiv")),
        res);

    if (href != null) {
      var rel = getAttribute("rel");
      renderer.openTag(
          "a", htmlAttributes(mapOf("href", href, "rel", rel, "target", "_blank")), res, false);
      renderImage.run();
      renderer.closeTag("a", res);
    } else {
      renderImage.run();
    }

    renderer.closeTag("div", res);
    return res;
  }
}
