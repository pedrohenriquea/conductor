package io.github.conductor.diagram;

/**
 * Supported output formats for diagram generation.
 */
public enum DiagramFormat {

    /** Mermaid flowchart format ({@code flowchart TD}). */
    MERMAID,

    /** PlantUML activity diagram format ({@code @startuml ... @enduml}). */
    PLANTUML
}
