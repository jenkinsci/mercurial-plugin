package hudson.plugins.mercurial;

import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.model.Run;
import java.util.List;
import jenkins.model.details.Detail;
import jenkins.model.details.DetailGroup;
import jenkins.scm.api.SCMDetailGroup;
import org.kohsuke.accmod.Restricted;
import org.kohsuke.accmod.restrictions.NoExternalUse;

/**
 * The Mercurial checkouts of a build with several of them, listed in a dialog.
 */
@Restricted(NoExternalUse.class)
public class MercurialCheckoutsDetail extends Detail {

    private final List<MercurialTagAction> checkouts;

    MercurialCheckoutsDetail(@NonNull Run<?, ?> run, @NonNull List<MercurialTagAction> checkouts) {
        super(run);
        this.checkouts = checkouts;
    }

    public List<MercurialTagAction> getCheckouts() {
        return checkouts;
    }

    @Override
    public String getIconClassName() {
        return MercurialDetailFactory.ICON;
    }

    @Override
    public String getDisplayName() {
        return Messages.MercurialCheckoutsDetail_DisplayName(checkouts.size());
    }

    @Override
    public DetailGroup getGroup() {
        return SCMDetailGroup.get();
    }
}
