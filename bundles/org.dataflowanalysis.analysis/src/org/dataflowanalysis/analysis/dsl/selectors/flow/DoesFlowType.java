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
 * The flow from the source selectors to the destination selectors must occur in at least one variant.
 * <p>
 * If the flow does not occur in any flow graph containing a vertex matched by the source selectors, all first vertices
 * matched by the source selectors are violations.
 */
public class DoesFlowType extends AbstractFlowType {
    private static final Logger logger = LoggerManager.getLogger(DoesFlowType.class);

    public DoesFlowType(AbstractSelector sourceSelector, AbstractSelector destinationSelector, List<ConditionalSelector> conditionalSelectors,
            FlowGraphCollection flowGraphCollection) {
        super(sourceSelector, destinationSelector, conditionalSelectors, flowGraphCollection);
    }

    @Override
    public boolean evaluateFlowType(AbstractVertex<?> vertex, DSLConstraintTrace constraintTrace, DSLContext context) {
        if (!this.isFirstSourceSelectorMatch(vertex, constraintTrace)) {
            return false;
        }
        boolean flowOccurs = this.getFlowGraphsWithSourceSelectorMatch()
                .stream()
                .anyMatch(it -> this.containsFlow(it, context));
        if (flowOccurs) {
            return false;
        }
        logger.debug(String.format(FAILED_MATCHING_MESSAGE, vertex, destinationSelector));
        constraintTrace.addMissingSelector(vertex, destinationSelector);
        return true;
    }
}
