package ch.digitalfondue.mjml4j;

import static ch.digitalfondue.mjml4j.AttributeValueType.of;
import static ch.digitalfondue.mjml4j.Utils.doubleToString;
import static ch.digitalfondue.mjml4j.Utils.mapOf;
import static java.util.Map.entry;

import ch.digitalfondue.mjml4j.AttributeValueType.AttributeType;
import java.util.LinkedHashMap;
import org.w3c.dom.Element;

class MjmlComponentColumn extends BaseComponent.BodyComponent {

  private String containerWidth;
  private int parentSectionColumnCount;

  MjmlComponentColumn(Element element, BaseComponent parent, GlobalContext context) {
    super(element, parent, context);
  }

  private boolean hasBorderRadius() {
    return hasAttribute("border-radius");
  }

  private boolean hasInnerBorderRadius() {
    return hasAttribute("inner-border-radius");
  }

  private boolean hasGutter() {
    return hasAttribute("padding")
        || hasAttribute("padding-bottom")
        || hasAttribute("padding-left")
        || hasAttribute("padding-right")
        || hasAttribute("padding-top");
  }

  private int getSectionColumnCount() {
    return getParent().getChildren().stream()
        .filter(f -> !f.isRawElement())
        .mapToInt((v) -> 1)
        .sum();
  }

  // column gutter: the gutter is defined on the parent mj-section
  private boolean hasColumnGutter() {
    var gutter = localContext.gutter();
    return gutter != null && !gutter.isEmpty();
  }

  private double getNormalizedGutterValue(String targetUnit) {
    var gutter = localContext.gutter();
    if (Utils.isNullOrWhiteSpace(gutter)) {
      return 0;
    }
    var parsedGutter = CssUnitParser.parse(gutter);
    var targetIsPercent = "%".equals(targetUnit);
    var gutterIsPercent = parsedGutter.isPercent();
    if (gutterIsPercent == targetIsPercent) {
      return parsedGutter.valueFullPrecision();
    }
    if (targetIsPercent) {
      return parsedGutter.valueFullPrecision() / getParentContainerWidth() * 100;
    }
    return getParentContainerWidth() * parsedGutter.valueFullPrecision() / 100;
  }

  private int getSiblingCount() {
    if (!hasParentComponent()) {
      return 1;
    }
    return (int)
        getParent().getChildren().stream()
            .filter(c -> !(c instanceof HtmlComponent.HtmlTextComponent))
            .count();
  }

  private boolean isFirstSibling() {
    return index == 0;
  }

  private boolean isLastSibling() {
    return index + 1 == getSiblingCount();
  }

  private String getDesktopUnit() {
    return getParsedWidth().unit();
  }

  private record DesktopWidth(double parsedWidth, boolean percent) {}

  private DesktopWidth getDesktopWidth() {
    var parsedWidth = getParsedWidth();
    var unit = parsedWidth.unit();
    if (!hasColumnGutter()) {
      return new DesktopWidth(
          "px".equals(unit)
              ? normalizePxValue(parsedWidth.valueFullPrecision())
              : parsedWidth.valueFullPrecision(),
          parsedWidth.isPercent());
    }
    var sibling = getSiblingCount();
    var gutter = getNormalizedGutterValue(unit);
    var reduction = gutter * (sibling - 1) / sibling;
    var reducedWidth =
        Math.max(
            0,
            Double.parseDouble(
                Utils.normalizeUnitValue(parsedWidth.valueFullPrecision() - reduction)));
    if ("px".equals(unit)) {
      var floorWidth = Math.floor(reducedWidth);
      var fractional = reducedWidth - floorWidth;
      var extraPixels = Math.max(0, Math.min(sibling, Math.round(sibling * fractional)));
      return new DesktopWidth(floorWidth + (index < extraPixels ? 1 : 0), false);
    }
    return new DesktopWidth(reducedWidth, true);
  }

  // padding top/right/bottom/left for the desktop (media query/gutter class)
  private double[] getDesktopPaddingValues(String unit) {
    var isPx = "px".equals(unit);
    var gutter = getNormalizedGutterValue(unit);
    var normalizedGutter = isPx ? normalizePxValue(gutter) : gutter;
    var halfLeading = isPx ? Math.ceil(normalizedGutter / 2) : normalizedGutter / 2;
    var halfTrailing = isPx ? Math.floor(normalizedGutter / 2) : normalizedGutter / 2;
    var isRtl = "rtl".equals(localContext.direction());
    if (getSiblingCount() == 1) {
      return new double[] {0, 0, 0, 0};
    }
    // top, right, bottom, left
    if (isRtl) {
      return new double[] {
        0, isFirstSibling() ? 0 : halfTrailing, 0, isLastSibling() ? 0 : halfLeading
      };
    }
    return new double[] {
      0, isLastSibling() ? 0 : halfLeading, 0, isFirstSibling() ? 0 : halfTrailing
    };
  }

  private double[] getMobilePaddingValues() {
    var half = getNormalizedGutterValue("%") / 2;
    return new double[] {isFirstSibling() ? 0 : half, 0, isLastSibling() ? 0 : half, 0};
  }

  private static String formatPadding(double[] values, String unit) {
    return new StringBuilder()
        .append(Utils.normalizeUnitValue(values[0]))
        .append(unit)
        .append(" ")
        .append(Utils.normalizeUnitValue(values[1]))
        .append(unit)
        .append(" ")
        .append(Utils.normalizeUnitValue(values[2]))
        .append(unit)
        .append(" ")
        .append(Utils.normalizeUnitValue(values[3]))
        .append(unit)
        .toString();
  }

  private static String formatPaddingPx(double[] values) {
    return new StringBuilder()
        .append(doubleToString(normalizePxValue(values[0])))
        .append("px ")
        .append(doubleToString(normalizePxValue(values[1])))
        .append("px ")
        .append(doubleToString(normalizePxValue(values[2])))
        .append("px ")
        .append(doubleToString(normalizePxValue(values[3])))
        .append("px")
        .toString();
  }

  private String getDesktopPadding() {
    var unit = getDesktopUnit();
    var values = getDesktopPaddingValues(unit);
    return "px".equals(unit) ? formatPaddingPx(values) : formatPadding(values, unit);
  }

  private String getMobilePadding() {
    return formatPadding(getMobilePaddingValues(), "%");
  }

  private String getDesktopGutterClassName() {
    var gutterUnit = getDesktopUnit();
    var gutter = getNormalizedGutterValue(gutterUnit);
    var gutterUnitToken = "%".equals(gutterUnit) ? "per" : gutterUnit;
    var directionToken = "rtl".equals(localContext.direction()) ? "-rtl" : "";
    var normalizedGutter = "px".equals(gutterUnit) ? normalizePxValue(gutter) : gutter;
    var gutterToken = String.valueOf(Utils.normalizeUnitValue(normalizedGutter)).replace('.', '-');
    return "mj-column-gutter-"
        + getSiblingCount()
        + "-"
        + (index + 1)
        + "-"
        + gutterUnitToken
        + "-"
        + gutterToken
        + directionToken;
  }

  private String getMobileGutterPadding() {
    // group columns don't stack on mobile: keep the desktop horizontal padding
    return localContext.isInGroup() ? getDesktopPadding() : getMobilePadding();
  }

  private String getOutlookGutterPadding() {
    return formatPaddingPx(getDesktopPaddingValues("px"));
  }

  @Override
  CssBoxModel getBoxModel() {

    var paddings =
        getShorthandAttributeValue("padding", "right")
            + getShorthandAttributeValue("padding", "left");
    var borders =
        getShorthandBorderValue("border", "right") + getShorthandBorderValue("border", "left");
    var innerBorders =
        getShorthandBorderValue("inner-border", "left")
            + getShorthandBorderValue("inner-border", "right");
    var allPaddings = paddings + borders + innerBorders;

    if (hasParentComponent()) {
      var parent = (BodyComponent) getParentComponent();
      parentSectionColumnCount = getSectionColumnCount();
      var sectionWidth = parent.getChildContainerWidth();
      if (hasAttribute("width")) {
        containerWidth = getAttribute("width");
      } else {
        containerWidth = doubleToString(sectionWidth / parentSectionColumnCount) + "px";
      }
      var childContainerWidth = containerWidth;

      var parsedWidth = CssUnitParser.parse(containerWidth);
      if (parsedWidth.isPercent()) {
        parsedWidth = parsedWidth.withValue((sectionWidth * parsedWidth.value() / 100));
      }
      containerWidth = doubleToString(parsedWidth.valueFullPrecision()) + "px";
      childContainerWidth = doubleToString(parsedWidth.value() - allPaddings) + "px";

      var columnWidth = CssUnitParser.parse(childContainerWidth);
      return new CssBoxModel(parsedWidth.value(), borders, paddings, columnWidth.value());
    }

    var parsedContainerWidth = CssUnitParser.parse(context.containerWidth);
    return new CssBoxModel(
        parsedContainerWidth.value(), borders, paddings, parsedContainerWidth.value());
  }

  private long getParentContainerWidth() {
    if (hasParentComponent() && getParentComponent() instanceof BodyComponent parent) {
      return (long) parent.getChildContainerWidth();
    }
    return (long) CssUnitParser.parse(context.containerWidth).value();
  }

  private CssUnitParser.CssParsedUnit getParsedWidth() {
    String width =
        hasAttribute("width")
            ? getAttribute("width")
            : doubleToString(100. / getSectionColumnCount()) + "%";
    return CssUnitParser.parse(width);
  }

  private String getMobileWidth() {
    var width = getAttribute("width");
    // note: the attribute name is lowercased by the html parser
    var mobileWidth = getAttribute("mobilewidth");

    if (!"mobileWidth".equals(mobileWidth)) {
      return "100%";
    }

    // group columns don't stack on mobile: use the gutter reduced desktop width
    if (localContext.isInGroup() && hasColumnGutter()) {
      var desktopWidth = getDesktopWidth();
      if (desktopWidth.percent()) {
        return Utils.normalizeUnitValue(desktopWidth.parsedWidth()) + "%";
      }
      return Utils.normalizeUnitValue(desktopWidth.parsedWidth() / getParentContainerWidth() * 100)
          + "%";
    }

    if (Utils.isNullOrWhiteSpace(width)) {
      return (int) (100. / parentSectionColumnCount) + "%";
    }

    var parsedWidth = CssUnitParser.parse(width);

    return parsedWidth.isPercent()
        ? width
        : Utils.normalizeUnitValue(
                parsedWidth.valueFullPrecision() / getParentContainerWidth() * 100)
            + "%";
  }

  // mjml normalize the pixel value to an integer, see MjColumn.normalizePxValue
  private static double normalizePxValue(double value) {
    return Math.round(value);
  }

  String getWidthAsPixel() {

    var parsedWidth = getParsedWidth();
    var parsedContainerWidth = CssUnitParser.parse(containerWidth);

    // the percent value is resolved in the container width, we just need to remove the precision
    return doubleToString(
            parsedWidth.isPercent()
                ? normalizePxValue(parsedContainerWidth.valueFullPrecision())
                : normalizePxValue(parsedWidth.valueFullPrecision()))
        + "px";
  }

  private String getColumnClass() {
    var parsedWidth = getParsedWidth();
    var formattedClassNb = doubleToString(getDesktopWidth().parsedWidth()).replace('.', '-');

    var className =
        parsedWidth.isPercent()
            ? "mj-column-per-" + formattedClassNb
            : "mj-column-px-" + formattedClassNb;

    context.addMediaQuery(className, parsedWidth.withValue(getDesktopWidth().parsedWidth()));

    if (hasColumnGutter() && !localContext.isInGroup()) {
      // group columns already carry the gutter padding inline
      context.addMediaQuery(getDesktopGutterClassName(), null, getDesktopPadding());
    }
    return className;
  }

  private static final LinkedHashMap<String, AttributeValueType> ALLOWED_DEFAULT_ATTRIBUTES =
      mapOf(
          entry("background-color", of(null, AttributeType.COLOR)),
          entry("border", of(null)),
          entry("border-bottom", of(null)),
          entry("border-left", of(null)),
          entry("border-radius", of(null)),
          entry("border-right", of(null)),
          entry("border-top", of(null)),
          entry("direction", of("ltr")),
          entry("inner-background-color", of(null, AttributeType.COLOR)),
          entry("padding-bottom", of(null)),
          entry("padding-left", of(null)),
          entry("padding-right", of(null)),
          entry("padding-top", of(null)),
          entry("inner-border", of(null)),
          entry("inner-border-bottom", of(null)),
          entry("inner-border-left", of(null)),
          entry("inner-border-radius", of(null)),
          entry("inner-border-right", of(null)),
          entry("inner-border-top", of(null)),
          entry("padding", of(null)),
          entry("mobilewidth", of(null)),
          entry("vertical-align", of("top")),
          entry("width", of(null)));

  @Override
  LinkedHashMap<String, AttributeValueType> allowedAttributes() {
    return ALLOWED_DEFAULT_ATTRIBUTES;
  }

  @Override
  void setupStyles(CssStyleLibraries cssStyleLibraries) {
    var bHasGutter = hasGutter();
    var divStyle =
        mapOf(
            "font-size",
            "0px",
            "text-align",
            "left",
            "direction",
            getAttribute("direction"),
            "display",
            "inline-block",
            "vertical-align",
            getAttribute("vertical-align"),
            "width",
            getMobileWidth());
    if (hasColumnGutter()) {
      divStyle.put("padding", getMobileGutterPadding());
    }
    cssStyleLibraries.add("div", divStyle);

    var tableStyle =
        mapOf(
            "background-color", getAttribute("background-color"),
            "border", getAttribute("border"),
            "border-bottom", getAttribute("border-bottom"),
            "border-left", getAttribute("border-left"),
            "border-radius", getAttribute("border-radius"),
            "border-right", getAttribute("border-right"),
            "border-top", getAttribute("border-top"),
            "vertical-align", getAttribute("vertical-align"));
    if (hasBorderRadius()) {
      tableStyle.put("border-collapse", "separate");
    }

    var realTableStyle =
        bHasGutter
            ? mapOf(
                "background-color", getAttribute("inner-background-color"),
                "border", getAttribute("inner-border"),
                "border-bottom", getAttribute("inner-border-bottom"),
                "border-left", getAttribute("inner-border-left"),
                "border-radius", getAttribute("inner-border-radius"),
                "border-right", getAttribute("inner-border-right"),
                "border-top", getAttribute("inner-border-top"))
            : new LinkedHashMap<>(tableStyle);
    if (hasInnerBorderRadius()) {
      realTableStyle.put("border-collapse", "separate");
    }
    cssStyleLibraries.add("table", realTableStyle);

    var tdOutlookStyle =
        mapOf(
            "vertical-align", getAttribute("vertical-align"),
            "width", getWidthAsPixel());
    if (hasColumnGutter()) {
      tdOutlookStyle.put("padding", getOutlookGutterPadding());
    }
    cssStyleLibraries.add("tdOutlook", tdOutlookStyle);

    var gutterStyle = new LinkedHashMap<>(tableStyle);
    gutterStyle.put("padding", getAttribute("padding"));
    gutterStyle.put("padding-top", getAttribute("padding-top"));
    gutterStyle.put("padding-right", getAttribute("padding-right"));
    gutterStyle.put("padding-bottom", getAttribute("padding-bottom"));
    gutterStyle.put("padding-left", getAttribute("padding-left"));
    cssStyleLibraries.add("gutter", gutterStyle);
  }

  @Override
  StringBuilder renderChildren(HtmlRenderer renderer) {
    var sb = new StringBuilder();
    for (var childComponent : getChildren()) {
      var childContent = childComponent.renderMjml(renderer);
      if (Utils.isNullOrWhiteSpace(childContent)) {
        continue;
      }
      if (childComponent.isRawElement()) {
        sb.append(childContent);
      } else if (childComponent instanceof BodyComponent component) {
        sb.append("<tr>\n");
        sb.append("<td ")
            .append(
                component.htmlAttributes(
                    mapOf(
                        "align", component.getAttribute("align"),
                        "class", component.getAttribute("css-class"),
                        "style",
                            component.inlineCss(
                                mapOf(
                                    "background",
                                        component.getAttribute("container-background-color"),
                                    "font-size", "0px",
                                    "padding", component.getAttribute("padding"),
                                    "padding-top", component.getAttribute("padding-top"),
                                    "padding-right", component.getAttribute("padding-right"),
                                    "padding-bottom", component.getAttribute("padding-bottom"),
                                    "padding-left", component.getAttribute("padding-left"),
                                    "word-break", "break-word")))))
            .append(">\n");

        sb.append(childContent);

        sb.append("</td>\n");
        sb.append("</tr>\n");
      }
    }
    return sb;
  }

  private StringBuilder renderColumn(HtmlRenderer renderer) {
    var res = new StringBuilder();

    res.append("<table ")
        .append(
            htmlAttributes(
                mapOf(
                    "border", "0",
                    "cellpadding", "0",
                    "cellspacing", "0",
                    "role", "presentation",
                    "style", "table",
                    "width", "100%")))
        .append(">\n");
    res.append("<tbody>\n");
    res.append(renderChildren(renderer));
    res.append("</tbody>");
    res.append("</table>\n");

    return res;
  }

  private StringBuilder renderGutter(HtmlRenderer renderer) {
    var tableAttrs =
        mapOf(
            "border", "0",
            "cellpadding", "0",
            "cellspacing", "0",
            "role", "presentation",
            "width", "100%");
    if (hasBorderRadius()) {
      tableAttrs.put("style", "border-collapse:separate;");
    }

    var res = new StringBuilder();
    res.append("<table ").append(htmlAttributes(tableAttrs)).append(">\n");
    res.append("<tbody>\n");
    res.append("<tr>\n");
    res.append("<td ").append(htmlAttributes(mapOf("style", "gutter"))).append(">\n");
    res.append(renderColumn(renderer));
    res.append("</td>\n");
    res.append("</tr>\n");
    res.append("</tbody>\n");
    res.append("</table>\n");
    return res;
  }

  @Override
  StringBuilder renderMjml(HtmlRenderer renderer) {
    var classesName = new StringBuilder(getColumnClass());
    if (hasColumnGutter()) {
      classesName.append(" ").append(getDesktopGutterClassName());
    }
    classesName.append(" mj-outlook-group-fix");

    if (hasAttribute("css-class")) {
      classesName.append(" ").append(getAttribute("css-class"));
    }

    var bHasGutter = hasGutter();
    var res = new StringBuilder();

    res.append("<div ")
        .append(htmlAttributes(mapOf("class", classesName.toString(), "style", "div")))
        .append(">\n");
    res.append(bHasGutter ? renderGutter(renderer) : renderColumn(renderer));
    res.append("</div>\n");
    return res;
  }
}
