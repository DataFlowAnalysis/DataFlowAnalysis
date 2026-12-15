package org.dataflowanalysis.analysis.dsl.context;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import org.dataflowanalysis.analysis.core.AbstractVertex;
import org.dataflowanalysis.analysis.dsl.variable.ConstraintVariable;
import org.dataflowanalysis.analysis.dsl.variable.ConstraintVariableReference;

/**
 * The main purpose of this class is to contain the mapping between variables, like ${@code GrantedRole}, and their
 * possible values. As this information is specific to variable name <strong> and </strong> vertex, a
 * {@link DSLContextKey} is required.
 * <p/>
 * Additionally, this class stores information required for selectors to parse and work correctly. Currently, only a
 * {@link DSLContextProvider} is required that is responsible for parsing vertex types
 */
public class DSLContext {
    private Map<DSLContextKey, List<ConstraintVariable>> context;
    private final Optional<DSLContextProvider> contextProvider;

    /**
     * Create a new empty dsl context
     */
    public DSLContext() {
        this.context = new HashMap<>();
        this.contextProvider = Optional.empty();
    }

    public DSLContext(DSLContextProvider contextProvider) {
        this.context = new HashMap<>();
        this.contextProvider = Optional.ofNullable(contextProvider);
    }

    public DSLContext(Map<DSLContextKey, List<ConstraintVariable>> context, DSLContextProvider contextProvider) {
        this.context = context;
        this.contextProvider = Optional.ofNullable(contextProvider);
    }

    /**
     * Add the given constraint variable with the given key
     * @param key DSL Context key of the given constraint variable value
     * @param value Constraint variable value of the context key
     */
    public void addMapping(DSLContextKey key, ConstraintVariable value) {
        if (this.context.containsKey(key)) {
            this.context.get(key)
                    .add(value);
        } else {
            List<ConstraintVariable> values = new ArrayList<>();
            values.add(value);
            this.context.put(key, values);
        }
    }

    /**
     * Get the constraint variable in a given context with a reference
     * @param key Given context of the constraint variable reference
     * @param reference Given constraint variable reference
     * @return Returns the constraint variable value of the reference in the given context
     */
    public ConstraintVariable getMapping(DSLContextKey key, ConstraintVariableReference reference) {
        if (reference.name()
                .equals(ConstraintVariable.CONSTANT_NAME)) {
            return new ConstraintVariable(reference.name(), new ArrayList<>(reference.values()
                    .get()));
        }
        if (!this.context.containsKey(key)) {
            ConstraintVariable variable = new ConstraintVariable(reference.name(), reference.values());
            this.addMapping(key, variable);
            return variable;
        }
        return this.context.get(key)
                .stream()
                .filter(it -> it.getName()
                        .equals(reference.name()))
                .findFirst()
                .orElseGet(() -> {
                    ConstraintVariable variable = new ConstraintVariable(reference.name(), reference.values());
                    this.addMapping(key, variable);
                    return variable;
                });
    }

    /**
     * Removes all variable mappings for the given vertex.
     * @param vertex Vertex whose variable mappings are removed
     */
    public void removeMappings(AbstractVertex<?> vertex) {
        this.context.keySet()
                .removeIf(it -> it.vertex() == vertex);
    }

    /**
     * Returns the constraint variables of a given vertex
     * @param vertex Given vertex of which the constraint variables are calculated
     * @return Returns a list of all constraint variables of a given vertex
     */
    public List<ConstraintVariable> getMappings(AbstractVertex<?> vertex) {
        return this.context.entrySet()
                .stream()
                .filter(it -> it.getKey()
                        .vertex()
                        .equals(vertex))
                .map(Map.Entry::getValue)
                .flatMap(List::stream)
                .toList();
    }

    /**
     * Returns the optional context provider of the DSL
     * @return Returns the optional context provider of the DSL
     */
    public Optional<DSLContextProvider> getContextProvider() {
        return contextProvider;
    }

    public Map<DSLContextKey, List<ConstraintVariable>> getContext() {
        return context;
    }

    public DSLContext copy() {
        Map<DSLContextKey, List<ConstraintVariable>> contextCopy = new HashMap<>();
        for (var entry : this.context.entrySet()) {
            List<ConstraintVariable> constraintVariables = new ArrayList<>();
            entry.getValue()
                    .forEach(it -> constraintVariables.add(it.copy()));
            contextCopy.put(entry.getKey(), constraintVariables);
        }
        return new DSLContext(contextCopy, this.contextProvider.orElse(null));
    }

    public void updateFromLogicalOperation(DSLContext base, DSLContext lhs, DSLContext rhs,
            BiFunction<List<String>, List<String>, List<String>> predicate) {
        this.context = base.getContext();
        var keys = Stream.concat(lhs.getContext()
                .keySet()
                .stream(),
                rhs.getContext()
                        .keySet()
                        .stream())
                .distinct()
                .toList();
        for (var key : keys) {
            List<ConstraintVariable> lhsConstraintVariables = lhs.getContext()
                    .get(key);
            List<ConstraintVariable> rhsConstraintVariables = rhs.getContext()
                    .get(key);
            List<ConstraintVariable> resultConstraintVariables = new ArrayList<>();
            List<String> names = Stream.concat(lhsConstraintVariables.stream(), rhsConstraintVariables.stream())
                    .filter(it -> !it.isConstant())
                    .map(ConstraintVariable::getName)
                    .toList();
            for (String name : names) {
                var lhsConstraintVariable = lhsConstraintVariables.stream()
                        .filter(it -> it.getName()
                                .equals(name))
                        .findFirst();
                var rhsConstraintVariable = rhsConstraintVariables.stream()
                        .filter(it -> it.getName()
                                .equals(name))
                        .findFirst();
                if (lhsConstraintVariable.isPresent() && rhsConstraintVariable.isPresent()) {
                    resultConstraintVariables.add(ConstraintVariable.fromLogicalOperation(lhsConstraintVariable.get(),
                            rhsConstraintVariable.get(), predicate));
                } else if (lhsConstraintVariable.isPresent()) {
                    resultConstraintVariables.add(lhsConstraintVariable.get());
                } else if (rhsConstraintVariable.isPresent()) {
                    resultConstraintVariables.add(rhsConstraintVariable.get());
                }
            }
            this.context.put(key, resultConstraintVariables);
        }
    }
}
