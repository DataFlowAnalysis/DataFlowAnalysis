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
 * The flow from the source selectors to the destination selectors must never occur.
 * <p>
 * Violations are all vertices at which the flow occurs.
 */
public class NeverFlowType extends AbstractFlowType {
    private static final Logger logger = LoggerManager.getLogger(NeverFlowType.class);

    public NeverFlowType(AbstractSelector sourceSelector, AbstractSelector destinationSelector, List<ConditionalSelector> conditionalSelectors,
            FlowGraphCollection flowGraphCollection) {
        super(sourceSelector, destinationSelector, conditionalSelectors, flowGraphCollection);
    }

    @Override
    public boolean evaluateFlowType(AbstractVertex<?> vertex, DSLConstraintTrace constraintTrace, DSLContext context) {
        boolean matched = this.matchesFlow(vertex, constraintTrace, context);
        if (matched) {
            logger.debug(String.format(SUCCEEDED_MATCHING_MESSAGE, vertex));
        }
        return matched;
    }
}
