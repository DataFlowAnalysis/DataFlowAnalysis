# The `alwaysFlows` Flow Type
A constraint using `alwaysFlows` describes a flow that must occur in **every** variant of the system:

```
<Source Selectors> alwaysFlows <Destination Selectors> [where <Conditional Selectors>]
```

It is the opposite of [`notAlwaysFlows`](/wiki/dsl/not-always-flows).
For the concepts used on this page, see [Flow Types](/wiki/dsl/flow-types).

## Evaluation
The requirement is evaluated for each flow graph containing a vertex matched by the source selectors separately:
If such a flow graph does not contain the flow, the first vertices matched by the source selectors in that flow graph are reported as violations.

Flow graphs without a vertex matched by the source selectors never cause a violation.

## Examples
The examples use the [Online Shop example model](/wiki/dsl/flow-types#example-model).

### Vertex Selectors as Source and Destination
```
vertex Location.EU alwaysFlows vertex Location.nonEU
```
All three flow graphs contain a vertex matched by the source selector, as they contain `User`.

- In flow graphs 2 and 3, the flow occurs at `Database`: it is located outside of the EU and follows `User`.
- In flow graph 1, `User` is the last vertex, so no vertex outside of the EU follows it.

Therefore, flow graph 1 is reported, with `User` as the first vertex matched by the source selector.

### Data Selectors as Source and Destination
```
data Sensitivity.Public alwaysFlows data Encryption.Encrypted
```
The source selector matches vertices in flow graphs 1 and 2, as they receive public data.

- In flow graph 2, the flow occurs at `Database`: it receives public data, and its instance in flow graph 3 receives encrypted data.
- In flow graph 1, neither `display` nor `User` receive encrypted data in any of their instances.

Therefore, flow graph 1 is reported, with `display` as the first vertex matched by the source selector.

::: warning Note
As data selectors used as destination selectors match if **any instance** of a vertex matches, the flow in flow graph 2 is caused by data arriving at `Database` in flow graph 3.
See the destination selectors on the [`neverFlows`](/wiki/dsl/never-flows#destination-selectors) page.
:::
