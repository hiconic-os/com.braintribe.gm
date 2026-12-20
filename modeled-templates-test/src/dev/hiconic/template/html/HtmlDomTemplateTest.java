package dev.hiconic.template.html;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.jsoup.Jsoup;
import org.junit.Test;

import com.braintribe.gm.model.reason.Maybe;

import dev.hiconic.template.api.Template;
import dev.hiconic.template.api.TemplateFactories;
import dev.hiconic.template.api.TemplateSyntaxDialect;
import dev.hiconic.template.impl.html.HtmlDomTemplate;
import dev.hiconic.template.test.model.TemplateTestInput;
import dev.hiconic.template.test.model.TestPerson;

public class HtmlDomTemplateTest {

    @Test
    public void listSteeringItemsAreVisibleInSourceAndAbsentFromResult() {
        String source = "<ul><li>%(for-each input.persons p)</li>"
                + "<li>${p.name}</li><li>%(end)</li></ul>";
        String html = render(source);
        assertEquals(List.of("Ada", "Bob"), Jsoup.parseBodyFragment(html).select("li").eachText());
        assertFalse(html.contains("for-each"));
    }

    @Test
    public void tableSteeringInfersRowScopeFromItsElement() {
        String source = "<table><tr><td>%(for-each input.persons p)</td></tr>"
                + "<tr><td>${p.name}</td></tr><tr><td>%(end)</td></tr></table>";
        assertEquals(List.of("Ada", "Bob"), Jsoup.parseBodyFragment(render(source)).select("tr td").eachText());
    }

    @Test
    public void modernTableSteeringInfersRowScopeFromItsElement() {
        String source = "<table><tr><td>%(forEach(input.persons, person))</td></tr>"
                + "<tr><td>${person.name}</td></tr><tr><td>%(end)</td></tr></table>";
        assertEquals(List.of("Ada", "Bob"), Jsoup.parseBodyFragment(renderModern(source)).select("tr td").eachText());
        String declaration = "<table><tr><td colspan=\"2\">%(foreach (const person of input.persons))</td></tr>"
                + "<tr><td>${person.name}</td><td>ok</td></tr>"
                + "<tr><td colspan=\"2\">%(end)</td></tr></table>";
        assertEquals(List.of("Ada", "Bob"), Jsoup.parseBodyFragment(renderModern(declaration)).select("tr td:first-child").eachText());
    }

    @Test
    public void explicitRowAndCellScopesRepeatTheCorrectUnit() {
        String rows = "<table><tbody><tr><td>%(for-each input.persons p promote: (Row scaffold: true))</td></tr>"
                + "<tr><td>${p.name}</td></tr><tr><td>%(end)</td></tr></tbody></table>";
        assertEquals(List.of("Ada", "Bob"), Jsoup.parseBodyFragment(render(rows)).select("tr td").eachText());

        String cells = "<table><tr><td>%(for-each input.persons p promote: (Cell scaffold: true))</td>"
                + "<td>${p.name}</td><td>%(end)</td></tr></table>";
        assertEquals(List.of("Ada", "Bob"), Jsoup.parseBodyFragment(render(cells)).select("tr td").eachText());
    }

    @Test
    public void joinsExpressionsSplitByInlineFormatting() {
        String html = render("<p>${input.ti<strong>tle}</strong></p>");
        assertEquals("Demo", Jsoup.parseBodyFragment(html).selectFirst("p").text());
        assertFalse(html.contains("<strong></strong>"));
    }

    private static String render(String source) {
        Maybe<Template<TemplateTestInput>> parsed = TemplateFactories.html()
                .withRoot(TemplateTestInput.T).parseHtml(source);
        assertTrue(parsed.isSatisfied() ? "" : parsed.whyUnsatisfied().stringify(), parsed.isSatisfied());
        TemplateTestInput input = TemplateTestInput.T.create();
        input.setTitle("Demo");
        input.setPersons(List.of(person("Ada"), person("Bob")));
        return parsed.get().evaluateToString(input);
    }

    private static String renderModern(String source) {
        Maybe<Template<TemplateTestInput>> parsed = TemplateFactories.html()
                .syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(TemplateTestInput.T).parseHtml(source);
        assertTrue(parsed.isSatisfied() ? "" : parsed.whyUnsatisfied().stringify(), parsed.isSatisfied());
        TemplateTestInput input = TemplateTestInput.T.create();
        input.setPersons(List.of(person("Ada"), person("Bob")));
        return parsed.get().evaluateToString(input);
    }

    private static TestPerson person(String name) {
        TestPerson person = TestPerson.T.create();
        person.setName(name);
        return person;
    }
}
