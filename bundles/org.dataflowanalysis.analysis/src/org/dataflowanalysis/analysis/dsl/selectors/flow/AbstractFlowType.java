package org.dataflowanalysis.analysis.dsl.selectors.flow;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.dataflowanalysis.analysis.core.AbstractTransposeFlowGraph;
import org.dataflowanalysis.analysis.core.AbstractVertex;
import org.dataflowanalysis.analysis.core.DataCharacteristic;
import org.dataflowanalysis.analysis.core.FlowGraphCollection;
import org.dataflowanalysis.analysis.dsl.context.DSLContext;
import org.dataflowanalysis.analysis.dsl.context.DSLContextKey;
import org.dataflowanalysis.analysis.dsl.result.DSLConstraintTrace;
import org.dataflowanalysis.analysis.dsl.selectors.AbstractSelector;
import org.dataflowanalysis.analysis.dsl.selectors.conditional.ConditionalSelector;
import org.dataflowanalysis.analysis.dsl.variable.ConstraintVariable;

/**
 * Base class of all flow types
 */
public abstract class AbstractFlowType {
    protected static final String FAILED_MATCHING_MESSAGE = "Vertex %s failed to match selector %s";
    protected static final String SUCCEEDED_MATCHING_MESSAGE = "Vertex %s matched all selectors";
    protected static final String FLOW_GRAPH_COLLECTION_ERROR = "Vertex %s is not part of the flow graph collection";

    protected final AbstractSelector sourceSelector;
    protected final AbstractSelector destinationSelector;
    protected final List<ConditionalSelector> conditionalSelectors;
    protected final FlowGraphCollection flowGraphCollection;

    public AbstractFlowType(AbstractSelector sourceSelector, AbstractSelector destinationSelector,
            List<ConditionalSelector> conditionalSelectors, FlowGraphCollection flowGraphCollection) {
        this.sourceSelector = sourceSelector;
        this.destinationSelector = destinationSelector;
        this.conditionalSelectors = conditionalSelectors;
        this.flowGraphCollection = flowGraphCollection;
    }

    /**
     * Determines whether the given vertex violates the flow type
     * @param vertex Vertex that is evaluated
     * @param constraintTrace Constraint trace of the flow graph the vertex belongs to
     * @param context DSL context used to store variable values
     * @return Returns true, if the vertex is a violation. Otherwise, the method returns false
     */
    public abstract boolean evaluateFlowType(AbstractVertex<?> vertex, DSLConstraintTrace constraintTrace,
            DSLContext context);

    /**
     * Determines whether the flow occurs at the given vertex. This is the case if all of the following is true:
     * - The vertex is matched by the source selectors
     * - The vertex is matched by the destination selectors
     * - The vertex is matched by all conditional selectors
     * @param vertex Vertex that is checked
     * @param constraintTrace Constraint trace of the flow graph the vertex belongs to
     * @param context DSL context used to store variable values
     * @return Returns true, if the flow occurs at the given vertex. Otherwise, the method returns false
     */
    protected boolean matchesFlow(AbstractVertex<?> vertex, DSLConstraintTrace constraintTrace, DSLContext context) {
        if (!this.matchesSourceSelectors(vertex, constraintTrace)) {
            return false;
        }
        List<AbstractVertex<?>> destinationMatches = this.findDestinationSelectorMatches(vertex, constraintTrace, context);
        return this.matchesConditionalSelectors(vertex, destinationMatches, constraintTrace, context);
    }

    /**
     * Determines whether the given vertex is matched by the source selectors
     * @param vertex Vertex that is checked
     * @param constraintTrace Constraint trace of the flow graph the vertex belongs to
     * @return Returns true, if the vertex is matched by the source selectors. Otherwise, the method returns false
     */
    private boolean matchesSourceSelectors(AbstractVertex<?> vertex, DSLConstraintTrace constraintTrace) {
        return sourceSelector.matchesSource(vertex, constraintTrace);
    }

    /**
     * Determines the vertices at which the destination selectors match the given vertex.
     * If the destination selectors contain a data selector, these are all instances of the vertex
     * that are matched by the destination selectors.
     * Otherwise, it is only the vertex itself, if it is matched by the destination selectors.
     * @param vertex Vertex that is checked
     * @param constraintTrace Constraint trace of the flow graph the vertex belongs to
     * @param context DSL context used to store variable values
     * @return Returns the matching instances, with the vertex itself first. If the list is empty, the vertex is not
     * matched by the destination selectors
     */
    private List<AbstractVertex<?>> findDestinationSelectorMatches(AbstractVertex<?> vertex,
            DSLConstraintTrace constraintTrace, DSLContext context) {
        List<AbstractVertex<?>> instances = new ArrayList<>();
        instances.add(vertex);
        if (destinationSelector.hasDataSelector()) {
            this.getInstances(vertex)
                    .stream()
                    .filter(it -> it != vertex)
                    .forEach(instances::add);
        }
        List<AbstractVertex<?>> destinationMatches = new ArrayList<>();
        for (AbstractVertex<?> instance : instances) {
            context.removeMappings(instance);
            if (destinationSelector.matchesDestination(instance, constraintTrace)) {
                destinationMatches.add(instance);
            }
        }
        return destinationMatches;
    }

    /**
     * Determines whether the conditional selectors match the given vertex for at least one of the instances matched by
     * the destination selectors. Each instance is considered separately: The conditional selectors are evaluated with
     * the variable values of the given vertex and the variable values of the instance. Variable values of different
     * instances are never combined.
     * @param vertex Vertex that is checked
     * @param destinationMatches Instances of the vertex matched by the destination selectors
     * @param constraintTrace Constraint trace of the flow graph the vertex belongs to
     * @param context DSL context used to store variable values
     * @return Returns true, if the conditional selectors match for at least one instance. Otherwise, the method returns
     * false
     */
    private boolean matchesConditionalSelectors(AbstractVertex<?> vertex, List<AbstractVertex<?>> destinationMatches,
            DSLConstraintTrace constraintTrace, DSLContext context) {
        for (AbstractVertex<?> instance : destinationMatches) {
            context.removeMappings(vertex);
            if (instance == vertex) {
                destinationSelector.matchesDestination(vertex, constraintTrace);
            }
            sourceSelector.matchesSource(vertex, constraintTrace);
            if (instance != vertex) {
                this.transferMappings(instance, vertex, context);
            }
            if (this.evaluateConditionalSelectors(vertex, constraintTrace, context)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Evaluates all conditional selectors on the given vertex with the variable values currently stored in the context
     * @param vertex Given vertex that is matched
     * @param constraintTrace Constraint trace of the flow graph the vertex belongs to
     * @param context DSL context used to store variable values
     * @return Returns true, if the vertex matches the conditional selectors. Otherwise, the method returns false
     */
    private boolean evaluateConditionalSelectors(AbstractVertex<?> vertex, DSLConstraintTrace constraintTrace,
            DSLContext context) {
        boolean matched = true;
        for (ConditionalSelector selector : conditionalSelectors) {
            if (!selector.matchesSelector(vertex, context)) {
                matched = false;
                constraintTrace.addMissingConditionalSelector(vertex, selector);
            }
        }
        return matched;
    }

    /**
     * Transfers the constraint variables of a given instance
     * @param instance Instance the constraint variables are taken from
     * @param vertex Vertex the constraint variables are added to
     * @param context DSL Context that is modified
     */
    private void transferMappings(AbstractVertex<?> instance, AbstractVertex<?> vertex, DSLContext context) {
        List<ConstraintVariable> instanceVariables = context.getContext()
                .entrySet()
                .stream()
                .filter(it -> it.getKey()
                        .vertex() == instance)
                .flatMap(it -> it.getValue()
                        .stream())
                .filter(it -> !it.isConstant())
                .toList();
        List<String> variableNames = vertex.getAllIncomingDataCharacteristics()
                .stream()
                .map(DataCharacteristic::variableName)
                .distinct()
                .toList();
        if (variableNames.isEmpty()) {
            variableNames = context.getContext()
                    .keySet()
                    .stream()
                    .filter(it -> it.vertex() == instance)
                    .map(DSLContextKey::variableName)
                    .distinct()
                    .toList();
        }
        for (String variableName : variableNames) {
            DSLContextKey key = DSLContextKey.of(variableName, vertex);
            for (ConstraintVariable instanceVariable : instanceVariables) {
                var existingVariable = context.getContext()
                        .getOrDefault(key, List.of())
                        .stream()
                        .filter(it -> it.getName()
                                .equals(instanceVariable.getName()))
                        .findFirst();
                if (existingVariable.isEmpty()) {
                    context.addMapping(key, new ConstraintVariable(instanceVariable.getName(), instanceVariable.getPossibleValues()
                            .map(ArrayList::new)));
                } else if (!existingVariable.get()
                        .isConstant() && instanceVariable.hasValues()) {
                    existingVariable.get()
                            .addPossibleValues(instanceVariable.getPossibleValues()
                                    .get());
                }
            }
        }
    }

    /**
     * Determines whether the given vertex is a first vertex matched by the source selectors
     * @param vertex Vertex that is checked
     * @param constraintTrace Constraint Trace that is used
     * @return Returns true, if it is the first vertex matched. Otherwise, the method returns false.
     */
    protected boolean isFirstSourceSelectorMatch(AbstractVertex<?> vertex, DSLConstraintTrace constraintTrace) {
        if (!sourceSelector.matchesSource(vertex, constraintTrace)) {
            return false;
        }
        DSLConstraintTrace lookaheadTrace = new DSLConstraintTrace();
        return vertex.getPreviousElements()
                .stream()
                .filter(Objects::nonNull)
                .noneMatch(it -> sourceSelector.matchesSource(it, lookaheadTrace));
    }

    /**
     * Determines whether the given flow graph contains a vertex matched by the source selectors
     * @param flowGraph Given flow graph
     * @return Returns true, if the given flow graph contains a vertex matched by source selectors.
     * Otherwise, the method return false.
     */
    protected boolean containsSourceSelectorMatch(AbstractTransposeFlowGraph flowGraph) {
            DSLConstraintTrace lookaheadTrace = new DSLConstraintTrace();
            return this.getVertices(flowGraph)
                    .stream()
                    .anyMatch(vertex -> sourceSelector.matchesSource(vertex, lookaheadTrace));
    }

    /**
     * Determines whether the flow occurs at any vertex of the given flow graph
     * @param flowGraph Given flow graph
     * @param context Given DSL Context
     * @return Returns true, if the flow occurs at any vertex in the flow graph. Otherwise, the method return false.
     */
    protected boolean containsFlow(AbstractTransposeFlowGraph flowGraph, DSLContext context) {
            DSLConstraintTrace lookaheadTrace = new DSLConstraintTrace();
            boolean containsFlow = false;
            for (AbstractVertex<?> vertex : this.getVertices(flowGraph)) {
                if (this.matchesFlow(vertex, lookaheadTrace, context)) {
                    containsFlow = true;
                }
            }
            return containsFlow;
    }

    /**
     * Returns all flow graphs that contain a vertex matched by the source selectors
     * @return All flow graphs with a match of source selectors
     */
    protected List<AbstractTransposeFlowGraph> getFlowGraphsWithSourceSelectorMatch() {
        return this.getVerticesOfFlowGraphs()
                .keySet()
                .stream()
                .filter(this::containsSourceSelectorMatch)
                .toList();
    }

    /**
     * Returns the flow graph the given vertex belongs to
     * @param vertex Given vertex of which the transpose flow graph should be determined
     * @return Returns the flow graph of the vertex
     * @throws IllegalArgumentException If the vertex is not element of a transpose flow graph
     */
    protected AbstractTransposeFlowGraph getFlowGraph(AbstractVertex<?> vertex) {
        return this.getVerticesOfFlowGraphs()
                .entrySet()
                .stream()
                .filter(it -> it.getValue()
                        .stream()
                        .anyMatch(element -> element == vertex))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        FLOW_GRAPH_COLLECTION_ERROR.formatted(vertex)));
    }

    /**
     * Returns all instances of the given vertex, i.e. all vertices in any flow graph that reference the same element.
     * @param vertex Vertex of which all instances should be found
     * @return List of all instances
     */
    protected List<AbstractVertex<?>> getInstances(AbstractVertex<?> vertex) {
        List<AbstractVertex<?>> instances = new ArrayList<>();
        for (List<? extends AbstractVertex<?>> vertices : this.getVerticesOfFlowGraphs()
                .values()) {
            vertices.stream()
                    .filter(it -> it.getReferencedElement()
                            .equals(vertex.getReferencedElement()))
                    .forEach(instances::add);
        }
        return instances;
    }

    /**
     * Returns a list of all vertices per transpose flow graph
     * @param flowGraph Given flow graph
     * @return Returns list of all vertices of the given flow graph
     */
    private List<? extends AbstractVertex<?>> getVertices(AbstractTransposeFlowGraph flowGraph) {
        return flowGraph.getVertices();
    }

    /**
     * Computes map of vertices per transpose flow graph
     * @return Returns a map of vertices per flow graph
     */
    private Map<AbstractTransposeFlowGraph, List<? extends AbstractVertex<?>>> getVerticesOfFlowGraphs() {
        return this.flowGraphCollection.getTransposeFlowGraphs().stream()
                .collect(Collectors.toMap(it -> it, this::getVertices));
    }
}
