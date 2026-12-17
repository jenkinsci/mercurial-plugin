package hudson.plugins.mercurial;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

import hudson.model.FreeStyleBuild;
import hudson.model.User;
import java.util.List;
import java.util.Map;
import jenkins.model.experimentalflags.UserExperimentalFlagsProperty;
import org.htmlunit.html.HtmlElement;
import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class MercurialDetailFactoryTest {

    private static final String NODE = "5703b34f17d5fec7bbff2f360c0b6c3d0b952f65";
    private static final String OTHER_NODE = "0123456789abcdef0123456789abcdef01234567";

    private JenkinsRule j;

    @BeforeEach
    void setUp(JenkinsRule rule) throws Exception {
        j = rule;
        j.jenkins.setSecurityRealm(j.createDummySecurityRealm());
        User.getById("new", true)
                .addProperty(new UserExperimentalFlagsProperty(Map.of("new-build-page.flag", "true")));
        User.getById("classic", true)
                .addProperty(new UserExperimentalFlagsProperty(Map.of("new-build-page.flag", "false")));
    }

    @Test
    void revisionAndBranchAreDetails() throws Exception {
        FreeStyleBuild b = j.buildAndAssertSuccess(j.createFreeStyleProject());
        b.addAction(new MercurialTagAction(NODE, "42", null, "stable"));
        b.save();

        HtmlPage page = page("new", b.getUrl());
        assertThat(legacyCards(page), empty());
        assertThat(detailTexts(page), hasItem("5703b34f17d5"));
        assertThat(detailTexts(page), hasItem("stable"));
        assertThat(
                page.querySelector("a.jenkins-details__item[href$='/" + b.getUrl() + "mercurial']"), notNullValue());
    }

    @Test
    void severalCheckoutsAreListedInADialog() throws Exception {
        FreeStyleBuild b = j.buildAndAssertSuccess(j.createFreeStyleProject());
        b.addAction(new MercurialTagAction(NODE, "42", "app", "default"));
        b.addAction(new MercurialTagAction(OTHER_NODE, "7", "lib", "stable"));
        b.save();

        HtmlPage page = page("new", b.getUrl());
        assertThat(legacyCards(page), empty());
        assertThat(detailTexts(page), hasItem("2 Mercurial checkouts"));
        assertThat(detailTexts(page), not(hasItem("5703b34f17d5")));
        String dialog = openDialog("new", b.getUrl(), "2 Mercurial checkouts");
        assertThat(dialog, containsString("5703b34f17d5"));
        assertThat(dialog, containsString("0123456789ab"));
        assertThat(dialog, containsString("lib"));
    }

    @Test
    void sameCheckoutTwiceIsShownOnce() throws Exception {
        FreeStyleBuild b = j.buildAndAssertSuccess(j.createFreeStyleProject());
        b.addAction(new MercurialTagAction(NODE, "42", null, null));
        b.addAction(new MercurialTagAction(NODE, "42", null, null));
        b.save();

        HtmlPage page = page("new", b.getUrl());
        assertThat(
                detailTexts(page).stream()
                        .filter(t -> t.equals("5703b34f17d5"))
                        .toList(),
                contains("5703b34f17d5"));
    }

    @Test
    void classicBuildPageKeepsTheSummary() throws Exception {
        FreeStyleBuild b = j.buildAndAssertSuccess(j.createFreeStyleProject());
        b.addAction(new MercurialTagAction(NODE, "42", null, "stable"));
        b.save();

        assertThat(page("classic", b.getUrl()).getVisibleText(), containsString("Revision: " + NODE));
    }

    /**
     * The text of the dialog the button opens, which is loaded with JavaScript.
     */
    private String openDialog(String user, String url, String button) throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient().login(user)) {
            HtmlPage page = wc.goTo(url);
            page.<HtmlElement>getFirstByXPath("//button[contains(., '" + button + "')]")
                    .click();
            wc.waitForBackgroundJavaScript(10000);
            return ((HtmlElement) page.querySelector(".jenkins-dialog")).asNormalizedText();
        }
    }

    private HtmlPage page(String user, String url) throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient().withJavaScriptEnabled(false).login(user)) {
            return wc.goTo(url);
        }
    }

    private static List<String> detailTexts(HtmlPage page) {
        return page.querySelectorAll(".jenkins-details__item").stream()
                .map(n -> n.getTextContent().strip())
                .toList();
    }

    /**
     * The contents of the Legacy card, if there is one with any. Cores before 2.595 show the card even when it's empty.
     */
    private static List<String> legacyCards(HtmlPage page) {
        return page.querySelectorAll(".jenkins-card").stream()
                .filter(card -> card.querySelector(".jenkins-card__title")
                        .getTextContent()
                        .strip()
                        .equals("Legacy"))
                .map(card -> card.querySelector(".jenkins-card__content").getTextContent().strip())
                .filter(text -> !text.isEmpty())
                .toList();
    }
}
