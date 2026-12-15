# The `notAlwaysFlows` Flow Type
A constraint using `notAlwaysFlows` describes a flow that must be **absent** in **at least one** variant of the system:

```
<Source Selectors> notAlwaysFlows <Destination Selectors> [where <Conditional Selectors>]
```

It is the opposite of [`alwaysFlows`](/wiki/dsl/always-flows).
For the concepts used on this page, see [Flow Types](/wiki/dsl/flow-types).

## Evaluation
The requirement is fulfilled, if at least one flow graph containing a vertex matched by the source selectors does not contain the flow.
Otherwise, every such flow graph contains the flow, and all vertices at which the flow occurs are reported as violations.

If no vertex is matched by the source selectors, no violation is reported.

## Examples
The examples use the [Online Shop example model](/wiki/dsl/flow-types#example-model).

### Violated Requirement
```
data Sensitivity.Personal notAlwaysFlows vertex Location.nonEU
```
The source selector only matches vertices in flow graph 3, and the flow occurs at `Database` in flow graph 3.
As every flow graph containing a vertex matched by the source selector contains the flow, the requirement is violated.
`Database` in flow graph 3 is reported as the vertex at which the flow occurs.

### Fulfilled Requirement
```
vertex Location.EU notAlwaysFlows vertex Location.nonEU
```
All three flow graphs contain a vertex matched by the source selector, as they contain `User`.
In flow graph 1, no vertex outside of the EU follows `User`, so flow graph 1 does not contain the flow.
Therefore, the requirement is fulfilled and no violation is reported.
