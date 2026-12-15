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
 * The flow from the source selectors to the destination selectors must occur in every variant.
 * <p>
 * For every flow graph that contains a vertex matched by the source selectors, but in which the flow does not occur,
 * the first vertices matched by the source selectors in that flow graph are violations.
 */
public class AlwaysFlowType extends AbstractFlowType {
    private static final Logger logger = LoggerManager.getLogger(AlwaysFlowType.class);

    public AlwaysFlowType(AbstractSelector sourceSelector, AbstractSelector destinationSelector, List<ConditionalSelector> conditionalSelectors,
            FlowGraphCollection flowGraphCollection) {
        super(sourceSelector, destinationSelector, conditionalSelectors, flowGraphCollection);
    }

    @Override
    public boolean evaluateFlowType(AbstractVertex<?> vertex, DSLConstraintTrace constraintTrace, DSLContext context) {
        if (!this.isFirstSourceSelectorMatch(vertex, constraintTrace)) {
            return false;
        }
        if (this.containsFlow(this.getFlowGraph(vertex), context)) {
            return false;
        }
        logger.debug(String.format(FAILED_MATCHING_MESSAGE, vertex, destinationSelector));
        constraintTrace.addMissingSelector(vertex, destinationSelector);
        return true;
    }
}
