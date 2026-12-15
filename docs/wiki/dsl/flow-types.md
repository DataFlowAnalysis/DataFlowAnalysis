# Flow Types
The flow type connects the source selectors and the destination selectors of a constraint:

```
<Source Selectors> <Flow Type> <Destination Selectors> [where <Conditional Selectors>]
```

A constraint states a **requirement** on the flows in the system, while the results of the analysis are its **violations**.
There are four flow types:

| Flow type | Requirement |
| --- | --- |
| [`neverFlows`](/wiki/dsl/never-flows) | The flow must **never** occur |
| [`flows`](/wiki/dsl/flows) | The flow must occur in **at least one** variant |
| [`alwaysFlows`](/wiki/dsl/always-flows) | The flow must occur in **every** variant |
| [`notAlwaysFlows`](/wiki/dsl/not-always-flows) | The flow must be **absent** in **at least one** variant |

`neverFlows` and `flows` are opposites of each other, as are `alwaysFlows` and `notAlwaysFlows`:
Whenever one of them reports violations, the other one does not.

## Common Concepts
All flow types are built on the same concepts.

### Selectors
Source, destination and conditional selectors match a vertex according to the same rules for every flow type.
They are described in detail on the [`neverFlows`](/wiki/dsl/never-flows) page.
In short:

| Selector | Used as source selector | Used as destination selector |
| --- | --- | --- |
| Vertex selectors | the vertex itself **or any previous vertex** has the characteristic | the vertex **itself** has the characteristic |
| Data selectors | the **incoming** data of the vertex contains the characteristic | the incoming data of **any instance** of the vertex contains the characteristic |

The instances of a vertex are all vertices referencing the same model element in any flow graph, including the vertex itself.

### Flows
A flow **occurs** at a vertex, if
1. the vertex is matched by the source selectors,
2. the vertex is matched by the destination selectors, and
3. the vertex is matched by all conditional selectors.

This is exactly what a violation of `neverFlows` is.

If the destination selectors contain a data selector, each instance of the vertex is considered separately:
The flow occurs at the vertex, if it is matched by the source selectors and there is one instance, such that
1. the instance is matched by the destination selectors, and
2. all conditional selectors match, using the variable values of the vertex and of that instance.

Variable values of different instances are never combined.

::: tip Example
```
data Sensitivity.$Source neverFlows data Sensitivity.$Destination
where present $Source present $Destination empty intersection($Source, $Destination)
```
In the [Online Shop example model](#example-model), `Database` receives public data in flow graph 2 and personal data in flow graph 3.
The flow occurs at `Database` in flow graph 2, as `$Source` contains `Public`, while `$Destination` contains `Personal` for the instance in flow graph 3.
The same holds for `Database` in flow graph 3 with the instance in flow graph 2.
:::

### Variants
Each flow graph (transpose flow graph) found by the analysis is a **variant** of the system.
A flow graph **contains the flow**, if the flow occurs at at least one of its vertices.

Only flow graphs containing a vertex matched by the source selectors are relevant for the requirements of `flows`, `alwaysFlows` and `notAlwaysFlows`:
If no vertex of a flow graph is matched by the source selectors, the flow cannot occur in it, regardless of the destination selectors.

### First Vertices Matched by the Source Selectors
A vertex is a **first vertex matched by the source selectors**, if it is matched by the source selectors, but none of its direct predecessors is.
As vertex selectors used as source selectors also match all vertices after a matching node, and data is usually forwarded along the flow graph, the source selectors often match long chains of vertices.
To keep the results concise, `flows` and `alwaysFlows` only report the first vertices matched by the source selectors.

## Overview
| Flow type | Violation | Reported vertices |
| --- | --- | --- |
| `neverFlows` | The flow occurs at a vertex | All vertices at which the flow occurs |
| `flows` | No flow graph containing a vertex matched by the source selectors contains the flow | The first vertices matched by the source selectors, in all flow graphs |
| `alwaysFlows` | A flow graph contains a vertex matched by the source selectors, but not the flow | The first vertices matched by the source selectors, in that flow graph |
| `notAlwaysFlows` | Every flow graph containing a vertex matched by the source selectors contains the flow | All vertices at which the flow occurs |

## Example Model
The pages of the flow types use the Online Shop example model, which contains three flow graphs:

| Flow graph | Path |
| --- | --- |
| 1 | Database (`Location.nonEU`) → display → User (`Location.EU`) |
| 2 | User (`Location.EU`) → view → Database (`Location.nonEU`) |
| 3 | User (`Location.EU`) → buy → process → encrypt → Database (`Location.nonEU`) |

The vertices `display` and `User` in flow graph 1, as well as `view` and `Database` in flow graph 2, receive public data (`Sensitivity.Public`).
The vertices `buy`, `process`, `encrypt` and `Database` in flow graph 3 receive personal data (`Sensitivity.Personal`).
Additionally, the data arriving at `Database` in flow graph 3 is encrypted (`Encryption.Encrypted`).
