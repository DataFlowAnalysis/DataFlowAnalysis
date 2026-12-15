# The `neverFlows` Flow Type
A constraint using `neverFlows` describes a flow that must **never** happen in the system:

```
<Source Selectors> neverFlows <Destination Selectors> [where <Conditional Selectors>]
```

The constraint states the requirement, while the results of the analysis are its **violations**.
For example, the constraint `data Sensitivity.Personal neverFlows vertex Location.nonEU` reports every place where personal data reaches a node located outside of the EU.

For the selectors themselves, see the [Constraint DSL](/wiki/dsl/) page.
For the other flow types, see [Flow Types](/wiki/dsl/flow-types).

## Evaluation
The constraint is evaluated on every vertex of every flow graph (transpose flow graph) found by the analysis.
A vertex is reported as a violation if all of the following hold:

1. The **source selectors** match the vertex (see [Source Selectors](#source-selectors))
2. The **destination selectors** match the vertex (see [Destination Selectors](#destination-selectors))
3. All **conditional selectors** match the vertex

The violating vertices are grouped by the flow graph they belong to.
Flow graphs without any violating vertex are not part of the result.

### Instances of a Vertex
The same model element (e.g. a node of a data flow diagram) can occur in multiple flow graphs.
Each occurrence is a separate vertex with its own incoming data, as different data may reach the element along different paths.
In the following, all vertices referencing the same model element are called the **instances** of a vertex.
The instances of a vertex always include the vertex itself.

## Source Selectors
Source selectors describe where the data of the flow originates.

| Selector | Matches the vertex if ... |
| --- | --- |
| Vertex selectors (`vertex <Type>.<Value>`, `vertex type <Type>`, `vertex name ...`) | the vertex itself **or any previous vertex** in the same flow graph has the characteristic, type or name |
| Data selectors (`data <Type>.<Value>`, `data <Type1>.<Value1>,...`) | the **incoming** data of the vertex, on any pin/variable, contains the referenced data characteristic |

Previous vertices are determined transitively, i.e. all vertices that precede the vertex in its flow graph are taken into account.
This means that a vertex selector used as source selector matches every vertex *after* a matching node.

::: warning Note
A vertex without any incoming data never matches a data selector, even if the selector is inverted (e.g. `data !Sensitivity.Personal`).
:::

## Destination Selectors
Destination selectors describe where the data of the flow ends up.

| Selector | Matches the vertex if ... |
| --- | --- |
| Vertex selectors (`vertex <Type>.<Value>`, `vertex type <Type>`, `named <Name>`) | the vertex **itself** has the characteristic, type or name |
| Data selectors (`data <Type>.<Value>`, `data <Type1>.<Value1>,...`) | the incoming data of **any instance** of the vertex contains the referenced data characteristic |

A data selector used as destination selector therefore considers the model element as a whole:
If the data reaches the element along any path of the system, every instance of the element is matched, regardless of the data arriving along the path of the current flow graph.

::: tip Note
As soon as the destination selectors contain a data selector (e.g. `vertex A.B and data C.D`), all destination selectors are evaluated on the instances of the vertex.
:::

## Examples
The following examples use the Online Shop example model, which contains three flow graphs:

| Flow graph | Path |
| --- | --- |
| 1 | Database (`Location.nonEU`) → display → User (`Location.EU`) |
| 2 | User (`Location.EU`) → view → Database (`Location.nonEU`) |
| 3 | User (`Location.EU`) → buy → process → encrypt → Database (`Location.nonEU`) |

Only the vertices `buy`, `process`, `encrypt` and `Database` in flow graph 3 receive personal data (`Sensitivity.Personal`).

### Data Selector as Source, Vertex Selector as Destination
```
data Sensitivity.Personal neverFlows vertex Location.nonEU
```
A vertex is a violation if it receives personal data and is itself located outside of the EU.
This is only the case for `Database` in flow graph 3, so one flow graph is reported.

### Vertex Selector as Source, Data Selector as Destination
```
vertex Location.nonEU neverFlows data Sensitivity.Personal
```
A vertex is matched by the source selector if it, or any vertex before it, is located outside of the EU.
It is matched by the destination selector if any of its instances receives personal data.

`Database` is matched by both selectors in **every** flow graph: it is located outside of the EU, and its instance in flow graph 3 receives personal data.
Therefore, all three flow graphs are reported with `Database` as the violating vertex, even though `Database` does not receive personal data in flow graphs 1 and 2.
The vertices `display` and `User` in flow graph 1 are matched by the source selector, as they follow `Database`, but no instance of them ever receives personal data.
