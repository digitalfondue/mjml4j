package ch.digitalfondue.mjml4j;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Supplier;
import org.w3c.dom.Document;

class GlobalContext {

  final Document document;
  String title = "";
  String previewText = "";
  String breakpoint = "480px";
  String containerWidth = "600px";
  String backgroundColor = "";
  String bodyId = "";
  String bodyCssClass = "";
  final String language;
  final String dir;
  //
  final Mjml4j.IncludeResolver includeResolver;
  final ArrayDeque<String> currentResourcePaths = new ArrayDeque<>();
  final ArrayDeque<MjmlComponent.MjmlRootComponent> rootComponents = new ArrayDeque<>();
  //

  final LinkedHashMap<String, String> fonts =
      Utils.mapOf(
          "Open Sans", "https://fonts.googleapis.com/css?family=Open+Sans:300,400,500,700",
          "Droid Sans", "https://fonts.googleapis.com/css?family=Droid+Sans:300,400,500,700",
          "Lato", "https://fonts.googleapis.com/css?family=Lato:300,400,500,700",
          "Roboto", "https://fonts.googleapis.com/css?family=Roboto:300,400,500,700",
          "Ubuntu", "https://fonts.googleapis.com/css?family=Ubuntu:300,400,500,700");
  // the head styles are lazily evaluated: they can depend on the breakpoint, which can be
  // defined in the head (mj-breakpoint) after the components have been processed
  final LinkedHashMap<String, Supplier<String>> headStyle = new LinkedHashMap<>();
  final List<Supplier<String>> componentsHeadStyle = new ArrayList<>();

  final LinkedHashMap<String, String> mediaQueries = new LinkedHashMap<>();

  record AttributeNameTagName(String attributeName, String tagName) {}

  record ClassNameAttributeName(String className, String attributeName) {}

  record ParentElementClassNameAttributeName(
      String parentClassName, String childTagName, String attributeName) {}

  final LinkedHashMap<AttributeNameTagName, String> attributesByTagName = new LinkedHashMap<>();
  final LinkedHashMap<ClassNameAttributeName, String> attributesByClass = new LinkedHashMap<>();
  final LinkedHashMap<ParentElementClassNameAttributeName, String> attributesByParentClass =
      new LinkedHashMap<>();
  final LinkedHashMap<String, LinkedHashMap<String, String>> htmlAttributes = new LinkedHashMap<>();

  final List<String> styles = new ArrayList<>();
  final List<String> inlineStyles = new ArrayList<>();

  GlobalContext(Document document, Mjml4j.Configuration configuration) {
    this.document = document;
    String dir = configuration.dir().value();
    String language = configuration.language();
    //
    var rootElem = document.getDocumentElement();
    if (!Utils.isNullOrWhiteSpace(rootElem.getAttribute("dir"))) {
      dir = rootElem.getAttribute("dir");
    }
    if (!Utils.isNullOrWhiteSpace(rootElem.getAttribute("lang"))) {
      language = rootElem.getAttribute("lang");
    }
    this.dir = dir;
    this.language = language;
    //
    this.includeResolver = configuration.includeResolver();
    //
  }

  void addFont(String name, String href) {
    if (fonts.containsKey(name)) {
      var hrefCurrent = mediaQueries.get(name);
      if (hrefCurrent != null && hrefCurrent.equalsIgnoreCase(href)) {
        return;
      }
    }
    fonts.put(name, href);
  }

  void addStyle(String css, boolean inline) {
    if (css == null || css.isBlank()) {
      return;
    }

    if (inline) {
      inlineStyles.add(css);
    } else {
      styles.add(css);
    }
  }

  void addHeadStyle(String componentName, Supplier<String> css) {
    if (Utils.isNullOrWhiteSpace(componentName) || headStyle.containsKey(componentName)) {
      return;
    }
    headStyle.put(componentName, css);
  }

  List<String> resolvedComponentsHeadStyle() {
    var res = new ArrayList<String>();
    for (var css : componentsHeadStyle) {
      var value = css.get();
      if (!Utils.isNullOrWhiteSpace(value)) {
        res.add(value);
      }
    }
    return res;
  }

  LinkedHashMap<String, String> resolvedHeadStyle() {
    var res = new LinkedHashMap<String, String>();
    for (var css : headStyle.entrySet()) {
      var value = css.getValue().get();
      if (!Utils.isNullOrWhiteSpace(value)) {
        res.put(css.getKey(), value);
      }
    }
    return res;
  }

  void addComponentHeadStyle(Supplier<String> css) {
    componentsHeadStyle.add(css);
  }

  void addMediaQuery(String className, CssUnitParser.CssParsedUnit cssParsedUnit) {
    addMediaQuery(className, cssParsedUnit, null);
  }

  void addMediaQuery(String className, CssUnitParser.CssParsedUnit cssParsedUnit, String padding) {
    var declarations = new ArrayList<String>();
    if (cssParsedUnit != null) {
      declarations.add("width: " + cssParsedUnit + " !important;");
      declarations.add("max-width: " + cssParsedUnit + ";");
    }
    if (!Utils.isNullOrWhiteSpace(padding)) {
      declarations.add("padding: " + padding + " !important;");
    }
    var mediaQueryString = "{\n        " + String.join("\n        ", declarations) + "\n      }";

    if (mediaQueries.containsKey(className)) {
      var mediaQueryCurrent = mediaQueries.get(className);

      if (Utils.equalsIgnoreCase(mediaQueryCurrent, mediaQueryString)) {
        return;
      }
    }
    mediaQueries.put(className, mediaQueryString);
  }

  void setClassAttribute(String attributeName, String className, String value) {
    attributesByClass.put(new ClassNameAttributeName(className, attributeName), value);
  }

  void setParentClassAttribute(
      String attributeName, String parentClassName, String childTagName, String attributeValue) {
    attributesByParentClass.put(
        new ParentElementClassNameAttributeName(parentClassName, childTagName, attributeName),
        attributeValue);
  }

  void setTypeAttribute(String attributeName, String tagName, String value) {
    attributesByTagName.put(new AttributeNameTagName(attributeName, tagName), value);
  }

  void addHtmlAttributes(String selectorPath, String attributeName, String value) {
    if (!htmlAttributes.containsKey(selectorPath)) {
      htmlAttributes.put(selectorPath, new LinkedHashMap<>());
    }
    htmlAttributes.get(selectorPath).put(attributeName, value);
  }
}
