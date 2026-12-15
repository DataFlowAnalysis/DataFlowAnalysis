# The `flows` Flow Type
A constraint using `flows` describes a flow that must occur in **at least one** variant of the system:

```
<Source Selectors> flows <Destination Selectors> [where <Conditional Selectors>]
```

It is the opposite of [`neverFlows`](/wiki/dsl/never-flows).
For the concepts used on this page, see [Flow Types](/wiki/dsl/flow-types).

## Evaluation
The requirement is fulfilled, if at least one flow graph containing a vertex matched by the source selectors also contains the flow.
Otherwise, the first vertices matched by the source selectors are reported as violations, in every flow graph.

If no vertex is matched by the source selectors, no violation is reported.

::: tip Note
The requirement is evaluated over the whole system:
A single flow graph containing the flow fulfills the requirement for all flow graphs.
To require the flow in every flow graph containing a vertex matched by the source selectors, use [`alwaysFlows`](/wiki/dsl/always-flows).
:::

## Examples
The examples use the [Online Shop example model](/wiki/dsl/flow-types#example-model).

### Fulfilled Requirement
```
data Sensitivity.Personal flows vertex Location.nonEU
```
The source selector only matches vertices in flow graph 3, as only these receive personal data.
The flow occurs at `Database` in flow graph 3, as it receives personal data and is located outside of the EU.
Therefore, the requirement is fulfilled and no violation is reported.

### Violated Requirement
```
data Sensitivity.Personal flows vertex Location.EU
```
The only vertex located inside of the EU is `User`, which never receives personal data.
The flow does not occur in any flow graph, so the requirement is violated.
The violation is reported at `buy` in flow graph 3, the first vertex matched by the source selector.
