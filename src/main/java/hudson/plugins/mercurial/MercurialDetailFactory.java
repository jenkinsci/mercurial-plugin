package hudson.plugins.mercurial;

import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.model.Run;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import jenkins.model.details.Detail;
import jenkins.model.details.DetailFactory;
import jenkins.model.details.DetailGroup;
import jenkins.scm.api.SCMDetailGroup;
import org.kohsuke.accmod.Restricted;
import org.kohsuke.accmod.restrictions.NoExternalUse;
import org.kohsuke.stapler.Stapler;
import org.kohsuke.stapler.StaplerRequest2;

/**
 * Shows the Mercurial revisions a build checked out in the details of the new build page.
 */
@Extension
@Restricted(NoExternalUse.class)
@SuppressWarnings("rawtypes")
public class MercurialDetailFactory extends DetailFactory<Run> {

    static final String ICON = "/plugin/mercurial/images/logo.svg";

    @Override
    public Class<Run> type() {
        return Run.class;
    }

    @NonNull
    @Override
    public List<? extends Detail> createFor(@NonNull Run target) {
        Run<?, ?> run = target;
        // A checkout of the same revision into the same directory is recorded once per checkout step
        Map<String, MercurialTagAction> checkouts = new LinkedHashMap<>();
        for (MercurialTagAction action : run.getActions(MercurialTagAction.class)) {
            checkouts.putIfAbsent(action.getId() + ":" + action.getSubdir(), action);
        }
        if (checkouts.isEmpty()) {
            return List.of();
        }
        if (checkouts.size() > 1) {
            return List.of(new MercurialCheckoutsDetail(run, List.copyOf(checkouts.values())));
        }

        String url = getUrl(run);
        MercurialTagAction checkout = checkouts.values().iterator().next();
        List<Detail> details = new ArrayList<>();
        if (checkout.getBranch() != null && !checkout.getBranch().isEmpty()) {
            details.add(new MercurialDetail(
                    run, "symbol-git-branch-outline plugin-ionicons-api", checkout.getBranch(), url));
        }
        details.add(new MercurialDetail(run, ICON, checkout.getShortId(), url));
        return details;
    }

    /**
     * The page with the Mercurial build data of the run.
     */
    @NonNull
    private static String getUrl(Run<?, ?> run) {
        StaplerRequest2 request = Stapler.getCurrentRequest2();
        String contextPath = request == null ? "" : request.getContextPath();
        return contextPath + "/" + run.getUrl() + "mercurial";
    }

    /**
     * A fact about the single checkout of a build.
     */
    @Restricted(NoExternalUse.class)
    public static class MercurialDetail extends Detail {

        private final String iconClassName;
        private final String displayName;
        private final String link;

        MercurialDetail(
                @NonNull Run<?, ?> run, @NonNull String iconClassName, @NonNull String displayName, @NonNull String link) {
            super(run);
            this.iconClassName = iconClassName;
            this.displayName = displayName;
            this.link = link;
        }

        @Override
        public String getIconClassName() {
            return iconClassName;
        }

        @Override
        public String getDisplayName() {
            return displayName;
        }

        @Override
        public String getLink() {
            return link;
        }

        @Override
        public DetailGroup getGroup() {
            return SCMDetailGroup.get();
        }
    }
}
