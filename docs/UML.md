# Pokémon application — UML class diagram

![UML class diagram](uml.svg)

Open [the SVG](uml.svg) for a scalable view or [the PNG](uml.png) for sharing. The diagram covers all 12 classes and enums currently declared in `src/pokemon`.

## Reading the diagram

- **Solid arrows** show stored, navigable references. Multiplicities describe the target: `1` is one catalogue, `0..*` is a list of cards or types, and `0..1` permits a missing enum value.
- **Dashed arrows** show selected creation and usage dependencies.
- `+` means public, `-` means private, and `~` means package visibility. Underlined members are static; `{readOnly}` denotes a final field.
- Purple marks the entry point, blue the UI and card model, teal file loading, and amber enums.
- The separate collection section contains two empty classes and one enum. No collection relationships or inheritance have been implemented.

## Scope and implementation details

The diagram reflects the existing implementation, rather than planned features. `CardDetails`' constructor and ordinary field getters are omitted for readability, as are enum constructors, implicit Java methods, Java library classes, and some transient usage dependencies. In particular, `CardFileReader` also calls the parsing methods on `Category`, `PokemonType`, and `EvolutionStage`; `ConsoleUI` displays `CardDetails`; and `Main` uses the loaded `CardCatalogue`.

`CardCatalogue` creates `Expansion` objects on demand from the cards' set IDs and names; it does not store an expansion list. `CardDetails` stores a `holo` boolean, exposed through `isHolo()`: `true` means Holo and `false` means Normal. The loader converts the CSV’s `normal` / `holo` text into this boolean; there is no `Variant` enum. Its HP and retreat cost use nullable `Integer` values. The card list is shown as an ordinary association because the implementation allows sharing card objects and does not enforce exclusive ownership.

## Editing and rendering

The editable source is [uml.dot](uml.dot), using Graphviz HTML tables for UML class compartments. From the project root:

```sh
dot -Tsvg docs/uml.dot -o docs/uml.svg
dot -Tpng -Gdpi=150 docs/uml.dot -o docs/uml.png
```
