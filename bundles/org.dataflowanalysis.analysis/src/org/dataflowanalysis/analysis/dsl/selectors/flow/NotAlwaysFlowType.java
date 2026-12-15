package org.dataflowanalysis.analysis.dsl.selectors.flow;

import java.util.List;
import org.apache.log4j.Logger;
import org.dataflowanalysis.analysis.core.AbstractVertex;
import org.dataflowanalysis.analysis.core.FlowGraphCollection;
import org.dataflowanalysis.analysis.dsl.context.DSLContext;
import org.dataflowanalysis.analysis.dsl.result.DSLConstraintTrace;
import org.dataflowanalysis.analysis.dsl.selectors.AbstractSelector;
import org.dataflowanalysis.analysis.dsl.selectors.conditional.ConditionalSelector;
import org.dataflowanalysis.analysis.utils.LoggerManager;

/**
 * The flow from the source selectors to the destination selectors must be absent in at least one variant.
 * <p>
 * If the flow occurs in every flow graph containing a vertex matched by the source selectors, all vertices at which the
 * flow occurs are violations.
 */
public class NotAlwaysFlowType extends AbstractFlowType {
    private static final Logger logger = LoggerManager.getLogger(NotAlwaysFlowType.class);

    public NotAlwaysFlowType(AbstractSelector sourceSelector, AbstractSelector destinationSelector, List<ConditionalSelector> conditionalSelectors,
            FlowGraphCollection flowGraphCollection) {
        super(sourceSelector, destinationSelector, conditionalSelectors, flowGraphCollection);
    }

    @Override
    public boolean evaluateFlowType(AbstractVertex<?> vertex, DSLConstraintTrace constraintTrace, DSLContext context) {
        if (!this.matchesFlow(vertex, constraintTrace, context)) {
            return false;
        }
        boolean flowOccursInEveryVariant = this.getFlowGraphsWithSourceSelectorMatch()
                .stream()
                .allMatch(it -> this.containsFlow(it, context));
        if (flowOccursInEveryVariant) {
            logger.debug(String.format(SUCCEEDED_MATCHING_MESSAGE, vertex));
        }
        return flowOccursInEveryVariant;
    }
}
