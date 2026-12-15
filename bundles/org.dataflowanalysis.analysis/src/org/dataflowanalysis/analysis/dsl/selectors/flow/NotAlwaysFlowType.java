package org.dataflowanalysis.analysis.dsl.selectors.flow;

import java.util.Collection;
import java.util.List;
import org.apache.log4j.Logger;
import org.dataflowanalysis.analysis.core.AbstractTransposeFlowGraph;
import org.dataflowanalysis.analysis.core.AbstractVertex;
import org.dataflowanalysis.analysis.core.FlowGraphCollection;
import org.dataflowanalysis.analysis.dsl.context.DSLContext;
import org.dataflowanalysis.analysis.dsl.result.DSLConstraintTrace;
import org.dataflowanalysis.analysis.dsl.selectors.AbstractSelector;
import org.dataflowanalysis.analysis.dsl.selectors.conditional.ConditionalSelector;
import org.dataflowanalysis.analysis.utils.LoggerManager;

/**
 * The source selector must not reach the destination selector in at least one variant
 */
public class NotAlwaysFlowType extends AbstractFlowType {
    private static final Logger logger = LoggerManager.getLogger(NotAlwaysFlowType.class);

    public NotAlwaysFlowType(AbstractSelector sourceSelector, AbstractSelector destinationSelector, List<ConditionalSelector> conditionalSelectors,
            FlowGraphCollection flowGraphCollection) {
        super(sourceSelector, destinationSelector, conditionalSelectors, flowGraphCollection);
    }

    @Override
    public boolean evaluateFlowType(AbstractVertex<?> vertex, DSLConstraintTrace constraintTrace, DSLContext context) {
        boolean matched = true;
        if (!sourceSelector.matchesSource(vertex, constraintTrace)) {
            matched = false;
        }

        boolean reachedDestinationInEveryVariant;
        if (this.sourceSelector.hasDataSelector() && destinationSelector.hasDataSelector()) {
            var alternateNodes = flowGraphCollection.getTransposeFlowGraphs()
                    .stream()
                    .map(AbstractTransposeFlowGraph::getVertices)
                    .flatMap(Collection::stream)
                    .filter(it -> it.getReferencedElement()
                            .equals(vertex.getReferencedElement()))
                    .toList();
            // The requirement is fulfilled if at least one variant does not reach the destination
            reachedDestinationInEveryVariant = true;
            for (AbstractVertex<?> alternateVertex : alternateNodes) {
                if (!destinationSelector.matchesDestination(alternateVertex, constraintTrace)) {
                    reachedDestinationInEveryVariant = false;
                }
            }
        } else {
            reachedDestinationInEveryVariant = destinationSelector.matchesDestination(vertex, constraintTrace);
        }

        if (!reachedDestinationInEveryVariant) {
            matched = false;
        }

        for (ConditionalSelector selector : conditionalSelectors) {
            if (!selector.matchesSelector(vertex, context)) {
                logger.debug(String.format(FAILED_MATCHING_MESSAGE, vertex, selector));
                matched = false;
                constraintTrace.addMissingConditionalSelector(vertex, selector);
            }
        }
        if (matched) {
            logger.debug(String.format(SUCCEEDED_MATCHING_MESSAGE, vertex));
        }
        return matched;
    }
}
