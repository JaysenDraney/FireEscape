package org.fireescape.plugin.recommendation;

import android.os.ParcelFileDescriptor;
import org.fireescape.plugin.recommendation.Proposal;
import org.fireescape.plugin.recommendation.RecommendationRequest;

/**
 * Recommendation providers class contract, recommendation/1 (M2.6 local providers).
 * The launcher sends the data level the user granted — never more — and the provider
 * answers ranked proposals, each with the reason it is proposed. The launcher shows
 * the reason on every proposal. Providers that use an external service arrive with
 * the trusted-publisher rules (M3.1/M3.2); this major covers local providers.
 */
interface IRecommendation {
    /** The contract major this plugin implements. Must be 1 for recommendation/1. */
    int getPluginApiVersion();

    /** Ranked proposals, best first, within the request's data level and limit. */
    List<Proposal> propose(in RecommendationRequest request);

    /** The proposal's backdrop bytes (image file), or null when it has none. */
    ParcelFileDescriptor openBackdrop(String proposalId);
}
