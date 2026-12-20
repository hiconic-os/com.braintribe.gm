package dev.hiconic.template.impl.html;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;

import dev.hiconic.template.impl.parser.StringTemplateSource;
import dev.hiconic.template.api.TemplateSyntaxDialect;

/** DOM front end for visible HTML template instructions and structural scaffolds. */
public final class HtmlDomTemplate {
    private static final Pattern PROMOTION = Pattern.compile("promote\\s*:\\s*\\((ListItem|Row|Cell)(?:\\s+scaffold\\s*:\\s*(true|false))?\\s*\\)");
    private static final Set<String> BLOCK_TAGS = Set.of("address", "article", "aside", "blockquote", "body",
            "caption", "dd", "div", "dl", "dt", "figcaption", "figure", "footer", "form", "h1", "h2", "h3",
            "h4", "h5", "h6", "header", "hr", "li", "main", "nav", "ol", "p", "pre", "section", "table",
            "tbody", "td", "tfoot", "th", "thead", "tr", "ul");

    private HtmlDomTemplate() {
    }

    public static String expand(String source) {
        return expand(source, TemplateSyntaxDialect.CLASSIC);
    }

    public static String expand(String source, TemplateSyntaxDialect dialect) {
        boolean fragmented = hasFragmentedMarker(source);
        if ((!fragmented && !source.contains("%(") && !source.contains("%{")) || !source.contains("<")) return source;
        List<String> markers = new ArrayList<>();
        Document document = Jsoup.parseBodyFragment(source);
        document.outputSettings().prettyPrint(false);
        normalizeFragments(document.body(), markers);
        if (!fragmented && !hasTypedControl(document.body(), markers)) return source;
        String expanded = children(document.body(), markers, dialect == TemplateSyntaxDialect.MODERN);
        for (int i = 0; i < markers.size(); i++)
            expanded = expanded.replace(token(i), markers.get(i));
        return expanded;
    }

    private static boolean hasFragmentedMarker(String source) {
        StringTemplateSource scanner = new StringTemplateSource(source);
        int cursor = 0;
        while (true) {
            int start = scanner.findNextMarker(cursor);
            if (start < 0) return false;
            var marker = scanner.scanMarker(start);
            if (!marker.terminated()) return false;
            String text = source.substring(start, marker.constructEnd());
            if (text.matches("(?s).*<[/!]?[A-Za-z][^>]*>.*")) return true;
            cursor = marker.constructEnd();
        }
    }

    private static String token(int index) {
        return "MODELED_HTML_TEMPLATE_TOKEN_" + index + "_END";
    }

    /** Joins a marker split by inline formatting, without crossing paragraphs, cells or list items. */
    private static void normalizeFragments(Element parent, List<String> markers) {
        List<TextNode> text = new ArrayList<>();
        for (Node node : parent.childNodes()) {
            if (node instanceof Element element && BLOCK_TAGS.contains(element.normalName())) {
                protectText(text, markers);
                text.clear();
                normalizeFragments(element, markers);
            } else collectInlineText(node, text, markers);
        }
        protectText(text, markers);
    }

    private static void collectInlineText(Node node, List<TextNode> text, List<String> markers) {
        if (node instanceof TextNode value) text.add(value);
        else if (node instanceof Element element) {
            if (element.normalName().equals("script") || element.normalName().equals("style")) {
                protectText(text, markers);
                text.clear();
            } else for (Node child : element.childNodes()) {
                if (child instanceof Element block && BLOCK_TAGS.contains(block.normalName())) {
                    protectText(text, markers);
                    text.clear();
                    normalizeFragments(block, markers);
                } else collectInlineText(child, text, markers);
            }
        }
    }

    private static void protectText(List<TextNode> nodes, List<String> markers) {
        if (nodes.isEmpty()) return;
        StringBuilder text = new StringBuilder();
        List<Integer> starts = new ArrayList<>();
        for (TextNode node : nodes) {
            starts.add(text.length());
            text.append(node.getWholeText());
        }
        String source = text.toString();
        StringTemplateSource scanner = new StringTemplateSource(source);
        List<int[]> ranges = new ArrayList<>();
        int cursor = 0;
        while (true) {
            int start = scanner.findNextMarker(cursor);
            if (start < 0) break;
            var marker = scanner.scanMarker(start);
            if (!marker.terminated()) break;
            ranges.add(new int[] { start, marker.constructEnd() });
            cursor = marker.constructEnd();
        }
        for (int rangeIndex = ranges.size() - 1; rangeIndex >= 0; rangeIndex--) {
            int from = ranges.get(rangeIndex)[0];
            int to = ranges.get(rangeIndex)[1];
            String replacement = token(markers.size());
            markers.add(source.substring(from, to));
            for (int index = nodes.size() - 1; index >= 0; index--) {
                TextNode node = nodes.get(index);
                int start = starts.get(index);
                int end = start + node.getWholeText().length();
                if (end <= from || start >= to) continue;
                String value = node.getWholeText();
                int left = Math.max(0, from - start);
                int right = Math.min(value.length(), to - start);
                node.text(value.substring(0, left) + (start <= from && from < end ? replacement : "")
                        + value.substring(right));
                if (node.getWholeText().isEmpty()) removeEmptyInline(node);
            }
        }
    }

    private static void removeEmptyInline(TextNode text) {
        Node parent = text.parent();
        text.remove();
        while (parent instanceof Element element && !BLOCK_TAGS.contains(element.normalName())
                && element.childNodeSize() == 0) {
            parent = element.parent();
            element.remove();
        }
    }

    private enum Scope { LIST_ITEM, ROW, CELL }

    private record Control(String instruction, Scope scope, boolean closing) {}

    private static String children(Element parent, List<String> markers, boolean modern) {
        StringBuilder out = new StringBuilder();
        List<Scope> open = new ArrayList<>();
        for (Node node : parent.childNodes()) {
            if (!(node instanceof Element element)) {
                out.append(node.outerHtml());
                continue;
            }
            Scope expectedClose = open.isEmpty() ? null : open.get(open.size() - 1);
            Control control = control(element, markers, expectedClose, modern);
            if (control != null) {
                out.append("%(").append(control.instruction()).append(")");
                if (control.closing()) {
                    if (expectedClose != control.scope())
                        throw new IllegalArgumentException("HTML structural closing has no matching opening in <"
                                + parent.normalName() + ">");
                    if (control.instruction().equals("end")) open.remove(open.size() - 1);
                } else open.add(control.scope());
                continue;
            }
            out.append(element(element, markers, modern));
        }
        if (!open.isEmpty())
            throw new IllegalArgumentException("Unclosed HTML structural loop in <" + parent.normalName() + ">");
        return out.toString();
    }

    private static String element(Element element, List<String> markers, boolean modern) {
        Element shell = element.clone().empty();
        String serialized = shell.outerHtml();
        String closing = "</" + element.tagName() + ">";
        int boundary = serialized.lastIndexOf(closing);
        return boundary < 0 ? serialized : serialized.substring(0, boundary)
                + children(element, markers, modern) + serialized.substring(boundary);
    }

    private static Control control(Element element, List<String> markers, Scope expectedClose, boolean modern) {
        Scope host = hostScope(element);
        if (host == null) return null;
        String instruction = markerOnlyInstruction(element, markers);
        if (instruction == null) return null;
        if (isClosing(instruction)) {
            if (host == expectedClose) return new Control(instruction, host, true);
            if (host == Scope.ROW && expectedClose == Scope.CELL) return null;
            if (host == Scope.ROW && expectedClose == null) return null;
            throw new IllegalArgumentException("Ambiguous or unmatched HTML structural closing in <"
                    + element.normalName() + ">");
        }
        if (modern && instruction.startsWith("foreach "))
            instruction = "for-each " + instruction.substring("foreach ".length());
        if (modern && instruction.startsWith("foreach("))
            instruction = "for-each(" + instruction.substring("foreach(".length());
        if (modern && instruction.startsWith("forEach "))
            instruction = "for-each " + instruction.substring("forEach ".length());
        if (modern && instruction.startsWith("forEach("))
            instruction = "for-each(" + instruction.substring("forEach(".length());
        if (modern) instruction = instruction.replaceFirst("^for-each\\s+\\(", "for-each(");
        boolean modernCall = modern && instruction.startsWith("for-each(");
        if (!modernCall && !instruction.startsWith("for-each ")) return null;
        Matcher promotion = PROMOTION.matcher(instruction);
        Scope requested;
        if (promotion.find()) requested = Scope.valueOf(promotion.group(1).replaceAll("([a-z])([A-Z])", "$1_$2").toUpperCase());
        else requested = host;
        if (host != requested) {
            if (host == Scope.ROW && requested == Scope.CELL) return null;
            throw new IllegalArgumentException("HTML promotion " + requested + " does not match <"
                    + element.normalName() + ">");
        }
        if (promotion.find(0) && "false".equals(promotion.group(2)))
            throw new IllegalArgumentException("A marker-only HTML steering element requires scaffold: true");
        if (promotion.find(0)) {
            if (promotion.group(2) == null)
                instruction = instruction.substring(0, promotion.end() - 1) + " scaffold: true"
                        + instruction.substring(promotion.end() - 1);
        } else if (modernCall)
            instruction = instruction.substring(0, instruction.length() - 1)
                    + ", promote: (" + scopeName(requested) + " scaffold: true))";
        else instruction += " promote: (" + scopeName(requested) + " scaffold: true)";
        return new Control(instruction, host, false);
    }

    private static String scopeName(Scope scope) {
        return switch (scope) {
            case LIST_ITEM -> "ListItem";
            case ROW -> "Row";
            case CELL -> "Cell";
        };
    }

    private static String markerOnlyInstruction(Element element, List<String> markers) {
        if (element.normalName().equals("tr") && (element.childrenSize() != 1
                || !Set.of("td", "th").contains(element.child(0).normalName()))) return null;
        String text = element.text().trim();
        for (int i = 0; i < markers.size(); i++) text = text.replace(token(i), markers.get(i));
        if (!text.startsWith("%(") || !text.endsWith(")")) return null;
        return text.substring(2, text.length() - 1).trim();
    }

    private static boolean hasTypedControl(Element parent, List<String> markers) {
        for (Element child : parent.children()) {
            if (hostScope(child) != null && markerOnlyInstruction(child, markers) != null
                    || hasTypedControl(child, markers)) return true;
        }
        return false;
    }

    private static Scope hostScope(Element element) {
        return switch (element.normalName()) {
            case "li" -> Scope.LIST_ITEM;
            case "tr" -> Scope.ROW;
            case "td", "th" -> Scope.CELL;
            default -> null;
        };
    }

    private static boolean isClosing(String instruction) {
        return instruction.equals("end") || instruction.equals("else") || instruction.equals("empty");
    }
}
