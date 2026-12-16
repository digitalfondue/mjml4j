package ch.digitalfondue.mjml4j;

import static ch.digitalfondue.mjml4j.AttributeValueType.of;
import static ch.digitalfondue.mjml4j.Utils.doubleToString;
import static ch.digitalfondue.mjml4j.Utils.mapOf;

import ch.digitalfondue.mjml4j.AttributeValueType.AttributeType;
import java.util.LinkedHashMap;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

class MjmlComponentGroup extends BaseComponent.BodyComponent {

  private String containerWidth = null;

  MjmlComponentGroup(Element element, BaseComponent parent, GlobalContext context) {
    super(element, parent, context);
  }

  private static final LinkedHashMap<String, AttributeValueType> ALLOWED_DEFAULT_ATTRIBUTES =
      mapOf(
          "background-color", of(null, AttributeType.COLOR),
          "direction", of("ltr"),
          "vertical-align", of(null),
          "width", of(null));

  @Override
  LinkedHashMap<String, AttributeValueType> allowedAttributes() {
    return ALLOWED_DEFAULT_ATTRIBUTES;
  }

  @Override
  LocalContext getChildContext() {
    return localContext.withIsInGroup(true).withDirection(getAttribute("direction"));
  }

  @Override
  void setupStyles(CssStyleLibraries cssStyleLibraries) {
    cssStyleLibraries.add(
        "div",
        mapOf(
            "font-size", "0",
            "line-height", "0",
            "text-align", "left",
            "display", "inline-block",
            "width", "100%",
            "direction", getAttribute("direction"),
            "vertical-align", getAttribute("vertical-align"),
            "background-color", getAttribute("background-color")));

    cssStyleLibraries.add(
        "tdOutlook",
        mapOf(
            "vertical-align", getAttribute("vertical-align"),
            "width", getWidthAsPixel()));
  }

  @Override
  CssBoxModel getBoxModel() {
    var parsedContextContainerWidth = CssUnitParser.parse(context.containerWidth);

    if (!hasParentComponent()) {
      return new CssBoxModel(
          parsedContextContainerWidth.value(), 0, 0, parsedContextContainerWidth.value());
    }

    var parent = (BodyComponent) getParentComponent();
    var parentContainerWidth = parent.getChildContainerWidth();

    var paddings =
        getShorthandAttributeValue("padding", "right")
            + getShorthandAttributeValue("padding", "left");
    var borders =
        getShorthandBorderValue("border", "right") + getShorthandBorderValue("border", "left");

    containerWidth = getAttribute("width");
    if (Utils.isNullOrWhiteSpace(containerWidth)) {
      containerWidth = doubleToString(parentContainerWidth / getSectionColumnCount()) + "px";
    }

    return new CssBoxModel(
        parentContainerWidth, borders, paddings, parentContainerWidth - paddings - borders);
  }

  @Override
  double getChildContainerWidth() {
    // the group width, without the horizontal paddings
    var parsedWidth = CssUnitParser.parse(containerWidth);
    if (parsedWidth.isPercent()) {
      parsedWidth =
          parsedWidth.withValue(
              getContainerOuterWidth()
                  * parsedWidth.valueFullPrecision()
                  / 100); // already resolved in getBoxModel
    }
    var paddings =
        getShorthandAttributeValue("padding", "right")
            + getShorthandAttributeValue("padding", "left");
    return parsedWidth.valueFullPrecision() - paddings;
  }

  private int getSectionColumnCount() {
    var childNodes = getElement().getParentNode().getChildNodes();

    int count = 0;
    for (int i = 0; i < childNodes.getLength(); i++) {
      var child = childNodes.item(i);
      if (child.getNodeType() == Node.ELEMENT_NODE) {
        count++;
      }
    }
    return count;
  }

  private CssUnitParser.CssParsedUnit getParsedWidth() {
    String width;
    if (hasAttribute("width")) width = getAttribute("width");
    else width = doubleToString(100. / getSectionColumnCount()) + "%";
    return CssUnitParser.parse(width);
  }

  private String getWidthAsPixel() {
    var parsedWidth = getParsedWidth();

    return parsedWidth.isPercent()
        ? doubleToString(getContainerOuterWidth() * parsedWidth.value() / 100) + "px"
        : doubleToString(parsedWidth.valueFullPrecision()) + "px";
  }

  private String getColumnClass() {
    var parsedWidth = getParsedWidth();
    // mjml truncate the width for the class name
    var formattedClassNb = Long.toString((long) parsedWidth.valueFullPrecision());

    var className =
        parsedWidth.isPercent()
            ? "mj-column-per-" + formattedClassNb
            : "mj-column-px-" + formattedClassNb;

    context.addMediaQuery(className, parsedWidth.withValue(parsedWidth.valueFullPrecision()));
    return className;
  }

  private String getElementWidth(String width) {
    if (Utils.isNullOrWhiteSpace(width)) {
      return (long) getContainerOuterWidth() / getSectionColumnCount() + "px";
    }

    var parsedWidth = CssUnitParser.parse(width);

    return parsedWidth.isPercent()
        ? doubleToString(100 * parsedWidth.valueFullPrecision() / getChildContainerWidth()) + "px"
        : doubleToString(parsedWidth.valueFullPrecision()) + parsedWidth.unit();
  }

  @Override
  StringBuilder renderChildren(HtmlRenderer renderer) {
    var sb = new StringBuilder();
    for (var childComponent : getChildren()) {
      var childContent = childComponent.renderMjml(renderer);
      if (Utils.isNullOrWhiteSpace(childContent)) continue;
      if (childComponent.isRawElement()) {
        sb.append(childContent);
      } else if (childComponent instanceof BodyComponent component) {
        sb.append("<!--[if mso | IE]>\n");
        sb.append("<td ")
            .append(
                component.htmlAttributes(
                    mapOf(
                        "style",
                        component.inlineCss(
                            mapOf(
                                "align", component.getAttribute("align"),
                                "vertical-align", component.getAttribute("vertical-align"),
                                "width",
                                    getElementWidth(
                                        component instanceof MjmlComponentColumn column
                                            ? column.getWidthAsPixel()
                                            : component.getAttribute("width")))))))
            .append(" >\n");
        sb.append("<![endif]-->\n");
        sb.append(childContent);
        sb.append("<!--[if mso | IE]>\n");
        sb.append("</td>\n");
        sb.append("<![endif]-->\n");
      }
    }
    return sb;
  }

  @Override
  StringBuilder renderMjml(HtmlRenderer renderer) {
    var res = new StringBuilder();

    var classesName = getColumnClass() + " mj-outlook-group-fix";
    if (hasAttribute("css-class")) classesName += " " + getAttribute("css-class");

    res.append("<div ")
        .append(htmlAttributes(mapOf("class", classesName, "style", "div")))
        .append(">\n");
    res.append("<!--[if mso | IE]>\n");
    res.append("<table ")
        .append(
            htmlAttributes(
                mapOf(
                    "bgcolor",
                        // mjml does not render the bgcolor attribute when the
                        // background-color is explicitly set to none
                        "none".equals(getAttribute("background-color"))
                            ? null
                            : getAttribute("background-color"),
                    "border", "0",
                    "cellpadding", "0",
                    "cellspacing", "0",
                    "role", "presentation")))
        .append(" >\n");
    res.append("<tr>\n");
    res.append("<![endif]-->\n");
    res.append(renderChildren(renderer));
    res.append("<!--[if mso | IE]>\n</tr>\n</table>\n<![endif]-->\n");
    res.append("</div>\n");
    return res;
  }

  @Override
  String getInheritingAttribute(String attributeName) {
    // note: the attribute name is lowercased by the html parser
    return "mobilewidth".equals(attributeName) ? "mobileWidth" : null;
  }
}
